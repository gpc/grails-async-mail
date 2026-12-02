package asyncmail

import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse

import spock.lang.Shared
import spock.lang.Specification
import spock.util.concurrent.PollingConditions

import org.springframework.beans.factory.annotation.Value

import grails.plugin.asyncmail.AsyncMailMessage
import grails.plugin.asyncmail.SendAttempt
import grails.testing.mixin.integration.Integration

import static grails.plugin.asyncmail.enums.MessageStatus.CREATED
import static grails.plugin.asyncmail.enums.MessageStatus.SENT

@Integration
class AsyncMailUISpec extends Specification {

    @Value('${local.server.port}')
    Integer serverPort

    @Shared
    HttpClient http = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NEVER)
            .build()

    void cleanup() {
        AsyncMailMessage.withNewTransaction {
            SendAttempt.list()*.delete()
            AsyncMailMessage.list()*.delete()
        }
    }

    void 'renders the delivery log and the test message form'() {
        expect:
            with(get('/mail')) {
                statusCode() == 200
                body().contains('Delivery Log')
            }
            with(get('/mail/test')) {
                statusCode() == 200
                body().contains('Send Test Message')
            }
    }

    void 'queues a test message that is then sent through the SMTP server'() {
        when: 'the test message form is submitted'
            final response = post('/mail/test/send', [to: 'someone@example.com', subject: 'UI test', text: 'Body'])

        then: 'the browser is redirected to the delivery log'
            response.statusCode() == 302
            response.headers().firstValue('Location').get().endsWith('/mail')

        and: 'the message is sent and the attempt is logged with its SMTP transcript'
            new PollingConditions(timeout: 10).eventually {
                final sent = AsyncMailMessage.withNewTransaction {
                    final message = AsyncMailMessage.findBySubject('UI test')
                    [status: message?.status, transcripts: message?.sendAttempts*.smtpTranscript]
                }
                sent.status == SENT
                sent.transcripts.size() == 1
                sent.transcripts[0].contains('someone@example.com')
            }
    }

    void 'shows a validation error instead of failing when the recipient is #description'() {
        when:
            final response = post('/mail/test/send', [to: recipient, subject: 'Invalid'])

        then: 'the form is shown again with an error and the entered values'
            response.statusCode() == 200
            response.body().contains("Can&#39;t queue the test message")
            response.body().contains('value="Invalid"')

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
            get("/mail/${action}?id=${id}").statusCode() == 405
            AsyncMailMessage.withNewTransaction { AsyncMailMessage.get(id) } != null

        where:
            action << ['delete', 'abort']
    }

    void 'aborts and deletes messages over POST'() {
        given:
            final id = createMessage()

        when:
            final abortResponse = post('/mail/abort', [id: id])

        then:
            abortResponse.statusCode() == 302
            AsyncMailMessage.withNewTransaction { AsyncMailMessage.get(id).hasAbortStatus() }

        when:
            final deleteResponse = post('/mail/delete', [id: id])

        then:
            deleteResponse.statusCode() == 302
            AsyncMailMessage.withNewTransaction { AsyncMailMessage.get(id) } == null
    }

    void 'updates a queued message from the edit form'() {
        given:
            final id = createMessage()

        and: 'the submit button of the edit form'
            final editPage = get("/mail/edit?id=${id}").body()
            final submitName = (editPage =~ /<input type="submit" name="(_action_[^"]+)" value="Update"/)[0][1]

        when: 'the form is submitted with a new priority'
            final response = post('/mail', [
                    id: id,
                    (submitName): 'Update',
                    status: 'CREATED',
                    priority: 7,
                    maxAttemptsCount: 2,
                    attemptInterval: 1000
            ])

        then: 'the message is updated and the details page is shown'
            response.statusCode() == 302
            response.headers().firstValue('Location').get().contains('/mail/show')
            AsyncMailMessage.withNewTransaction { AsyncMailMessage.get(id).priority } == 7
    }

    void 'ignores unknown sort properties and shows the status filter result'() {
        expect:
            get('/mail?sort=unknown&order=sideways').statusCode() == 200
            with(get('/mail?status=ERROR')) {
                statusCode() == 200
                body().contains('No messages found with status ERROR.')
                !body().contains('ERROR..')
            }
    }

    private Long createMessage() {
        AsyncMailMessage.withNewTransaction {
            new AsyncMailMessage(
                    to: ['someone@example.com'],
                    subject: 'Queued',
                    text: 'Body',
                    beginDate: new Date() + 1,
                    status: CREATED
            ).save(failOnError: true, flush: true).id
        }
    }

    private HttpResponse<String> get(String path) {
        http.send(
                HttpRequest.newBuilder(uri(path)).GET().build(),
                HttpResponse.BodyHandlers.ofString()
        )
    }

    private HttpResponse<String> post(String path, Map<String, Object> form) {
        final body = form.collect { key, value ->
            "${URLEncoder.encode(key, 'UTF-8')}=${URLEncoder.encode(value as String, 'UTF-8')}"
        }.join('&')
        http.send(
                HttpRequest.newBuilder(uri(path))
                        .header('Content-Type', 'application/x-www-form-urlencoded')
                        .POST(HttpRequest.BodyPublishers.ofString(body))
                        .build(),
                HttpResponse.BodyHandlers.ofString()
        )
    }

    private URI uri(String path) {
        URI.create("http://localhost:${serverPort}${path}")
    }
}
