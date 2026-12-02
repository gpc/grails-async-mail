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
        mockDomain(AsyncMailMessage)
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
        def configProps = Stub(AsyncMailConfigProperties) {
            getTaskPoolSize() >> 1
            isUseFlushOnSave() >> true
        }

        asyncMailProcessService = new AsyncMailProcessService(
                asyncMailPersistenceService,
                asyncMailSendService,
                configProps

        )
    }

    void 'sends a created message and records the successful attempt'() {
        setup:
            def message = new AsyncMailMessage(
                    from: 'John Smith <john@example.com>',
                    to: ['Mary Smith <mary@example.com>'],
                    subject: 'Subject',
                    text: 'Text'
            )
            asyncMailPersistenceService.save(message, true, true)

        when:
            asyncMailProcessService.processEmailMessage(message.id)

        then:
            1 * asyncMailSendService.send(_)
            message.status == SENT
            message.sentDate
    }

    void 'does nothing when the queued message no longer exists'() {
        given:
            asyncMailPersistenceService.getMessage(_) >> null

        when:
            asyncMailProcessService.processEmailMessage(999L)

        then:
            0 * asyncMailSendService.send(_)
    }

    void 'marks a retryable mail failure as attempted while attempts remain'() {
        given:
            def message = new AsyncMailMessage(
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
            1 * asyncMailSendService.send(message) >> { throw new MailSendException('temporary failure') }
    }
}
