package asyncmail

import spock.lang.IgnoreIf
import spock.lang.Specification

import org.springframework.beans.factory.annotation.Autowired

import grails.plugin.asyncmail.AsyncMailConfigProperties
import grails.plugin.asyncmail.AsyncMailMessage
import grails.plugin.asyncmail.AsyncMailPersistenceService
import grails.plugin.asyncmail.AsyncMailProcessService
import grails.plugin.asyncmail.AsyncMailSendService
import grails.plugin.asyncmail.AsyncMailService
import grails.testing.mixin.integration.Integration

import static grails.plugin.asyncmail.enums.MessageStatus.ABORT
import static grails.plugin.asyncmail.enums.MessageStatus.SENT

/**
 * Tests the messages created by version 4.x of the plugin, see legacy-4.x.sql.
 */
@Integration
@IgnoreIf({ Scenario.freshInstall })
class LegacyMessageSpec extends Specification {

    @Autowired
    AsyncMailPersistenceService persistenceService

    @Autowired
    AsyncMailConfigProperties config

    @Autowired
    AsyncMailService asyncMailService

    AsyncMailSendService sendService = Mock()

    void 'loads a sent message of version 4.x without a message key'() {
        when:
            final message = AsyncMailMessage.withNewSession { load(1003) }

        then:
            message.status == SENT
            message.to == ['mary@example.com']
            message.messageKey == null
            message.sendAttempts == []
    }

    void 'sends a queued message of version 4.x and records the attempt with a new message key'() {
        when:
            new AsyncMailProcessService(persistenceService, sendService, config).processEmailMessage(1001)

        then: 'the message is sent with all its data'
            1 * sendService.attempt({ AsyncMailMessage it ->
                it.to == ['mary@example.com', 'john@example.com'] &&
                        it.cc == ['cc@example.com'] &&
                        new HashMap(it.headers) == ['X-Legacy': 'yes'] &&
                        it.attachments*.attachmentName == ['legacy.txt'] &&
                        it.attachments[0].content == 'Legacy attachment'.bytes
            })

        and: 'it gets a message key and its attempt is recorded'
            AsyncMailMessage.withNewSession {
                final message = load(1001)
                [message.status, message.messageKey != null, message.sendAttempts*.attemptNo]
            } == [SENT, true, [1]]
    }

    void 'aborts a queued message of version 4.x'() {
        when: 'the message is aborted as in the UI'
            AsyncMailMessage.withNewSession {
                persistenceService.save(load(1002).tap { status = ABORT }, true, true)
            }

        then:
            AsyncMailMessage.withNewSession { load(1002).status } == ABORT
    }

    // With dbCreate: update, Hibernate 7 creates its sequences on PostgreSQL itself, starting at 1
    @IgnoreIf({ Scenario.hibernate7 && Scenario.dbCreateUpdate && !Scenario.mySql })
    void 'gives a new message an id above the ones of version 4.x'() {
        expect: 'ids that the messages of version 4.x, up to 1003, do not use'
            asyncMailService.sendMail {
                to('mary@example.com')
                subject('New message')
                text('Test')
                immediate(false)
            }.id > 1003
    }

    private static AsyncMailMessage load(long id) {
        AsyncMailMessage.get(id).tap {
            // Initialize the lazy collections while the session is open
            to?.size()
            cc?.size()
            headers?.size()
            attachments?.size()
            sendAttempts
        }
    }
}
