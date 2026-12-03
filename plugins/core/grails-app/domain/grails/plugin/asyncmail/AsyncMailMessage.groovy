package grails.plugin.asyncmail

import groovy.transform.ToString

import org.springframework.validation.Errors

import grails.compiler.GrailsCompileStatic
import grails.plugin.asyncmail.enums.MessageStatus
import grails.plugin.asyncmail.util.Validator

@ToString(
        includeNames = true,
        includeFields = true,
        includes = ['id', 'subject', 'to', 'status']
)
@GrailsCompileStatic
class AsyncMailMessage implements Serializable {

    /**
     * This date is accepted as the max date because different DBMSs store dates in
     * different formats. We can't use a date which is the maximum in Java.
     * I want to believe that my plugin will work in 1000 years. If asynchronous mail plugin
     * works in 1000 years then I or somebody else will change this value.
     */
    private static final Date MAX_DATE = Calendar.instance.tap {
        set(3000, 0, 1, 0, 0, 0)
        set(MILLISECOND, 0)
    }.time

    /** Max length of email address. See the RFC 5321. */
    private static final int MAX_EMAIL_ADDR_SIZE = 256

    /** Id. Need to be declared explicitly for proper @ToString output */
    Long id

    /**
     * Links the message to its {@link SendAttempt}s. A UUID string, so that it can be
     * queried in the same way with every persistence provider.
     */
    String messageKey = UUID.randomUUID().toString()

    // !!! Message fields !!!
    // Sender attributes
    String from
    String replyTo

    // Receiver attributes
    List<String> to
    List<String> cc
    List<String> bcc

    /** Additional headers */
    Map<String, String> headers

    // Envelope from field
    String envelopeFrom

    // Subject and text
    String subject
    String text

    // An alternative text for HTML and text messages
    String alternative
    boolean html = false

    /** Attachments */
    List<AsyncMailAttachment> attachments

    // !!! Additional status fields !!!
    /** Message status */
    MessageStatus status = MessageStatus.CREATED

    /** Date when message was created */
    Date createDate = new Date()

    /** Date when message was sent */
    Date sentDate

    // Send interval
    Date beginDate = new Date()
    Date endDate = MAX_DATE

    /** Priority. Higher number, higher priority. */
    int priority = 0

    // Attempts
    int attemptsCount = 0
    int maxAttemptsCount = 1
    Date lastAttemptDate

    /** Minimum interval between attempts in milliseconds */
    long attemptInterval = 300000l

    /** Mark this message for deletion after it's sent */
    boolean markDelete = false

    boolean markDeleteAttachments = false

    /** Check if message can be aborted */
    boolean isAbortable() {
        status in [MessageStatus.ATTEMPTED, MessageStatus.CREATED]
    }

    boolean hasCreatedStatus() {
        status == MessageStatus.CREATED
    }

    boolean hasAttemptedStatus() {
        status == MessageStatus.ATTEMPTED
    }

    boolean hasSentStatus() {
        status == MessageStatus.SENT
    }

    boolean hasErrorStatus() {
        status == MessageStatus.ERROR
    }

    boolean hasExpiredStatus() {
        status == MessageStatus.EXPIRED
    }

    boolean hasAbortStatus() {
        status == MessageStatus.ABORT
    }

    static transients = ['abortable']

    static hasMany = [
            to: String,
            cc: String,
            bcc: String,
            attachments: AsyncMailAttachment
    ]

    /** A message has many logs */
    List<SendAttempt> getSendAttempts() {
        if (!messageKey) {
            return []
        }
        return SendAttempt.findAllByMessageKey(
                messageKey,
                [
                        sort: 'attemptNo',
                        order: 'asc'
                ]
        )
    }

    /**
     * Messages created before 5.0.0 have no key. They get one when they are
     * processed, so that their send attempts can be recorded.
     */
    void assignMessageKeyIfMissing() {
        if (!messageKey) {
            messageKey = UUID.randomUUID().toString()
        }
    }

    static mapping = {
        table('async_mail_mess')
        messageKey(column: 'message_key')
        from(column: 'from_column')
        to(
                indexColumn: 'to_idx',
                fetch: 'join',
                joinTable: [
                        name: 'async_mail_to',
                        length: MAX_EMAIL_ADDR_SIZE,
                        key: 'message_id',
                        column: 'to_string'
                ]
        )
        cc(
                indexColumn: 'cc_idx',
                fetch: 'join',
                joinTable: [
                        name: 'async_mail_cc',
                        length: MAX_EMAIL_ADDR_SIZE,
                        key: 'message_id',
                        column: 'cc_string'
                ]
        )
        bcc(
                indexColumn: 'bcc_idx',
                fetch: 'join',
                joinTable: [
                        name: 'async_mail_bcc',
                        length: MAX_EMAIL_ADDR_SIZE,
                        key: 'message_id',
                        column: 'bcc_string'
                ]
        )
        headers(
                indexColumn: [name: 'header_name', length: 255],
                fetch: 'join',
                joinTable: [
                        name: 'async_mail_header',
                        key: 'message_id',
                        column: 'header_value'
                ]
        )
        text(type: 'text')
        alternative(type: 'text')
        attachments(cascade: 'all-delete-orphan')

        // Since Grails 8, the columns of primitive properties are nullable unless declared otherwise. It's declared
        // here, because the nullable constraint doesn't support primitive types and logs a warning for them
        html(nullable: false)
        priority(nullable: false)
        attemptsCount(nullable: false)
        maxAttemptsCount(nullable: false)
        attemptInterval(nullable: false)
        markDelete(nullable: false)
        markDeleteAttachments(nullable: false)
    }

    static constraints = {
        // Since Grails 8, properties are nullable unless declared otherwise, so the required properties
        // declare nullable: false, which also keeps their columns NOT NULL (primitive ones in the mapping)
        final mailboxValidator = { String value ->
            value == null || Validator.isMailbox(value)
        }

        // Nullable as messages created before 5.0.0 have no key, see assignMessageKeyIfMissing()
        messageKey(nullable: true, maxSize: 36)

        // Message fields
        from(nullable: true, maxSize: MAX_EMAIL_ADDR_SIZE, validator: mailboxValidator)
        replyTo(nullable: true, maxSize: MAX_EMAIL_ADDR_SIZE, validator: mailboxValidator)

        // The validator for list of email addresses
        final emailList = { List<String> list, reference, Errors errors ->
            boolean flag = true
            if (list != null) {
                list.each { String addr ->
                    if (!Validator.isMailbox(addr)) {
                        errors.rejectValue(propertyName as String, 'asynchronous.mail.mailbox.invalid')
                        flag = false
                    }
                }
            }
            flag
        }

        final atLeastOneRecipientValidator = { List<String> value, AsyncMailMessage reference, Errors errors ->
            // It's needed to access to propertyName
            emailList.delegate = delegate

            // Validate address list
            if (!emailList(value, reference, errors)) {
                return false
            }

            boolean hasRecipients = reference.to || reference.cc || reference.bcc
            if (!hasRecipients) {
                errors.reject('asynchronous.mail.one.recipient.required')
            }
            return hasRecipients
        }

        // The nullable constraint isn't applied for collections by default.
        to(nullable: true, validator: atLeastOneRecipientValidator)
        cc(nullable: true, validator: emailList)
        bcc(nullable: true, validator: emailList)

        headers(nullable: true, validator: { Map<String, String> map ->
            boolean flag = true
            map?.each { String key, String value ->
                if (!key?.trim() || !value?.trim()) {
                    flag = false
                }
            }
            flag
        })

        envelopeFrom(nullable: true, maxSize: MAX_EMAIL_ADDR_SIZE, validator: mailboxValidator)

        subject(nullable: false, blank: false, maxSize: 988)
        text(nullable: false, blank: false)
        alternative(nullable: true)

        // Status fields
        status(nullable: false)
        createDate(nullable: false)
        sentDate(nullable: true)
        beginDate(nullable: false)
        endDate(nullable: false, validator: { Date val, AsyncMailMessage mess ->
            val && mess.beginDate && val.after(mess.beginDate)
        })

        // Attempt fields
        attemptsCount(min: 0)
        maxAttemptsCount(min: 1)
        lastAttemptDate(nullable: true)
        attemptInterval(min: 0l)
    }
}
