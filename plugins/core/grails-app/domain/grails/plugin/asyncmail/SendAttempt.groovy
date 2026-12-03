package grails.plugin.asyncmail

import groovy.transform.ToString

import grails.compiler.GrailsCompileStatic

@ToString(
        includes = ['attemptNo', 'dateCreated'],
        includeNames = true
)
@GrailsCompileStatic
class SendAttempt {

    String messageKey

    Integer attemptNo = 0
    Date dateCreated

    String smtpTranscript
    String transportSessionId

    static constraints = {
        // Since Grails 8, properties are nullable unless declared otherwise, so the required properties
        // declare nullable: false, which also keeps their columns NOT NULL. Not dateCreated, which GORM only
        // sets when the attempt is saved, after it was validated.
        messageKey(nullable: false, maxSize: 36)
        attemptNo(nullable: false, min: 0)
        smtpTranscript(nullable: true, maxSize: 1024 * 1024) // 1MB
        transportSessionId(nullable: true, maxSize: 255)
    }

    static mapping = {
        table('async_mail_log')
        version(false)

        messageKey(column: 'message_key', index: 'idx_async_mail_msg_log_msg_key')
        smtpTranscript(type: 'text')
    }
}
