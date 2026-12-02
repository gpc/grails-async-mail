package grails.plugin.asyncmail

import jakarta.activation.FileTypeMap
import jakarta.activation.MimetypesFileTypeMap

import groovy.transform.CompileStatic

import org.springframework.mail.MailSender
import org.springframework.mail.javamail.JavaMailSender

import grails.plugins.mail.MailConfigurationProperties
import grails.plugins.mail.MailMessageContentRenderer

/**
 * Create a message builder.
 *
 * @author Vitalii Samolovskikh aka Kefir
 * @coauthor Puneet Behl
 */
@CompileStatic
class AsyncMailMessageBuilderFactory {

    AsyncMailConfigProperties config = new AsyncMailConfigProperties()
    MailConfigurationProperties mailConfig = new MailConfigurationProperties()
    MailMessageContentRenderer mailMessageContentRenderer
    MailSender mailSender

    protected final FileTypeMap fileTypeMap = new MimetypesFileTypeMap()

    AsyncMailMessageBuilder createBuilder() {
        new AsyncMailMessageBuilder(
                mailSender instanceof JavaMailSender,
                config,
                mailConfig,
                fileTypeMap,
                mailMessageContentRenderer
        )
    }
}
