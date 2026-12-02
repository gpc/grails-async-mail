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
    }

    static final constraints = {
        attachmentName(blank: false)
        content(maxSize: SIZE_30_MB)
    }
}
