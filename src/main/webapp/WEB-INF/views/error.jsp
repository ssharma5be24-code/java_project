<%@ page contentType="text/html;charset=UTF-8" isErrorPage="true" %>
<%-- Shown for 404/500 (web.xml) and by BaseServlet.showError. Never displays stack traces. --%>
<c:set var="code" value="${requestScope['jakarta.servlet.error.status_code']}" />
<c:if test="${empty errorTitle}">
    <c:choose>
        <c:when test="${code == 404}"><c:set var="errorTitle" value="Page not found" /><c:set var="errorMessage" value="The page you requested does not exist." /></c:when>
        <c:when test="${code == 405}"><c:set var="errorTitle" value="Action not allowed" /><c:set var="errorMessage" value="This address cannot be used that way. Please use the menu." /></c:when>
        <c:otherwise><c:set var="errorTitle" value="Something went wrong" /><c:set var="errorMessage" value="An unexpected error occurred. Please try again." /></c:otherwise>
    </c:choose>
</c:if>
<c:set var="pageTitle" value="${errorTitle}" />
<%@ include file="common/header.jspf" %>

<div class="card-x mx-auto" style="max-width:560px" id="errorCard">
    <div class="empty-state">
        <i class="bi bi-exclamation-octagon text-danger"></i>
        <h2 class="h4 text-dark"><c:out value="${errorTitle}" /></h2>
        <p class="mb-4"><c:out value="${errorMessage}" /></p>
        <a class="btn btn-primary" href="${ctx}/dashboard"><i class="bi bi-grid-1x2 me-1"></i>Back to dashboard</a>
    </div>
</div>

<%@ include file="common/footer.jspf" %>
