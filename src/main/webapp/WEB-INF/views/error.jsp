<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Chưa mở được trang" scope="request"/>
<%@ include file="parts/header.jspf" %>
<%-- Lỗi do máy chủ chuyển tới (404, 500) chưa có status, errorMessage: lấy mã từ thuộc tính lỗi của Servlet. --%>
<c:if test="${empty status}"><c:set var="status" value="${requestScope['jakarta.servlet.error.status_code']}"/></c:if>
<c:if test="${empty errorMessage}"><c:set var="errorMessage" value="${status eq 404 ? 'Không tìm thấy trang này.' : 'Trang đang gặp lỗi, chưa xử lý được yêu cầu.'}"/></c:if>
<%-- Trang lỗi thường không có menu nên dùng nền làng quê; lỗi giữa trang làm việc thì là một thẻ trong khung. --%>
<c:choose><c:when test="${empty menu}"><%@ include file="parts/lang-dau.jspf" %></c:when><c:otherwise><section class="err-card"></c:otherwise></c:choose>
<h1><c:out value="${errorMessage}"/></h1>
<p class="mo-dau"><c:choose>
  <c:when test="${status eq 409}">Dữ liệu vừa được người khác cập nhật hoặc trạng thái đã đổi. Hãy tải lại trang để xem bản mới nhất.</c:when>
  <c:when test="${status eq 403}">Tài khoản của bạn chưa có quyền làm việc này.</c:when>
  <c:when test="${status eq 404}">Trang hoặc hồ sơ không tồn tại, hoặc nằm ngoài phạm vi bạn được xem.</c:when>
  <c:otherwise>Hãy quay lại trang trước, tải lại rồi thử lần nữa.</c:otherwise>
</c:choose></p>
<a class="btn btn-p to" href="<c:url value='/'/>">Về trang chủ</a>
<p class="giua hint">Mã lỗi <c:out value="${status}"/></p>
<c:choose><c:when test="${empty menu}"><%@ include file="parts/lang-chan.jspf" %></c:when><c:otherwise></section></c:otherwise></c:choose>
<%@ include file="parts/footer.jspf" %>
