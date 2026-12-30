package asyncmail

import java.net.http.HttpClient

import jakarta.servlet.http.HttpServletRequest

import spock.lang.Shared
import spock.lang.Specification
import spock.util.concurrent.PollingConditions

import org.apache.grails.testing.http.client.HttpClientSupport
import org.grails.plugins.web.taglib.FormTagLib
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.mail.javamail.JavaMailSenderImpl
import org.springframework.web.servlet.support.RequestDataValueProcessor

import grails.plugin.asyncmail.AsyncMailMessage
import grails.plugin.asyncmail.SendAttempt
import grails.plugin.asyncmail.enums.MessageStatus
import grails.testing.mixin.integration.Integration

import static grails.plugin.asyncmail.enums.MessageStatus.ATTEMPTED
import static grails.plugin.asyncmail.enums.MessageStatus.CREATED
import static grails.plugin.asyncmail.enums.MessageStatus.ERROR
import static grails.plugin.asyncmail.enums.MessageStatus.SENT

@Integration
class AsyncMailUISpec extends Specification implements HttpClientSupport {

    @Shared
    HttpClient withoutRedirects = newHttpClientWith {
        followRedirects(HttpClient.Redirect.NEVER)
    }

    @Autowired
    FormTagLib formTagLib

    @Autowired
    JavaMailSenderImpl mailSender

    /**
     * The tests check where the pages redirect to, so the client doesn't follow the redirects.
     */
    @Override
    HttpClient getHttpClient() {
        withoutRedirects
    }

    void cleanup() {
        AsyncMailMessage.withNewTransaction {
            SendAttempt.list()*.delete()
            AsyncMailMessage.list()*.delete()
        }
    }

    void 'renders the delivery log and the test message form'() {
        expect:
            http('/admin/mail').assertContains(200, 'Delivery Log')
            http('/admin/mail/test').assertContains(200, 'Send Test Message')
    }

    void 'decorates the page #path with the layout of the plugin'() {
        expect: 'the stylesheet of its head and the navigation bar of its body'
            http(path)
                    .assertContains(200, 'grails-async-mail-ui/bootstrap')
                    .assertContains('class="navbar-brand')

        where:
            path << ['/admin/mail', '/admin/mail/test']
    }

    void 'prefills the test message form with the default sender in a field that also accepts a name'() {
        when:
            final sender = (http('/admin/mail/test').body() =~ /<input type="([^"]+)" name="from"[^>]*value="([^"]*)"/)[0]

        then: 'a text field, as the browser only accepts an address without a name in an email field'
            sender[1] == 'text'
            sender[2] == 'Example App &lt;test&#64;test.com&gt;'
    }

    void 'sends the hidden fields of the application, such as the CSRF token of Spring Security, with the test message form'() {
        when: 'the application adds a field to its forms, as Spring Security does with its CSRF token'
            final page = withRequestDataValueProcessor(new HiddenFieldProcessor()) {
                http('/admin/mail/test').body()
            }
            final form = (page =~ /(?s)<form[^>]*id="testMessageForm".*?<\/form>/)[0]

        then:
            form =~ /<input type="hidden" name="_csrf" value="test-token"/
    }

    void 'queues a test message that is then sent through the SMTP server'() {
        when: 'the test message form is submitted'
            final response = httpPostForm(
                    '/admin/mail/test/send',
                    [to: 'someone@example.com', subject: 'UI test', text: 'Body']
            )

        then: 'the browser is redirected to the delivery log'
            response.assertStatus(302)
            response.headerValue('Location').endsWith('/admin/mail')

        and: 'the message is sent and the attempt is logged with its SMTP transcript'
            new PollingConditions(timeout: 10).eventually {
                final sent = AsyncMailMessage.withNewTransaction {
                    final message = AsyncMailMessage.findBySubject('UI test')
                    [status: message?.status, transcripts: message?.sendAttempts*.smtpTranscript]
                }
                assert sent.status == SENT
                assert sent.transcripts.size() == 1
                assert sent.transcripts[0].contains('someone@example.com')
            }
    }

    void 'logs the SMTP transcript of an attempt that fails too'() {
        given: 'an SMTP port that nothing listens on (var, as Spock declares the variables of cleanup apart)'
            var smtpPort = mailSender.port
            var closedPort = new ServerSocket(0).withCloseable { it.localPort }
            mailSender.port = closedPort

        when: 'a test message is queued'
            httpPostForm('/admin/mail/test/send', [to: 'someone@example.com', subject: 'Failing UI test', text: 'Body'])

        then: 'the attempt fails and is logged with the SMTP transcript, which shows why'
            new PollingConditions(timeout: 10).eventually {
                final failed = AsyncMailMessage.withNewTransaction {
                    final message = AsyncMailMessage.findBySubject('Failing UI test')
                    [status: message?.status, transcripts: message?.sendAttempts*.smtpTranscript]
                }
                assert failed.status == ERROR
                assert failed.transcripts.size() == 1
                assert failed.transcripts[0]?.contains("port ${closedPort}")
            }

        cleanup:
            mailSender.port = smtpPort
    }

    void 'shows a validation error instead of failing when the recipient is #description'() {
        when:
            final response = httpPostForm('/admin/mail/test/send', [to: recipient, subject: 'Invalid'])

        then: 'the form is shown again with an error and the entered values'
            response.assertContains(200, 'Can&#39;t queue the test message')
            response.assertContains('value="Invalid"')

        and: 'nothing is queued'
            AsyncMailMessage.withNewTransaction { AsyncMailMessage.count() } == 0

        where:
            description | recipient
            'missing'   | ''
            'invalid'   | 'not-an-email'
    }

    void 'rejects destructive actions over GET'() {
        given:
            final id = createMessage()

        expect:
            http("/admin/mail/${action}?id=${id}").assertStatus(405)
            AsyncMailMessage.withNewTransaction { AsyncMailMessage.get(id) } != null

        where:
            action << ['delete', 'abort']
    }

    void 'aborts and deletes messages over POST'() {
        given:
            final id = createMessage()

        when:
            final abortResponse = httpPostForm('/admin/mail/abort', [id: id])

        then:
            abortResponse.assertStatus(302)
            AsyncMailMessage.withNewTransaction { AsyncMailMessage.get(id).hasAbortStatus() }

        when:
            final deleteResponse = httpPostForm('/admin/mail/delete', [id: id])

        then:
            deleteResponse.assertStatus(302)
            AsyncMailMessage.withNewTransaction { AsyncMailMessage.get(id) } == null
    }

    void 'updates a queued message from the edit form'() {
        given:
            final id = createMessage()

        and: 'the URL the update button of the edit form submits to'
            final editPage = http("/admin/mail/edit?id=${id}").body()
            final updateUrl = (editPage =~ /<input type="submit" formaction="([^"]+)"[^>]*value="Update"/)[0][1]

        when: 'the form is submitted with a new priority'
            final response = httpPostForm(updateUrl, [
                    id: id,
                    status: 'CREATED',
                    priority: 7,
                    maxAttemptsCount: 2,
                    attemptInterval: 1000
            ])

        then: 'the message is updated and the details page is shown'
            response.assertStatus(302)
            response.headerValue('Location').contains('/admin/mail/show')
            AsyncMailMessage.withNewTransaction { AsyncMailMessage.get(id).priority } == 7
    }

    void 'only offers to edit a message with the status #status while it is queued'() {
        given:
            final id = createMessage(status)

        expect:
            http("/admin/mail/show?id=${id}").body().contains('formaction="/admin/mail/edit"') == editable

        where:
            status    | editable
            CREATED   | true
            ATTEMPTED | true
            SENT      | false
    }

    void 'does not edit a message that is no longer queued'() {
        given:
            final id = createMessage(SENT)

        when: 'the edit form is requested'
            final editResponse = http("/admin/mail/edit?id=${id}")

        then: 'the details page is shown instead'
            editResponse.assertStatus(302)
            editResponse.headerValue('Location').contains('/admin/mail/show')

        when: 'the message is updated anyway'
            final updateResponse = httpPostForm('/admin/mail/update', [id: id, status: 'CREATED', priority: 7])

        then: 'it is not queued again'
            updateResponse.assertStatus(302)
            statusOf(id) == SENT
    }

    void 'does not set a status that the edit form does not offer'() {
        given:
            final id = createMessage()

        when:
            final response = httpPostForm('/admin/mail/update', [id: id, status: 'SENT', priority: 7])

        then: 'the form is shown again with an error'
            response.assertContains(200, 'The status can not be set to SENT.')
            statusOf(id) == CREATED
    }

    void 'ignores unknown sort properties and shows the status filter result'() {
        expect:
            http('/admin/mail?sort=unknown&order=sideways').assertStatus(200)
            http('/admin/mail?status=ERROR')
                    .assertContains(200, 'No messages found with status ERROR.')
                    .assertNotContains('ERROR..')
    }

    void 'links page #currentPage of 12 to the first and the last page and to the pages around it'() {
        given: 'a page for each message'
            12.times { createMessage() }

        when:
            final pagination = (http("/admin/mail?max=1&offset=${currentPage - 1}").body() =~ /(?s)<ul class="pagination.*?<\/ul>/)[0]
            final items = (pagination =~ /(?s)<li class="page-item[^"]*">\s*<(?:a|span)[^>]*>\s*(.*?)\s*<\/(?:a|span)>/)
                    .collect { it[1] }

        then: 'an ellipsis for each gap, and the current page marked'
            items == expected
            pagination =~ /aria-current="page">${currentPage}</

        where:
            currentPage | expected
            1           | ['Previous', '1', '2', '3', '&hellip;', '12', 'Next']
            5           | ['Previous', '1', '2', '3', '4', '5', '6', '7', '&hellip;', '12', 'Next']
            6           | ['Previous', '1', '&hellip;', '4', '5', '6', '7', '8', '&hellip;', '12', 'Next']
            12          | ['Previous', '1', '&hellip;', '10', '11', '12', 'Next']
    }

    void 'includes the Bootstrap of the plugin in #asset, not the one of the webjar that the application also has'() {
        expect: 'the file without the reference to its source map, which the plugin removes from it'
            http("/assets/grails-async-mail-ui/${asset}")
                    .assertContains(200, 'https://getbootstrap.com/')
                    .assertNotContains('sourceMappingURL')

        where:
            asset << ['bootstrap.css', 'bootstrap.js']
    }

    private Long createMessage(MessageStatus messageStatus = CREATED) {
        AsyncMailMessage.withNewTransaction {
            new AsyncMailMessage(
                    to: ['someone@example.com'],
                    subject: 'Queued',
                    text: 'Body',
                    beginDate: new Date() + 1,
                    status: messageStatus
            ).save(failOnError: true, flush: true).id
        }
    }

    private static MessageStatus statusOf(Long id) {
        AsyncMailMessage.withNewTransaction { AsyncMailMessage.get(id).status }
    }

    /**
     * Renders the forms with the given processor, as an application with it would.
     */
    private <T> T withRequestDataValueProcessor(RequestDataValueProcessor processor, Closure<T> rendering) {
        final original = formTagLib.requestDataValueProcessor
        formTagLib.requestDataValueProcessor = processor
        try {
            rendering()
        } finally {
            formTagLib.requestDataValueProcessor = original
        }
    }

    /**
     * Adds a hidden field to the forms, as the CsrfRequestDataValueProcessor of Spring Security does with the CSRF token.
     */
    private static class HiddenFieldProcessor implements RequestDataValueProcessor {

        @Override
        String processAction(HttpServletRequest request, String action, String httpMethod) {
            action
        }

        @Override
        String processFormFieldValue(HttpServletRequest request, String name, String value, String type) {
            value
        }

        @Override
        Map<String, String> getExtraHiddenFields(HttpServletRequest request) {
            [_csrf: 'test-token']
        }

        @Override
        String processUrl(HttpServletRequest request, String url) {
            url
        }
    }
}
