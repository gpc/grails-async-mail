<%@page import="grails.plugin.asyncmail.enums.MessageStatus"%>
<html>
<head>
    <title><g:message code="asyncMailUI.page.edit" default="Edit Queued Message"/></title>
    <meta name="layout" content="async-mail-ui/main"/>
</head>
<body>
<g:render template="/async-mail-ui/mail/breadcrumbs" model="[currentCode: 'asyncMailUI.page.edit', currentDefault: 'Edit Queued Message']"/>
<div class="mb-4">
    <h1 class="h3 mb-0"><g:message code="asyncMailUI.page.edit" default="Edit Queued Message"/></h1>
</div>

<g:render template="flashMessage"/>

<div class="card">
    <div class="card-body">
        <g:hasErrors bean="${message}">
            <div class="alert alert-danger">
                <g:renderErrors bean="${message}" as="list"/>
            </div>
        </g:hasErrors>

        <g:form method="post">
            <input type="hidden" name="id" value="${message.id}"/>
            <div class="mb-3">
                <label class="form-label"><g:message code="asyncMailUI.form.subject" default="Subject"/></label>
                <input type="text" class="form-control" value="${fieldValue(bean: message, field: 'subject')}" disabled/>
            </div>
            <div class="mb-3">
                <label for="status" class="form-label"><g:message code="asyncMailUI.field.status" default="Status"/></label>
                <g:select from="${[MessageStatus.CREATED, MessageStatus.ABORT]}" value="${message.status}"
                          name="status" id="status" class="form-select ${hasErrors(bean: message, field: 'status', 'is-invalid')}"/>
            </div>
            <div class="row">
                <div class="col-md-6 mb-3">
                    <label for="beginDate" class="form-label"><g:message code="asyncMailUI.field.begin" default="Begin date"/></label>
                    <g:datePicker name="beginDate" value="${message.beginDate}" precision="minute" class="form-control"/>
                </div>
                <div class="col-md-6 mb-3">
                    <label for="endDate" class="form-label"><g:message code="asyncMailUI.field.end" default="End date"/></label>
                    <g:datePicker name="endDate" value="${message.endDate}" precision="minute" class="form-control"/>
                </div>
                <div class="col-md-4 mb-3">
                    <label for="maxAttemptsCount" class="form-label"><g:message code="asyncMailUI.field.maxAttempts" default="Max attempts count"/></label>
                    <input type="number" class="form-control" id="maxAttemptsCount" name="maxAttemptsCount"
                           value="${fieldValue(bean: message, field: 'maxAttemptsCount')}"/>
                </div>
                <div class="col-md-4 mb-3">
                    <label for="attemptInterval" class="form-label"><g:message code="asyncMailUI.field.interval" default="Attempt interval (ms)"/></label>
                    <input type="number" class="form-control" id="attemptInterval" name="attemptInterval"
                           value="${fieldValue(bean: message, field: 'attemptInterval')}"/>
                </div>
                <div class="col-md-4 mb-3">
                    <label for="priority" class="form-label"><g:message code="asyncMailUI.field.priority" default="Priority"/></label>
                    <input type="number" class="form-control" id="priority" name="priority"
                           value="${fieldValue(bean: message, field: 'priority')}"/>
                </div>
            </div>
            <div class="form-check mb-4">
                <g:checkBox name="markDelete" checked="${message.markDelete}" class="form-check-input"/>
                <label class="form-check-label" for="markDelete"><g:message code="asyncMailUI.field.deleteAfterSent" default="Delete after sent"/></label>
            </div>
            <div class="d-flex gap-2 justify-content-end">
                <g:formActionSubmit class="btn btn-primary" action="update" value="${g.message(code: 'asyncMailUI.action.update', default: 'Update')}"/>
                <g:if test="${message.abortable}">
                    <g:formActionSubmit class="btn btn-warning" action="abort" onclick="return confirm('${g.message(code: 'asyncMailUI.confirm.action', default: 'Are you sure?')}');" value="${g.message(code: 'asyncMailUI.action.abort', default: 'Abort')}"/>
                </g:if>
                <g:formActionSubmit class="btn btn-danger" onclick="return confirm('${g.message(code: 'asyncMailUI.confirm.action', default: 'Are you sure?')}');" action="delete" value="${g.message(code: 'asyncMailUI.action.delete', default: 'Delete')}"/>
            </div>
        </g:form>
    </div>
</div>
</body>
</html>
