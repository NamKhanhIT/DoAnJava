<%@ tag pageEncoding="UTF-8" body-content="empty" %>
<%@ attribute name="st" required="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<span class="stp st-<c:out value='${st}'/>"><c:out value="${requestScope.statuses[st]}" default="${st}"/></span>
