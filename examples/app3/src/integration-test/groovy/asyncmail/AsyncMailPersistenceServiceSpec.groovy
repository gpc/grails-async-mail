package asyncmail

import org.springframework.beans.factory.annotation.Autowired

import grails.plugin.asyncmail.AsyncMailAttachment
import grails.plugin.asyncmail.AsyncMailConfigProperties
import grails.plugin.asyncmail.AsyncMailMessage
import grails.plugin.asyncmail.AsyncMailPersistenceService
import grails.plugin.asyncmail.SendAttempt
import grails.testing.mixin.integration.Integration

import static grails.plugin.asyncmail.enums.MessageStatus.ATTEMPTED
import static grails.plugin.asyncmail.enums.MessageStatus.CREATED
import static grails.plugin.asyncmail.enums.MessageStatus.ERROR
import static grails.plugin.asyncmail.enums.MessageStatus.EXPIRED
import static grails.plugin.asyncmail.enums.MessageStatus.SENT

@Integration
class AsyncMailPersistenceServiceSpec extends MongoIntegrationSpec {

    @Autowired
    AsyncMailPersistenceService asyncMailPersistenceService

    @Autowired
    AsyncMailConfigProperties config

    void cleanup() {
        config.messagesAtOnce = 100
    }

    void 'selects sendable messages by priority and respects the batch limit'() {
        given: 'sendable messages and messages that are not eligible'
            final now = new Date()
            final highestPriority = saveMessage(
                    priority: 10,
                    beginDate: new Date(now.time - 1000),
                    endDate: new Date(now.time + 5000)
            )
            final attempted = saveMessage(
                    status: ATTEMPTED,
                    priority: 5,
                    beginDate: new Date(now.time - 1000),
                    endDate: new Date(now.time + 4000)
            )
            saveMessage(priority: 1, beginDate: new Date(now.time - 1000))
            saveMessage(status: SENT, priority: 20, beginDate: new Date(now.time - 1000))
            saveMessage(priority: 20, beginDate: new Date(now.time + 5000), endDate: new Date(now.time + 10000))
            config.messagesAtOnce = 2

        expect: 'only the eligible messages are returned in priority order'
            asyncMailPersistenceService.findSendableMessageIds() == [highestPriority.id, attempted.id]
    }

    void 'marks expired created and attempted messages without changing terminal statuses'() {
        given: 'expired messages in sendable and terminal statuses'
            final expired = [CREATED, ATTEMPTED, SENT, ERROR].collectEntries { status ->
                final now = new Date()
                [(status): saveMessage(
                        status: status,
                        beginDate: new Date(now.time - 2000),
                        endDate: new Date(now.time - 1000)
                ).id]
            }

        when: 'the expired messages are updated'
            asyncMailPersistenceService.updateExpiredMessages()

        then: 'only created and attempted messages become expired'
            withSession {
                expired.collectEntries { status, id -> [(status): AsyncMailMessage.get(id).status] }
            } == [(CREATED): EXPIRED, (ATTEMPTED): EXPIRED, (SENT): SENT, (ERROR): ERROR]
    }

    void 'deletes a message together with its attachments and send attempts'() {
        given: 'two messages with send attempts, one with an attachment'
            final message = saveMessage(
                    attachments: [new AsyncMailAttachment(attachmentName: 'name', content: 'Grails'.bytes)]
            )
            final otherMessage = saveMessage()
            withSession {
                [message, message, otherMessage].eachWithIndex { AsyncMailMessage attemptedMessage, int i ->
                    new SendAttempt(messageKey: attemptedMessage.messageKey, attemptNo: i + 1).save(flush: true, failOnError: true)
                }
            }

        when: 'one of the messages is deleted'
            withSession {
                asyncMailPersistenceService.delete(AsyncMailMessage.get(message.id), true)
            }

        then: 'the message, its attachment and only its send attempts are deleted'
            withSession {
                assert AsyncMailMessage.get(message.id) == null
                assert AsyncMailAttachment.count() == 0
                assert SendAttempt.countByMessageKey(message.messageKey) == 0
                assert SendAttempt.countByMessageKey(otherMessage.messageKey) == 1
                true
            }
    }

    void 'deletes attachments while retaining the message'() {
        given: 'a message with an attachment'
            final message = saveMessage(
                    attachments: [new AsyncMailAttachment(attachmentName: 'name', content: 'Grails'.bytes)]
            )

        when: 'the attachments are deleted'
            withSession {
                asyncMailPersistenceService.deleteAttachments(AsyncMailMessage.get(message.id), true)
            }

        then: 'the message remains without attachments'
            withSession {
                assert AsyncMailMessage.get(message.id).attachments.empty
                assert AsyncMailAttachment.count() == 0
                true
            }
    }
}
