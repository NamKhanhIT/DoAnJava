<%@ include file="parts/header.jspf" %>
<%-- Danh sách đơn vị và form thêm đơn vị --%>
<div class="phead"><div class="phead-t"><h1>Đơn vị</h1>
  <p class="psub">Khu này không xem được công việc, văn bản của xã, trừ khi xã cho phép trong thời gian giới hạn.</p></div></div>
<div class="qt-cot">
<section class="qt-chinh" aria-label="Danh sách đơn vị">
  <div class="qt-loc">
    <ul class="qt-dem">
      <li><b>${fn:length(communes)} đơn vị</b></li>
      <c:if test="${not empty counts['active']}"><li><t:glyph st="done"/><b>${counts['active']}</b> đang dùng</li></c:if>
      <c:if test="${not empty counts['preparing']}"><li><t:glyph st="todo"/><b>${counts['preparing']}</b> đang chuẩn bị</li></c:if>
      <c:if test="${not empty counts['paused']}"><li><t:glyph st="todo" late="${true}"/><b>${counts['paused']}</b> tạm dừng</li></c:if>
      <c:if test="${filtering}"><li><a class="link" href="<c:url value='/quan-tri/xa'/>">Bỏ lọc</a></li></c:if>
    </ul>
    <form role="search" method="get" action="<c:url value='/quan-tri/xa'/>" data-autosubmit>
      <input type="search" name="q" maxlength="100" aria-label="Tìm đơn vị" placeholder="Tìm đơn vị" value="<c:out value='${param.q}'/>">
      <select name="tinh" aria-label="Lọc theo tỉnh"><option value="">Tất cả tỉnh</option>
        <c:forEach var="p" items="${usedProvinces}"><option value="<c:out value='${p}'/>" <c:if test="${p eq param.tinh}">selected</c:if>><c:out value="${p}"/></option></c:forEach></select>
      <button class="btn btn-ic" type="submit" aria-label="Tìm" title="Tìm"><svg class="ic" aria-hidden="true"><use href="#i-search"/></svg></button>
    </form>
  </div>
  <div class="card"><%@ include file="parts/bang-xa.jspf" %></div>
</section>
<section class="card qt-phu" aria-labelledby="nc-h">
  <h2 id="nc-h">Thêm đơn vị</h2>
  <form class="form" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
    <input type="hidden" name="action" value="createCommune">
    <div class="fld"><label for="nc-name">Tên đơn vị</label><input id="nc-name" name="name" required maxlength="200" autocomplete="off" placeholder="UBND xã hoặc phường"></div>
    <div class="fld"><label for="nc-prov">Tỉnh, thành phố</label><select id="nc-prov" name="province" required><option value="">Chọn tỉnh, thành phố</option>
      <optgroup label="Thành phố"><c:forEach var="p" items="${cities}"><option>${p}</option></c:forEach></optgroup>
      <optgroup label="Tỉnh"><c:forEach var="p" items="${provinces}"><option>${p}</option></c:forEach></optgroup></select></div>
    <button class="btn btn-p" type="submit">Thêm đơn vị</button>
    <p class="hint">Đơn vị mới ở trạng thái Đang chuẩn bị. Có tài khoản lãnh đạo rồi thì mở trang đơn vị để chuyển sang Đang dùng.</p>
  </form>
</section>
</div>
<%@ include file="parts/footer.jspf" %>
