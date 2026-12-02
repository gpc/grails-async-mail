<nav aria-label="breadcrumb" class="mb-3">
    <ol class="breadcrumb small mb-0">
        <li class="breadcrumb-item ${currentCode == 'asyncMailUI.page.delivery' ? 'active text-body' : ''}">
            <g:if test="${currentCode == 'asyncMailUI.page.delivery'}">
                <span class="fw-semibold" aria-current="page"><g:message code="asyncMailUI.page.delivery" default="Delivery Log"/></span>
            </g:if>
            <g:else>
                <g:link namespace="async-mail-ui" controller="mail" action="index"><g:message code="asyncMailUI.page.delivery" default="Delivery Log"/></g:link>
            </g:else>
        </li>
        <g:if test="${currentCode != 'asyncMailUI.page.delivery'}">
            <li class="breadcrumb-item active text-body" aria-current="page">
                <span class="fw-semibold">
                    <g:message code="${currentCode}" default="${currentDefault}"/>
                    <g:if test="${currentSuffix}">: ${currentSuffix}</g:if>
                </span>
            </li>
        </g:if>
    </ol>
</nav>
