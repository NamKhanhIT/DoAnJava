<%@ tag pageEncoding="UTF-8" body-content="empty" %>
<%@ attribute name="pr" required="true" %>
<%@ attribute name="label" type="java.lang.Boolean" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<span class="pri-w" title="Ưu tiên <c:out value='${requestScope.priorities[pr]}'/>"><span class="pri pri-<c:out value='${pr}'/>" aria-hidden="true"><i></i><i></i><i></i></span><span class="${label ? '' : 'sr-only'}"><c:out value="${requestScope.priorities[pr]}"/></span></span>
