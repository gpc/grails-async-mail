package asyncmail

import spock.lang.Specification
import spock.lang.Unroll

import org.springframework.beans.factory.annotation.Autowired
import org.springframework.transaction.TransactionDefinition

import grails.gorm.transactions.Rollback
import grails.plugin.asyncmail.AsyncMailAttachment
import grails.plugin.asyncmail.AsyncMailConfigProperties
import grails.plugin.asyncmail.AsyncMailMessage
import grails.plugin.asyncmail.AsyncMailPersistenceService
import grails.plugin.asyncmail.AsyncMailProcessService
import grails.plugin.asyncmail.AsyncMailSendService
import grails.plugin.asyncmail.SendAttempt
import grails.plugin.asyncmail.enums.MessageStatus
import grails.testing.mixin.integration.Integration

import static grails.plugin.asyncmail.enums.MessageStatus.SENT

/**
 * Integration tests for process service
 */
@Rollback
@Integration
class AsyncMailProcessServiceSpec extends Specification {

    AsyncMailProcessService mailProcessService

    @Autowired
    AsyncMailPersistenceService persistenceService

    @Autowired
    AsyncMailConfigProperties config

    void setup() {
        mailProcessService = new AsyncMailProcessService(
                persistenceService,
                Mock(AsyncMailSendService),
                config
        )
    }

    void cleanup() {
        AsyncMailMessage.list()*.delete()
        config.taskPoolSize = 1
        config.useFlushOnSave = true
    }

    @Unroll
    void 'processes #messageCount messages with #taskCount workers and flush=#flush'(
            int messageCount, int taskCount, boolean flush
    ) {
        given: 'some messages'
            AsyncMailMessage.withTransaction(
                    propagationBehavior: TransactionDefinition.PROPAGATION_REQUIRES_NEW
            ) {
                for (int i = 0; i < messageCount; i++) {
                    new AsyncMailMessage(
                            from: 'john.smith@example.com',
                            to: ['jane.smith@example.con'],
                            subject: 'Subject',
                            text: 'Body'
                    ).save(flush: true, failonError: true)
                }
            }

            config.taskPoolSize = taskCount
            config.useFlushOnSave = flush

        when: 'the worker pool processes the queued messages'
            mailProcessService.findAndSendEmails()

        then: 'all messages have status SENT'
            messageCount * mailProcessService.sendService.send(_ as AsyncMailMessage)
            AsyncMailMessage.countByStatus(SENT) == messageCount
            AsyncMailMessage.countByStatusNotEqual(SENT) == 0

        where:
            messageCount | taskCount | flush
            1            | 1         | false
            1            | 10        | false
            10           | 1         | false
            9            | 10        | false
            10           | 10        | false
            11           | 10        | false
            1            | 1         | true
            1            | 10        | true
            10           | 1         | true
            9            | 10        | true
            10           | 10        | true
            11           | 10        | true
    }

    void 'deletes messages marked for removal and their send attempts after successful delivery with flush=#flush'() {
        given: 'some message with mark delete true'
            final messageKeys = AsyncMailMessage.withTransaction(
                    propagationBehavior: TransactionDefinition.PROPAGATION_REQUIRES_NEW
            ) {
                (1..5).collect {
                    new AsyncMailMessage(
                            from: 'john.smith@example.com',
                            to: ['jane.smith@example.con'],
                            subject: 'Subject',
                            text: 'Body',
                            markDelete: true
                    ).save(flush: true, failonError: true).messageKey
                }
            }
            config.useFlushOnSave = flush

        when: 'process them'
            mailProcessService.findAndSendEmails()

        then: 'all have been deleted'
            5 * mailProcessService.sendService.send(_ as AsyncMailMessage)
            AsyncMailMessage.count() == 0

        and: 'so have their send attempts'
            SendAttempt.withNewSession { SendAttempt.countByMessageKeyInList(messageKeys) } == 0

        where:
            flush << [true, false]
    }

    void 'deletes attachments while retaining successfully delivered messages'() {
        given: 'some message with mark delete true'
            AsyncMailMessage.withTransaction(
                    propagationBehavior: TransactionDefinition.PROPAGATION_REQUIRES_NEW
            ) {
                for (int i = 0; i < 5; i++) {
                    new AsyncMailMessage(
                            from: 'john.smith@example.com',
                            to: ['jane.smith@example.con'],
                            subject: 'Subject',
                            text: 'Body',
                            markDeleteAttachments: true,
                            attachments: [
                                    new AsyncMailAttachment(
                                            attachmentName: "Attachment $i",
                                            content: ''.bytes
                                    )
                            ]
                    ).save(flush: true, failonError: true)
                }
            }

        when: 'process them'
            mailProcessService.findAndSendEmails()

        then: 'all have been deleted'
            5 * mailProcessService.sendService.send(_ as AsyncMailMessage)
            AsyncMailMessage.count() == 5
            AsyncMailAttachment.count() == 0
    }

    void 'leaves an invalid persisted message in the error state'() {
        given: 'A message with an error in DB'
            AsyncMailMessage.withTransaction(
                    propagationBehavior: TransactionDefinition.PROPAGATION_REQUIRES_NEW
            ) {
                new AsyncMailMessage(
                        from: 'john.smith@example.com',
                        subject: 'Subject',
                        text: 'Body'
                ).save(flush: true, failonError: true, validate: false)
            }

        when: 'the worker pool processes the invalid message'
            mailProcessService.findAndSendEmails()

        then: 'the status is error'
            AsyncMailMessage.list()[0].status == MessageStatus.ERROR
    }
}
