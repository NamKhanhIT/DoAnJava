<%@ include file="parts/header.jspf" %>
<c:if test="${empty account}"><div class="standalone"></c:if>
<section class="err-card">
    <p class="eyebrow">Mã lỗi HTTP <c:out value="${status}"/></p>
    <h1><c:out value="${errorMessage}"/></h1>
    <p class="muted"><c:choose>
        <c:when test="${status eq 409}">Dữ liệu vừa được người khác cập nhật hoặc thao tác không còn phù hợp với trạng thái hiện tại. Hãy tải lại trang để xem bản mới nhất.</c:when>
        <c:when test="${status eq 403}">Tài khoản của bạn chưa có quyền thực hiện thao tác này trong phạm vi hiện tại.</c:when>
        <c:when test="${status eq 404}">Hồ sơ không tồn tại hoặc nằm ngoài phạm vi bạn được xem.</c:when>
        <c:otherwise>Trở về màn hình cần dùng để tải lại dữ liệu trước khi thử lại.</c:otherwise>
    </c:choose></p>
    <div class="actions"><a class="btn btn-p" href="<c:url value='/'/>">Về tổng quan</a>
        <c:if test="${not empty header.referer}"><a class="btn" href="<c:out value='${header.referer}'/>">Quay lại trang trước</a></c:if></div>
</section>
<c:if test="${empty account}"></div></c:if>
<%@ include file="parts/footer.jspf" %>
