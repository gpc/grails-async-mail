package grails.plugin.asyncmail

import spock.lang.Specification

class AsyncMailJobSpec extends Specification {

    void 'MailJob delegates execution to the process service'() {
        given:
            final processService = Mock(AsyncMailProcessService)
            final job = new MailJob(asyncMailProcessService: processService)

        when:
            job.execute()

        then:
            1 * processService.findAndSendEmails()
    }

    void 'ExpiredMessagesCollectorJob delegates execution to persistence'() {
        given:
            final persistenceService = Mock(AsyncMailPersistenceService)
            final job = new ExpiredMessagesCollectorJob(asyncMailPersistenceService: persistenceService)

        when:
            job.execute()

        then:
            1 * persistenceService.updateExpiredMessages()
    }

    void 'jobs are non-concurrent and use the asynchronous mail Quartz group'() {
        expect:
            !MailJob.concurrent
            !ExpiredMessagesCollectorJob.concurrent
            MailJob.group == 'AsynchronousMail'
            ExpiredMessagesCollectorJob.group == 'AsynchronousMail'
            MailJob.triggers != null
            ExpiredMessagesCollectorJob.triggers != null
    }
}


