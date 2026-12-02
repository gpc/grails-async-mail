package grails.plugin.asyncmail

import java.time.Duration

import spock.lang.Specification

class AsynchronousMailConfigServiceSpec extends Specification {

    void 'exposes the current configuration through the pre 5.0.0 getters'() {
        given:
            final config = new AsyncMailConfigProperties(
                    sendRepeatInterval: Duration.ofSeconds(30),
                    expiredCollectorRepeatInterval: Duration.ofMinutes(2),
                    messagesAtOnce: 50,
                    sendImmediately: false,
                    clearAfterSent: 'true',
                    disable: true,
                    useFlushOnSave: false,
                    persistenceProvider: 'mongodb',
                    newSessionOnImmediateSend: true,
                    taskPoolSize: 4
            ).tap {
                defaults.attemptInterval = Duration.ofMinutes(1)
                defaults.maxAttemptCount = 3
            }

        when:
            final service = new AsynchronousMailConfigService(config)

        then:
            service.defaultAttemptInterval == 60000L
            service.defaultMaxAttemptCount == 3
            service.sendRepeatInterval == 30000L
            service.expiredCollectorRepeatInterval == 120000L
            service.messagesAtOnce == 50
            !service.sendImmediately
            service.clearAfterSent
            service.disable
            !service.useFlushOnSave
            service.persistenceProvider == 'mongodb'
            service.newSessionOnImmediateSend
            service.taskPoolSize == 4
            service.mongo
    }

    void 'only reports clear after sent when whole messages are deleted'() {
        expect:
            new AsynchronousMailConfigService(new AsyncMailConfigProperties(clearAfterSent: value))
                    .clearAfterSent == expected

        where:
            value         | expected
            'true'        | true
            'false'       | false
            'attachments' | false
    }
}
