package asyncmail

import java.time.Duration

import spock.lang.Specification

import org.springframework.beans.factory.annotation.Autowired

import grails.gorm.transactions.Rollback
import grails.plugin.asyncmail.AsyncMailConfigProperties
import grails.plugin.asyncmail.AsyncMailMessage
import grails.plugin.asyncmail.AsyncMailMessageBuilderFactory
import grails.plugin.asyncmail.AsyncMailService
import grails.plugin.asyncmail.AsynchronousMailConfigService
import grails.plugin.asyncmail.AsynchronousMailMessageBuilder
import grails.plugin.asyncmail.AsynchronousMailMessageBuilderFactory
import grails.plugin.asyncmail.AsynchronousMailService
import grails.plugin.asyncmail.enums.MessageStatus
import grails.testing.mixin.integration.Integration

/**
 * Tests that the deprecated pre 5.0.0 names keep working.
 */
@Rollback
@Integration
@SuppressWarnings('GrDeprecatedAPIUsage')
class AsynchronousMailServiceSpec extends Specification {

    @Autowired
    AsynchronousMailService asynchronousMailService

    @Autowired
    AsyncMailService asyncMailService

    @Autowired
    AsynchronousMailMessageBuilderFactory asynchronousMailMessageBuilderFactory

    @Autowired
    AsyncMailMessageBuilderFactory asyncMailMessageBuilderFactory

    @Autowired
    AsynchronousMailConfigService asynchronousMailConfigService

    @Autowired
    AsyncMailConfigProperties config

    void 'the service can be injected with the deprecated and the current type'() {
        expect:
            asynchronousMailService.is(asyncMailService)
            asynchronousMailMessageBuilderFactory.is(asyncMailMessageBuilderFactory)
            asynchronousMailMessageBuilderFactory.createBuilder() instanceof AsynchronousMailMessageBuilder
    }

    void 'queues a message with the deprecated sendAsynchronousMail method'() {
        given: 'an email address'
            final emailAddress = 'test@example.com'

        when: 'we send an email to the address'
            asynchronousMailService.sendAsynchronousMail {
                to(emailAddress)
                subject('Test')
                text('Test')
                immediate(false)
            }
            final message = AsyncMailMessage.findAll()[0]

        then: 'the email is created with the correct address'
            message.status == MessageStatus.CREATED
            message.to[0] == emailAddress
    }

    void 'binds a deprecated asynchronous.mail configuration key'() {
        expect: 'the legacy key from application.yml is applied'
            config.expiredCollectorRepeatInterval == Duration.ofMinutes(10)

        and: 'the deprecated configuration service reports it'
            asynchronousMailConfigService.expiredCollectorRepeatInterval == 600000L
    }
}
