package asyncmail

import java.time.Duration

import jakarta.annotation.Resource

import spock.lang.Specification

import org.springframework.beans.factory.annotation.Autowired

import grails.gorm.transactions.Rollback
import grails.plugin.asyncmail.AsyncMailConfigProperties
import grails.plugin.asyncmail.AsyncMailMessage
import grails.plugin.asyncmail.AsyncMailService
import grails.testing.mixin.integration.Integration

import static grails.plugin.asyncmail.enums.MessageStatus.CREATED

/**
 * Test for the service alias
 * @author kefir
 */
@Rollback
@Integration
class AsyncMailServiceSpec extends Specification {

    public static final String VALUE_MAIL = 'test@example.com'

    @Resource(name = 'asyncMailService')
    AsyncMailService asyncMailService

    @Autowired
    AsyncMailConfigProperties config

    void cleanup() {
        config.defaults.maxAttemptCount = 1
        config.defaults.attemptInterval = Duration.ofMinutes(5)
        config.clearAfterSent = 'false'
    }

    void 'service alias persists an asynchronously sent message as created'() {
        when: 'the service alias queues a message without immediate sending'
            asyncMailService.sendMail {
                to(VALUE_MAIL)
                subject('Test')
                text('Test')
                immediate(false)
            }
            final message = AsyncMailMessage.findAll()[0]

        then:
            VALUE_MAIL == message.to[0]
            CREATED == message.status
    }

    void 'queues attachments, inline content and headers through the application builder factory'() {
        when: 'a message using MIME features is queued'
            final message = asyncMailService.sendMail {
                to(VALUE_MAIL)
                subject('Test')
                html('<p>Test</p>')
                headers(['X-Test': 'yes'])
                attachBytes('test.txt', 'text/plain', 'attachment'.bytes)
                inline('logo', 'image/png', [1, 2, 3] as byte[])
                immediate(false)
            } as AsyncMailMessage

        then: 'the MIME parts are stored on the message'
            message.id
            new HashMap(message.headers) == ['X-Test': 'yes']
            message.attachments*.attachmentName == ['test.txt', 'logo']
            message.attachments*.inline == [false, true]
    }

    void 'queues a message with the parameters of the asynchronous sending'() {
        when: 'a message is queued as in the documentation'
            // tag::send_mail[]
            final message = asyncMailService.sendMail {
                to('mary@example.com')
                subject('Welcome')
                html('<p>Welcome, Mary!</p>')
                text('Welcome, Mary!')
                attachBytes('terms.txt', 'text/plain', 'Our terms'.bytes)

                // Optional parameters of the asynchronous sending
                beginDate(new Date() + 1)
                priority(10)
                maxAttemptsCount(3)
                attemptInterval(60_000)
                delete('attachments')
                immediate(false)
            }
            // end::send_mail[]

        then: 'it is queued with all its parameters'
            with(message as AsyncMailMessage) {
                status == CREATED
                to == ['mary@example.com']
                html
                text == '<p>Welcome, Mary!</p>'
                alternative == 'Welcome, Mary!'
                attachments*.attachmentName == ['terms.txt']
                beginDate.after(new Date())
                priority == 10
                maxAttemptsCount == 3
                attemptInterval == 60_000L
                !markDelete
                markDeleteAttachments
            }
    }

    void 'applies message defaults from the bound async.mail configuration'() {
        given: 'non-default configuration values'
            config.defaults.maxAttemptCount = 3
            config.defaults.attemptInterval = Duration.ofSeconds(30)
            config.clearAfterSent = 'attachments'

        when: 'a message is queued without overriding the defaults'
            final message = asyncMailService.sendMail {
                to(VALUE_MAIL)
                subject('Test')
                text('Test')
                immediate(false)
            } as AsyncMailMessage

        then: 'the configured defaults are applied'
            message.maxAttemptsCount == 3
            message.attemptInterval == 30_000L
            !message.markDelete
            message.markDeleteAttachments
    }
}
