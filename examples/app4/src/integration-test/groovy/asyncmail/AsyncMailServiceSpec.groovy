package asyncmail

import spock.lang.Specification

import org.springframework.beans.factory.annotation.Autowired

import grails.plugin.asyncmail.AsyncMailAttachment
import grails.plugin.asyncmail.AsyncMailConfigProperties
import grails.plugin.asyncmail.AsyncMailMessage
import grails.plugin.asyncmail.AsyncMailPersistenceService
import grails.plugin.asyncmail.AsyncMailProcessService
import grails.plugin.asyncmail.AsyncMailSendService
import grails.plugin.asyncmail.AsyncMailService
import grails.plugin.asyncmail.SendAttempt
import grails.testing.mixin.integration.Integration

import static grails.plugin.asyncmail.enums.MessageStatus.SENT

/**
 * Takes a new message through its life cycle on the migrated schema.
 */
@Integration
class AsyncMailServiceSpec extends Specification {

    @Autowired
    AsyncMailService asyncMailService

    @Autowired
    AsyncMailPersistenceService persistenceService

    @Autowired
    AsyncMailConfigProperties config

    AsyncMailSendService sendService = Mock()

    void 'queues, sends and deletes a message with all its data'() {
        when: 'a message is queued'
            final id = asyncMailService.sendMail {
                from('sender@example.com')
                to('mary@example.com')
                cc('cc@example.com')
                bcc('bcc@example.com')
                subject('New message')
                html('<p>Test</p>')
                // Longer than the VARCHAR(255) that some earlier versions created
                text('Test ' * 100)
                headers(['X-Test': 'yes'])
                attachBytes('test.txt', 'text/plain', 'attachment'.bytes)
                immediate(false)
            }.id

        and: 'it is sent'
            new AsyncMailProcessService(persistenceService, sendService, config).processEmailMessage(id)

        then: 'it is sent with all its data and the attempt is recorded'
            1 * sendService.attempt({ AsyncMailMessage it ->
                it.to == ['mary@example.com'] && it.cc == ['cc@example.com'] && it.bcc == ['bcc@example.com'] &&
                        new HashMap(it.headers) == ['X-Test': 'yes'] && it.alternative == 'Test ' * 100 &&
                        it.attachments*.attachmentName == ['test.txt']
            })
            AsyncMailMessage.withNewSession {
                final message = AsyncMailMessage.get(id)
                [message.status, message.sendAttempts.size()]
            } == [SENT, 1]

        when: 'it is deleted'
            final messageKey = AsyncMailMessage.withNewSession { AsyncMailMessage.get(id).messageKey }
            AsyncMailMessage.withNewSession {
                persistenceService.delete(AsyncMailMessage.get(id), true)
            }

        then: 'its attachments and send attempts are deleted too'
            AsyncMailMessage.withNewSession {
                [
                        AsyncMailMessage.get(id),
                        AsyncMailAttachment.countByAttachmentName('test.txt'),
                        SendAttempt.countByMessageKey(messageKey)
                ]
            } == [null, 0, 0]
    }
}
