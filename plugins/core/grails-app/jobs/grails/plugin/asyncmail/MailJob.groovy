package grails.plugin.asyncmail

import groovy.util.logging.Slf4j

/**
 * Send asynchronous messages
 */
@Slf4j
class MailJob {

    static triggers = {}
    static concurrent = false
    static group = 'AsynchronousMail'

    AsyncMailProcessService asyncMailProcessService

    def execute() {
        log.trace('Entering execute method.')
        long startDate = System.currentTimeMillis()

        asyncMailProcessService.findAndSendEmails()

        long endDate = System.currentTimeMillis()
        log.trace('Exiting execute method. Execution time = {}ms', endDate - startDate)
    }
}
