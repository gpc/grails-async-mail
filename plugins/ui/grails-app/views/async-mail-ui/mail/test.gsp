<html>
<head>
    <title><g:message code="asyncMailUI.page.test" default="Send Test Message"/></title>
    <meta name="layout" content="async-mail-ui/main"/>
</head>
<body>
<g:render template="/async-mail-ui/mail/breadcrumbs" model="[currentCode: 'asyncMailUI.page.test', currentDefault: 'Send Test Message']"/>
<g:render template="/async-mail-ui/mail/flashMessage"/>

<div class="card">
    <div class="card-body">
        <form action="${createLink(namespace: 'async-mail-ui', controller: 'testMessage', action: 'send')}" method="post" id="testMessageForm">
            <div class="mb-3">
                <label for="from" class="form-label"><g:message code="asyncMailUI.form.from" default="From"/></label>
                <div class="input-group">
                    <input type="email" name="from" id="from" class="form-control" value="${defaultFrom?.encodeAsHTML()}"/>
                    <button type="button" class="btn btn-outline-secondary clear-field" data-clear-target="from"
                            aria-label="${g.message(code: 'asyncMailUI.action.clearField', default: 'Clear field')}">&times;</button>
                </div>
            </div>
            <div class="mb-3">
                <label for="to" class="form-label"><g:message code="asyncMailUI.form.to" default="To"/></label>
                <input type="email" name="to" id="to" class="form-control" required placeholder="user@example.com" value="${defaultTo?.encodeAsHTML()}"/>
            </div>
            <div class="mb-3">
                <label for="subject" class="form-label"><g:message code="asyncMailUI.form.subject" default="Subject"/></label>
                <div class="input-group">
                    <input type="text" name="subject" id="subject" class="form-control" value="${defaultSubject?.encodeAsHTML()}"/>
                    <button type="button" class="btn btn-outline-secondary clear-field" data-clear-target="subject"
                            aria-label="${g.message(code: 'asyncMailUI.action.clearField', default: 'Clear field')}">&times;</button>
                </div>
            </div>
            <div class="mb-3">
                <label for="text" class="form-label"><g:message code="asyncMailUI.form.text" default="Text"/></label>
                <textarea name="text" id="text" class="form-control" rows="6">${defaultText?.encodeAsHTML()}</textarea>
            </div>
            <div class="d-flex justify-content-between">
                <button type="button" class="btn btn-outline-secondary" id="clearTestMessageForm"><g:message code="asyncMailUI.action.clear" default="Clear Form"/></button>
                <button type="submit" class="btn btn-primary"><g:message code="asyncMailUI.action.enqueue" default="Add Message to Queue"/></button>
            </div>
        </form>
    </div>
</div>

<script>
(function () {
    var btn = document.getElementById('clearTestMessageForm');
    var form = document.getElementById('testMessageForm');
    if (btn && form) {
        btn.addEventListener('click', function () {
            form.querySelectorAll('input, textarea, select').forEach(function (field) {
                if (field.type !== 'submit' && field.type !== 'button' && field.type !== 'hidden') {
                    field.value = '';
                }
            });
            document.getElementById('to').focus();
        });
    }
    if (form) {
        form.querySelectorAll('.clear-field').forEach(function (clearButton) {
            clearButton.addEventListener('click', function () {
                var field = document.getElementById(clearButton.dataset.clearTarget);
                if (field) {
                    field.value = '';
                    field.focus();
                }
            });
        });
    }
})();
</script>
</body>
</html>
