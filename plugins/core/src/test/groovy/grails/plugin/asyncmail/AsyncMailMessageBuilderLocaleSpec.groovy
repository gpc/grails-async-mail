package grails.plugin.asyncmail

import spock.lang.Specification

import grails.plugins.mail.MailConfigurationProperties
import grails.plugins.mail.MailMessageContentRender
import grails.plugins.mail.MailMessageContentRenderer
import grails.testing.gorm.DataTest

/**
 * The locale is only used to render views, so it's tested through the renderer.
 */
class AsyncMailMessageBuilderLocaleSpec extends Specification
        implements DataTest {

    void setupSpec() {
        mockDomain(AsyncMailMessage)
    }

    void 'renders a view with the locale #localeString'() {
        given:
            final renderer = Mock(MailMessageContentRenderer)
            final builder = new AsyncMailMessageBuilder(
                    true,
                    new AsyncMailConfigProperties(),
                    new MailConfigurationProperties(),
                    null,
                    renderer
            )

        when:
            builder.locale(localeString)
            builder.text(view: '/test/plain')

        then:
            1 * renderer.render(_, '/test/plain', _, expectedLocale, _) >>
                    new MailMessageContentRender(new StringWriter().append('Text'), 'text/plain')
            builder.message.text == 'Text'

        where:
            localeString  | expectedLocale
            'en_us'       | Locale.US
            'en_GB'       | Locale.UK
            'sv'          | Locale.forLanguageTag('sv')
            'sv-SE'       | Locale.forLanguageTag('sv-SE')
            'en_US_POSIX' | Locale.forLanguageTag('en-US-POSIX')
    }
}
