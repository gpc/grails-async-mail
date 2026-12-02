<%@ page contentType="text/html;charset=UTF-8" %>
<g:if test="${it}">
    <g:each in="${it}" var="addr" status="j">
        <g:if test="${j > 0}">, </g:if><a href="mailto:${addr.encodeAsURL()}">${addr.encodeAsHTML()}</a>
    </g:each>
</g:if>
<g:else><span class="text-body-secondary">-</span></g:else>
