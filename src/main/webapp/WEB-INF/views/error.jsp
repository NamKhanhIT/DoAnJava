<%@ include file="parts/header.jspf" %>
<%-- Lỗi do máy chủ chuyển tới (404, 500) chưa có status, errorMessage: lấy mã từ thuộc tính lỗi của Servlet. --%>
<c:if test="${empty status}"><c:set var="status" value="${requestScope['jakarta.servlet.error.status_code']}"/></c:if>
<c:if test="${empty errorMessage}"><c:set var="errorMessage" value="${status eq 404 ? 'Không tìm thấy trang này.' : 'Máy chủ gặp lỗi, chưa xử lý được yêu cầu.'}"/></c:if>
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
    <div class="actions"><a class="btn btn-p" href="<c:url value='/'/>"><c:out value="${empty account ? 'Về trang chủ' : 'Về tổng quan'}"/></a>
        <c:if test="${empty account}"><a class="btn" href="<c:url value='/chinh-sach'/>">Chính sách và Minh bạch</a></c:if>
        <c:set var="refHost" value="${pageContext.request.scheme}://${pageContext.request.serverName}"/>
        <c:if test="${not empty header.referer and (fn:startsWith(header.referer, '/') or fn:startsWith(header.referer, refHost))}">
            <a class="btn" href="<c:out value='${header.referer}'/>">Quay lại trang trước</a></c:if></div>
</section>
<c:if test="${empty account}"></div></c:if>
<%@ include file="parts/footer.jspf" %>
