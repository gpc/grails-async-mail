package grails.plugin.asyncmail

import spock.lang.Specification
import spock.lang.Unroll
import spock.util.mop.ConfineMetaClassChanges

import grails.plugins.mail.MailMessageContentRender
import grails.testing.gorm.DataTest

import static grails.plugin.asyncmail.enums.MessageStatus.CREATED

/**
 * @author Vitalii Samolovskikh aka Kefir, Puneet Behl
 */
@ConfineMetaClassChanges(AsyncMailMessageBuilder)
class AsyncMailMessageBuilderSpec extends Specification
        implements DataTest {

    AsyncMailMessageBuilderFactory messageBuilderFactory

    void setupSpec() {
        mockDomain(AsyncMailMessage)
    }

    void setup() {
        messageBuilderFactory = new AsyncMailMessageBuilderFactory()
    }

    @Unroll('builds a message with immediate=#immediateVal and delete=#deleteVal')
    void 'builds a valid message from the asynchronous mail DSL'() {
        given:
            final c = {
                from('John Smith <john@example.com>')
                to('test1@example.com')
                envelopeFrom('mary@example.com')
                subject('Subject')
                text('Text')
                immediate(immediateVal)
                delete(deleteVal)
                priority(1)
            }
            AsyncMailMessageBuilder builder
            AsyncMailMessage message

        when:
            builder = messageBuilderFactory.createBuilder()
            c.delegate = builder
            c.call()
            message = builder.message
            message.validate()

        then:
            message.from == 'John Smith <john@example.com>'
            message.to == ['test1@example.com']
            message.envelopeFrom == 'mary@example.com'
            message.subject == 'Subject'
            message.text == 'Text'
            message.status == CREATED
            message.markDelete == markDeleteVal
            message.markDeleteAttachments == markDeleteAttachmentsVal
            message.priority == 1
            builder.immediatelySetted == immediatelySettedVal
            builder.immediately == immediatelyVal

        where:
            immediateVal | deleteVal     | immediatelySettedVal | immediatelyVal | markDeleteVal | markDeleteAttachmentsVal
            true         | true          |  true                | true           | true          | false
            false        | 'attachments' |  true                | false          | false         | true
            true         | false         |  true                | true           | false         | false
    }

    void 'accepts the minimum required message fields'() {
        given:
            final c = {
                to('john@example.com')
                subject('Subject')
                text('Text')
            }
            AsyncMailMessageBuilder builder
            AsyncMailMessage message

        when:
            builder = messageBuilderFactory.createBuilder()
            c.delegate = builder
            c.call()
            message = builder.message

        then:
            message.validate()
    }

    void 'renders an HTML body view through body(Map)'(){
        given:
            overrideDoRenderMethod('text/html')
            AsyncMailMessageBuilder builder
            AsyncMailMessage message
            final c = {
                to('test@example.com')
                subject('Subject')
                body(view: '/test/html')
            }

        when:
        builder = messageBuilderFactory.createBuilder()
        c.delegate = builder
        c.call()
        message = builder.message
        message.validate()

        then:
        message.to == ['test@example.com']
        message.subject == 'Subject'
        message.html
        message.text
    }

    void 'renders an HTML view through html(Map)'(){
        setup:
        overrideDoRenderMethod('text/html')
        AsyncMailMessageBuilder builder
        AsyncMailMessage message
        final c = {
            to('test@example.com')
            subject('Subject')
            locale(Locale.ENGLISH)
            html(view: '/test/html')
        }

        when:
        builder = messageBuilderFactory.createBuilder()
        c.delegate = builder
        c.call()
        message = builder.message
        message.validate()

        then:
        message.to == ['test@example.com']
        message.subject == 'Subject'
        message.html
        message.text
    }

    void 'renders a plain-text view through text(Map)'(){
        setup:
        overrideDoRenderMethod('text/plain')
        AsyncMailMessageBuilder builder
        AsyncMailMessage message
        final c = {
            to('test@example.com')
            subject('Subject')
            locale('en_us')
            text(view: '/test/plain')
        }

        when:
        builder = messageBuilderFactory.createBuilder()
        c.delegate = builder
        c.call()
        message = builder.message
        message.validate()

        then:
        message.to == ['test@example.com']
        message.subject == 'Subject'
        !message.html
        message.text
    }

    void 'renders a plain-text body view through body(Map)'(){
        given:
            overrideDoRenderMethod('text/plain')
            AsyncMailMessageBuilder builder
            AsyncMailMessage message
            final c = {
                to('test@example.com')
                subject('Subject')
                body(view:'/test/plain')
            }

        when:
            builder = messageBuilderFactory.createBuilder()
            c.delegate = builder
            c.call()
            message = builder.message
            message.validate()

        then:
            message.to == ['test@example.com']
            message.subject == 'Subject'
            !message.html
            message.text
    }

    void 'stores HTML and plain text as a multipart alternative'(){
        given:
            AsyncMailMessageBuilder builder
            AsyncMailMessage message
            final c = {
                to('test@example.com')
                subject('Subject')
                html('<html>HTML text</html>')
                text('Plain text')
            }

        when:
            builder = messageBuilderFactory.createBuilder()
            c.delegate = builder
            c.call()
            message = builder.message
            message.validate()

        then:
            message.to == ['test@example.com']
            message.subject == 'Subject'
            message.html
            message.text
            message.alternative
    }

    protected void overrideDoRenderMethod(String contentType) {
        AsyncMailMessageBuilder.metaClass.doRender = { Map params ->
            new MailMessageContentRender(null, contentType)
        }
    }
}
