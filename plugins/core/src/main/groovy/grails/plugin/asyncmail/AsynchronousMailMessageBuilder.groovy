package grails.plugin.asyncmail

import jakarta.activation.FileTypeMap

import grails.plugins.mail.MailConfigurationProperties
import grails.plugins.mail.MailMessageContentRenderer

/**
 * The pre 5.0.0 name of {@link AsyncMailMessageBuilder}.
 *
 * @deprecated since 5.0.0, use {@link AsyncMailMessageBuilder} instead. Will be removed in 7.0.0.
 */
@Deprecated(since = '5.0.0', forRemoval = true)
class AsynchronousMailMessageBuilder extends AsyncMailMessageBuilder {

    AsynchronousMailMessageBuilder(
            boolean mimeCapable,
            AsyncMailConfigProperties config,
            MailConfigurationProperties mailConfig,
            FileTypeMap fileTypeMap,
            MailMessageContentRenderer mailMessageContentRenderer = null
    ) {
        super(mimeCapable, config, mailConfig, fileTypeMap, mailMessageContentRenderer)
    }
}
