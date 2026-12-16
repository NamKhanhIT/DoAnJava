<%@ include file="parts/header.jspf" %>
<div class="phead">
    <div class="phead-t"><h1>Hồ sơ cá nhân</h1><p class="psub">Thông tin hiển thị với đồng nghiệp, quyền bạn đang có và các phiên đăng nhập.</p></div>
</div>

<div class="grid-2">
<div class="col">
<section class="card prof">
    <div class="card-b prof-b">
        <span class="av av-xl av-c${colors[me.id]}" aria-hidden="true"><c:out value="${ui:initials(me.name)}"/></span>
        <div class="prof-t"><h2><c:out value="${me.name}"/></h2><p class="muted"><c:out value="${me.title}"/>, <c:out value="${departments[me.dept]}"/></p>
            <span class="row-m"><span class="stp st-done"><c:out value="${me.statusLabel}"/></span><span>Đăng nhập gần nhất <c:out value="${me.last}"/></span></span></div>
    </div>
    <div class="stats prof-stats">
        <div class="stat"><span class="stat-v"><c:out value="${me.open}"/></span><span class="stat-l">việc đang mở</span></div>
        <div class="stat ${me.late gt 0 ? 'bad' : ''}"><span class="stat-v"><c:out value="${me.late}"/></span><span class="stat-l">trễ hạn</span></div>
        <div class="stat warn"><span class="stat-v"><c:out value="${me.review}"/></span><span class="stat-l">chờ duyệt</span></div>
        <div class="stat ok"><span class="stat-v"><c:out value="${me.done}"/></span><span class="stat-l">đã hoàn thành</span></div>
    </div>
</section>

<section class="card" aria-labelledby="ed-h">
    <div class="card-h"><h2 id="ed-h">Sửa thông tin</h2></div>
    <form class="card-b form" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
        <input type="hidden" name="action" value="saveProfile"><input type="hidden" name="uid" value="<c:out value='${me.id}'/>">
        <div class="form-grid">
            <div class="fld"><label for="p-name">Họ và tên</label><input id="p-name" autocomplete="name" pattern=".*\S.*" title="Nhập họ tên có ít nhất một ký tự khác khoảng trắng" name="name" maxlength="120" value="<c:out value='${me.name}'/>" required></div>
            <div class="fld"><label for="p-phone">Điện thoại</label><input id="p-phone" type="tel" autocomplete="tel" name="phone" maxlength="40" value="<c:out value='${me.phone}'/>"></div>
        </div>
        <div class="fld"><label for="p-skills">Chuyên môn</label><input id="p-skills" name="skills" maxlength="300"
            value="<c:forEach var='s' items='${me.skills}' varStatus='st'><c:out value='${s}'/><c:if test='${not st.last}'>, </c:if></c:forEach>">
            <span class="hint">Phân cách bằng dấu phẩy. Lãnh đạo dùng thông tin này khi chọn người giao việc.</span></div>
        <div class="form-foot"><button class="btn btn-p" type="submit">Lưu thông tin</button></div>
    </form>
</section>
</div>

<aside class="col">
<section class="card"><div class="card-h"><h2>Thông tin tài khoản</h2></div>
    <div class="card-b"><dl class="facts">
        <dt>Thư điện tử công vụ</dt><dd><c:out value="${me.email}"/></dd>
        <dt>Ngày tham gia</dt><dd><c:out value="${me.joined}" default="Chưa ghi"/></dd>
        <dt>Xác thực</dt><dd><c:out value="${me.twofa}" default="Mật khẩu và mã xác minh"/></dd>
        <dt>Chữ ký</dt><dd><c:out value="${me.sign}" default="Chưa đăng ký"/></dd>
        <c:forEach var="f" items="${me.cf}"><dt><c:out value="${f.key}"/></dt><dd><c:out value="${f.value}"/></dd></c:forEach>
    </dl></div></section>

<section class="card"><div class="card-h"><h2>Quyền bạn đang có</h2><a href="<c:url value='/uy-quyen'/>">Xem ủy quyền</a></div>
    <c:if test="${empty myGrants}"><p class="empty">Bạn dùng quyền mặc định của chức vụ.</p></c:if>
    <ul class="rows"><c:forEach var="g" items="${myGrants}">
        <li class="row"><div class="row-t"><b><c:out value="${g.title}"/></b>
            <span class="perm-list"><c:forEach var="p" items="${g.permLabels}"><span class="perm"><c:out value="${p}"/></span></c:forEach></span></div>
            <span class="stp ${g.state eq 'active' ? 'st-done' : 'st-bad'}"><c:out value="${g.stateLabel}"/></span></li>
    </c:forEach></ul></section>

<section class="card"><div class="card-h"><h2>Phiên đăng nhập</h2></div>
    <ul class="rows"><c:forEach var="s" items="${sessions}">
        <li class="row"><div class="row-t"><b><c:out value="${s.dev}"/><c:if test="${s.current}"> <span class="tag">Phiên này</span></c:if></b>
            <span class="row-m">Bắt đầu <c:out value="${ui:dt(fn:substring(s.last, 0, 16))}"/></span></div></li>
    </c:forEach></ul></section>
</aside>
</div>
<%@ include file="parts/footer.jspf" %>
