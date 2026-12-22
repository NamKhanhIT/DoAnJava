<%@ include file="parts/header.jspf" %>
<c:set var="muc" value="${param.muc eq 'giao-dien' or param.muc eq 'nhac-viec' or param.muc eq 'bao-mat' or (isLeader and (param.muc eq 'to-chuc' or param.muc eq 'ho-tro')) ? param.muc : 'thong-bao'}"/>
<c:set var="choXuLy" value="${0}"/>
<c:if test="${isLeader}"><c:forEach var="req" items="${supportRequests}"><c:if test="${req.status eq 'pending'}"><c:set var="choXuLy" value="${choXuLy + 1}"/></c:if></c:forEach></c:if>
<div class="phead"><h1>Cài đặt</h1></div>
<nav class="tabs" aria-label="Mục cài đặt">
    <c:forEach var="item" items="${[['thong-bao','Thông báo'],['nhac-viec','Nhắc việc'],['giao-dien','Giao diện'],['bao-mat','Bảo mật'],['to-chuc','Đơn vị'],['ho-tro','Yêu cầu hỗ trợ']]}" end="${isLeader ? 5 : 3}">
    <a class="tab" href="<c:url value='/cai-dat?muc=${item[0]}'/>" <c:if test="${muc eq item[0]}">aria-current="page"</c:if>>${item[1]}<c:if test="${item[0] eq 'ho-tro' and choXuLy gt 0}"><span class="sb-cnt hot">${choXuLy}<span class="sr-only"> chờ xử lý</span></span></c:if></a>
    </c:forEach>
</nav>

<c:choose>
<c:when test="${muc eq 'thong-bao'}">
<section class="card cd" aria-labelledby="nt-h">
    <div class="card-h"><h2 id="nt-h">Báo trong phần mềm khi</h2></div>
    <ul class="rows">
    <c:forEach var="ty" items="${prefs.types}">
        <li class="row"><span><c:out value="${fn:replace(ty.label, ' / ', ' hoặc ')}"/></span>
        <c:choose>
            <c:when test="${ty.locked}"><span class="muted">Luôn bật</span></c:when>
            <c:otherwise><form method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
                <input type="hidden" name="action" value="setPref"><input type="hidden" name="group" value="types"><input type="hidden" name="key" value="<c:out value='${ty.key}'/>">
                <input type="hidden" name="kind" value="channel"><input type="hidden" name="channel" value="app"><input type="hidden" name="value" value="${not ty.app}">
                <input type="hidden" name="back" value="/cai-dat?muc=thong-bao">
                <button class="tgl" type="submit" aria-pressed="${ty.app}" aria-label="${fn:escapeXml(ty.label)}"><i></i>${ty.app ? 'Bật' : 'Tắt'}</button></form></c:otherwise>
        </c:choose></li>
    </c:forEach>
    </ul>
    <p class="card-f muted">Email, Zalo và thông báo đẩy chưa kết nối.</p>
</section>
</c:when>

<c:when test="${muc eq 'nhac-viec'}">
<c:forEach var="nhom" items="${[
    ['remind','Nhắc hạn',[['d3','Việc còn 3 ngày đến hạn'],['h24','Việc còn 24 giờ đến hạn'],['h3','Việc còn 3 giờ đến hạn'],['overdue','Việc đã quá hạn'],['docDue','Văn bản đến có hạn mà chưa giao việc']],[]],
    ['quiet','Giờ yên lặng',[['on','Không gửi thông báo trong giờ yên lặng']],[['from','Bắt đầu'],['to','Kết thúc']]],
    ['digest','Bản tin',[['daily','Bản tin buổi sáng'],['weekly','Tổng kết cuối tuần']],[['at','Giờ gửi buổi sáng']]]]}">
<section class="card cd" aria-labelledby="nv-${nhom[0]}">
    <div class="card-h"><h2 id="nv-${nhom[0]}">${nhom[1]}</h2></div>
    <ul class="rows">
    <c:forEach var="tg" items="${nhom[2]}">
        <%-- Dữ liệu cũ chưa có khóa thì coi như đang bật. --%>
        <c:set var="cur" value="${empty prefs[nhom[0]][tg[0]] ? true : prefs[nhom[0]][tg[0]]}"/>
        <li class="row"><span>${tg[1]}</span>
            <form method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
                <input type="hidden" name="action" value="setPref"><input type="hidden" name="group" value="${nhom[0]}"><input type="hidden" name="key" value="${tg[0]}">
                <input type="hidden" name="kind" value="bool"><input type="hidden" name="value" value="${not cur}"><input type="hidden" name="back" value="/cai-dat?muc=nhac-viec">
                <button class="tgl" type="submit" aria-pressed="${cur}" aria-label="${tg[1]}"><i></i>${cur ? 'Bật' : 'Tắt'}</button></form></li>
    </c:forEach>
    <c:forEach var="tm" items="${nhom[3]}">
        <li class="row"><form class="gio" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
            <input type="hidden" name="action" value="setPref"><input type="hidden" name="group" value="${nhom[0]}"><input type="hidden" name="key" value="${tm[0]}">
            <input type="hidden" name="kind" value="text"><input type="hidden" name="back" value="/cai-dat?muc=nhac-viec">
            <t:timePair field="value" label="${tm[1]}" value="${prefs[nhom[0]][tm[0]]}"/>
            <button class="btn" type="submit" aria-label="Lưu: ${tm[1]}">Lưu</button></form></li>
    </c:forEach>
    </ul>
</section>
</c:forEach>
</c:when>

<c:when test="${muc eq 'giao-dien'}">
<section class="card cd" aria-labelledby="gd-h">
    <div class="card-h"><h2 id="gd-h">Giao diện trên máy này</h2></div>
    <%-- app.js đọc và lưu lựa chọn trên máy, đổi là thấy ngay. --%>
    <form class="card-b form" data-display>
        <c:forEach var="grp" items="${[['theme','Màu nền',[['sang','Sáng'],['toi','Tối'],['he-thong','Theo máy']]],['co','Cỡ chữ',[['nho','Nhỏ'],['vua','Vừa'],['lon','Lớn'],['rat-lon','Rất lớn']]],['font','Phông chữ',[['mac-dinh','Radio Canada (mặc định)'],['chan','Có chân'],['he-thong','Phông của máy']]]]}">
            <fieldset><legend>${grp[1]}</legend>
                <div class="chon"><c:forEach var="op" items="${grp[2]}">
                    <label><input type="radio" name="${grp[0]}" value="${op[0]}"> ${op[1]}</label>
                </c:forEach></div>
            </fieldset>
        </c:forEach>
        <p class="hint">Đổi là thấy ngay. Mỗi máy nhớ lựa chọn riêng.</p>
    </form>
</section>
</c:when>

<c:when test="${muc eq 'bao-mat'}">
<section class="card cd" aria-labelledby="bm-h">
    <div class="card-h"><h2 id="bm-h">Bảo mật tài khoản</h2></div>
    <div class="card-b">
        <dl class="facts tt"><dt>Email đăng nhập</dt><dd><c:out value="${account.email}"/></dd>
            <dt>Cách đăng nhập</dt><dd>Mật khẩu và mã xác minh 6 số</dd>
            <dt>Phiên đăng nhập</dt><dd>${fn:length(workspace.sessions)} phiên đang mở. <a class="link" href="<c:url value='/ho-so#phien'/>">Xem và đăng xuất phiên khác</a></dd></dl>
    </div>
    <p class="card-f muted">Không gửi mật khẩu hay mã xác minh cho bất kỳ ai, kể cả đội vận hành.</p>
</section>
</c:when>

<c:when test="${muc eq 'to-chuc'}">
<div class="grid-2">
<section class="card" aria-labelledby="org-h">
    <div class="card-h"><h2 id="org-h">Giờ làm việc và nhắc hạn</h2></div>
    <form class="card-b form" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
        <input type="hidden" name="action" value="saveOrgSettings"><input type="hidden" name="back" value="/cai-dat?muc=to-chuc">
        <div class="form-grid">
            <t:timePair field="workFrom" label="Bắt đầu làm việc" value="${org.workFrom}"/>
            <t:timePair field="workTo" label="Kết thúc làm việc" value="${org.workTo}"/>
        </div>
        <div class="fld"><label for="o-remind">Nhắc trước hạn</label><input id="o-remind" name="remindBefore" maxlength="80" value="<c:out value='${org.remindBefore}'/>"></div>
        <label class="check"><input type="checkbox" name="escalateLate" value="true" <c:if test="${org.escalateLate}">checked</c:if>> Báo người giao khi việc quá hạn</label>
        <div class="form-foot"><button class="btn btn-p" type="submit">Lưu</button><button type="reset" class="btn">Hoàn tác</button></div>
    </form>
</section>
<section class="card" aria-labelledby="qd-h">
    <div class="card-h"><h2 id="qd-h">Quy định của đơn vị</h2></div>
    <div class="card-b">
        <dl class="facts tt">
            <dt>Ngày làm việc</dt><dd><c:out value="${fn:replace(org.workDays, ' – ', ' đến ')}"/></dd>
            <dt>Nghỉ trưa</dt><dd><c:out value="${fn:replace(org.lunch, '–', ' đến ')}"/></dd>
            <dt>Ngày nghỉ</dt><dd><c:forEach var="h" items="${org.holidays}" varStatus="st"><c:out value="${h.n}"/>, <c:out value="${fn:toLowerCase(fn:replace(h.d, '-', '/'))}"/><c:if test="${not st.last}"><br></c:if></c:forEach></dd>
            <dt>Hạn mặc định</dt><dd>Khẩn <c:out value="${org.dueDefault.urgent}"/> ngày, cao <c:out value="${org.dueDefault.high}"/> ngày, trung bình <c:out value="${org.dueDefault.med}"/> ngày, thấp <c:out value="${org.dueDefault.low}"/> ngày</dd>
            <c:forEach var="b" items="${org.books}"><dt><c:out value="${b.name}"/></dt><dd>Số tiếp theo <c:out value="${b.next}"/></dd></c:forEach>
            <dt>Duyệt kết quả</dt><dd>Trả lại phải có lý do, không ai tự duyệt việc của mình</dd>
            <dt>Trợ lý</dt><dd><c:out value="${org.ai.host}"/>, không đưa tài liệu mật vào trợ lý</dd>
            <c:forEach var="k" items="${[['ioffice','Trục văn bản'],['sign','Ký số'],['email','Email'],['zalo','Zalo'],['sms','SMS']]}"><dt>${k[1]}</dt><dd><c:out value="${org.integ[k[0]]}"/></dd></c:forEach>
        </dl>
    </div>
</section>
</div>
</c:when>

<c:otherwise>
<section class="card" aria-labelledby="sp-h">
    <div class="card-h"><div><h2 id="sp-h">Yêu cầu hỗ trợ từ đội vận hành</h2><p class="muted">Đội vận hành chỉ xem được phần bạn cho phép, trong số giờ bạn cho phép.</p></div></div>
    <c:if test="${empty supportRequests}"><p class="empty">Chưa có yêu cầu hỗ trợ nào.</p></c:if>
    <ul class="rows">
    <c:forEach var="sr" items="${supportRequests}">
        <li class="row yc"><div class="row-t"><b><c:out value="${sr.reason}"/></b>
            <span class="row-m"><c:out value="${fn:replace(sr.by, ' — ', ', ')}"/> gửi <c:out value="${ui:dt(sr.at)}"/>, xin xem <c:out value="${sr.durReq}"/></span>
            <c:if test="${sr.status ne 'pending'}"><span class="row-m">Xin xem: <c:forEach var="sc" items="${sr.scopeReq}" varStatus="st"><c:out value="${sc}"/><c:if test="${not st.last}">, </c:if></c:forEach></span></c:if></div>
        <c:choose>
            <c:when test="${sr.status eq 'pending'}">
                <form class="form" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
                    <input type="hidden" name="action" value="communeDecide"><input type="hidden" name="back" value="/cai-dat?muc=ho-tro">
                    <input type="hidden" name="id" value="<c:out value='${sr.id}'/>">
                    <fieldset><legend>Cho xem</legend>
                        <c:forEach var="sc" items="${sr.scopeReq}"><label class="check"><input type="checkbox" name="scope" value="<c:out value='${sc}'/>" checked> <c:out value="${sc}"/></label></c:forEach></fieldset>
                    <div class="fld"><label for="h-<c:out value='${sr.id}'/>">Số giờ</label><input id="h-<c:out value='${sr.id}'/>" name="hours" type="number" min="0.5" max="<c:out value='${sr.maxHours}'/>" step="0.5" value="<c:out value='${fn:replace(sr.defaultHours, ".0", "")}'/>" required></div>
                    <div class="form-foot"><button class="btn btn-p" type="submit" name="decision" value="grant">Cho phép</button>
                        <button class="btn btn-do" type="submit" name="decision" value="reject" formnovalidate>Từ chối</button></div></form>
            </c:when>
            <c:when test="${sr.status eq 'granted'}">
                <div class="row-a"><span>Được xem đến <c:out value="${ui:dt(sr.expiresAt)}"/></span>
                <form method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
                    <input type="hidden" name="action" value="revokeSupport"><input type="hidden" name="back" value="/cai-dat?muc=ho-tro">
                    <input type="hidden" name="id" value="<c:out value='${sr.id}'/>">
                    <button class="btn btn-sm btn-do" type="submit">Thu hồi</button></form></div>
            </c:when>
            <c:otherwise><span class="muted">${sr.status eq 'rejected' ? 'Đã từ chối' : (sr.status eq 'expired' ? 'Đã hết hạn' : 'Đã thu hồi')}</span></c:otherwise>
        </c:choose></li>
    </c:forEach>
    </ul>
</section>
</c:otherwise>
</c:choose>
<%@ include file="parts/footer.jspf" %>
