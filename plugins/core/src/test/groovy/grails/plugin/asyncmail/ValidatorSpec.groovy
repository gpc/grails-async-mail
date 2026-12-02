package grails.plugin.asyncmail

import spock.lang.Specification

import static grails.plugin.asyncmail.util.Validator.isMailbox

/**
 * @author Vitalii Samolovskikh aka Kefir, Puneet Behl
 */
class ValidatorSpec extends Specification {

    void 'test@example.com is valid mailbox'() {
        expect:
            isMailbox('test@example.com')
    }

    void 'accepts a mailbox with a display name'() {
        expect:
            isMailbox('John Smith <test@example.com>')
    }

    void 'rejects a string without an email address'() {
        expect:
            !isMailbox('abc')
    }

    void 'rejects an empty mailbox string'() {
        expect:
            !isMailbox('')
    }

    void 'rejects a whitespace-only mailbox string'() {
        expect:
            !isMailbox(' ')
    }
}
