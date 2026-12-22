<%@ include file="parts/header.jspf" %>
<%-- Trang cá nhân, năm mục mở từ menu người dùng --%>
<div class="phead">
    <div class="phead-t"><h1><c:out value="${me.name}"/></h1>
        <p class="psub"><c:out value="${me.title}"/><c:if test="${not empty departments[me.dept]}">, <c:out value="${departments[me.dept]}"/></c:if></p></div>
</div>
<nav class="tabs" aria-label="Trang cá nhân">
    <c:forEach var="i" items="${[['ho-so','Hồ sơ'],['bao-mat','Email và bảo mật'],['thong-bao','Thông báo'],['giao-dien','Giao diện'],['quyen','Quyền của tôi']]}">
    <a class="tab" href="<c:url value='/ho-so?muc=${i[0]}'/>" <c:if test="${tab eq i[0]}">aria-current="page"</c:if>>${i[1]}</a></c:forEach>
</nav>

<c:choose>
<c:when test="${tab eq 'ho-so'}">
<div class="grid-2">
<section class="card" aria-labelledby="ed-h">
    <div class="card-h"><h2 id="ed-h">Thông tin cá nhân</h2></div>
    <form class="card-b form" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
        <input type="hidden" name="action" value="saveProfile"><input type="hidden" name="uid" value="<c:out value='${me.id}'/>">
        <div class="form-grid">
            <div class="fld"><label for="p-name">Họ và tên</label><input id="p-name" autocomplete="name" pattern=".*\S.*" title="Nhập họ tên có ít nhất một ký tự khác khoảng trắng" name="name" maxlength="120" value="<c:out value='${me.name}'/>" required></div>
            <div class="fld"><label for="p-phone">Điện thoại</label><input id="p-phone" type="tel" autocomplete="tel" name="phone" maxlength="40" value="<c:out value='${me.phone}'/>"></div>
        </div>
        <c:if test="${not isAdmin}"><div class="fld"><label for="p-skills">Chuyên môn</label><input id="p-skills" name="skills" maxlength="300" aria-describedby="p-skills-help"
            value="<c:forEach var='s' items='${me.skills}' varStatus='st'><c:out value='${s}'/><c:if test='${not st.last}'>, </c:if></c:forEach>">
            <span class="hint" id="p-skills-help">Cách nhau bằng dấu phẩy. Lãnh đạo xem mục này khi chọn người giao việc.</span></div></c:if>
        <div class="form-foot"><button class="btn btn-p" type="submit">Lưu thông tin</button></div>
    </form>
</section>
<aside class="col">
<section class="card" aria-labelledby="tk-h">
    <div class="card-h"><h2 id="tk-h">Tài khoản</h2></div>
    <div class="card-b"><dl class="facts tt">
        <dt>Email đăng nhập</dt><dd><c:out value="${me.email}"/></dd>
        <c:forEach var="f" items="${me.cf}"><dt><c:out value="${f.key}"/></dt><dd><c:out value="${f.value}"/></dd></c:forEach>
        <c:if test="${not empty me.joined}"><dt>Tham gia từ</dt><dd><c:out value="${fn:replace(me.joined, '-', '/')}"/></dd></c:if>
    </dl></div>
</section>
<c:if test="${not isAdmin}">
<section class="card" aria-labelledby="vi-h">
    <div class="card-h"><h2 id="vi-h">Công việc</h2><a href="<c:url value='/cong-viec?pham-vi=mine'/>">Xem việc của tôi</a></div>
    <div class="card-b"><dl class="facts tt">
        <dt>Đang mở</dt><dd>${me.open}</dd>
        <dt>Trễ hạn</dt><dd class="${me.late gt 0 ? 'do' : ''}">${me.late}</dd>
        <dt>Chờ duyệt</dt><dd>${me.review}</dd>
        <dt>Đã hoàn thành</dt><dd>${me.done}</dd>
    </dl></div>
</section>
</c:if>
</aside>
</div>
</c:when>

<c:when test="${tab eq 'bao-mat'}">
<c:set var="daXacMinh" value="${workspace.otpEmail}"/>
<section class="card cd" aria-labelledby="em-h">
    <div class="card-h"><h2 id="em-h">Email nhận mã đăng nhập</h2></div>
    <div class="card-b form">
        <c:if test="${not empty emailError}"><p class="callout bad" role="alert"><svg class="ic" aria-hidden="true"><use href="#i-alert"/></svg><span><c:out value="${emailError}"/></span></p></c:if>
        <c:choose>
        <c:when test="${not empty daXacMinh}"><p class="em-xong"><svg class="ic" aria-hidden="true"><use href="#i-ok-circle"/></svg><b><c:out value="${daXacMinh}"/></b> đã xác minh</p></c:when>
        <c:otherwise><p>Bạn chưa xác minh email. Xác minh xong, mỗi lần đăng nhập mã 6 số sẽ gửi về địa chỉ này.</p></c:otherwise>
        </c:choose>
        <c:if test="${not mailReady}"><p class="hint">${canVerify ? 'Máy này chưa cài dịch vụ gửi thư, nên mã vẫn hiện trên màn hình.' : 'Hệ thống chưa bật gửi thư, nên chưa xác minh được email.'}</p></c:if>

        <c:if test="${not empty workspace.pendingEmail}">
        <form class="em-ma" method="post" action="<c:url value='/ho-so'/>"><input type="hidden" name="csrf" value="<c:out value='${csrf}'/>"><input type="hidden" name="step" value="xac-nhan">
            <c:if test="${not empty demoCode}"><p>Mã của bạn trên máy này: <output class="ma"><c:out value="${demoCode}"/></output></p></c:if>
            <div class="fld"><label for="em-code">Mã 6 số gửi tới <c:out value="${workspace.pendingEmail}"/></label>
                <div class="em-hang"><input id="em-code" name="code" data-chi-so title="Mã gồm 6 chữ số" inputmode="numeric" autocomplete="one-time-code" pattern="[0-9]{6}" maxlength="6" required autofocus>
                <button class="btn btn-p" type="submit">Xác minh</button></div>
                <span class="hint">Mã dùng được trong 10 phút, nhập sai 5 lần thì phải gửi lại.</span></div>
        </form></c:if>

        <c:if test="${canVerify}">
        <details class="em-doi"<c:if test="${empty daXacMinh and empty workspace.pendingEmail or not empty emailError}"> open</c:if>>
            <summary>${not empty workspace.pendingEmail ? 'Gửi lại mã hoặc dùng địa chỉ khác' : empty daXacMinh ? 'Xác minh email' : 'Đổi sang email khác'}</summary>
            <form class="form" method="post" action="<c:url value='/ho-so'/>"><input type="hidden" name="csrf" value="<c:out value='${csrf}'/>"><input type="hidden" name="step" value="gui">
                <div class="form-grid">
                    <div class="fld"><label for="em-email">Email nhận mã</label><input id="em-email" name="email" type="email" autocomplete="email" maxlength="200" required value="<c:out value='${not empty param.email ? param.email : workspace.pendingEmail}'/>"></div>
                    <div class="fld"><label for="em-pw">Mật khẩu hiện tại</label><input id="em-pw" name="password" type="password" autocomplete="current-password" maxlength="256" required></div>
                </div>
                <div class="form-foot"><button class="btn btn-p" type="submit">Gửi mã xác minh</button></div>
            </form>
        </details></c:if>
        <c:if test="${not empty daXacMinh}">
        <details class="em-doi"><summary>Bỏ email này</summary>
            <form class="form" method="post" action="<c:url value='/ho-so'/>"><input type="hidden" name="csrf" value="<c:out value='${csrf}'/>"><input type="hidden" name="step" value="bo">
                <div class="fld em-hep"><label for="em-pw2">Mật khẩu hiện tại</label><input id="em-pw2" name="password" type="password" autocomplete="current-password" maxlength="256" required></div>
                <div class="form-foot"><button class="btn btn-do" type="submit">Bỏ email nhận mã</button></div>
            </form>
        </details></c:if>
    </div>
</section>
<section class="card cd" id="phien" aria-labelledby="ss-h">
    <div class="card-h"><h2 id="ss-h">Thiết bị đang đăng nhập</h2></div>
    <ul class="rows"><c:forEach var="s" items="${sessions}">
        <li class="row"><div class="row-t"><b><c:out value="${s.dev}"/></b><span class="row-m">Bắt đầu <c:out value="${ui:dt(fn:substring(s.last, 0, 16))}"/></span></div>
            <c:choose>
            <c:when test="${s.current}"><span class="muted">Đang dùng</span></c:when>
            <c:otherwise><form class="row-a" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
                <input type="hidden" name="action" value="revokeSession"><input type="hidden" name="back" value="/ho-so?muc=bao-mat"><input type="hidden" name="id" value="<c:out value='${s.id}'/>">
                <button class="btn btn-sm" type="submit">Đăng xuất</button></form></c:otherwise>
            </c:choose></li>
    </c:forEach></ul>
    <c:if test="${fn:length(sessions) gt 1}">
    <form class="card-b" method="post" action="<c:url value='/thao-tac'/>" data-confirm="Đăng xuất tài khoản khỏi mọi nơi khác? Nơi bạn đang dùng vẫn giữ nguyên."><%@ include file="parts/command.jspf" %>
        <input type="hidden" name="action" value="logoutOthers"><input type="hidden" name="back" value="/ho-so?muc=bao-mat">
        <button class="btn btn-do" type="submit">Đăng xuất khỏi ${fn:length(sessions) - 1} nơi khác</button></form></c:if>
    <p class="card-f muted">Không gửi mật khẩu hay mã xác minh cho bất kỳ ai, kể cả bộ phận quản trị.</p>
</section>
</c:when>

<c:when test="${tab eq 'thong-bao'}">
<c:set var="veLai" value="/ho-so?muc=thong-bao"/>
<c:set var="bat" value="${prefs.master.types}"/>
<section class="card cd nhom" aria-labelledby="tb-1">
    <div class="nhom-dau"><div><h2 id="tb-1">Báo trong phần mềm</h2><p>Hiện ở chuông thông báo và trang Thông báo.</p></div>
        <t:congTac group="master" key="types" on="${bat}" label="Báo trong phần mềm" back="${veLai}"/></div>
    <ul class="rows${bat ? '' : ' tat'}">
    <%-- Chỉ hiện loại đang được gửi: quản trị viên không có việc, lịch, văn bản. --%>
    <c:forEach var="ty" items="${prefs.types}"><c:if test="${ty.key ne 'ai' and (not isAdmin or ty.key eq 'support' or ty.key eq 'system')}">
        <li class="row"><span><c:out value="${fn:replace(ty.label, ' / ', ' hoặc ')}"/></span>
        <c:choose>
            <c:when test="${ty.locked}"><span class="muted luon">Luôn bật</span></c:when>
            <c:otherwise><t:congTac group="types" key="${ty.key}" on="${ty.app}" off="${not bat}" label="${ty.label}" back="${veLai}"/></c:otherwise>
        </c:choose></li>
    </c:if></c:forEach>
    </ul>
</section>
<section class="card cd nhom" aria-labelledby="tb-day" data-bao-day data-khoa="${pushKey}" data-csrf="<c:out value='${csrf}'/>">
    <div class="nhom-dau"><div><h2 id="tb-day">Thông báo đẩy</h2><p>Báo ngay trên máy tính hoặc điện thoại này, kể cả khi đã đóng trang. Bật riêng cho từng trình duyệt.</p>
        <p data-ghi aria-live="polite">Cần bật JavaScript để dùng mục này.</p></div>
        <button class="tgl" type="button" role="switch" aria-checked="false" aria-label="Thông báo đẩy" disabled><i></i></button></div>
</section>
<c:if test="${not isAdmin}">
<c:set var="bat" value="${prefs.master.remind}"/>
<section class="card cd nhom" aria-labelledby="tb-2">
    <div class="nhom-dau"><div><h2 id="tb-2">Nhắc hạn</h2><p>Nhắc việc bạn đang làm khi gần đến hạn.</p></div>
        <t:congTac group="master" key="remind" on="${bat}" label="Nhắc hạn" back="${veLai}"/></div>
    <ul class="rows${bat ? '' : ' tat'}">
    <c:forEach var="i" items="${[['d3','Còn 3 ngày'],['h24','Còn 24 giờ'],['h3','Còn 3 giờ'],['overdue','Đã quá hạn'],['docDue','Văn bản đến có hạn mà chưa giao việc']]}">
        <li class="row"><span>${i[1]}<c:if test="${i[0] eq 'docDue' and not (workspace.org.remindOn and workspace.org.remindDocs)}"><small class="row-m">Đơn vị đang tắt loại nhắc này</small></c:if></span>
            <t:congTac group="remind" key="${i[0]}" on="${prefs.remind[i[0]]}" off="${not bat}" label="${i[1]}" back="${veLai}"/></li>
    </c:forEach>
    </ul>
</section>
<c:set var="bat" value="${prefs.quiet.on}"/>
<section class="card cd nhom" aria-labelledby="tb-3">
    <div class="nhom-dau"><div><h2 id="tb-3">Giờ yên lặng</h2><p>Trong khoảng này không nhắc hạn và không hiện thông báo đẩy.</p></div>
        <t:congTac group="quiet" key="on" on="${bat}" label="Giờ yên lặng" back="${veLai}"/></div>
    <div class="gio-hang${bat ? '' : ' tat'}">
    <c:forEach var="i" items="${[['from','Từ'],['to','Đến']]}">
        <form class="gio" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
            <input type="hidden" name="action" value="setPref"><input type="hidden" name="group" value="quiet"><input type="hidden" name="key" value="${i[0]}">
            <input type="hidden" name="kind" value="text"><input type="hidden" name="back" value="${veLai}">
            <fieldset class="tron" ${bat ? '' : 'disabled'}><t:timePair field="value" label="${i[1]}" value="${prefs.quiet[i[0]]}"/>
            <button class="btn btn-sm" type="submit" aria-label="Lưu giờ: ${i[1]}">Lưu</button></fieldset></form>
    </c:forEach>
    </div>
</section>
<c:set var="bat" value="${prefs.master.digest}"/>
<section class="card cd nhom" aria-labelledby="tb-4">
    <div class="nhom-dau"><div><h2 id="tb-4">Bản tin</h2><p>Gom việc trong ngày, trong tuần thành một thông báo. Không có gì để báo thì không gửi.</p></div>
        <t:congTac group="master" key="digest" on="${bat}" label="Bản tin" back="${veLai}"/></div>
    <ul class="rows${bat ? '' : ' tat'}">
        <li class="row"><span>Bản tin sáng, vào ngày làm việc</span><t:congTac group="digest" key="daily" on="${prefs.digest.daily}" off="${not bat}" label="Bản tin sáng" back="${veLai}"/></li>
        <li class="row co-gio"><form class="gio" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
            <input type="hidden" name="action" value="setPref"><input type="hidden" name="group" value="digest"><input type="hidden" name="key" value="at">
            <input type="hidden" name="kind" value="text"><input type="hidden" name="back" value="${veLai}">
            <fieldset class="tron" ${bat and prefs.digest.daily ? '' : 'disabled'}><t:timePair field="value" label="Gửi lúc" value="${prefs.digest.at}"/>
            <button class="btn btn-sm" type="submit" aria-label="Lưu giờ gửi bản tin">Lưu</button></fieldset></form></li>
        <li class="row"><span>Tổng kết tuần, 16:30 thứ Sáu</span><t:congTac group="digest" key="weekly" on="${prefs.digest.weekly}" off="${not bat}" label="Tổng kết tuần" back="${veLai}"/></li>
    </ul>
</section>
</c:if>
</c:when>

<c:when test="${tab eq 'giao-dien'}">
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

<c:otherwise>
<section class="card cd" aria-labelledby="qm-h">
    <div class="card-h"><h2 id="qm-h">Bạn đang làm được</h2></div>
    <c:choose>
    <c:when test="${empty myPerms}"><p class="empty">${isAdmin ? 'Bạn chưa được cấp quyền quản trị nào.' : 'Bạn làm việc được giao, lập lịch và gửi văn bản của mình. Quyền khác do lãnh đạo ủy quyền.'}</p></c:when>
    <c:otherwise><ul class="card-b quyen-co"><c:forEach var="p" items="${myPerms}"><li><svg class="ic" aria-hidden="true"><use href="#i-check"/></svg><c:out value="${p}"/></li></c:forEach></ul></c:otherwise>
    </c:choose>
</section>
<section class="card cd" aria-labelledby="qu-h">
    <div class="card-h"><h2 id="qu-h">Ai cấp cho bạn</h2><c:if test="${not isAdmin}"><a href="<c:url value='/uy-quyen'/>">Xem ủy quyền</a></c:if></div>
    <c:if test="${empty myGrants}"><p class="empty">Chưa có ai cấp quyền cho bạn.</p></c:if>
    <ul class="rows"><c:forEach var="g" items="${myGrants}">
        <li class="row"><div class="row-t"><b><c:out value="${g.title}"/></b>
            <span class="row-m"><c:forEach var="p" items="${g.permLabels}" varStatus="st"><c:out value="${p}"/><c:if test="${not st.last}">, </c:if></c:forEach></span>
            <span class="row-m"><c:if test="${not isAdmin}"><c:out value="${g.dept eq '*' ? 'Toàn xã' : departments[g.dept]}"/>, </c:if>từ <c:out value="${ui:d(g.start)}"/> đến <c:out value="${empty g.end ? 'khi thu hồi' : ui:d(g.end)}"/></span></div>
            <span class="muted"><c:out value="${g.stateLabel}"/></span></li>
    </c:forEach></ul>
</section>
</c:otherwise>
</c:choose>
<c:if test="${tab eq 'thong-bao'}"><script src="<c:url value='/assets/bao-day.js?v=${v}'/>" defer></script></c:if>
<%@ include file="parts/footer.jspf" %>
