package grails.plugin.asyncmail

import spock.lang.Specification

import org.springframework.mail.MailSendException
import org.springframework.mail.javamail.JavaMailSenderImpl

import grails.plugins.mail.MailMessageBuilder
import grails.plugins.mail.MailService

/**
 * Test for synchronous send service
 */
class AsyncMailSendServiceSpec extends Specification {

    AsyncMailSendService sendService

    void setup() {
        sendService = new AsyncMailSendService(
                Mock(MailService),
                new AsyncMailConfigProperties()
        )
    }

    def 'sends a plain message through the Grails Mail service'() {
        given: 'a message'
            final message = new AsyncMailMessage(
                    from: 'John Smith <john@example.com>',
                    to: ['Mary Smith <mary@example.com>'],
                    subject: 'Subject',
                    text: 'Text'
            )

        when: 'the message is sent'
            sendService.send(message)

        then: 'the mail service receives a mail closure'
            1 * sendService.mailService.sendMail(_ as Closure)
    }

    def 'enables multipart mode for an HTML message with a text alternative'() {
        given: 'a message with alternative'
            final message = new AsyncMailMessage(
                    from: 'John Smith <john@example.com>',
                    to: ['Mary Smith <mary@example.com>'],
                    subject: 'Subject',
                    text: '<html>HTML text</html>',
                    html: true,
                    alternative: 'Alternative text'
            )

        and: 'stub method sendMail'
            final messageBuilder = Mock(MailMessageBuilder) {
                mimeCapable >> true
            }
            sendService.mailService.sendMail(_ as Closure) >> { Closure cl ->
                cl.delegate = messageBuilder
                cl.call()
                null
            }

        when: 'the message is sent'
            sendService.send(message)

        then: 'the builder is configured for multipart content'
            1 * messageBuilder.multipart(true)
    }

    def 'maps recipients headers sender fields and attachments to the MIME builder'() {
        given: 'a fully populated MIME message'
            final message = new AsyncMailMessage(
                    from: 'John Smith <john@example.com>',
                    to: ['Mary Smith <mary@example.com>'],
                    cc: ['cc@example.com'],
                    bcc: ['bcc@example.com'],
                    replyTo: 'reply@example.com',
                    envelopeFrom: 'envelope@example.com',
                    subject: 'Subject',
                    text: '<html>HTML text</html>',
                    html: true,
                    alternative: 'Plain text',
                    headers: ['X-Correlation-Id': '123'],
                    attachments: [
                            new AsyncMailAttachment(
                                    attachmentName: 'document.txt',
                                    mimeType: 'text/plain',
                                    content: 'document'.bytes
                            ),
                            new AsyncMailAttachment(
                                    attachmentName: 'logo.png',
                                    mimeType: 'image/png',
                                    content: 'image'.bytes,
                                    inline: true
                            )
                    ]
            )
            final messageBuilder = Mock(MailMessageBuilder) {
                mimeCapable >> true
            }
            sendService.mailService.sendMail(_ as Closure) >> { Closure cl ->
                cl.delegate = messageBuilder
                cl.call()
                null
            }

        when: 'the message is sent'
            sendService.send(message)

        then: 'all stored mail fields are passed to the builder'
            1 * messageBuilder.multipart(true)
            1 * messageBuilder.to(message.to)
            1 * messageBuilder.subject(message.subject)
            1 * messageBuilder.headers(message.headers)
            1 * messageBuilder.html(message.text)
            1 * messageBuilder.text(message.alternative)
            1 * messageBuilder.bcc(message.bcc)
            1 * messageBuilder.cc(message.cc)
            1 * messageBuilder.replyTo(message.replyTo)
            1 * messageBuilder.from(message.from)
            1 * messageBuilder.envelopeFrom(message.envelopeFrom)
            1 * messageBuilder.attachBytes('document.txt', 'text/plain', 'document'.bytes)
            1 * messageBuilder.inline('logo.png', 'image/png', 'image'.bytes)
    }

    def 'falls back to ordinary sending when SMTP capture has no JavaMail session'() {
        given:
            final cfg = new AsyncMailConfigProperties(captureSmtpTranscript: true)
            sendService = new AsyncMailSendService(Mock(MailService), cfg, null)

            final message = new AsyncMailMessage(
                    from: 'John Smith <john@example.com>',
                    to: ['Mary Smith <mary@example.com>'],
                    subject: 'Subject',
                    text: 'Text'
            )

        when:
            final res = sendService.send(message)

        then:
            1 * sendService.mailService.sendMail(_ as Closure)
            res != null
            res.smtpTranscript == null
            res.transportSessionId == null
    }

    def 'keeps the SMTP transcript of an attempt that fails'() {
        given: 'SMTP capture with a JavaMail session'
            final javaMailSender = new JavaMailSenderImpl()
            sendService = new AsyncMailSendService(
                    Mock(MailService),
                    new AsyncMailConfigProperties(captureSmtpTranscript: true),
                    javaMailSender
            )
            final refused = new MailSendException('Mail server connection failed')

        when:
            final attempt = sendService.attempt(newMessage())

        then: 'the attempt fails after JavaMail has written to the debug output of its session'
            1 * sendService.mailService.sendMail(_ as Closure) >> {
                javaMailSender.session.debugOut.println('DEBUG SMTP: trying to connect to host "localhost", port 25')
                throw refused
            }

        and: 'it has the failure, and a result with the transcript of the attempt'
            attempt.failure.is(refused)
            attempt.result.mailMessage == null
            attempt.result.smtpTranscript.contains('DEBUG SMTP: trying to connect to host "localhost", port 25')
            attempt.result.transportSessionId
    }

    def 'returns the failure of an attempt without a transcript when SMTP capture is off'() {
        given:
            final refused = new MailSendException('Mail server connection failed')

        when:
            final attempt = sendService.attempt(newMessage())

        then:
            1 * sendService.mailService.sendMail(_ as Closure) >> { throw refused }
            attempt.failure.is(refused)
            attempt.result.smtpTranscript == null
    }

    def 'throws the failure of the attempt when sending with SMTP capture #capture'() {
        given:
            sendService = new AsyncMailSendService(
                    Mock(MailService),
                    new AsyncMailConfigProperties(captureSmtpTranscript: capture),
                    new JavaMailSenderImpl()
            )
            final refused = new MailSendException('Mail server connection failed')

        when:
            sendService.send(newMessage())

        then:
            1 * sendService.mailService.sendMail(_ as Closure) >> { throw refused }
            final e = thrown(MailSendException)
            e.is(refused)

        where:
            capture << [false, true]
    }

    private static AsyncMailMessage newMessage() {
        new AsyncMailMessage(
                from: 'John Smith <john@example.com>',
                to: ['Mary Smith <mary@example.com>'],
                subject: 'Subject',
                text: 'Text'
        )
    }
}
