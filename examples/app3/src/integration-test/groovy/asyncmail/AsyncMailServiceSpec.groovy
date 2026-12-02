package asyncmail

import com.mongodb.client.model.Filters

import org.springframework.beans.factory.annotation.Autowired

import org.grails.datastore.mapping.mongo.MongoDatastore

import grails.plugin.asyncmail.AsyncMailMessage
import grails.plugin.asyncmail.AsyncMailService
import grails.testing.mixin.integration.Integration

import static grails.plugin.asyncmail.enums.MessageStatus.CREATED

@Integration
class AsyncMailServiceSpec extends MongoIntegrationSpec {

    @Autowired
    AsyncMailService asyncMailService

    @Autowired
    MongoDatastore mongoDatastore

    void 'stores a queued message with attachments and headers in MongoDB'() {
        when: 'a message using MIME features is queued'
            final message = asyncMailService.sendMail {
                to('test@example.com')
                subject('Mongo test')
                html('<p>Test</p>')
                headers(['X-Test': 'yes'])
                attachBytes('test.txt', 'text/plain', 'attachment'.bytes)
                immediate(false)
            }

        then: 'the message is stored in MongoDB'
            final database = mongoDatastore.mongoClient.getDatabase(mongoDatastore.defaultDatabase)
            database.listCollectionNames().any { String collection ->
                database.getCollection(collection).find(Filters.eq('subject', 'Mongo test')).first() != null
            }

        and: 'it can be loaded with all its fields'
            withSession {
                final loaded = AsyncMailMessage.get(message.id)
                assert loaded.status == CREATED
                assert loaded.to == ['test@example.com']
                assert loaded.headers == ['X-Test': 'yes']
                assert loaded.attachments*.attachmentName == ['test.txt']
                assert loaded.messageKey == message.messageKey
                true
            }
    }
}
