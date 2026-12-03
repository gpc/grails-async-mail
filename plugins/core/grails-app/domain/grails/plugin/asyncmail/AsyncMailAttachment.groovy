package grails.plugin.asyncmail

import grails.compiler.GrailsCompileStatic

/**
 * Represents an attachment for a mail message.
 */
@GrailsCompileStatic
class AsyncMailAttachment implements Serializable {

    static final String DEFAULT_MIME_TYPE = 'application/octet-stream'

    private static final int SIZE_30_MB = 30*1024*1024

    String attachmentName
    String mimeType = DEFAULT_MIME_TYPE
    byte[] content
    boolean inline = false

    static belongsTo = [message: AsyncMailMessage]

    static final mapping = {
        table('async_mail_attachment')
        version(false)
        // Since Grails 8, the column of a primitive property is nullable unless declared otherwise. It's declared
        // here, because the nullable constraint doesn't support primitive types and logs a warning for them
        inline(nullable: false)
    }

    static final constraints = {
        // Since Grails 8, properties are nullable unless declared otherwise, so the required properties
        // declare nullable: false, which also keeps their columns NOT NULL (the primitive one in the mapping)
        attachmentName(nullable: false, blank: false)
        mimeType(nullable: false)
        content(nullable: false, maxSize: SIZE_30_MB)
        message(nullable: false)
    }
}
