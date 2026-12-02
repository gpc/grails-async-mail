package grails.plugin.asyncmail

import groovy.util.logging.Slf4j

@Slf4j
class ExpiredMessagesCollectorJob {

    static triggers = {}
    static concurrent = false
    static group = 'AsynchronousMail'

    AsyncMailPersistenceService asyncMailPersistenceService

    def execute() {
        log.trace('Entering execute method.')
        asyncMailPersistenceService.updateExpiredMessages()
        log.trace('Exiting execute method.')
    }
}
