package grails.plugin.asyncmail.ui

import grails.util.Holders

class AsyncMailUIUrlMappings {

    static mappings = {

        // Host app can override the base URL for the mail log UI
        def base = Holders.config.getProperty('async-mail-ui.url-base', String, '/mail')

        "$base"(namespace: 'async-mail-ui', controller: 'mail', action: 'index')
        "$base/$action?"(namespace: 'async-mail-ui', controller: 'mail')
        "$base/test/$action?"(namespace: 'async-mail-ui', controller: 'testMessage')
    }
}
