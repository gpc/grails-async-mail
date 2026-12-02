package grails.plugin.asyncmail

import groovy.transform.CompileStatic

import org.apache.commons.logging.Log

import org.springframework.boot.SpringApplication
import org.springframework.boot.context.config.ConfigDataEnvironmentPostProcessor
import org.springframework.boot.env.EnvironmentPostProcessor
import org.springframework.boot.logging.DeferredLogFactory
import org.springframework.core.Ordered
import org.springframework.core.env.ConfigurableEnvironment
import org.springframework.core.env.MapPropertySource

/**
 * Keeps the configuration keys of the plugin before 5.0.0 ({@code asynchronous.mail.*}) working
 * by mapping them to the current {@code async.mail.*} keys, and logs a deprecation warning for each.
 *
 * <p>The mapped values have the lowest precedence, so a current key always wins over a legacy key.
 *
 * TODO 6.0.0: Remove together with its registration in META-INF/spring.factories
 */
@CompileStatic
class AsyncMailLegacyConfigEnvironmentPostProcessor implements EnvironmentPostProcessor, Ordered {

    static final String PROPERTY_SOURCE_NAME = 'asyncMailLegacyConfig'

    static final Map<String, String> LEGACY_KEYS = [
            'asynchronous.mail.default.attempt.interval': 'async.mail.defaults.attempt-interval',
            'asynchronous.mail.default.max.attempts.count': 'async.mail.defaults.max-attempt-count',
            'asynchronous.mail.send.repeat.interval': 'async.mail.send-repeat-interval',
            'asynchronous.mail.expired.collector.repeat.interval': 'async.mail.expired-collector-repeat-interval',
            'asynchronous.mail.messages.at.once': 'async.mail.messages-at-once',
            'asynchronous.mail.send.immediately': 'async.mail.send-immediately',
            'asynchronous.mail.clear.after.sent': 'async.mail.clear-after-sent',
            'asynchronous.mail.disable': 'async.mail.disable',
            'asynchronous.mail.useFlushOnSave': 'async.mail.use-flush-on-save',
            'asynchronous.mail.persistence.provider': 'async.mail.persistence-provider',
            'asynchronous.mail.newSessionOnImmediateSend': 'async.mail.new-session-on-immediate-send',
            'asynchronous.mail.taskPoolSize': 'async.mail.task-pool-size'
    ].asImmutable()

    private final Log log

    AsyncMailLegacyConfigEnvironmentPostProcessor(DeferredLogFactory logFactory) {
        this.log = logFactory.getLog(AsyncMailLegacyConfigEnvironmentPostProcessor)
    }

    @Override
    void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        final mapped = [:] as Map<String, Object>
        LEGACY_KEYS.each { legacyKey, key ->
            final value = environment.getProperty(legacyKey)
            if (value == null) {
                return
            }
            if (environment.containsProperty(key)) {
                log.warn(
                        "Ignoring the deprecated configuration property '$legacyKey' " +
                        "because '$key' is also set. Remove '$legacyKey'."
                )
                return
            }
            log.warn(
                    "The configuration property '$legacyKey' is deprecated " +
                    "and will be removed in 6.0.0. Use '$key' instead."
            )
            mapped[key] = value
        }
        if (mapped) {
            environment.propertySources.addLast(new MapPropertySource(PROPERTY_SOURCE_NAME, mapped))
        }
    }

    /**
     * Run after the application configuration files have been loaded.
     */
    @Override
    int getOrder() {
        ConfigDataEnvironmentPostProcessor.ORDER + 1
    }
}
