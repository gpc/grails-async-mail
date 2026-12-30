<%@page import="grails.plugin.asyncmail.enums.MessageStatus; grails.plugin.asyncmail.ui.Pagination"%>
<html>
<head>
    <meta name="layout" content="async-mail-ui/main"/>
    <title><g:message code="asyncMailUI.page.delivery" default="Delivery Log"/></title>
</head>
<body>
<g:render template="/async-mail-ui/mail/breadcrumbs" model="[currentCode: 'asyncMailUI.page.delivery', currentDefault: 'Delivery Log']"/>
<div class="mb-4">
    <div class="d-flex flex-wrap gap-2 mt-3">
        <g:form controller="mail" action="index" method="get" class="d-flex gap-2">
            <g:if test="${params.sort}"><input type="hidden" name="sort" value="${params.sort.encodeAsHTML()}"/></g:if>
            <g:if test="${params.order}"><input type="hidden" name="order" value="${params.order.encodeAsHTML()}"/></g:if>
            <g:if test="${params.max}"><input type="hidden" name="max" value="${params.max.toString().encodeAsHTML()}"/></g:if>
            <label for="status" class="visually-hidden"><g:message code="asyncMailUI.filter.status" default="Filter by status"/></label>
            <select id="status" name="status" class="form-select" onchange="this.form.submit()">
                <option value="" ${!params.status ? 'selected' : ''}><g:message code="asyncMailUI.filter.all" default="All statuses"/></option>
                <g:each in="${MessageStatus.values()}" var="st">
                    <option value="${st.name()}" ${(params.status == st.name()) ? 'selected' : ''}>${st.name()}</option>
                </g:each>
            </select>
            <noscript><button type="submit" class="btn btn-outline-secondary"><g:message code="asyncMailUI.filter.submit" default="Filter"/></button></noscript>
        </g:form>
    </div>
</div>

<g:render template="flashMessage"/>

<div class="card">
    <div class="table-responsive">
        <table class="table table-striped table-hover align-middle mb-0">
            <thead>
            <tr>
                <g:sortableColumn property="id" title="${g.message(code: 'asyncMailUI.table.id', default: 'Id')}" params="${params.findAll { k, v -> k != 'offset' }}"/>
                <g:sortableColumn property="subject" title="${g.message(code: 'asyncMailUI.table.subject', default: 'Subject')}" params="${params.findAll { k, v -> k != 'offset' }}"/>
                <th scope="col"><g:message code="asyncMailUI.table.to" default="To"/></th>
                <g:sortableColumn property="createDate" title="${g.message(code: 'asyncMailUI.table.created', default: 'Created')}" params="${params.findAll { k, v -> k != 'offset' }}"/>
                <g:sortableColumn property="status" title="${g.message(code: 'asyncMailUI.table.status', default: 'Status')}" params="${params.findAll { k, v -> k != 'offset' }}"/>
                <th scope="col"><g:message code="asyncMailUI.table.actions" default="Actions"/></th>
            </tr>
            </thead>
            <tbody>
            <g:if test="${!resultList || resultList.isEmpty()}">
                <tr>
                    <td class="text-center text-body-secondary py-4" colspan="6">
                        <g:if test="${params.status}">
                            <g:message code="asyncMailUI.empty.filtered" args="${[params.status]}" default="No messages found with status {0}."/>
                            <g:link controller="mail" action="index" params="${params.findAll { k, v -> !['status','offset'].contains(k) }}"><g:message code="asyncMailUI.empty.clearFilter" default="Clear filter"/></g:link>
                        </g:if>
                        <g:else><g:message code="asyncMailUI.empty.none" default="No messages found"/></g:else>
                    </td>
                </tr>
            </g:if>
            <g:else>
                <g:each in="${resultList}" var="message">
                    <tr>
                        <td>${message.id}</td>
                        <td class="text-truncate" style="max-width: 22rem">
                            <g:link action="show" id="${message.id}">${fieldValue(bean: message, field: 'subject')}</g:link>
                        </td>
                        <td><g:render template="listAddr" bean="${message.to}"/></td>
                        <td class="text-nowrap"><asyncMailUI:humanizeDate date="${message.createDate}"/></td>
                        <td><span class="badge ${message.status?.toString() == 'SENT' ? 'text-bg-success' : 'text-bg-secondary'}">${fieldValue(bean: message, field: 'status')}</span></td>
                        <td class="text-nowrap">
                            <g:link class="btn btn-sm btn-outline-primary" action="show" id="${message.id}"><g:message code="asyncMailUI.action.show" default="View"/></g:link>
                            <g:if test="${message.abortable}">
                                <g:link class="btn btn-sm btn-outline-secondary" action="edit" id="${message.id}"><g:message code="asyncMailUI.action.edit" default="Edit"/></g:link>
                                <g:form action="abort" method="post" class="d-inline">
                                    <g:hiddenField name="id" value="${message.id}"/>
                                    <button type="submit" class="btn btn-sm btn-outline-warning" onclick="return confirm('${g.message(code: 'asyncMailUI.confirm.action', default: 'Are you sure?')}');"><g:message code="asyncMailUI.action.abort" default="Abort"/></button>
                                </g:form>
                            </g:if>
                            <g:form action="delete" method="post" class="d-inline">
                                <g:hiddenField name="id" value="${message.id}"/>
                                <button type="submit" class="btn btn-sm btn-outline-danger" onclick="return confirm('${g.message(code: 'asyncMailUI.confirm.action', default: 'Are you sure?')}');"><g:message code="asyncMailUI.action.delete" default="Delete"/></button>
                            </g:form>
                        </td>
                    </tr>
                </g:each>
            </g:else>
            </tbody>
        </table>
    </div>
    <div class="card-footer">
        <g:set var="pageMax" value="${params.int('max') ?: 10}"/>
        <g:set var="pageOffset" value="${params.int('offset') ?: 0}"/>
        <g:set var="pageCount" value="${(resultList.totalCount + pageMax - 1).intdiv(pageMax)}"/>
        <g:set var="currentPage" value="${pageOffset.intdiv(pageMax) + 1}"/>
        <g:set var="paginationParams" value="${params.findAll { k, v -> k != 'offset' }}"/>
        <g:if test="${pageCount > 1}">
            <nav aria-label="${g.message(code: 'asyncMailUI.pagination.label', default: 'Delivery log pages')}">
                <ul class="pagination pagination-sm justify-content-center mb-0">
                    <li class="page-item ${currentPage == 1 ? 'disabled' : ''}">
                        <g:if test="${currentPage == 1}">
                            <span class="page-link"><g:message code="asyncMailUI.pagination.previous" default="Previous"/></span>
                        </g:if>
                        <g:else>
                            <g:link class="page-link" action="index"
                                    params="${paginationParams + [offset: (pageOffset - pageMax)]}">
                                <g:message code="asyncMailUI.pagination.previous" default="Previous"/>
                            </g:link>
                        </g:else>
                    </li>
                    <%-- The first and the last page and the pages around the current one, with an ellipsis for each gap --%>
                    <g:each in="${Pagination.pageNumbers(currentPage, pageCount)}" var="pageNumber">
                        <li class="page-item ${pageNumber == currentPage ? 'active' : pageNumber == null ? 'disabled' : ''}">
                            <g:if test="${pageNumber == null}">
                                <span class="page-link">&hellip;</span>
                            </g:if>
                            <g:elseif test="${pageNumber == currentPage}">
                                <span class="page-link" aria-current="page">${pageNumber}</span>
                            </g:elseif>
                            <g:else>
                                <g:link class="page-link" action="index"
                                        params="${paginationParams + [offset: ((pageNumber - 1) * pageMax)]}">
                                    ${pageNumber}
                                </g:link>
                            </g:else>
                        </li>
                    </g:each>
                    <li class="page-item ${currentPage == pageCount ? 'disabled' : ''}">
                        <g:if test="${currentPage == pageCount}">
                            <span class="page-link"><g:message code="asyncMailUI.pagination.next" default="Next"/></span>
                        </g:if>
                        <g:else>
                            <g:link class="page-link" action="index"
                                    params="${paginationParams + [offset: (pageOffset + pageMax)]}">
                                <g:message code="asyncMailUI.pagination.next" default="Next"/>
                            </g:link>
                        </g:else>
                    </li>
                </ul>
            </nav>
        </g:if>
    </div>
</div>
</body>
</html>
