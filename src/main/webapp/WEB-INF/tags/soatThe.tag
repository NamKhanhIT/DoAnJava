<%@ tag pageEncoding="UTF-8" body-content="empty" %>
<%-- Danh sách soát thể thức trước khi trình ký --%>
<%@ attribute name="ds" required="true" type="java.util.List" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="thieu" value="0"/><c:forEach var="k" items="${ds}"><c:if test="${not k.dat()}"><c:set var="thieu" value="${thieu + 1}"/></c:if></c:forEach>
<div data-soat>
    <p class="${thieu gt 0 ? '' : 'muted'}">${thieu gt 0 ? 'Còn ' : 'Đã đủ thể thức, có thể trình duyệt.'}<c:if test="${thieu gt 0}"><b class="do">${thieu} chỗ cần xem lại</b></c:if></p>
    <ul class="soat"><c:forEach var="k" items="${ds}"><li class="${k.dat() ? 'dat' : ''}"><svg class="ic" aria-hidden="true"><use href="#${k.dat() ? 'i-check' : 'i-alert'}"/></svg>
        <span><b><c:out value="${k.ten()}"/></b><c:if test="${not k.dat()}"><small><c:out value="${k.ghiChu()}"/></small></c:if></span></li></c:forEach></ul>
</div>
