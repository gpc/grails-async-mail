package grails.plugin.asyncmail.ui

import org.springframework.beans.factory.annotation.Autowired

import grails.compiler.GrailsCompileStatic
import grails.plugin.asyncmail.AsyncMailService
import grails.plugins.mail.GrailsMailException
import grails.plugins.mail.MailConfigurationProperties

@GrailsCompileStatic
class TestMessageController extends PluginController {

    @Autowired
    MailConfigurationProperties mailConfig

    static final defaultAction = 'index'
    static final allowedMethods = [send: 'POST']

    AsyncMailService asyncMailService

    def index() {
        render(view: view('test'), model: [
                defaultFrom: mailConfig.defaults.from ?: '',
                defaultSubject: defaultSubject,
                defaultText: defaultText
        ])
    }

    def send() {
        final fromAddr = (params.from as String) ?: mailConfig.defaults.from
        final toAddr = params.to as String
        final msgSubject = (params.subject as String) ?: defaultSubject
        final msgText = (params.text as String) ?: defaultText

        try {
            asyncMailService.sendMail {
                if (fromAddr) {
                    from(fromAddr)
                }
                to(toAddr)
                subject(msgSubject)
                text(msgText)
            }
        } catch (IllegalArgumentException | GrailsMailException e) {
            flash.now['message'] = i18n(
                    code: 'asyncMailUI.flash.queueFailed',
                    args: [e.message],
                    default: "Can't queue the test message: {0}"
            )
            flash.now['error'] = true
            render(view: view('test'), model: [
                    defaultFrom: fromAddr ?: '',
                    defaultTo: toAddr ?: '',
                    defaultSubject: msgSubject,
                    defaultText: msgText
            ])
            return
        }

        flash.message = i18n(
                code: 'asyncMailUI.flash.queued',
                default: 'Test message queued.'
        )
        redirect(controller: 'mail')
    }

    private String getDefaultSubject() {
        i18n(
                code: 'asyncMailUI.test.defaultSubject',
                default: 'Test Message'
        )
    }

    private String getDefaultText() {
        i18n(
                code: 'asyncMailUI.test.defaultText',
                default: 'Hey there, Congrats!\nYour test email was sent successfully.'
        )
    }
}
