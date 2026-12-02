package grails.plugin.asyncmail.ui

import groovy.util.logging.Slf4j

import org.springframework.beans.factory.annotation.Autowired

import grails.compiler.GrailsCompileStatic
import grails.plugin.asyncmail.AsyncMailMessage
import grails.plugin.asyncmail.AsyncMailPersistenceService
import grails.plugin.asyncmail.enums.MessageStatus

@Slf4j
@GrailsCompileStatic
class MailController extends PluginController {

    @Autowired
    AsyncMailPersistenceService persistenceService

    static final defaultAction = 'index'
    static final allowedMethods = [update: 'POST', abort: 'POST', delete: 'POST']

    /** The statuses that the edit form can set */
    private static final List<MessageStatus> EDITABLE_STATUSES = [MessageStatus.CREATED, MessageStatus.ABORT]

    private static final List<String> SORTABLE_PROPERTIES = [
            'id',
            'subject',
            'createDate',
            'sentDate',
            'status',
            'priority'
    ]

    /**
     * List messages.
     */
    def index() {
        params.max = Math.min(params.int('max') ?: 10, 100)
        params.sort = params.sort in SORTABLE_PROPERTIES ? params.sort : 'createDate'
        params.order = params.order in ['asc', 'desc'] ? params.order : 'desc'

        MessageStatus statusFilter = null
        if (params.status) {
            try {
                statusFilter = MessageStatus.valueOf(params.status.toString())
            } catch (IllegalArgumentException ignored) {
                // ignore invalid status values
            }
        }

        List<AsyncMailMessage> resultList
        if (statusFilter) {
            // Use criteria so we can filter + still paginate/sort.
            resultList = AsyncMailMessage.createCriteria().list(params) {
                eq('status', statusFilter)
            } as List<AsyncMailMessage>
        } else {
            resultList = persistenceService.list(params)
        }

        render(
                view: view('index'),
                model: [
                        resultList: resultList,
                        statusFilter: statusFilter
                ]
        )
    }

    /**
     * Show message data.
     */
    def show() {
        withMessage { AsyncMailMessage message ->
            render(
                    view: view('show'),
                    model: [
                            message: message,
                            sendAttempts: message.sendAttempts
                    ]
            )
        }
    }

    /**
     * Edit message data.
     */
    def edit() {
        withQueuedMessage { AsyncMailMessage message ->
            render(
                    view: view('edit'),
                    model: [message: message]
            )
        }
    }

    /**
     * Update message.
     */
    def update() {
        withQueuedMessage { AsyncMailMessage message ->
            bindData(
                    message,
                    params,
                    [include:
                             [
                                     'status',
                                     'beginDate',
                                     'endDate',
                                     'maxAttemptsCount',
                                     'attemptInterval',
                                     'priority',
                                     'markDelete'
                             ]
                    ]
            )
            if (!(message.status in EDITABLE_STATUSES)) {
                message.errors.rejectValue(
                        'status',
                        'asyncMailUI.status.notEditable',
                        [message.status].toArray(),
                        'The status can not be set to {0}.'
                )
            }
            message.attemptsCount = 0
            if (!message.hasErrors() && persistenceService.save(message, true, false)) {
                flash.message = i18n(
                        code: 'asyncMailUI.flash.updated',
                        args: [message.id],
                        default: 'The message with id [{0}] was updated.'
                )
                redirect(action: 'show', id: message.id)
            } else {
                render(
                        view: view('edit'),
                        model: [message: message]
                )
            }
        }
    }

    /**
     * Abort message sending.
     */
    def abort() {
        withMessage { AsyncMailMessage message ->
            if (message.abortable) {
                message.status = MessageStatus.ABORT
                if (persistenceService.save(message, true, true)) {
                    flash.message = i18n(
                            code: 'asyncMailUI.flash.aborted',
                            args: [message.id],
                            default: 'The message with id [{0}] was aborted.'
                    )
                } else {
                    flash.message = i18n(
                            code: 'asyncMailUI.flash.abortFailed',
                            args: [message.id],
                            default: "Can't abort the message with id [{0}]."
                    )
                    flash.error = true
                }
            } else {
                flash.message = i18n(
                        code: 'asyncMailUI.flash.abortInvalid',
                        args: [message.id, message.status],
                        default: "Can't abort the message with id [{0}] and the status {1}."
                )
                flash.error = true
            }
            redirect(action: 'index')
        }
    }

    /**
     * Delete message.
     */
    def delete() {
        withMessage { AsyncMailMessage message ->
            try {
                persistenceService.delete(message, true)
                flash.message = i18n(
                        code: 'asyncMailUI.flash.deleted',
                        args: [message.id],
                        default: 'The message with id [{0}] was deleted.'
                )
                redirect(action: 'index')
            } catch (Exception e) {
                final errorMessage = i18n(
                        code: 'asyncMailUI.flash.deleteFailed',
                        args: [message.id],
                        default: "Can't delete the message with id [{0}]."
                )
                log.error(errorMessage, e)
                flash.message = errorMessage
                flash.error = true
                redirect(action: 'show', id: message.id)
            }
        }
    }

    /**
     * Only queued messages can be edited, so that messages that were sent,
     * failed or expired are not queued again by accident.
     */
    private withQueuedMessage(Closure cl) {
        withMessage { AsyncMailMessage message ->
            if (message.abortable) {
                return cl(message)
            }
            flash.message = i18n(
                    code: 'asyncMailUI.flash.notEditable',
                    args: [message.id, message.status],
                    default: 'Only queued messages can be edited. The message with id [{0}] has the status {1}.'
            )
            flash.error = true
            redirect(action: 'show', id: message.id)
        }
    }

    private withMessage(Closure cl) {
        final id = params.long('id')
        final message = id ? persistenceService.getMessage(params.long('id')) : null
        if (message) {
            return cl(message)
        }
        flash.message = i18n(
                code: 'asyncMailUI.flash.notFound',
                args: [params.id],
                default: 'The message with id [{0}] was not found.'
        )
        flash.error = true
        redirect(action: 'index')
    }
}
