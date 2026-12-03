<html>
<head>
    <title><g:message code="asyncMailUI.page.show" default="Delivery Details"/></title>
    <meta name="layout" content="async-mail-ui/main"/>
</head>
<body>
<g:render template="/async-mail-ui/mail/breadcrumbs" model="[currentCode: 'asyncMailUI.page.show', currentDefault: 'Delivery Details', currentSuffix: message.id]"/>

<g:render template="flashMessage"/>

<div class="card mb-4">
    <div class="card-body d-flex flex-wrap gap-3 justify-content-between align-items-center">
        <div>
            <div class="d-flex align-items-center gap-2">
                <span class="text-body-secondary small"><g:message code="asyncMailUI.field.status" default="Status"/></span>
                <span class="badge ${message.status?.toString() == 'SENT' ? 'text-bg-success' : 'text-bg-secondary'}">${message.status.encodeAsHTML()}</span>
            </div>
        </div>
        <g:form class="d-flex gap-2">
            <input type="hidden" name="id" value="${message?.id}"/>
            <g:if test="${message.abortable}">
                <g:formActionSubmit class="btn btn-sm btn-primary" action="edit" value="${g.message(code: 'asyncMailUI.action.edit', default: 'Edit')}"/>
                <g:formActionSubmit class="btn btn-sm btn-warning" onclick="return confirm('${g.message(code: 'asyncMailUI.confirm.action', default: 'Are you sure?')}');" action="abort" value="${g.message(code: 'asyncMailUI.action.abort', default: 'Abort')}"/>
            </g:if>
            <g:formActionSubmit class="btn btn-sm btn-danger" onclick="return confirm('${g.message(code: 'asyncMailUI.confirm.action', default: 'Are you sure?')}');" action="delete" value="${g.message(code: 'asyncMailUI.action.delete', default: 'Delete')}"/>
        </g:form>
    </div>
</div>

<div class="row g-4 mb-4">
    <div class="col-lg-6">
        <div class="card h-100">
            <div class="card-header">
                <h2 class="h6 mb-0"><g:message code="asyncMailUI.section.recipients" default="Recipients"/></h2>
            </div>
            <div class="card-body">
                <dl class="row mb-0">
                    <dt class="col-sm-4"><g:message code="asyncMailUI.field.from" default="From"/></dt>
                    <dd class="col-sm-8">
                        <g:if test="${message.from}"><a href="mailto:${message.from.encodeAsURL()}">${message.from.encodeAsHTML()}</a></g:if>
                        <g:else><span class="text-body-secondary">-</span></g:else>
                    </dd>
                    <dt class="col-sm-4"><g:message code="asyncMailUI.table.to" default="To"/></dt>
                    <dd class="col-sm-8"><g:render template="listAddr" bean="${message.to}"/></dd>
                    <dt class="col-sm-4"><g:message code="asyncMailUI.field.cc" default="Cc"/></dt>
                    <dd class="col-sm-8"><g:render template="listAddr" bean="${message.cc}"/></dd>
                    <dt class="col-sm-4"><g:message code="asyncMailUI.field.bcc" default="Bcc"/></dt>
                    <dd class="col-sm-8"><g:render template="listAddr" bean="${message.bcc}"/></dd>
                    <dt class="col-sm-4"><g:message code="asyncMailUI.field.replyTo" default="Reply to"/></dt>
                    <dd class="col-sm-8">
                        <g:if test="${message.replyTo}">
                            <a href="mailto:${message.replyTo.encodeAsURL()}">${message.replyTo.encodeAsHTML()}</a>
                        </g:if>
                        <g:else>-</g:else>
                    </dd>
                </dl>
            </div>
        </div>
    </div>
    <div class="col-lg-6">
        <div class="card h-100">
            <div class="card-header">
                <h2 class="h6 mb-0"><g:message code="asyncMailUI.section.delivery" default="Delivery status"/></h2>
            </div>
            <div class="card-body">
                <dl class="row mb-0">
                    <dt class="col-sm-6"><g:message code="asyncMailUI.field.created" default="Create date"/></dt>
                    <dd class="col-sm-6"><asyncMailUI:humanizeDate date="${message.createDate}"/></dd>
                    <dt class="col-sm-6"><g:message code="asyncMailUI.field.lastAttempt" default="Last attempt date"/></dt>
                    <dd class="col-sm-6"><asyncMailUI:humanizeDate date="${message.lastAttemptDate}"/></dd>
                    <dt class="col-sm-6"><g:message code="asyncMailUI.field.sent" default="Sent date"/></dt>
                    <dd class="col-sm-6"><asyncMailUI:humanizeDate date="${message.sentDate}"/></dd>
                    <dt class="col-sm-6"><g:message code="asyncMailUI.field.attempts" default="Attempts count"/></dt>
                    <dd class="col-sm-6"><span class="badge text-bg-secondary">${fieldValue(bean: message, field: 'attemptsCount')}</span></dd>
                    <dt class="col-sm-6"><g:message code="asyncMailUI.field.maxAttempts" default="Max attempts count"/></dt>
                    <dd class="col-sm-6"><span class="badge text-bg-secondary">${message.maxAttemptsCount == 0 ? g.message(code: 'asyncMailUI.field.infinite', default: 'INFINITE') : fieldValue(bean: message, field: 'maxAttemptsCount')}</span></dd>
                    <dt class="col-sm-6"><g:message code="asyncMailUI.field.priority" default="Priority"/></dt>
                    <dd class="col-sm-6"><span class="badge text-bg-secondary"><g:formatNumber number="${message.priority}" format="#,#0"/></span></dd>
                </dl>
            </div>
        </div>
    </div>
</div>

<div class="card mb-4">
    <div class="card-header">
        <h2 class="h6 mb-0"><g:message code="asyncMailUI.section.content" default="Message content"/></h2>
    </div>
    <div class="card-body">
        <dl class="row mb-0">
            <dt class="col-sm-2"><g:message code="asyncMailUI.table.subject" default="Subject"/></dt>
            <dd class="col-sm-10">${message.subject?.encodeAsHTML()}</dd>
            <dt class="col-sm-2"><g:message code="asyncMailUI.field.message" default="Message"/></dt>
            <dd class="col-sm-10"><div class="border rounded p-3 bg-body-tertiary text-break">${message.text?.encodeAsHTML()}</div></dd>
            <dt class="col-sm-2"><g:message code="asyncMailUI.field.html" default="HTML"/></dt>
            <dd class="col-sm-10">${fieldValue(bean: message, field: 'html')}</dd>
            <dt class="col-sm-2"><g:message code="asyncMailUI.field.attachments" default="Attachments"/></dt>
            <dd class="col-sm-10">
                <g:if test="${message.attachments}">
                    <g:each var="attachment" in="${message.attachments}" status="status">
                        <g:if test="${status > 0}">, </g:if>${attachment.attachmentName?.encodeAsHTML()}
                    </g:each>
                </g:if>
                <g:else><span class="text-body-secondary">-</span></g:else>
            </dd>
            <dt class="col-sm-2"><g:message code="asyncMailUI.field.headers" default="Headers"/></dt>
            <dd class="col-sm-10">
                <g:if test="${message.headers}">
                    <g:each var="entry" in="${message.headers}" status="status">
                        <g:if test="${status > 0}"><br/></g:if>
                        <code>${entry.key?.encodeAsHTML()}</code>: ${entry.value?.encodeAsHTML()}
                    </g:each>
                </g:if>
                <g:else><span class="text-body-secondary">-</span></g:else>
            </dd>
        </dl>
    </div>
</div>

<div class="card">
    <div class="card-header d-flex justify-content-between align-items-center">
        <h2 class="h6 mb-0"><g:message code="asyncMailUI.attempts.title" default="Send attempts"/></h2>
        <span class="badge text-bg-secondary">${sendAttempts?.size() ?: 0}</span>
    </div>
    <g:if test="${sendAttempts}">
        <div class="table-responsive">
            <table class="table table-striped table-hover align-middle mb-0">
                <thead>
                <tr>
                    <th scope="col"><g:message code="asyncMailUI.field.attempts" default="Attempt"/></th>
                    <th scope="col"><g:message code="asyncMailUI.table.created" default="Created"/></th>
                    <th scope="col"><g:message code="asyncMailUI.field.transportSession" default="Transport session"/></th>
                    <th scope="col"><g:message code="asyncMailUI.field.smtpTranscript" default="SMTP transcript"/></th>
                </tr>
                </thead>
                <tbody>
                <g:each in="${sendAttempts}" var="attempt">
                    <tr>
                        <td>${attempt.attemptNo}</td>
                        <td><asyncMailUI:humanizeDate date="${attempt.dateCreated}"/></td>
                        <td><code>${attempt.transportSessionId?.encodeAsHTML() ?: '-'}</code></td>
                        <td>
                            <g:if test="${attempt.smtpTranscript}">
                                <details>
                                    <summary class="link-primary"><g:message code="asyncMailUI.attempts.view" default="View transcript"/></summary>
                                    <pre class="smtp-transcript mt-2">${attempt.smtpTranscript.encodeAsHTML()}</pre>
                                </details>
                            </g:if>
                            <g:else>-</g:else>
                        </td>
                    </tr>
                </g:each>
                </tbody>
            </table>
        </div>
    </g:if>
    <g:else><div class="card-body text-body-secondary"><g:message code="asyncMailUI.attempts.none" default="No send attempts have been recorded."/></div></g:else>
</div>
</body>
</html>
