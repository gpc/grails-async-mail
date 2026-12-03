package grails.plugin.asyncmail

import groovy.transform.CompileStatic

import org.springframework.mail.javamail.JavaMailSender

/**
 * The pre 5.0.0 name of {@link AsyncMailMessageBuilderFactory}.
 *
 * <p>The plugin creates its builder factory as an instance of this class, so it can be injected
 * as either type, by the bean name {@code asyncMailMessageBuilderFactory} or
 * {@code asynchronousMailMessageBuilderFactory}. In 7.0.0 this class will be removed and the
 * bean will be a plain {@link AsyncMailMessageBuilderFactory}.
 *
 * @deprecated since 5.0.0, use {@link AsyncMailMessageBuilderFactory} instead. Will be removed in 7.0.0.
 */
@CompileStatic
@SuppressWarnings('removal') // The deprecated builder is what this deprecated factory creates
@Deprecated(since = '5.0.0', forRemoval = true)
class AsynchronousMailMessageBuilderFactory extends AsyncMailMessageBuilderFactory {

    @Override
    AsynchronousMailMessageBuilder createBuilder() {
        new AsynchronousMailMessageBuilder(
                mailSender instanceof JavaMailSender,
                config,
                mailConfig,
                fileTypeMap,
                mailMessageContentRenderer
        )
    }
}
