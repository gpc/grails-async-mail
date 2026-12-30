package asyncmail

import org.springframework.beans.factory.annotation.Autowired

import grails.plugin.asyncmail.AsyncMailConfigProperties
import grails.plugin.asyncmail.AsyncMailMessage
import grails.plugin.asyncmail.AsyncMailPersistenceService
import grails.plugin.asyncmail.AsyncMailProcessService
import grails.plugin.asyncmail.AsyncMailSendService
import grails.plugin.asyncmail.SendAttempt
import grails.testing.mixin.integration.Integration

import static grails.plugin.asyncmail.enums.MessageStatus.SENT

@Integration
class AsyncMailProcessServiceSpec extends MongoIntegrationSpec {

    @Autowired
    AsyncMailPersistenceService persistenceService

    @Autowired
    AsyncMailConfigProperties config

    AsyncMailSendService sendService = Mock()

    void cleanup() {
        config.taskPoolSize = 1
        config.useFlushOnSave = true
    }

    void 'processes #messageCount messages with #taskCount workers and flush=#flush'() {
        given: 'some messages'
            messageCount.times { saveMessage() }
            config.taskPoolSize = taskCount
            config.useFlushOnSave = flush

        when: 'the worker pool processes the queued messages'
            processService().findAndSendEmails()

        then: 'all messages are sent and every attempt is recorded'
            messageCount * sendService.attempt(_ as AsyncMailMessage)
            withSession { AsyncMailMessage.countByStatus(SENT) } == messageCount
            withSession { AsyncMailMessage.countByStatusNotEqual(SENT) } == 0
            withSession { SendAttempt.count() } == messageCount

        where:
            messageCount | taskCount | flush
            1            | 1         | true
            10           | 3         | true
            1            | 1         | false
            10           | 3         | false
    }

    void 'deletes messages marked for removal and their send attempts with flush=#flush'() {
        given: 'messages marked for removal after delivery'
            5.times { saveMessage(markDelete: true) }
            config.useFlushOnSave = flush

        when: 'they are processed'
            processService().findAndSendEmails()

        then: 'the messages and their send attempts are deleted'
            5 * sendService.attempt(_ as AsyncMailMessage)
            withSession { AsyncMailMessage.count() } == 0
            withSession { SendAttempt.count() } == 0

        where:
            flush << [true, false]
    }

    private AsyncMailProcessService processService() {
        new AsyncMailProcessService(persistenceService, sendService, config)
    }
}
