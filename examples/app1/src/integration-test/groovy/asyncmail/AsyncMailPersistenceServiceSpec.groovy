package asyncmail

import jakarta.mail.Message

import spock.lang.Specification

import org.springframework.beans.factory.annotation.Autowired

import grails.gorm.transactions.Rollback
import grails.plugin.asyncmail.AsyncMailAttachment
import grails.plugin.asyncmail.AsyncMailConfigProperties
import grails.plugin.asyncmail.AsyncMailMessage
import grails.plugin.asyncmail.AsyncMailPersistenceService
import grails.plugin.asyncmail.SendAttempt
import grails.plugin.asyncmail.enums.MessageStatus
import grails.testing.mixin.integration.Integration

@Rollback
@Integration
class AsyncMailPersistenceServiceSpec extends Specification {

    @Autowired
    AsyncMailPersistenceService asyncMailPersistenceService

    @Autowired
    AsyncMailConfigProperties config

    void 'saves, retrieves, and deletes a message'() {
        given: 'a persisted message'
            final message = saveMessage()

        when: 'the sendable message ids are selected'
            final ids = asyncMailPersistenceService.findSendableMessageIds()

        then: 'the saved message id is returned'
            ids == [message.id]

        when: 'the message is loaded by id'
            final loadedMessage = asyncMailPersistenceService.getMessage(message.id)

        then: 'all persisted message fields are available'
            with(loadedMessage) {
                id == message.id
                from == 'John Smith <john@example.com>'
                to == ['Mary Smith <mary@example.com>']
                subject == 'Subject'
                text == 'Text'
            }

        when: 'the message is deleted'
            asyncMailPersistenceService.delete(loadedMessage, true)

        then: 'no sendable messages remain'
            with(asyncMailPersistenceService) {
                findSendableMessageIds() == []
                getMessage(message.id) == null
            }
    }

    void 'deletes the send attempts of a deleted message'() {
        given: 'two messages with send attempts'
            final message = saveMessage()
            final otherMessage = saveMessage()
            [message, message, otherMessage].eachWithIndex { AsyncMailMessage it, int i ->
                new SendAttempt(messageKey: it.messageKey, attemptNo: i + 1).save(flush: true, failOnError: true)
            }

        when: 'one of the messages is deleted'
            asyncMailPersistenceService.delete(message, true)

        then: 'only the send attempts of the deleted message are deleted'
            SendAttempt.countByMessageKey(message.messageKey) == 0
            SendAttempt.countByMessageKey(otherMessage.messageKey) == 1
    }

    void 'deletes attachments while retaining the message'() {
        given: 'a persisted message with an attachment'
            final message = saveMessage(
                    attachments: [
                            new AsyncMailAttachment(
                                    attachmentName: 'name',
                                    content: 'Grails'.bytes
                            )
                    ]
            )
            final messageId = message.id

        when: 'the attachments are deleted'
            asyncMailPersistenceService.deleteAttachments(message, true)
            final loadedMessage = asyncMailPersistenceService.getMessage(messageId)

        then: 'the message remains and has no attachments'
            loadedMessage.id == messageId
            loadedMessage.attachments == []
            AsyncMailAttachment.count() == 0
    }

    void 'saves a message with only a bcc recipient'() {
        given: 'a message with a bcc recipient'
            final message = new AsyncMailMessage(
                    bcc: ['mary@example.com'],
                    subject: 'Subject',
                    text: 'Text'
            )

        when: 'the message is saved and loaded'
            asyncMailPersistenceService.save(message, true, true)
            final loadedMessage = asyncMailPersistenceService.getMessage(message.id)

        then: 'the bcc recipient is persisted'
            loadedMessage.bcc == ['mary@example.com']
            loadedMessage.to == null
            loadedMessage.cc == null
    }

    void 'lists messages using pagination and sorting parameters'() {
        given: 'three persisted messages'
            saveMessage(subject: 'B')
            saveMessage(subject: 'A')
            saveMessage(subject: 'C')

        when: 'the first two messages are listed in subject order'
            final messages = asyncMailPersistenceService.list(
                    [max: 2, offset: 0, sort: 'subject', order: 'asc']
            )

        then: 'the requested page is returned in the requested order'
            messages*.subject == ['A', 'B']
    }

    void 'selects sendable messages by priority and respects the batch limit'() {
        given: 'sendable messages and messages that are not eligible'
            final now = new Date()
            final highestPriority = saveMessage(
                    subject: 'highest priority',
                    priority: 10,
                    beginDate: new Date(now.time - 1000),
                    endDate: new Date(now.time + 5000)
            )
            final attempted = saveMessage(
                    subject: 'attempted',
                    status: MessageStatus.ATTEMPTED,
                    priority: 5,
                    beginDate: new Date(now.time - 1000),
                    endDate: new Date(now.time + 4000)
            )
            saveMessage(
                    subject: 'sent',
                    status: MessageStatus.SENT,
                    beginDate: new Date(now.time - 1000),
                    endDate: new Date(now.time + 3000)
            )
            saveMessage(
                    subject: 'not started',
                    beginDate: new Date(now.time + 5000),
                    endDate: new Date(now.time + 10000)
            )
            saveMessage(
                    subject: 'expired',
                    beginDate: new Date(now.time - 2000),
                    endDate: new Date(now.time - 1000)
            )
            config.messagesAtOnce = 2

        when: 'sendable message ids are selected'
            final ids = asyncMailPersistenceService.findSendableMessageIds()

        then: 'only eligible messages are returned in priority order'
            ids == [highestPriority.id, attempted.id]
    }

    void 'marks expired created and attempted messages without changing terminal statuses'() {
        given: 'expired messages in sendable and terminal statuses'
            final now = new Date()
            final expiredCreated = saveMessage(
                    status: MessageStatus.CREATED,
                    beginDate: new Date(now.time - 2000),
                    endDate: new Date(now.time - 1000)
            )
            final expiredAttempted = saveMessage(
                    status: MessageStatus.ATTEMPTED,
                    beginDate: new Date(now.time - 2000),
                    endDate: new Date(now.time - 1000)
            )
            final expiredSent = saveMessage(
                    status: MessageStatus.SENT,
                    beginDate: new Date(now.time - 2000),
                    endDate: new Date(now.time - 1000)
            )
            final expiredError = saveMessage(
                    status: MessageStatus.ERROR,
                    beginDate: new Date(now.time - 2000),
                    endDate: new Date(now.time - 1000)
            )

        when: 'expired messages are updated'
            asyncMailPersistenceService.updateExpiredMessages()

        then: 'only created and attempted messages become expired'
            refreshStatus(expiredCreated) == MessageStatus.EXPIRED
            refreshStatus(expiredAttempted) == MessageStatus.EXPIRED
            refreshStatus(expiredSent) == MessageStatus.SENT
            refreshStatus(expiredError) == MessageStatus.ERROR
    }

    def cleanup() {
        config.messagesAtOnce = 100
    }

    private AsyncMailMessage saveMessage(Map properties = [:]) {
        final message = new AsyncMailMessage(
                [
                        from: 'John Smith <john@example.com>',
                        to: ['Mary Smith <mary@example.com>'],
                        subject: 'Subject',
                        text: 'Text'
                ] + properties
        )
        asyncMailPersistenceService.save(message, true, true)
    }

    private static MessageStatus refreshStatus(AsyncMailMessage message) {
        message.refresh()
        message.status
    }
}
