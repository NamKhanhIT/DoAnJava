<%@ tag pageEncoding="UTF-8" body-content="empty" %>
<%-- Nhãn trạng thái công việc: hình tròn kèm chữ. late = true thì nền và viền đỏ. --%>
<%@ attribute name="st" required="true" %>
<%@ attribute name="late" type="java.lang.Boolean" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<span class="stp ${late and st ne 'done' ? 'st-bad' : 'st-'}${late and st ne 'done' ? '' : st}"><t:glyph st="${st}" late="${late}"/><c:out value="${requestScope.statuses[st]}" default="${st}"/></span>
