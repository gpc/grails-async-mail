package grails.plugin.asyncmail

import spock.lang.Specification

import org.springframework.mail.MailSendException

import grails.testing.gorm.DataTest

import static grails.plugin.asyncmail.enums.MessageStatus.ATTEMPTED
import static grails.plugin.asyncmail.enums.MessageStatus.SENT

/**
 * @author Vitalii Samolovskikh aka Kefir, Puneet Behl
 */
class AsyncMailProcessServiceSpec extends Specification
        implements DataTest {

    AsyncMailProcessService asyncMailProcessService
    AsyncMailPersistenceService asyncMailPersistenceService
    AsyncMailSendService asyncMailSendService

    void setupSpec() {
        mockDomains(AsyncMailMessage, SendAttempt)
    }

    void setup() {
        asyncMailSendService = Mock(AsyncMailSendService)
        asyncMailPersistenceService = Stub(AsyncMailPersistenceService) {
            save(_, _, _) >> { AsyncMailMessage message, boolean flush, boolean validate ->
                message.save(flush: flush, validata: validate)
            }
            getMessage(_) >> { long id ->
                AsyncMailMessage.get(id)
            }
        }
        final configProps = Stub(AsyncMailConfigProperties) {
            taskPoolSize >> 1
            useFlushOnSave >> true
        }

        asyncMailProcessService = new AsyncMailProcessService(
                asyncMailPersistenceService,
                asyncMailSendService,
                configProps

        )
    }

    void 'sends a created message and records the successful attempt'() {
        setup:
            final message = new AsyncMailMessage(
                    from: 'John Smith <john@example.com>',
                    to: ['Mary Smith <mary@example.com>'],
                    subject: 'Subject',
                    text: 'Text'
            )
            asyncMailPersistenceService.save(message, true, true)

        when:
            asyncMailProcessService.processEmailMessage(message.id)

        then:
            1 * asyncMailSendService.attempt(_)
            message.status == SENT
            message.sentDate
    }

    void 'does nothing when the queued message no longer exists'() {
        given:
            asyncMailPersistenceService.getMessage(_) >> null

        when:
            asyncMailProcessService.processEmailMessage(999L)

        then:
            0 * asyncMailSendService.attempt(_)
    }

    void 'marks a retryable mail failure as attempted while attempts remain'() {
        given:
            final message = new AsyncMailMessage(
                    to: ['Mary Smith <mary@example.com>'],
                    subject: 'Subject',
                    text: 'Text',
                    maxAttemptsCount: 2
            )
            asyncMailPersistenceService.save(message, true, true)
            asyncMailPersistenceService.getMessage(_) >> message

        when:
            asyncMailProcessService.processEmailMessage(message.id)

        then:
            message.status == ATTEMPTED
            message.attemptsCount == 1
            1 * asyncMailSendService.attempt(message) >> new AsyncMailSendService.Attempt(
                    result: new AsyncMailSendService.SendResult(),
                    failure: new MailSendException('temporary failure')
            )
    }

    void 'records the SMTP transcript of a failed attempt'() {
        given:
            final message = new AsyncMailMessage(
                    to: ['Mary Smith <mary@example.com>'],
                    subject: 'Subject',
                    text: 'Text',
                    maxAttemptsCount: 2
            )
            asyncMailPersistenceService.save(message, true, true)
            asyncMailPersistenceService.getMessage(_) >> message

        when:
            asyncMailProcessService.processEmailMessage(message.id)

        then: 'the attempt fails with the transcript of the connection'
            1 * asyncMailSendService.attempt(message) >> new AsyncMailSendService.Attempt(
                    result: new AsyncMailSendService.SendResult(
                            smtpTranscript: 'DEBUG SMTP: trying to connect to host "localhost", port 25',
                            transportSessionId: 'session'
                    ),
                    failure: new MailSendException('Mail server connection failed')
            )
            message.status == ATTEMPTED

        and: 'the attempt is recorded with it'
            final attempt = SendAttempt.findByMessageKey(message.messageKey)
            attempt.attemptNo == 1
            attempt.smtpTranscript == 'DEBUG SMTP: trying to connect to host "localhost", port 25'
            attempt.transportSessionId == 'session'
    }
}
