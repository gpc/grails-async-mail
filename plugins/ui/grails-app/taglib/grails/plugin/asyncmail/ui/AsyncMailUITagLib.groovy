package grails.plugin.asyncmail.ui

import org.springframework.context.MessageSource
import org.springframework.context.i18n.LocaleContextHolder

import java.time.ZoneId
import java.time.format.DateTimeFormatter

class AsyncMailUITagLib {

    static namespace = 'asyncMailUI'

    MessageSource messageSource

    Closure humanizeDate = { Map attrs ->
        Date date = attrs.date as Date
        if (!date) {
            return
        }

        long seconds = Math.round((System.currentTimeMillis() - date.time) / 1000.0d)
        String relative
        if (seconds < 0) {
            relative = message('asyncMailUI.time.inFuture', [Math.abs(seconds / 60 as int)], 'in {0} minutes')
        } else if (seconds < 60) {
            relative = message('asyncMailUI.time.justNow', [], 'just now')
        } else if (seconds < 3600) {
            relative = message('asyncMailUI.time.minutesAgo', [(seconds / 60) as int], '{0} minutes ago')
        } else if (seconds < 86400) {
            relative = message('asyncMailUI.time.hoursAgo', [(seconds / 3600) as int], '{0} hours ago')
        } else {
            relative = message('asyncMailUI.time.daysAgo', [(seconds / 86400) as int], '{0} days ago')
        }
        String iso = date.toInstant()
                .atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
        out << "<time datetime=\"${iso}\" title=\"${iso}\">${relative}</time>"
    }

    private String message(String code, List<?> args, String defaultMessage) {
        messageSource.getMessage(
                code,
                args as Object[],
                defaultMessage,
                LocaleContextHolder.locale
        )
    }
}
