package grails.plugin.asyncmail

import groovy.transform.ToString

import grails.compiler.GrailsCompileStatic

@ToString(
        includes = ['attemptNo', 'dateCreated'],
        includeNames = true
)
@GrailsCompileStatic
class SendAttempt {

    UUID messageKey

    Integer attemptNo = 0
    Date dateCreated

    String smtpTranscript
    String transportSessionId

    static constraints = {
        messageKey(nullable: false)
        attemptNo(nullable: false, min: 0)
        smtpTranscript(nullable: true, maxSize: 1024 * 1024) // 1MB
        transportSessionId(nullable: true, maxSize: 255)
    }

    static mapping = {
        table('async_mail_log')
        version(false)

        messageKey(column: 'message_key', type: 'uuid-char')
        messageKey(index: 'idx_async_mail_msg_log_msg_key')
        smtpTranscript(type: 'text')
    }
}
