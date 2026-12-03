package grails.plugin.asyncmail

import groovy.transform.CompileStatic
import groovy.util.logging.Slf4j

import org.springframework.beans.factory.annotation.Autowired
import org.springframework.stereotype.Service
import org.springframework.validation.ObjectError

@Slf4j
@Service
@CompileStatic
class AsyncMailService {

    private final AsyncMailPersistenceService persistenceService
    private final AsyncMailMessageBuilderFactory messageBuilderFactory
    private final AsyncMailConfigProperties config

    @Autowired
    AsyncMailService(
            AsyncMailPersistenceService persistenceService,
            AsyncMailMessageBuilderFactory messageBuilderFactory,
            AsyncMailConfigProperties config
    ) {
        this.persistenceService = persistenceService
        this.messageBuilderFactory = messageBuilderFactory
        this.config = config
    }

    /**
     * Create asynchronous message and save it to the DB.
     *
     * If configuration flag asynchronous.mail.send.immediately is true (default)
     * then this method starts the send job after message is created.
     */
    AsyncMailMessage sendAsyncMail(
            @DelegatesTo(AsyncMailMessageBuilder) Closure callable
    ) {
        final messageBuilder = messageBuilderFactory.createBuilder()

        callable.delegate = messageBuilder
        callable.resolveStrategy = Closure.DELEGATE_FIRST
        callable.call()

        final message = messageBuilder.message

        // Get immediately behavior configuration
        boolean immediately
        if (messageBuilder.immediatelySetted) {
            immediately = messageBuilder.immediately
        } else {
            immediately = config.sendImmediately
        }
        immediately =
            immediately &&
                    message.beginDate.before(new Date()) &&
                    !config.disable

        // Save message to DB
        AsyncMailMessage savedMessage = null
        if (immediately && config.newSessionOnImmediateSend) {
            AsyncMailMessage.withNewSession {
                savedMessage = persistenceService.save(message, true, true)
            }
        } else {
            savedMessage = persistenceService.save(message, true, true)
        }

        if (!savedMessage) {
            final errorMessage = new StringBuilder()
            message.errors?.allErrors?.each { ObjectError error ->
                errorMessage.append(error.defaultMessage)
            }
            throw new Exception(errorMessage.toString())
        }

        // Start job immediately
        if (immediately) {
            log.trace('Start send job immediately.')
            sendImmediately()
        }

        message
    }

    /**
     * @see #sendAsyncMail
     */
    AsyncMailMessage sendMail(@DelegatesTo(AsyncMailMessageBuilder) Closure callable) {
        sendAsyncMail(callable)
    }

    /**
     * @deprecated since 5.0.0, use {@link #sendAsyncMail} or {@link #sendMail} instead.
     * Will be removed in 7.0.0.
     */
    @Deprecated(since = '5.0.0', forRemoval = true)
    AsyncMailMessage sendAsynchronousMail(@DelegatesTo(AsyncMailMessageBuilder) Closure callable) {
        sendAsyncMail(callable)
    }

    /**
     * Start a send job immediately. If you send more than one message in one method,
     * you can disable asynchronous.mail.send.immediately flag (default true) and use
     * this method after creating all messages.
     */
    @SuppressWarnings('GrMethodMayBeStatic')
    void sendImmediately() {
        MailJob.triggerNow()
    }
}
