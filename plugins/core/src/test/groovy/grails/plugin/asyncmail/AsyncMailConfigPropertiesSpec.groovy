package grails.plugin.asyncmail

import java.time.Duration

import spock.lang.Specification

import org.springframework.boot.context.properties.bind.Binder
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource

class AsyncMailConfigPropertiesSpec extends Specification {

    void 'uses safe defaults for scheduling sending persistence and SMTP capture'() {
        given:
            final config = new AsyncMailConfigProperties()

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
            final config = new AsyncMailConfigProperties(persistenceProvider: 'mongodb')

        expect:
            config.mongo
            config.default.maxAttemptCount == 1
            config.default.attemptInterval == Duration.ofMinutes(5)
            config.defaults.is(config.default)
    }

    void 'still binds the deprecated async.mail.default keys to the defaults'() {
        given:
            final source = new MapConfigurationPropertySource([
                    'async.mail.default.attempt-interval': '2m',
                    'async.mail.default.max-attempt-count': '3'
            ])

        when:
            // A list, since the source is an Iterable itself and would be taken for the sources
            final config = new Binder([source]).bind('async.mail', AsyncMailConfigProperties).get()

        then:
            config.defaults.attemptInterval == Duration.ofMinutes(2)
            config.defaults.maxAttemptCount == 3
    }

    void 'only treats the exact MongoDB provider name as MongoDB, not #provider'() {
        given:
            final config = new AsyncMailConfigProperties(persistenceProvider: provider)

        expect:
            !config.mongo

        where:
            provider << ['hibernate5', 'hibernate7']
    }
}

