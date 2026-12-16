<%@ include file="parts/header.jspf" %>
<%-- Chi tiết một xã trong Khu quản trị nền tảng. Dữ liệu: commune (một xã), communeSupport (yêu cầu hỗ trợ của xã đó). --%>
<c:set var="c" value="${commune}"/>
<c:set var="paused" value="${c.status eq 'paused'}"/>
<div class="phead">
    <div class="phead-t">
        <p class="eyebrow"><a href="<c:url value='/quan-tri'/>">Các xã</a> · <c:out value="${c.province}"/></p>
        <h1><c:out value="${empty c.display ? c.name : c.display}"/></h1>
        <div class="row-m"><span class="stp ${c.status eq 'active' ? 'st-done' : (paused ? 'st-bad' : 'st-review')}"><c:out value="${c.status eq 'active' ? 'Đang dùng' : (paused ? 'Tạm dừng' : 'Đang chuẩn bị')}"/></span>
            <span><c:out value="${c.plan}"/></span></div>
    </div>
    <div class="actions">
        <form method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
            <input type="hidden" name="action" value="updateCommune"><input type="hidden" name="id" value="<c:out value='${c.id}'/>">
            <input type="hidden" name="back" value="/quan-tri/xa?id=${c.id}">
            <input type="hidden" name="status" value="${paused ? 'active' : 'paused'}">
            <button class="btn ${paused ? 'btn-p' : ''}" type="submit"
                <c:if test="${not paused}">data-confirm="Tạm dừng xã này? Cán bộ của xã sẽ không đăng nhập được cho đến khi mở lại."</c:if>><c:out value="${paused ? 'Mở lại xã' : 'Tạm dừng xã'}"/></button>
        </form>
    </div>
</div>

<div class="grid-2">
<div class="col">
<section class="card" aria-labelledby="ld-h">
    <div class="card-h"><h2 id="ld-h">Tạo tài khoản lãnh đạo xã</h2></div>
    <c:choose>
    <c:when test="${paused}">
        <p class="card-b">Xã đang tạm dừng. Hãy mở lại xã trước khi tạo tài khoản lãnh đạo.</p>
    </c:when>
    <c:otherwise>
    <form class="card-b form" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
        <input type="hidden" name="action" value="inviteLeader"><input type="hidden" name="commune" value="<c:out value='${c.id}'/>">
        <p class="psub">Tạo tài khoản cho Chủ tịch hoặc Phó Chủ tịch. Lãnh đạo nhận liên kết kích hoạt, tự đặt mật khẩu rồi đăng nhập. Liên kết dùng một lần, hiệu lực 24 giờ.</p>
        <div class="form-grid">
            <div class="fld"><label for="ld-name">Họ và tên</label><input id="ld-name" name="name" required maxlength="200" autocomplete="off"></div>
            <div class="fld"><label for="ld-email">Email công vụ</label><input id="ld-email" name="email" type="email" required maxlength="200" autocomplete="off"></div>
            <div class="fld"><label for="ld-role">Chức vụ</label><select id="ld-role" name="role" required>
                <option value="ct">Chủ tịch UBND xã</option><option value="pct">Phó Chủ tịch UBND xã</option></select></div>
        </div>
        <div class="form-foot"><button class="btn btn-p" type="submit">Tạo tài khoản và liên kết kích hoạt</button></div>
    </form>
    </c:otherwise>
    </c:choose>
</section>

<section class="card" aria-labelledby="sp-h">
    <div class="card-h"><h2 id="sp-h">Yêu cầu hỗ trợ của xã này</h2>
        <a class="meta" href="<c:url value='/quan-tri/ho-tro'/>">Gửi yêu cầu mới</a></div>
    <c:if test="${empty communeSupport}"><p class="empty">Chưa gửi yêu cầu nào cho xã này.</p></c:if>
    <ul class="rows"><c:forEach var="sr" items="${communeSupport}">
        <li class="row"><div class="row-t"><b><c:out value="${sr.reason}"/></b>
            <span class="row-m"><span><c:out value="${ui:dt(sr.at)}"/></span><span>Xin <c:out value="${sr.durReq}"/></span>
                <c:if test="${sr.status eq 'granted'}"><span>Được xem đến <c:out value="${ui:dt(sr.expiresAt)}"/></span></c:if></span></div>
            <span class="stp ${sr.status eq 'granted' ? 'st-done' : (sr.status eq 'pending' ? 'st-review' : 'st-bad')}"><c:out value="${sr.status eq 'granted' ? 'Được cho phép' : (sr.status eq 'pending' ? 'Chờ lãnh đạo xã' : (sr.status eq 'rejected' ? 'Bị từ chối' : (sr.status eq 'expired' ? 'Hết hạn' : 'Đã thu hồi')))}"/></span></li>
    </c:forEach></ul>
</section>
</div>

<div class="col">
<section class="card" aria-labelledby="in-h">
    <div class="card-h"><h2 id="in-h">Thông tin đơn vị</h2></div>
    <div class="card-b"><dl class="facts">
        <dt>Tên đơn vị</dt><dd><c:out value="${c.name}"/></dd>
        <dt>Tỉnh</dt><dd><c:out value="${empty c.province ? '—' : c.province}"/></dd>
        <dt>Mã đơn vị</dt><dd><c:out value="${empty c.code ? '—' : c.code}"/></dd>
        <dt>Bắt đầu dùng</dt><dd><c:out value="${c.since}"/></dd>
        <dt>Số tài khoản</dt><dd class="num"><c:out value="${c.accounts}"/></dd>
        <dt>Tài khoản lãnh đạo</dt><dd class="num"><c:out value="${c.leaders}"/></dd>
    </dl></div>
</section>
<section class="card" aria-labelledby="ht-h">
    <div class="card-h"><h2 id="ht-h">Tình trạng vận hành</h2></div>
    <div class="card-b"><dl class="facts">
        <dt>Phiên bản</dt><dd><c:out value="${c.version}"/></dd>
        <dt>Dung lượng</dt><dd><c:out value="${c.storage}"/></dd>
        <dt>Sao lưu gần nhất</dt><dd><c:out value="${c.backup}"/><c:if test="${c.backupOk eq false}"> <span class="due-late">lỗi</span></c:if></dd>
    </dl></div>
</section>
<section class="card" aria-labelledby="pv-h">
    <div class="card-h"><h2 id="pv-h">Phạm vi của khu quản trị</h2></div>
    <p class="card-b">Khu quản trị chỉ xem thông tin đơn vị và tình trạng kỹ thuật. Muốn xem số liệu hay cấu hình của xã, phải gửi yêu cầu hỗ trợ để lãnh đạo xã đồng ý.</p>
</section>
</div>
</div>
<%@ include file="parts/footer.jspf" %>
