package grails.plugin.asyncmail

import groovy.transform.CompileStatic
import groovy.util.logging.Slf4j

import org.hibernate.Session

import org.springframework.beans.factory.annotation.Autowired

import grails.gorm.DetachedCriteria
import grails.gorm.transactions.ReadOnly
import grails.gorm.transactions.Transactional
import grails.plugin.asyncmail.enums.MessageStatus

@Slf4j
@CompileStatic
class AsyncMailPersistenceService {

    private final AsyncMailConfigProperties config

    @Autowired
    AsyncMailPersistenceService(AsyncMailConfigProperties config) {
        this.config = config
    }

    @Transactional
    AsyncMailMessage save(
            AsyncMailMessage message,
            boolean flush,
            boolean validate
    ) {
        message.save(
                flush: flush,
                failOnError: true,
                validate: validate
        )
    }

    /**
     * Delete a message together with its send attempts.
     */
    @Transactional
    void delete(AsyncMailMessage message, boolean flush) {
        if (message.messageKey) {
            new DetachedCriteria<SendAttempt>(SendAttempt).build {
                eq('messageKey', message.messageKey)
            }.deleteAll()
        }
        message.delete(flush: flush)
    }

    @Transactional
    void deleteAttachments(AsyncMailMessage message, boolean flush) {
        message.attachments.clear()
        message.save(flush: flush)
    }

    @ReadOnly
    AsyncMailMessage getMessage(long id) {
        AsyncMailMessage.get(id)
    }

    @ReadOnly
    List<AsyncMailMessage> list(Map params) {
        AsyncMailMessage.list(params)
    }

    @ReadOnly
    List<Long> findSendableMessageIds() {
        new DetachedCriteria(AsyncMailMessage).build {
            def now = new Date()
            lt('beginDate', now)
            gt('endDate', now)
            or {
                eq('status', MessageStatus.CREATED)
                eq('status', MessageStatus.ATTEMPTED)
            }
            order('priority', 'desc')
            order('endDate', 'asc')
            order('attemptsCount', 'asc')
            order('beginDate', 'asc')
        }.projections {
            if (config.mongo) {
                id()
            } else {
                property('id')
            }
        }.list(max: config.messagesAtOnce) as List<Long>
    }

    @Transactional
    void updateExpiredMessages() {
        int count = 0
        if (config.mongo) {
            new DetachedCriteria<AsyncMailMessage>(AsyncMailMessage).build {
                lt('endDate', new Date())
                or {
                    eq('status', MessageStatus.CREATED)
                    eq('status', MessageStatus.ATTEMPTED)
                }
            }.list().each {
                it.status = MessageStatus.EXPIRED
                it.save(flush: true)
                count++
            }
        } else {
            count = AsyncMailMessage.executeUpdate(
                    'UPDATE AsyncMailMessage amm SET amm.status=:es WHERE amm.endDate<:date AND (amm.status=:cs or amm.status=:as)',
                    [
                            'es': MessageStatus.EXPIRED,
                            'date': new Date(),
                            'cs': MessageStatus.CREATED,
                            'as': MessageStatus.ATTEMPTED
                    ]
            )
        }
        log.trace('{} expired messages were updated.', count)
    }

    @Transactional
    void flush() {
        AsyncMailMessage.withSession { Session session ->
            session.flush()
        }
    }
}