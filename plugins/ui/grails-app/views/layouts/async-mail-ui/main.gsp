<!doctype html>
<html lang="en">
<head>
    <meta charset="utf-8"/>
    <meta name="viewport" content="width=device-width, initial-scale=1"/>
    <title><g:layoutTitle/></title>
    <asset:link rel="icon" type="image/svg+xml" href="grails-async-mail-ui/favicon.svg"/>
    <asset:stylesheet src="grails-async-mail-ui/bootstrap.css"/>
    <asset:stylesheet src="grails-async-mail-ui/styles.css"/>
    <g:layoutHead/>
</head>
<body>
    <nav class="navbar navbar-expand-lg bg-body-tertiary border-bottom">
        <div class="container">
            <g:link class="navbar-brand fw-semibold" controller="mail" action="index">
                <g:message code="asyncMailUI.title" default="Mail Dashboard"/>
            </g:link>
            <div class="dropdown ms-auto">
                <button class="btn btn-outline-primary dropdown-toggle" type="button" data-bs-toggle="dropdown"
                        aria-expanded="false">
                    <g:message code="asyncMailUI.action.actions" default="Actions"/>
                </button>
                <ul class="dropdown-menu dropdown-menu-end">
                    <li>
                        <g:link namespace="async-mail-ui" controller="testMessage" action="index" class="dropdown-item">
                            <g:message code="asyncMailUI.action.sendTest" default="Send Test Message"/>
                        </g:link>
                    </li>
                </ul>
            </div>
        </div>
    </nav>
    <main class="container py-4">
        <g:layoutBody/>
    </main>
    <asset:javascript src="grails-async-mail-ui/bootstrap.js"/>
</body>
</html>
