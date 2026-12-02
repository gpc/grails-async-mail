package asyncmail

import spock.lang.Specification

import grails.plugin.asyncmail.AsyncMailMessage
import grails.plugin.asyncmail.SendAttempt

/**
 * Base class for the integration specs. Transactions don't isolate
 * the tests from each other with MongoDB, so the data is deleted before each test.
 */
abstract class MongoIntegrationSpec extends Specification {

    void setup() {
        AsyncMailMessage.withNewSession {
            SendAttempt.list()*.delete(flush: true)
            AsyncMailMessage.list()*.delete(flush: true)
        }
    }

    protected static AsyncMailMessage saveMessage(Map properties = [:]) {
        AsyncMailMessage.withNewSession {
            new AsyncMailMessage(
                    [
                            from: 'John Smith <john@example.com>',
                            to: ['Mary Smith <mary@example.com>'],
                            subject: 'Subject',
                            text: 'Text'
                    ] + properties
            ).save(flush: true, failOnError: true)
        }
    }

    protected static <T> T withSession(Closure<T> work) {
        AsyncMailMessage.withNewSession { work() }
    }
}
