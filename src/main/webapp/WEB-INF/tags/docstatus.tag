<%@ tag pageEncoding="UTF-8" body-content="empty" %>
<%@ attribute name="status" required="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:choose>
<c:when test="${fn:startsWith(status, 'Đã giao') or fn:startsWith(status, 'Đã xử lý') or fn:startsWith(status, 'Đã ban hành')}"><c:set var="tone" value="st-done"/></c:when>
<c:when test="${status eq 'Đang xử lý' or status eq 'Đã duyệt nội dung' or fn:startsWith(status, 'Đã ký')}"><c:set var="tone" value="st-doing"/></c:when>
<c:when test="${fn:startsWith(status, 'Chờ')}"><c:set var="tone" value="st-review"/></c:when>
<c:otherwise><c:set var="tone" value="st-todo"/></c:otherwise>
</c:choose>
<span class="stp ${tone}"><c:out value="${status}"/></span>
