<%@ include file="parts/header.jspf" %>
<div class="phead">
    <div class="phead-t"><h1><c:out value="${me.name}"/></h1>
        <p class="psub"><c:out value="${me.title}"/>, <c:out value="${departments[me.dept]}"/></p></div>
</div>

<div class="grid-2">
<div class="col">
<section class="card" aria-labelledby="ed-h">
    <div class="card-h"><h2 id="ed-h">Thông tin cá nhân</h2></div>
    <form class="card-b form" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
        <input type="hidden" name="action" value="saveProfile"><input type="hidden" name="uid" value="<c:out value='${me.id}'/>">
        <div class="form-grid">
            <div class="fld"><label for="p-name">Họ và tên</label><input id="p-name" autocomplete="name" pattern=".*\S.*" title="Nhập họ tên có ít nhất một ký tự khác khoảng trắng" name="name" maxlength="120" value="<c:out value='${me.name}'/>" required></div>
            <div class="fld"><label for="p-phone">Điện thoại</label><input id="p-phone" type="tel" autocomplete="tel" name="phone" maxlength="40" value="<c:out value='${me.phone}'/>"></div>
        </div>
        <div class="fld"><label for="p-skills">Chuyên môn</label><input id="p-skills" name="skills" maxlength="300" aria-describedby="p-skills-help"
            value="<c:forEach var='s' items='${me.skills}' varStatus='st'><c:out value='${s}'/><c:if test='${not st.last}'>, </c:if></c:forEach>">
            <span class="hint" id="p-skills-help">Cách nhau bằng dấu phẩy. Lãnh đạo xem mục này khi chọn người giao việc.</span></div>
        <div class="form-foot"><button class="btn btn-p" type="submit">Lưu thông tin</button></div>
    </form>
</section>

<section class="card" id="phien" aria-labelledby="ss-h">
    <div class="card-h"><h2 id="ss-h">Phiên đăng nhập</h2></div>
    <ul class="rows"><c:forEach var="s" items="${sessions}">
        <li class="row"><div class="row-t"><b><c:out value="${s.dev}"/></b><span class="row-m">Bắt đầu <c:out value="${ui:dt(fn:substring(s.last, 0, 16))}"/></span></div>
            <c:choose>
            <c:when test="${s.current}"><span class="muted">Đang dùng</span></c:when>
            <c:otherwise><form class="row-a" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
                <input type="hidden" name="action" value="revokeSession"><input type="hidden" name="back" value="/ho-so"><input type="hidden" name="id" value="<c:out value='${s.id}'/>">
                <button class="btn btn-sm" type="submit">Đăng xuất phiên này</button></form></c:otherwise>
            </c:choose></li>
    </c:forEach></ul>
</section>
</div>

<aside class="col">
<section class="card" aria-labelledby="tk-h">
    <div class="card-h"><h2 id="tk-h">Tài khoản</h2></div>
    <div class="card-b"><dl class="facts tt">
        <dt>Email</dt><dd><c:out value="${me.email}"/></dd>
        <c:forEach var="f" items="${me.cf}"><dt><c:out value="${f.key}"/></dt><dd><c:out value="${f.value}"/></dd></c:forEach>
        <dt>Tham gia từ</dt><dd><c:out value="${fn:replace(me.joined, '-', '/')}" default="Chưa ghi"/></dd>
        <dt>Đăng nhập</dt><dd><c:out value="${me.twofa}" default="Mật khẩu và mã xác minh"/></dd>
        <dt>Chữ ký</dt><dd><c:out value="${me.sign}" default="Chưa đăng ký"/></dd>
    </dl></div>
</section>

<section class="card" aria-labelledby="vi-h">
    <div class="card-h"><h2 id="vi-h">Công việc</h2><a href="<c:url value='/cong-viec?pham-vi=mine'/>">Xem việc của tôi</a></div>
    <div class="card-b"><dl class="facts tt">
        <dt>Đang mở</dt><dd>${me.open}</dd>
        <dt>Trễ hạn</dt><dd class="${me.late gt 0 ? 'do' : ''}">${me.late}</dd>
        <dt>Chờ duyệt</dt><dd>${me.review}</dd>
        <dt>Đã hoàn thành</dt><dd>${me.done}</dd>
    </dl></div>
</section>

<section class="card" aria-labelledby="qu-h">
    <div class="card-h"><h2 id="qu-h">Quyền được ủy</h2><a href="<c:url value='/uy-quyen'/>">Xem ủy quyền</a></div>
    <c:if test="${empty myGrants}"><p class="empty">Bạn đang dùng quyền mặc định của chức vụ.</p></c:if>
    <ul class="rows"><c:forEach var="g" items="${myGrants}">
        <li class="row"><div class="row-t"><b><c:out value="${g.title}"/></b>
            <span class="row-m"><c:forEach var="p" items="${g.permLabels}" varStatus="st"><c:out value="${p}"/><c:if test="${not st.last}">, </c:if></c:forEach></span></div>
            <c:if test="${g.state ne 'active'}"><span class="muted"><c:out value="${g.stateLabel}"/></span></c:if></li>
    </c:forEach></ul>
</section>
</aside>
</div>
<%@ include file="parts/footer.jspf" %>
