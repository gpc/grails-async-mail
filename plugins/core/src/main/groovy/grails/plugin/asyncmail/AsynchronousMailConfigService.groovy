package grails.plugin.asyncmail

import groovy.transform.CompileStatic

/**
 * The pre 5.0.0 configuration service, now a read-only view of {@link AsyncMailConfigProperties}.
 *
 * <p>Available as the bean {@code asynchronousMailConfigService}.
 *
 * @deprecated since 5.0.0, inject {@link AsyncMailConfigProperties} instead. Will be removed in 7.0.0.
 */
@CompileStatic
@Deprecated(since = '5.0.0', forRemoval = true)
class AsynchronousMailConfigService {

    private final AsyncMailConfigProperties config

    AsynchronousMailConfigService(AsyncMailConfigProperties config) {
        this.config = config
    }

    long getDefaultAttemptInterval() {
        config.defaults.attemptInterval.toMillis()
    }

    int getDefaultMaxAttemptCount() {
        config.defaults.maxAttemptCount
    }

    long getSendRepeatInterval() {
        config.sendRepeatInterval.toMillis()
    }

    long getExpiredCollectorRepeatInterval() {
        config.expiredCollectorRepeatInterval.toMillis()
    }

    int getMessagesAtOnce() {
        config.messagesAtOnce
    }

    boolean isSendImmediately() {
        config.sendImmediately
    }

    boolean isClearAfterSent() {
        config.clearAfterSent == 'true'
    }

    boolean isDisable() {
        config.disable
    }

    boolean isUseFlushOnSave() {
        config.useFlushOnSave
    }

    String getPersistenceProvider() {
        config.persistenceProvider
    }

    boolean getNewSessionOnImmediateSend() {
        config.newSessionOnImmediateSend
    }

    int getTaskPoolSize() {
        config.taskPoolSize
    }

    boolean isMongo() {
        config.mongo
    }
}
