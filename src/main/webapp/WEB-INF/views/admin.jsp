<%@ include file="parts/header.jspf" %>
<div class="phead">
    <div class="phead-t"><h1>Khu quản trị nền tảng</h1>
        <p class="psub">Dành cho đội vận hành phần mềm. Không xem được dữ liệu nghiệp vụ của xã, trừ phạm vi lãnh đạo xã cho phép trong thời gian giới hạn.</p></div>
</div>
<nav class="tabs" aria-label="Khu quản trị">
    <a class="tab" href="<c:url value='/quan-tri'/>" <c:if test="${adminTab eq 'communes'}">aria-current="page"</c:if>>Các xã</a>
    <a class="tab" href="<c:url value='/quan-tri/ho-tro'/>" <c:if test="${adminTab eq 'support'}">aria-current="page"</c:if>>Yêu cầu hỗ trợ</a>
    <a class="tab" href="<c:url value='/quan-tri/nhat-ky'/>" <c:if test="${adminTab eq 'logs'}">aria-current="page"</c:if>>Nhật ký</a>
</nav>

<c:choose>
<c:when test="${adminTab eq 'communes'}">
<section class="card" aria-labelledby="cm-h">
    <div class="card-h"><h2 id="cm-h">Các xã đang dùng dịch vụ</h2><span class="meta"><c:out value="${fn:length(communes)}"/> đơn vị</span></div>
    <div class="tbl-wrap"><table class="tbl">
        <caption class="sr-only">Danh sách xã</caption>
        <thead><tr><th scope="col">Đơn vị</th><th scope="col">Trạng thái</th><th scope="col" class="ta-r">Tài khoản</th><th scope="col">Sao lưu gần nhất</th>
            <th scope="col">Dung lượng</th><th scope="col">Phiên bản</th><th scope="col"><span class="sr-only">Đổi trạng thái</span></th></tr></thead>
        <tbody><c:forEach var="c" items="${communes}">
            <tr><th scope="row"><c:url value="/quan-tri/xa" var="cUrl"><c:param name="id" value="${c.id}"/></c:url><a href="<c:out value='${cUrl}'/>"><c:out value="${empty c.display ? c.name : c.display}"/></a><br><span class="meta"><c:out value="${c.province}"/><c:if test="${not empty c.plan}">, <c:out value="${c.plan}"/></c:if></span></th>
                <td><span class="stp ${c.status eq 'active' ? 'st-done' : (c.status eq 'paused' ? 'st-bad' : 'st-review')}"><c:out value="${c.status eq 'active' ? 'Đang dùng' : (c.status eq 'paused' ? 'Tạm dừng' : 'Đang chuẩn bị')}"/></span></td>
                <td class="ta-r num"><c:out value="${c.accounts}"/></td>
                <td><c:out value="${c.backup}"/><c:if test="${c.backupOk eq false}"> <span class="due-late">lỗi</span></c:if></td>
                <td><c:out value="${c.storage}"/></td><td><c:out value="${c.version}"/></td>
                <td><form class="pref-inline" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
                    <input type="hidden" name="action" value="updateCommune"><input type="hidden" name="id" value="<c:out value='${c.id}'/>">
                    <label class="sr-only" for="st-${c.id}">Trạng thái</label>
                    <select id="st-${c.id}" name="status"><option value="active" ${c.status eq 'active' ? 'selected' : ''}>Đang dùng</option>
                        <option value="preparing" ${c.status eq 'preparing' ? 'selected' : ''}>Đang chuẩn bị</option><option value="paused" ${c.status eq 'paused' ? 'selected' : ''}>Tạm dừng</option></select>
                    <button class="btn btn-sm" type="submit">Lưu</button></form></td></tr>
        </c:forEach></tbody></table></div>
</section>
<section class="card" aria-labelledby="nc-h">
    <div class="card-h"><h2 id="nc-h">Thêm xã mới</h2></div>
    <form class="card-b form" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
        <input type="hidden" name="action" value="createCommune">
        <div class="form-grid"><div class="fld"><label for="nc-name">Tên đơn vị</label><input id="nc-name" name="name" required maxlength="200" placeholder="UBND xã ..."></div>
            <div class="fld"><label for="nc-prov">Tỉnh</label><input id="nc-prov" name="province" maxlength="100"></div></div>
        <div class="form-foot"><button class="btn btn-p" type="submit">Thêm xã</button></div></form>
</section>
</c:when>

<c:when test="${adminTab eq 'support'}">
<c:if test="${not empty supportViewError}"><p class="callout bad" role="alert"><svg class="ic"><use href="#i-alert"/></svg><span><c:out value="${supportViewError}"/></span></p></c:if>
<c:if test="${not empty supportView}">
<section class="card" aria-labelledby="sv-h">
    <div class="card-h"><h2 id="sv-h">Dữ liệu hỗ trợ chỉ đọc: <c:out value="${supportView.scope}"/></h2>
        <a class="btn btn-sm btn-g" href="<c:url value='/quan-tri/ho-tro'/>">Đóng</a></div>
    <div class="card-b">
        <c:if test="${not empty supportView.report}">
            <dl class="facts">
                <dt>Việc đã giao</dt><dd class="num"><c:out value="${supportView.report.assigned}"/></dd>
                <dt>Đang mở</dt><dd class="num"><c:out value="${supportView.report.open}"/></dd>
                <dt>Chờ duyệt</dt><dd class="num"><c:out value="${supportView.report.review}"/></dd>
                <dt>Đã hoàn thành</dt><dd class="num"><c:out value="${supportView.report.approved}"/></dd>
            </dl>
        </c:if>
        <c:if test="${not empty supportView.configuration}">
            <dl class="facts">
                <c:if test="${not empty supportView.configuration.clock}"><dt>Đồng hồ đơn vị</dt><dd><c:out value="${supportView.configuration.clock}"/></dd></c:if>
                <c:if test="${not empty supportView.configuration.workFrom}"><dt>Giờ làm việc</dt><dd><c:out value="${supportView.configuration.workFrom}"/> – <c:out value="${supportView.configuration.workTo}"/></dd></c:if>
                <c:if test="${not empty supportView.configuration.delivery}"><dt>Trạng thái gửi email</dt><dd><c:out value="${supportView.configuration.delivery}"/> (<c:out value="${supportView.configuration.mode}"/>)</dd></c:if>
            </dl>
        </c:if>
    </div>
</section>
</c:if>
<section class="card" aria-labelledby="sr-h">
    <div class="card-h"><h2 id="sr-h">Yêu cầu hỗ trợ đã gửi</h2></div>
    <c:if test="${empty supportRequests}"><p class="empty">Chưa gửi yêu cầu nào.</p></c:if>
    <ul class="rows"><c:forEach var="sr" items="${supportRequests}">
        <li class="row"><div class="row-t"><b><c:out value="${sr.reason}"/></b>
            <span class="row-m"><span><c:out value="${not empty communeNames[sr.commune] ? communeNames[sr.commune] : sr.commune}"/></span><span><c:out value="${ui:dt(sr.at)}"/></span><span>Xin <c:out value="${sr.durReq}"/></span>
                <c:if test="${sr.status eq 'granted'}"><span>Được xem đến <c:out value="${ui:dt(sr.expiresAt)}"/></span></c:if></span>
            <span class="perm-list"><c:forEach var="sc" items="${empty sr.scopeGranted ? sr.scopeReq : sr.scopeGranted}"><span class="perm"><c:out value="${sc}"/></span></c:forEach></span>
            <c:if test="${sr.status eq 'granted'}">
                <div class="actions">
                    <c:forEach var="sc" items="${sr.scopeGranted}">
                        <c:url value="/quan-tri/ho-tro" var="viewUrl"><c:param name="xem" value="${sr.id}"/><c:param name="pham-vi" value="${sc}"/></c:url>
                        <a class="btn btn-sm" href="<c:out value='${viewUrl}'/>">Xem: <c:out value="${sc}"/></a>
                    </c:forEach>
                </div>
            </c:if></div>
            <span class="stp ${sr.status eq 'granted' ? 'st-done' : (sr.status eq 'pending' ? 'st-review' : 'st-bad')}"><c:out value="${sr.status eq 'granted' ? 'Được cho phép' : (sr.status eq 'pending' ? 'Chờ lãnh đạo xã' : (sr.status eq 'rejected' ? 'Bị từ chối' : (sr.status eq 'expired' ? 'Hết hạn' : 'Đã thu hồi')))}"/></span></li>
    </c:forEach></ul>
</section>
<section class="card" aria-labelledby="ns-h">
    <div class="card-h"><h2 id="ns-h">Gửi yêu cầu hỗ trợ</h2><span class="meta">Lãnh đạo xã quyết định phạm vi và thời gian</span></div>
    <form class="card-b form" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
        <input type="hidden" name="action" value="adminRequest">
        <div class="form-grid"><div class="fld"><label for="ns-c">Đơn vị</label><select id="ns-c" name="commune" required>
            <c:forEach var="c" items="${communes}"><option value="<c:out value='${c.id}'/>"><c:out value="${empty c.display ? c.name : c.display}"/></option></c:forEach></select></div>
            <div class="fld"><label for="ns-h2">Số giờ cần</label><input id="ns-h2" name="hours" type="number" min="1" max="24" value="2" required></div></div>
        <fieldset class="fld"><legend>Phạm vi xin xem</legend>
            <label class="check"><input type="checkbox" name="scope" value="Báo cáo điều hành (chỉ xem)" checked> Báo cáo điều hành (chỉ xem)</label>
            <label class="check"><input type="checkbox" name="scope" value="Cấu hình hiển thị báo cáo"> Cấu hình hiển thị báo cáo</label>
            <label class="check"><input type="checkbox" name="scope" value="Cấu hình thông báo email"> Cấu hình thông báo email</label></fieldset>
        <div class="fld"><label for="ns-r">Lý do</label><textarea id="ns-r" name="reason" rows="3" required maxlength="1000"></textarea></div>
        <div class="form-foot"><button class="btn btn-p" type="submit">Gửi yêu cầu</button></div></form>
</section>
</c:when>

<c:otherwise>
<section class="card" aria-labelledby="lg-h">
    <div class="card-h"><h2 id="lg-h">Nhật ký thao tác của bạn</h2><span class="meta"><c:out value="${fn:length(logs)}"/> mục</span></div>
    <c:if test="${empty logs}"><p class="empty">Chưa có mục nhật ký nào.</p></c:if>
    <ul class="rows"><c:forEach var="l" items="${logs}">
        <li class="row"><div class="row-t"><b><c:out value="${empty l.action ? l.text : l.action}"/></b>
            <span class="row-m"><span><c:out value="${ui:dt(l.at)}"/></span><span><c:out value="${l.area}"/></span><span><c:out value="${l.object}"/></span></span></div></li>
    </c:forEach></ul>
</section>
</c:otherwise>
</c:choose>
<%@ include file="parts/footer.jspf" %>
