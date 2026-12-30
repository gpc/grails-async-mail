package grails.plugin.asyncmail

import groovy.transform.CompileStatic
import groovy.transform.Immutable
import groovy.transform.ImmutableOptions
import groovy.transform.PackageScope
import jakarta.mail.Session

import org.springframework.beans.factory.annotation.Autowired
import org.springframework.mail.MailException
import org.springframework.mail.MailMessage
import org.springframework.mail.javamail.JavaMailSender
import org.springframework.mail.javamail.JavaMailSenderImpl

import grails.plugins.mail.MailService

import static java.nio.charset.StandardCharsets.UTF_8

@CompileStatic
class AsyncMailSendService {

    @Immutable
    @ImmutableOptions(knownImmutableClasses = [MailMessage])
    static final class SendResult {

        MailMessage mailMessage
        String smtpTranscript
        String transportSessionId
    }

    /**
     * An attempt to send a message, for {@link AsyncMailProcessService}: its result, with the SMTP transcript of the
     * attempt, and the {@link MailException} of a failed one.
     */
    @Immutable
    @PackageScope
    @ImmutableOptions(knownImmutableClasses = [MailException])
    static final class Attempt {

        SendResult result
        MailException failure
    }

    private final MailService mailService
    private final AsyncMailConfigProperties config
    private final JavaMailSender javaMailSender

    private final Object sessionDebugLock = new Object()

    @Autowired
    AsyncMailSendService(
            MailService mailService,
            AsyncMailConfigProperties config,
            JavaMailSender javaMailSender = null
    ) {
        this.mailService = mailService
        this.config = config
        this.javaMailSender = javaMailSender
    }

    /**
     * Sends the message, with its SMTP transcript when {@code async.mail.capture-smtp-transcript} is on.
     *
     * @throws MailException if the message can't be sent
     */
    SendResult send(AsyncMailMessage message) {
        final attempt = attempt(message)
        if (attempt.failure) {
            throw attempt.failure
        }
        return attempt.result
    }

    /**
     * Attempts to send the message, as {@link #send(AsyncMailMessage)} does, but returns the {@link MailException} of
     * a failed attempt instead of throwing it, with the result that keeps the SMTP transcript of the failed attempt,
     * which shows why it failed.
     */
    @PackageScope
    Attempt attempt(AsyncMailMessage message) {
        if (!config.captureSmtpTranscript) {
            try {
                return new Attempt(result: new SendResult(mailMessage: doSend(message)))
            } catch (MailException e) {
                return new Attempt(result: new SendResult(), failure: e)
            }
        }

        final debugBytes = new ByteArrayOutputStream(8 * 1024)
        final debugOut = new PrintStream(debugBytes, true, UTF_8)

        String capturedSessionId = null
        MailMessage sentMessage = null
        MailException failure = null
        try {
            sentMessage = withSessionDebugOut(debugOut) { Session session ->
                capturedSessionId = safeSessionId(session)
                doSend(message)
            }
        } catch (MailException e) {
            failure = e
        } finally {
            try {
                debugOut.close()
            } catch (Exception ignore) {}
        }
        final result = new SendResult(
                mailMessage: sentMessage,
                smtpTranscript: capturedSessionId == null
                        ? null
                        : truncate(debugBytes.toString(UTF_8)),
                transportSessionId: capturedSessionId
        )
        return new Attempt(result: result, failure: failure)
    }

    private <T> T withSessionDebugOut(PrintStream debugOut, Closure<T> work) {
        // If we can't access a JavaMail Session, fall back to just sending without capture.
        // (No global stdout capture.)
        final session = extractSession()
        if (session == null) {
            return work.call(null)
        }

        synchronized (sessionDebugLock) {
            boolean originalDebug = false
            PrintStream originalDebugOut = null

            try {
                // JavaMail Session debug settings are mutable and not thread-local.
                // We synchronize here to avoid cross-talk between parallel sends.
                originalDebug = session.debug
                originalDebugOut = session.debugOut
                session.debug = true
                session.debugOut = debugOut
                return work.call(session)
            } finally {
                try {
                    if (originalDebugOut != null) {
                        session.debugOut = originalDebugOut
                    }
                    session.debug = originalDebug
                } catch (Exception ignore) {}
            }
        }
    }

    private static String safeSessionId(Session session) {
        if (session == null) {
            return null
        }
        try {
            // Not an SMTP session id, but a stable identifier to correlate logs with a JVM mail Session.
            // JavaMail Session has no standard SMTP transaction id.
            return Integer.toHexString(System.identityHashCode(session))
        } catch (Exception ignore) {}
        return null
    }

    private Session extractSession() {
        if (!(javaMailSender instanceof JavaMailSenderImpl)) {
            return null
        }
        // JavaMailSenderImpl exposes the underlying Session
        return ((JavaMailSenderImpl) javaMailSender).session
    }

    private MailMessage doSend(AsyncMailMessage message) {
        mailService.sendMail {
            if (mimeCapable && (message.attachments || (message.html && message.alternative))) {
                multipart(true)
            }
            if (message.to) {
                to(message.to)
            }
            subject(message.subject)
            if (message.headers && mimeCapable) {
                headers(message.headers)
            }
            if (message.html && mimeCapable) {
                html(message.text)
                if (message.alternative) {
                    text(message.alternative)
                }
            } else {
                body(message.text)
            }
            if (message.bcc) {
                bcc(message.bcc)
            }
            if (message.cc) {
                cc(message.cc)
            }
            if (message.replyTo) {
                replyTo(message.replyTo)
            }
            if (message.from) {
                from(message.from)
            }
            if (message.envelopeFrom) {
                envelopeFrom(message.envelopeFrom)
            }
            if (mimeCapable) {
                message.attachments?.each {
                    if (!it.inline) {
                        attachBytes(it.attachmentName, it.mimeType, it.content)
                    } else {
                        inline(it.attachmentName, it.mimeType, it.content)
                    }
                }
            }
        }
    }

    private String truncate(String s) {
        if (s == null) {
            return null
        }
        int max = config.smtpTranscriptMaxSize
        if (max <= 0 || s.length() <= max) {
            return s
        }
        return s.substring(0, max) + "\n\n... (truncated to ${max} chars)"
    }
}
