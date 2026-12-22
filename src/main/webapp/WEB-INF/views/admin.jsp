<%@ include file="parts/header.jspf" %>
<%-- Khu quản trị nền tảng, ba trang dùng chung tệp này: các xã, yêu cầu hỗ trợ, nhật ký. Thanh chuyển trang nằm ở header.jspf. --%>
<c:choose>
<c:when test="${adminTab eq 'communes'}">
<div class="phead"><div class="phead-t"><h1>Các xã, phường đang dùng phần mềm</h1>
  <p class="psub">Khu này không xem được dữ liệu nghiệp vụ của đơn vị, trừ khi lãnh đạo đơn vị cho phép trong thời gian giới hạn.</p></div></div>
<c:if test="${not empty pendingSupport}">
<div class="cho-tra-loi">
  <p><c:choose>
    <c:when test="${fn:length(pendingSupport) eq 1}"><c:set var="sr" value="${pendingSupport[0]}"/><c:out value="${not empty communeNames[sr.commune] ? communeNames[sr.commune] : sr.commune}"/> chưa trả lời yêu cầu hỗ trợ gửi <c:out value="${ui:dt(sr.at)}"/>, xin xem trong <c:out value="${sr.durReq}"/>.</c:when>
    <c:otherwise>Có ${fn:length(pendingSupport)} yêu cầu hỗ trợ chưa được lãnh đạo đơn vị trả lời.</c:otherwise>
  </c:choose></p>
  <a class="btn" href="<c:url value='/quan-tri/ho-tro'/>">Xem yêu cầu</a>
</div>
</c:if>
<div class="qt-cot">
<section class="qt-chinh" aria-label="Danh sách đơn vị">
  <div class="qt-loc">
    <ul class="qt-dem">
      <li><b>${fn:length(communes)} đơn vị</b></li>
      <c:if test="${not empty counts['active']}"><li><t:glyph st="done"/><b>${counts['active']}</b> đang dùng</li></c:if>
      <c:if test="${not empty counts['preparing']}"><li><t:glyph st="todo"/><b>${counts['preparing']}</b> đang chuẩn bị</li></c:if>
      <c:if test="${not empty counts['paused']}"><li><t:glyph st="todo" late="${true}"/><b>${counts['paused']}</b> tạm dừng</li></c:if>
      <c:if test="${filtering}"><li><a class="link" href="<c:url value='/quan-tri'/>">Bỏ lọc</a></li></c:if>
    </ul>
    <form role="search" method="get" action="<c:url value='/quan-tri'/>" data-autosubmit>
      <input type="search" name="q" maxlength="100" aria-label="Tìm đơn vị" placeholder="Tìm đơn vị" value="<c:out value='${param.q}'/>">
      <select name="tinh" aria-label="Lọc theo tỉnh"><option value="">Tất cả tỉnh</option>
        <c:forEach var="p" items="${usedProvinces}"><option value="<c:out value='${p}'/>" <c:if test="${p eq param.tinh}">selected</c:if>><c:out value="${p}"/></option></c:forEach></select>
      <button class="btn btn-ic" type="submit" aria-label="Tìm" title="Tìm"><svg class="ic" aria-hidden="true"><use href="#i-search"/></svg></button>
    </form>
  </div>
  <div class="card">
  <c:choose><c:when test="${empty communes}"><p class="empty">Không có đơn vị nào khớp.</p></c:when><c:otherwise>
    <div class="tbl-wrap"><table class="tbl stk qt-bang">
      <caption class="sr-only">Danh sách đơn vị</caption>
      <thead><tr><th scope="col">Đơn vị</th><th scope="col">Trạng thái</th><th scope="col" class="ta-r">Tài khoản</th><th scope="col">Sao lưu gần nhất</th><th scope="col" class="ta-r">Dung lượng</th><th scope="col"><span class="sr-only">Mở</span></th></tr></thead>
      <tbody><c:forEach var="c" items="${communes}">
        <c:url value="/quan-tri/xa" var="cUrl"><c:param name="id" value="${c.id}"/></c:url>
        <tr>
          <th scope="row"><a class="strong" href="<c:out value='${cUrl}'/>"><c:out value="${empty c.display ? c.name : c.display}"/></a><span class="sub"><c:out value="${c.province}"/></span></th>
          <td><%@ include file="parts/trang-thai-xa.jspf" %></td>
          <td class="ta-r" data-l="Tài khoản"><c:out value="${c.accounts}"/></td>
          <td data-l="Sao lưu gần nhất"><c:out value="${empty c.backup or c.backup eq '—' ? 'Chưa sao lưu' : fn:replace(c.backup, '-', '/')}"/><c:if test="${c.backupOk eq false}"> <span class="do">bị lỗi</span></c:if></td>
          <td class="ta-r" data-l="Dung lượng"><c:out value="${empty c.storage ? '0 GB' : c.storage}"/></td>
          <td class="ta-r mo"><a class="btn btn-g btn-ic" href="<c:out value='${cUrl}'/>" aria-label="Mở <c:out value='${empty c.display ? c.name : c.display}'/>"><svg class="ic" aria-hidden="true"><use href="#i-right"/></svg></a></td>
        </tr>
      </c:forEach></tbody>
    </table></div>
  </c:otherwise></c:choose>
  </div>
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
    <p class="hint">Đơn vị mới ở trạng thái Đang chuẩn bị. Khi đã có tài khoản lãnh đạo, mở trang đơn vị để chuyển sang Đang dùng.</p>
  </form>
</section>
</div>
</c:when>

<c:when test="${adminTab eq 'support'}">
<div class="phead"><div class="phead-t"><h1>Yêu cầu hỗ trợ</h1><p class="psub">Lãnh đạo xã quyết định phạm vi và thời gian bạn được xem.</p></div></div>
<c:if test="${not empty supportViewError}"><p class="callout bad" role="alert"><svg class="ic" aria-hidden="true"><use href="#i-alert"/></svg><span><c:out value="${supportViewError}"/></span></p></c:if>
<c:if test="${not empty supportView}">
<section class="card qt-the" aria-labelledby="sv-h">
  <div class="qt-dau"><h2 id="sv-h"><c:out value="${supportView.scope}"/></h2><a class="btn btn-sm" href="<c:url value='/quan-tri/ho-tro'/>">Đóng</a></div>
  <dl class="qt-so">
    <c:if test="${not empty supportView.report}">
      <div><dt>Việc đã giao</dt><dd><c:out value="${supportView.report.assigned}"/></dd></div>
      <div><dt>Đang mở</dt><dd><c:out value="${supportView.report.open}"/></dd></div>
      <div><dt>Chờ duyệt</dt><dd><c:out value="${supportView.report.review}"/></dd></div>
      <div><dt>Đã hoàn thành</dt><dd><c:out value="${supportView.report.approved}"/></dd></div>
    </c:if>
    <c:if test="${not empty supportView.configuration.clock}"><div><dt>Đồng hồ đơn vị</dt><dd><c:out value="${supportView.configuration.clock}"/></dd></div></c:if>
    <c:if test="${not empty supportView.configuration.workFrom}"><div><dt>Giờ làm việc</dt><dd><c:out value="${supportView.configuration.workFrom}"/> đến <c:out value="${supportView.configuration.workTo}"/></dd></div></c:if>
    <c:if test="${not empty supportView.configuration.delivery}"><div><dt>Trạng thái gửi email</dt><dd><c:out value="${supportView.configuration.delivery}"/> (<c:out value="${supportView.configuration.mode}"/>)</dd></div></c:if>
  </dl>
</section>
</c:if>
<div class="qt-cot">
<section class="card qt-the qt-chinh" aria-labelledby="sr-h">
  <div class="qt-dau"><h2 id="sr-h">Đã gửi</h2></div>
  <c:if test="${empty supportRequests}"><p class="qt-trong">Chưa gửi yêu cầu nào.</p></c:if>
  <ul class="qt-yc"><c:forEach var="sr" items="${supportRequests}">
    <li><div><b><c:out value="${sr.reason}"/></b>
        <span class="meta"><c:out value="${not empty communeNames[sr.commune] ? communeNames[sr.commune] : sr.commune}"/>, gửi <c:out value="${ui:dt(sr.at)}"/>, xin xem <c:out value="${sr.durReq}"/><c:if test="${sr.status eq 'granted'}">, được xem đến <c:out value="${ui:dt(sr.expiresAt)}"/></c:if></span>
        <p>Phạm vi: <c:forEach var="sc" items="${empty sr.scopeGranted ? sr.scopeReq : sr.scopeGranted}" varStatus="i"><c:if test="${not i.first}">, </c:if><c:out value="${fn:toLowerCase(sc)}"/></c:forEach></p>
        <c:if test="${sr.status eq 'granted'}"><div class="actions"><c:forEach var="sc" items="${sr.scopeGranted}">
          <c:url value="/quan-tri/ho-tro" var="viewUrl"><c:param name="xem" value="${sr.id}"/><c:param name="pham-vi" value="${sc}"/></c:url>
          <a class="btn btn-sm" href="<c:out value='${viewUrl}'/>">Xem <c:out value="${fn:toLowerCase(sc)}"/></a>
        </c:forEach></div></c:if></div>
      <%@ include file="parts/trang-thai-ho-tro.jspf" %></li>
  </c:forEach></ul>
</section>
<section class="card qt-phu qt-phu-rong" aria-labelledby="ns-h">
  <h2 id="ns-h">Gửi yêu cầu mới</h2>
  <form class="form" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
    <input type="hidden" name="action" value="adminRequest">
    <div class="qt-doi"><div class="fld"><label for="ns-c">Đơn vị</label><select id="ns-c" name="commune" required>
        <c:forEach var="c" items="${communes}"><option value="<c:out value='${c.id}'/>" <c:if test="${c.id eq param['don-vi']}">selected</c:if>><c:out value="${empty c.display ? c.name : c.display}"/></option></c:forEach></select></div>
      <div class="fld"><label for="ns-gio">Số giờ cần</label><input id="ns-gio" name="hours" type="number" min="1" max="24" value="2" required></div></div>
    <fieldset class="qt-pham-vi"><legend>Phạm vi xin xem</legend>
      <label class="check"><input type="checkbox" name="scope" value="Báo cáo điều hành (chỉ xem)" checked>Báo cáo điều hành (chỉ xem)</label>
      <label class="check"><input type="checkbox" name="scope" value="Cấu hình hiển thị báo cáo">Cấu hình hiển thị báo cáo</label>
      <label class="check"><input type="checkbox" name="scope" value="Cấu hình thông báo email">Cấu hình thông báo email</label></fieldset>
    <div class="fld"><label for="ns-r">Lý do</label><textarea id="ns-r" name="reason" rows="4" required maxlength="1000"></textarea></div>
    <button class="btn btn-p" type="submit">Gửi yêu cầu</button>
  </form>
</section>
</div>
</c:when>

<c:otherwise>
<div class="phead"><div class="phead-t"><h1>Nhật ký</h1><p class="psub">Các thao tác của bạn trong khu quản trị, mới nhất ở trên.</p></div></div>
<section class="card" aria-label="Nhật ký thao tác">
  <c:choose><c:when test="${empty listing.items()}"><p class="empty">Chưa có thao tác nào.</p></c:when><c:otherwise>
  <div class="tbl-wrap"><table class="tbl stk qt-nhat-ky">
    <caption class="sr-only">Nhật ký thao tác</caption>
    <thead><tr><th scope="col">Thời gian</th><th scope="col">Thao tác</th><th scope="col">Đối tượng</th></tr></thead>
    <tbody><c:forEach var="l" items="${listing.items()}">
      <tr><td><c:out value="${ui:dt(l.at)}"/></td><th scope="row"><c:out value="${l.action}"/></th><td><c:out value="${l.object}"/></td></tr>
    </c:forEach></tbody>
  </table></div>
  <c:if test="${listing.pages() gt 1}"><t:pager model="${listing}"/></c:if>
  </c:otherwise></c:choose>
</section>
</c:otherwise>
</c:choose>
<%@ include file="parts/footer.jspf" %>
