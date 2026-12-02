package grails.plugin.asyncmail.util

import groovy.transform.CompileStatic

import org.apache.commons.validator.routines.EmailValidator

import jakarta.mail.internet.AddressException
import jakarta.mail.internet.InternetAddress

/**
 * Validator for mailbox
 *
 * @author Vitalii Samolovskikh aka Kefir
 */
@CompileStatic
class Validator {

    static boolean isMailbox(String value) {
        boolean result = true
        try {
            final emailAddr = new InternetAddress(value)
            emailAddr.validate()
        } catch (AddressException ignored) {
            result = false
        }
        result || EmailValidator.getInstance(true, true).isValid(value)
    }
}
