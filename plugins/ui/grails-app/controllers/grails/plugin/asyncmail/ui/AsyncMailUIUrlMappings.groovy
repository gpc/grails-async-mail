package grails.plugin.asyncmail.ui

import grails.util.Holders

class AsyncMailUIUrlMappings {

    static mappings = {

        // The application can change the base URL of the pages
        final base = Holders.config.getProperty('async.mail.ui.url-base', String, '/mail')

        "$base"(namespace: 'async-mail-ui', controller: 'mail', action: 'index')
        "$base/$action?"(namespace: 'async-mail-ui', controller: 'mail')
        "$base/test/$action?"(namespace: 'async-mail-ui', controller: 'testMessage')
    }
}
