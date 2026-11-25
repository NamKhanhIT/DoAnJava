<%@ tag pageEncoding="UTF-8" body-content="empty" %>
<%@ attribute name="row" required="true" type="java.util.Map" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="ui" uri="urn:doan:ui" %>
<c:choose>
<c:when test="${row.dueState eq 'closed'}"><span class="due"><svg class="ic"><use href="#i-check"/></svg><c:out value="${ui:dt(row.due)}"/></span></c:when>
<c:when test="${row.dueState eq 'none'}"><span class="due due-none"><svg class="ic"><use href="#i-alert"/></svg>Cần xác nhận hạn</span></c:when>
<c:otherwise><span class="due due-${row.dueState}" title="Hạn <c:out value='${ui:dt(row.due)}'/>"><svg class="ic"><use href="#i-clock"/></svg><c:out value="${row.dueLabel}"/><span class="sr-only"> · hạn <c:out value="${ui:dt(row.due)}"/></span></span></c:otherwise>
</c:choose>
