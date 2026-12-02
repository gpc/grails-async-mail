package grails.plugin.asyncmail

import java.time.Duration

import spock.lang.Specification

import org.springframework.boot.SpringApplication
import org.springframework.boot.context.properties.bind.Binder
import org.springframework.boot.logging.DeferredLogs
import org.springframework.core.env.MapPropertySource
import org.springframework.core.env.StandardEnvironment

class AsyncMailLegacyConfigEnvironmentPostProcessorSpec extends Specification {

    void 'maps every legacy asynchronous.mail key to the current configuration properties'() {
        given: 'a configuration that only uses the legacy keys'
            final environment = environmentWith(
                    'asynchronous.mail.default.attempt.interval': 60000L,
                    'asynchronous.mail.default.max.attempts.count': 3,
                    'asynchronous.mail.send.repeat.interval': 30000L,
                    'asynchronous.mail.expired.collector.repeat.interval': 120000L,
                    'asynchronous.mail.messages.at.once': 50,
                    'asynchronous.mail.send.immediately': false,
                    'asynchronous.mail.clear.after.sent': 'attachments',
                    'asynchronous.mail.disable': true,
                    'asynchronous.mail.useFlushOnSave': false,
                    'asynchronous.mail.persistence.provider': 'mongodb',
                    'asynchronous.mail.newSessionOnImmediateSend': true,
                    'asynchronous.mail.taskPoolSize': 4
            )

        when:
            final config = process(environment)

        then:
            config.defaults.attemptInterval == Duration.ofMinutes(1)
            config.defaults.maxAttemptCount == 3
            config.sendRepeatInterval == Duration.ofSeconds(30)
            config.expiredCollectorRepeatInterval == Duration.ofMinutes(2)
            config.messagesAtOnce == 50
            !config.sendImmediately
            config.clearAfterSent == 'attachments'
            config.disable
            !config.useFlushOnSave
            config.mongo
            config.newSessionOnImmediateSend
            config.taskPoolSize == 4
    }

    void 'prefers the current key when both the legacy and the current key are set'() {
        given:
            final environment = environmentWith(
                    'asynchronous.mail.messages.at.once': 50,
                    'async.mail.messages-at-once': 20,
                    'asynchronous.mail.clear.after.sent': true
            )

        when:
            final config = process(environment)

        then:
            config.messagesAtOnce == 20
            config.clearAfterSent == 'true'
    }

    void 'leaves the environment untouched when no legacy keys are used'() {
        given:
            final environment = environmentWith('async.mail.disable': true)

        when:
            final config = process(environment)

        then:
            !environment.propertySources.contains(AsyncMailLegacyConfigEnvironmentPostProcessor.PROPERTY_SOURCE_NAME)
            config.disable
    }

    private static StandardEnvironment environmentWith(Map<String, Object> properties) {
        new StandardEnvironment().tap {
            propertySources.addFirst(new MapPropertySource('application', properties))
        }
    }

    private static AsyncMailConfigProperties process(StandardEnvironment environment) {
        new AsyncMailLegacyConfigEnvironmentPostProcessor(new DeferredLogs())
                .postProcessEnvironment(environment, new SpringApplication())
        Binder.get(environment)
                .bind('async.mail', AsyncMailConfigProperties)
                .orElseGet { new AsyncMailConfigProperties() }
    }
}
