package grails.plugin.asyncmail

import java.time.Duration

import groovy.transform.CompileStatic

import org.springframework.boot.context.properties.ConfigurationProperties

@CompileStatic
@ConfigurationProperties(prefix = 'async.mail')
class AsyncMailConfigProperties {

    Defaults defaults = new Defaults()

    Duration sendRepeatInterval = Duration.ofMinutes(1)
    Duration expiredCollectorRepeatInterval = Duration
            .ofMinutes(10)
            .plusSeconds(7)

    int messagesAtOnce = 100

    boolean sendImmediately = true

    /**
     * What to delete after a message has been sent: {@code 'true'} deletes the whole message,
     * {@code 'attachments'} deletes only its attachments and {@code 'false'} keeps everything.
     */
    String clearAfterSent = 'false'

    boolean disable = false

    String persistenceProvider = 'hibernate5'
    boolean useFlushOnSave = true
    boolean newSessionOnImmediateSend = false

    Integer taskPoolSize = 1

    /**
     * When enabled, the plugin will attempt to capture JavaMail SMTP debug output per send attempt
     * and persist it into {@code SendAttempt.smtpTranscript}.
     *
     * WARNING: SMTP debug output may include sensitive information depending on the mail provider.
     * Keep disabled by default.
     */
    boolean captureSmtpTranscript = false

    /**
     * Maximum size of stored SMTP debug output (in bytes/chars-ish). Output will be truncated.
     */
    int smtpTranscriptMaxSize = 1024 * 1024

    boolean isMongo() {
        persistenceProvider == 'mongodb'
    }

    /**
     * Binds {@code async.mail.default.*}, another name of {@code async.mail.defaults.*}. Groovy can't declare a
     * property named {@code default}, as it is a keyword, so only this getter binds it.
     *
     * @deprecated since 6.0.0, use {@link #getDefaults()} and {@code async.mail.defaults.*} instead.
     * Will be removed in 7.0.0.
     */
    @Deprecated(since = '6.0.0', forRemoval = true)
    Defaults getDefault() {
        defaults
    }

    @CompileStatic
    static class Defaults {

        Integer maxAttemptCount = 1
        Duration attemptInterval = Duration.ofMinutes(5)
    }
}
