<%@ page contentType="text/html;charset=UTF-8" %>
<g:if test="${flash.message}">
    <div class="alert ${flash.error ? 'alert-danger' : 'alert-success'} alert-dismissible fade show" role="alert">
        ${flash.message}
        <button type="button" class="btn-close" data-bs-dismiss="alert"
                aria-label="${message(code: 'default.button.close.label', default: 'Close')}"></button>
    </div>
</g:if>
