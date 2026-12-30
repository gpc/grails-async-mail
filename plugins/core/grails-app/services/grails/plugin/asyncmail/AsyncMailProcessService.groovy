package grails.plugin.asyncmail

import java.util.concurrent.ArrayBlockingQueue

import groovy.transform.CompileStatic
import groovy.util.logging.Slf4j

import org.springframework.beans.factory.annotation.Autowired
import org.springframework.dao.OptimisticLockingFailureException
import org.springframework.mail.MailException
import org.springframework.mail.MailParseException
import org.springframework.mail.MailPreparationException

import grails.async.Promise
import grails.async.Promises
import grails.gorm.transactions.Transactional
import grails.plugin.asyncmail.enums.MessageStatus

import static grails.async.Promises.task

@Slf4j
@CompileStatic
class AsyncMailProcessService {

    private final AsyncMailPersistenceService persistenceService
    private final AsyncMailSendService sendService
    private final AsyncMailConfigProperties config

    @Autowired
    AsyncMailProcessService(
            AsyncMailPersistenceService persistenceService,
            AsyncMailSendService sendService,
            AsyncMailConfigProperties config
    ) {
        this.persistenceService = persistenceService
        this.sendService = sendService
        this.config = config
    }

    @Transactional
    void findAndSendEmails() {
        // Get pending messages from DB
        final messageIds = persistenceService.findSendableMessageIds()

        if (messageIds) {
            int messageCount = messageIds.size()
            log.debug('Found {} messages to send.', messageCount)

            // Create the queue of ids for processing
            final idsQueue = new ArrayBlockingQueue<Long>(messageCount, false, messageIds)

            // Create some parallel tasks
            final promises = [] as List<Promise>
            int taskCount = Math.min(config.taskPoolSize, messageCount)

            log.debug('Starting {} send tasks.', taskCount)

            for (int i = 0; i < taskCount; i++) {
                promises << task {
                    AsyncMailMessage.withNewSession {
                        Long messageId
                        while ((messageId = idsQueue.poll()) != null) {
                            try {
                                processEmailMessage(messageId)
                            } catch (OptimisticLockingFailureException e) {
                                // Expected when another instance sends the same messages, so not an error
                                log.warn(
                                        'Another process changed the message with id={} while this one processed ' +
                                        'it, probably the send job of another instance of the application that ' +
                                        'uses the same database. In a cluster, only one node should run the jobs.',
                                        messageId
                                )
                                log.debug('The change of the message with id={} failed.', messageId, e)
                            } catch (Exception e) {
                                log.error(
                                        'An exception was thrown when attempting to send a message with id={}.',
                                        messageId, e
                                )
                            }
                        }
                        if (!config.useFlushOnSave) {
                            persistenceService.flush()
                        }
                    }
                }
            }

            // To prevent concurrent job execution we have to wait
            // for all tasks to finish before returning
            Promises.waitAll(promises)
            log.debug('{} tasks are completed.', taskCount)

        } else {
            log.trace('No pending messages found.')
        }
    }

    @Transactional
    void processEmailMessage(long messageId) {
        final message = persistenceService.getMessage(messageId)
        if (!message) {
            log.error("Can't find message with id={}.", messageId)
            return
        }

        log.trace('Got a message: {}', message)
        final now = new Date()
        final attemptDate = new Date(now.time - message.attemptInterval)
        boolean canAttempt = message.hasAttemptedStatus() && message.lastAttemptDate.before(attemptDate)
        if (message.hasCreatedStatus() || canAttempt) {
            message.lastAttemptDate = now
            message.attemptsCount++
            message.assignMessageKeyIfMissing()

            // Guarantee that e-mail can't be sent more than once
            message.status = MessageStatus.ERROR
            persistenceService.save(message, config.useFlushOnSave, false)

            // Validate message
            if (!message.validate()) {
                message.errors.allErrors.each {
                    log.error('{}', it)
                }
                return
            }

            AsyncMailSendService.SendResult sendResult = null

            // Attempt to send
            try {
                log.trace('An attempt to send the message with id={}.', message.id)
                // The result of a failed attempt keeps its SMTP transcript, which the attempt is recorded with below
                final attempt = sendService.attempt(message)
                sendResult = attempt?.result
                if (attempt?.failure) {
                    throw attempt.failure
                }
                message.sentDate = now
                message.status = MessageStatus.SENT
                log.trace('The message with id={} was sent successfully.', message.id)
            } catch (MailException e) {
                log.warn('An attempt to send the message with id={} failed.', message.id, e)
                canAttempt = message.attemptsCount < message.maxAttemptsCount
                boolean fatalException = e instanceof MailParseException || e instanceof MailPreparationException
                if (canAttempt && !fatalException) {
                    message.status = MessageStatus.ATTEMPTED
                }
            } finally {
                // Persist the attempt even when SMTP transcript capture is disabled.
                try {
                    new SendAttempt(
                            messageKey: message.messageKey,
                            attemptNo: message.attemptsCount,
                            transportSessionId: sendResult?.transportSessionId,
                            smtpTranscript: sendResult?.smtpTranscript
                    ).save(flush: config.useFlushOnSave, failOnError: true)
                } catch (Exception logEx) {
                    // Never break message processing due to logging issues.
                    log.warn("Failed to persist send attempt for message id=${message.id}.", logEx)
                }

                persistenceService.save(message, config.useFlushOnSave, false)
            }

            // Delete message if it is sent successfully and can be deleted
            if (message.hasSentStatus() && message.markDelete) {
                persistenceService.delete(message, config.useFlushOnSave)
                log.trace('The message with id={} was deleted.', messageId)
            } else if (message.hasSentStatus() && message.markDeleteAttachments) {
                persistenceService.deleteAttachments(message, config.useFlushOnSave)
                log.trace('The message with id={} had all its attachments deleted.', messageId)
            } else {
                log.trace('The message with id={} will not be deleted.', messageId)
            }
        }
    }
}
