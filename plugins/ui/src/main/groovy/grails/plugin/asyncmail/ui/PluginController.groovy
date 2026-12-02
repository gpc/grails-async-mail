package grails.plugin.asyncmail.ui

import groovy.transform.CompileStatic

import java.text.MessageFormat

import org.springframework.beans.factory.annotation.Autowired
import org.springframework.context.MessageSource
import org.springframework.context.i18n.LocaleContextHolder

@CompileStatic
abstract class PluginController {

    static final String namespace = 'async-mail-ui'

    private static final String VIEW_PATH = '/async-mail-ui/mail/'

    static String view(String viewName) {
        return VIEW_PATH + viewName
    }

    @Autowired
    protected MessageSource messageSource

    protected String i18n(String code, List<?> args, String defaultMessage) {
        String result = messageSource.getMessage(
                code,
                args as Object[],
                defaultMessage,
                LocaleContextHolder.locale
        )
        if (args && result.contains('{')) {
            return new MessageFormat(
                    result.replace("'", "''"),
                    LocaleContextHolder.locale
            ).format(args as Object[])
        }
        result
    }

    protected String i18n(Map options) {
        i18n(
                options.code as String,
                (options.args ?: []) as List,
                options.default as String
        )
    }
}
