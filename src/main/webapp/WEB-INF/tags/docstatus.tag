<%@ tag pageEncoding="UTF-8" body-content="empty" %>
<%@ attribute name="status" required="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:choose>
<c:when test="${fn:startsWith(status, 'Đã giao') or fn:startsWith(status, 'Đã xử lý') or fn:startsWith(status, 'Đã ban hành') or status eq 'Đã kết thúc'}"><c:set var="tone" value="done"/></c:when>
<c:when test="${status eq 'Đang xử lý' or status eq 'Đã duyệt nội dung' or fn:startsWith(status, 'Đã ký')}"><c:set var="tone" value="doing"/></c:when>
<c:when test="${fn:startsWith(status, 'Chờ')}"><c:set var="tone" value="review"/></c:when>
<c:otherwise><c:set var="tone" value="todo"/></c:otherwise>
</c:choose>
<span class="stp st-${tone}"><t:glyph st="${tone}"/><c:out value="${status}"/></span>
