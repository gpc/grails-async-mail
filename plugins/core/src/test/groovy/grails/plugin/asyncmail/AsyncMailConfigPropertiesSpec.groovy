package grails.plugin.asyncmail

import java.time.Duration

import spock.lang.Specification

class AsyncMailConfigPropertiesSpec extends Specification {

    void 'uses safe defaults for scheduling sending persistence and SMTP capture'() {
        given:
            def config = new AsyncMailConfigProperties()

        expect:
            config.sendRepeatInterval == Duration.ofMinutes(1)
            config.expiredCollectorRepeatInterval == Duration.ofMinutes(10).plusSeconds(7)
            config.messagesAtOnce == 100
            config.sendImmediately
            config.clearAfterSent == 'false'
            !config.disable
            config.persistenceProvider == 'hibernate5'
            config.useFlushOnSave
            !config.newSessionOnImmediateSend
            config.taskPoolSize == 1
            !config.captureSmtpTranscript
            config.smtpTranscriptMaxSize == 1024 * 1024
    }

    void 'exposes defaults through the singular default getter and detects MongoDB'() {
        given:
            def config = new AsyncMailConfigProperties()
            config.persistenceProvider = 'mongodb'

        expect:
            config.isMongo()
            config.default.maxAttemptCount == 1
            config.default.attemptInterval == Duration.ofMinutes(5)
            config.defaults.is(config.default)
    }

    void 'only treats the exact MongoDB provider name as MongoDB'() {
        given:
            def config = new AsyncMailConfigProperties(persistenceProvider: 'hibernate5')

        expect:
            !config.isMongo()
    }
}

