package grails.plugin.asyncmail

import groovy.transform.CompileStatic

/**
 * The pre 5.0.0 location of {@link grails.plugin.asyncmail.util.Validator}.
 *
 * @deprecated since 5.0.0, use {@link grails.plugin.asyncmail.util.Validator} instead. Will be removed in 6.0.0.
 */
@CompileStatic
@Deprecated(since = '5.0.0', forRemoval = true)
class Validator {

    static boolean isMailbox(String value) {
        grails.plugin.asyncmail.util.Validator.isMailbox(value)
    }
}
