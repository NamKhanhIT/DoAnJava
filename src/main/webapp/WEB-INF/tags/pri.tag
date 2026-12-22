<%@ tag pageEncoding="UTF-8" body-content="empty" %>
<%@ attribute name="pr" required="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<span class="uu uu-<c:out value='${pr}'/>"><span class="sr-only">Ưu tiên </span><c:out value="${requestScope.priorities[pr]}"/></span>