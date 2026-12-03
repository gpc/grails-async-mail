package grails.plugin.asyncmail

import java.time.Duration

import spock.lang.Specification

import org.springframework.mail.MailSender
import org.springframework.mail.javamail.JavaMailSender

import grails.plugins.mail.MailConfigurationProperties
import grails.plugins.mail.MailMessageContentRenderer

class AsyncMailMessageBuilderFactorySpec extends Specification {

    private static MailConfigurationProperties mailConfig() {
        new MailConfigurationProperties().tap {
            defaults.from = 'default@example.com'
            defaults.to = 'recipient@example.com'
        }
    }

    void 'creates a non-MIME builder for a non-JavaMail sender'() {
        given:
            final factory = new AsyncMailMessageBuilderFactory(
                    mailConfig: mailConfig(),
                    mailSender: Mock(MailSender),
                    mailMessageContentRenderer: Mock(MailMessageContentRenderer)
            )

        when:
            final builder = factory.createBuilder()

        then:
            !builder.mimeCapable
            builder.defaultFrom == 'default@example.com'
            builder.defaultTo == 'recipient@example.com'
            builder.message
    }

    void 'creates a MIME-capable builder for a JavaMail sender'() {
        given:
            final factory = new AsyncMailMessageBuilderFactory(
                    mailConfig: mailConfig(),
                    mailSender: Mock(JavaMailSender)
            )

        expect:
            factory.createBuilder().mimeCapable
    }

    void 'uses the override address as both default sender and recipient'() {
        given:
            final factory = new AsyncMailMessageBuilderFactory(
                    mailConfig: mailConfig().tap { overrideAddress = 'override@example.com' }
            )

        when:
            final builder = factory.createBuilder()

        then:
            builder.overrideAddress == 'override@example.com'
            builder.overrideFromAddress == 'override@example.com'
            builder.overrideToAddress == 'override@example.com'
            builder.defaultFrom == 'override@example.com'
            builder.defaultTo == 'override@example.com'
    }

    void 'uses the separate override addresses before the override address'() {
        given:
            final factory = new AsyncMailMessageBuilderFactory(
                    mailConfig: mailConfig().tap {
                        overrideAddress = 'override@example.com'
                        overrideFromAddress = 'from@example.com'
                        overrideToAddress = 'to@example.com'
                    }
            )

        when:
            final builder = factory.createBuilder()

        then:
            builder.overrideFromAddress == 'from@example.com'
            builder.overrideToAddress == 'to@example.com'
            builder.defaultFrom == 'from@example.com'
            builder.defaultTo == 'to@example.com'
    }

    void 'applies the configured message defaults to new messages'() {
        given:
            final config = new AsyncMailConfigProperties(clearAfterSent: clearAfterSent).tap {
                defaults.maxAttemptCount = 3
                defaults.attemptInterval = Duration.ofSeconds(30)
            }
            final factory = new AsyncMailMessageBuilderFactory(config: config)

        when:
            final message = factory.createBuilder().message

        then:
            message.maxAttemptsCount == 3
            message.attemptInterval == 30_000L
            message.markDelete == markDelete
            message.markDeleteAttachments == markDeleteAttachments

        where:
            clearAfterSent | markDelete | markDeleteAttachments
            'false'        | false      | false
            'true'         | true       | false
            'attachments'  | false      | true
    }
}
