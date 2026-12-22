<%@ include file="parts/header.jspf" %>
<%-- Chi tiết một đơn vị --%>
<c:set var="c" value="${commune}"/>
<c:set var="paused" value="${c.status eq 'paused'}"/>
<c:set var="daDung" value="${not empty c.since and c.since ne '—'}"/>
<a class="link qt-lui" href="<c:url value='/quan-tri/xa'/>"><svg class="ic" aria-hidden="true"><use href="#i-left"/></svg>Đơn vị</a>
<div class="phead">
  <div class="phead-t"><h1><c:out value="${empty c.display ? c.name : c.display}"/></h1>
    <p class="psub"><c:out value="${empty c.province ? 'Chưa ghi tỉnh' : provinceLabel}"/><c:if test="${daDung}">, bắt đầu dùng từ <c:out value="${fn:replace(c.since, '-', '/')}"/></c:if></p></div>
  <%-- Một form, mỗi nút gửi một trạng thái mới --%>
  <form class="actions" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
    <input type="hidden" name="action" value="updateCommune"><input type="hidden" name="id" value="<c:out value='${c.id}'/>">
    <input type="hidden" name="back" value="/quan-tri/xa?id=<c:out value='${c.id}'/>">
    <c:if test="${c.status ne 'active'}"><button class="btn btn-p" type="submit" name="status" value="active">${paused ? 'Mở lại đơn vị' : 'Chuyển sang đang dùng'}</button></c:if>
    <c:if test="${paused}"><button class="btn" type="submit" name="status" value="preparing">Về đang chuẩn bị</button></c:if>
    <c:if test="${not paused}"><button class="btn btn-do" type="submit" name="status" value="paused"
      data-confirm="Tạm dừng đơn vị này? Cán bộ của đơn vị sẽ không đăng nhập được cho đến khi mở lại.">Tạm dừng đơn vị</button></c:if>
  </form>
</div>

<dl class="card qt-the qt-so">
  <div><dt>Trạng thái</dt><dd><c:out value="${c.status eq 'active' ? 'Đang dùng' : (paused ? 'Tạm dừng' : 'Đang chuẩn bị')}"/></dd></div>
  <div><dt>Tài khoản</dt><dd>${c.accounts}</dd><dd class="meta">${c.leaders} tài khoản lãnh đạo</dd></div>
  <div><dt>Dùng gần nhất</dt><dd><c:out value="${empty c.last ? 'Chưa dùng' : ui:dt(c.last)}"/></dd></div>
  <div><dt>Tệp đã lưu</dt><dd><c:out value="${c.size}"/></dd></div>
</dl>

<div class="qt-cot">
<div class="qt-chinh col">
<section class="card qt-the" aria-labelledby="ld-h">
  <h2 id="ld-h">Tạo tài khoản lãnh đạo</h2>
  <c:choose>
  <c:when test="${paused}"><p class="qt-mo">Đơn vị đang tạm dừng. Hãy mở lại trước khi tạo tài khoản lãnh đạo.</p></c:when>
  <c:otherwise>
  <p class="qt-mo">Lãnh đạo nhận liên kết kích hoạt, tự đặt mật khẩu rồi đăng nhập. Liên kết dùng một lần và hết hiệu lực sau 24 giờ.</p>
  <form class="form" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
    <input type="hidden" name="action" value="inviteLeader"><input type="hidden" name="commune" value="<c:out value='${c.id}'/>">
    <div class="form-grid">
      <div class="fld"><label for="ld-name">Họ và tên</label><input id="ld-name" name="name" required maxlength="200" autocomplete="off"></div>
      <div class="fld"><label for="ld-email">Email công vụ</label><input id="ld-email" name="email" type="email" required maxlength="200" autocomplete="off"></div>
      <div class="fld"><label for="ld-role">Chức vụ</label><select id="ld-role" name="role" required>
        <option value="ct">Chủ tịch UBND xã</option><option value="pct">Phó Chủ tịch UBND xã</option></select></div>
    </div>
    <div class="form-foot"><button class="btn btn-p" type="submit">Tạo tài khoản</button></div>
  </form>
  </c:otherwise>
  </c:choose>
</section>
<c:if test="${quyen.contains('qtHoTro')}">
<section class="card list-card" aria-labelledby="sp-h">
  <div class="card-h"><h2 id="sp-h">Yêu cầu hỗ trợ của đơn vị</h2><a href="<c:url value='/quan-tri/ho-tro'/>">Tất cả yêu cầu</a></div>
  <c:if test="${empty tickets}"><p class="empty">Đơn vị chưa gửi yêu cầu nào.</p></c:if>
  <ul class="ds-phieu"><c:forEach var="tk" items="${tickets}"><%@ include file="parts/dong-phieu.jspf" %></c:forEach></ul>
</section></c:if>
</div>
<section class="card qt-phu" aria-labelledby="in-h">
  <h2 id="in-h">Thông tin đơn vị</h2>
  <dl class="qt-tin">
    <div><dt>Tên đơn vị</dt><dd><c:out value="${c.name}"/></dd></div>
    <div><dt>Tỉnh, thành phố</dt><dd><c:out value="${empty c.province ? 'Chưa ghi' : c.province}"/></dd></div>
    <div><dt>Mã đơn vị</dt><dd><c:out value="${empty c.code ? 'Chưa có' : c.code}"/></dd></div>
    <div><dt>Bắt đầu dùng</dt><dd><c:out value="${daDung ? fn:replace(c.since, '-', '/') : 'Chưa ghi'}"/></dd></div>
  </dl>
  <p class="meta">Muốn xem số liệu hay cấu hình của xã, hãy mở một yêu cầu hỗ trợ của xã rồi xin xem dữ liệu.</p>
</section>
</div>
<%@ include file="parts/footer.jspf" %>
