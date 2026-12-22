<%@ tag pageEncoding="UTF-8" body-content="empty" %>
<%@ attribute name="model" required="true" type="vn.ubnd.doan.controller.ListPage" %>
<%@ attribute name="placeholder" required="true" %>
<%@ attribute name="minimum" required="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<div class="list-controls">
    <form role="search" aria-label="<c:out value='${placeholder}'/>" method="get" action="<c:url value='${model.path()}'/>">
        <input type="search" name="q" value="<c:out value='${model.query()}'/>" minlength="${minimum}" maxlength="100"
               placeholder="<c:out value='${placeholder}'/>" aria-label="<c:out value='${placeholder}'/>">
        <c:if test="${not empty model.filter()}"><input type="hidden" name="loc" value="<c:out value='${model.filter()}'/>"></c:if>
        <button class="btn btn-p" type="submit">Tìm kiếm</button>
    </form>
    <c:if test="${fn:length(model.tabs()) gt 1 or not empty model.query()}">
    <nav aria-label="Lọc kết quả">
        <c:forEach var="tab" items="${model.tabs()}">
            <c:url var="dest" value="${model.url(tab.key(), 1)}"/>
            <a href="<c:out value='${dest}'/>" aria-current="${model.filter() eq tab.key()}"><c:out value="${tab.label()}"/> <span>${tab.count()}</span></a>
        </c:forEach>
        <c:if test="${not empty model.query() or not empty model.filter()}"><a class="reset-list" href="<c:url value='${model.path()}'/>">Đặt lại</a></c:if>
    </nav></c:if>
</div>
