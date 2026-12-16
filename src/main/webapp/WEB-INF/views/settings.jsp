<%@ include file="parts/header.jspf" %>
<div class="phead">
    <div class="phead-t"><h1>Cấu hình và tùy chọn</h1>
        <p class="psub">Tùy chọn của riêng bạn<c:if test="${isLeader}"> và cấu hình chung của UBND xã</c:if>. Thay đổi có hiệu lực ngay.</p></div>
</div>

<nav class="tabs" aria-label="Nhóm cấu hình">
    <a class="tab" href="#giao-dien">Giao diện</a><a class="tab" href="#thong-bao">Thông báo</a><a class="tab" href="#nhac-viec">Nhắc việc và giờ yên lặng</a>
    <c:if test="${isLeader}"><a class="tab" href="#to-chuc">Cấu hình UBND xã</a><a class="tab" href="#ho-tro">Yêu cầu hỗ trợ</a></c:if>
</nav>

<section class="card" id="giao-dien" aria-labelledby="gd-h">
    <div class="card-h"><h2 id="gd-h">Giao diện</h2><span class="meta">Lưu trên máy và trình duyệt này, đổi là thấy ngay</span></div>
    <form class="card-b form disp-grid" data-display>
        <c:forEach var="grp" items="${[['theme','Màu nền',[['sang','Sáng'],['toi','Tối'],['he-thong','Theo máy']]],['co','Cỡ chữ',[['nho','Nhỏ'],['vua','Vừa'],['lon','Lớn'],['rat-lon','Rất lớn']]],['font','Phông chữ',[['mac-dinh','Không chân (mặc định)'],['chan','Có chân'],['he-thong','Phông của máy']]]]}">
            <fieldset><legend><c:out value="${grp[1]}"/></legend>
                <div class="disp-opts"><c:forEach var="op" items="${grp[2]}">
                    <label class="disp-op"><input type="radio" name="${grp[0]}" value="${op[0]}"> <c:out value="${op[1]}"/></label>
                </c:forEach></div>
            </fieldset>
        </c:forEach>
        <p class="hint">Các tùy chọn này chỉ lưu trên máy đang dùng, vì mỗi máy (điện thoại, máy tính cơ quan) có thể cần cỡ chữ khác nhau.</p>
    </form>
</section>

<section class="card" id="thong-bao" aria-labelledby="nt-h">
    <div class="card-h"><h2 id="nt-h">Nhận thông báo qua kênh nào</h2><span class="meta">Thông báo bảo mật luôn bật</span></div>
    <div class="tbl-wrap">
    <table class="tbl pref-tbl">
        <caption class="sr-only">Kênh nhận cho từng loại thông báo</caption>
        <thead><tr><th scope="col">Loại thông báo</th><th scope="col">Trong ứng dụng</th><th scope="col">Email</th><th scope="col">Đẩy</th><th scope="col">Zalo</th></tr></thead>
        <tbody>
        <c:forEach var="ty" items="${prefs.types}">
            <tr><th scope="row"><c:out value="${ty.label}"/></th>
            <c:forEach var="ch" items="${['app','email','push','zalo']}">
                <td><c:choose>
                    <c:when test="${ch ne 'app'}"><span class="hint">Chưa kết nối</span></c:when>
                    <c:when test="${ty.locked}"><span class="stp st-done">Luôn bật</span></c:when>
                    <c:otherwise>
                    <form method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
                        <input type="hidden" name="action" value="setPref"><input type="hidden" name="group" value="types"><input type="hidden" name="key" value="<c:out value='${ty.key}'/>">
                        <input type="hidden" name="kind" value="channel"><input type="hidden" name="channel" value="${ch}"><input type="hidden" name="value" value="${not ty[ch]}">
                        <input type="hidden" name="back" value="/cai-dat">
                        <button class="tgl ${ty[ch] ? 'on' : ''}" type="submit" aria-pressed="${ty[ch]}" aria-label="${fn:escapeXml(ty.label)}: trong ứng dụng"><span></span><c:out value="${ty[ch] ? 'Bật' : 'Tắt'}"/></button>
                    </form></c:otherwise>
                </c:choose></td>
            </c:forEach></tr>
        </c:forEach>
        </tbody>
    </table>
    </div>
</section>

<section class="card" id="nhac-viec" aria-labelledby="rm-h">
    <div class="card-h"><h2 id="rm-h">Nhắc việc, giờ yên lặng, bản tin</h2></div>
    <div class="card-b pref-grid">
        <c:set var="toggles" value="${[['remind','h24','Nhắc trước hạn 24 giờ'],['remind','h3','Nhắc trước hạn 3 giờ'],['remind','overdue','Nhắc khi đã quá hạn'],['quiet','on','Không gửi thông báo trong giờ yên lặng'],['digest','daily','Bản tin buổi sáng'],['digest','weekly','Tổng kết cuối tuần']]}"/>
        <c:forEach var="tg" items="${toggles}"><c:set var="cur" value="${prefs[tg[0]][tg[1]]}"/>
            <form class="pref-row" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
                <input type="hidden" name="action" value="setPref"><input type="hidden" name="group" value="${tg[0]}"><input type="hidden" name="key" value="${tg[1]}">
                <input type="hidden" name="kind" value="bool"><input type="hidden" name="value" value="${not cur}"><input type="hidden" name="back" value="/cai-dat">
                <span><c:out value="${tg[2]}"/></span>
                <button class="tgl ${cur ? 'on' : ''}" type="submit" aria-pressed="${cur}" aria-label="${fn:escapeXml(tg[2])}"><span></span><c:out value="${cur ? 'Bật' : 'Tắt'}"/></button></form>
        </c:forEach>
        <c:forEach var="tm" items="${[['quiet','from','Giờ yên lặng bắt đầu'],['quiet','to','Giờ yên lặng kết thúc'],['digest','at','Giờ gửi bản tin buổi sáng']]}">
            <form class="pref-row form" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
                <input type="hidden" name="action" value="setPref"><input type="hidden" name="group" value="${tm[0]}"><input type="hidden" name="key" value="${tm[1]}">
                <input type="hidden" name="kind" value="text"><input type="hidden" name="back" value="/cai-dat">
                <label for="t-${tm[0]}-${tm[1]}"><c:out value="${tm[2]}"/></label>
                <span class="pref-inline"><input id="t-${tm[0]}-${tm[1]}" name="value" type="time" value="<c:out value='${prefs[tm[0]][tm[1]]}'/>" required><button class="btn btn-sm" type="submit">Lưu</button></span></form>
        </c:forEach>
    </div>
</section>

<c:if test="${isLeader}">
<section class="card" id="to-chuc" aria-labelledby="org-h">
    <div class="card-h"><h2 id="org-h">Cấu hình UBND xã</h2><span class="meta">Chỉ lãnh đạo xã được sửa</span></div>
    <form class="card-b form" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
        <input type="hidden" name="action" value="saveOrgSettings">
        <div class="form-grid">
            <div class="fld"><label for="o-from">Giờ làm việc từ</label><input id="o-from" name="workFrom" type="time" value="<c:out value='${org.workFrom}'/>" required></div>
            <div class="fld"><label for="o-to">Đến</label><input id="o-to" name="workTo" type="time" value="<c:out value='${org.workTo}'/>" required></div>
            <div class="fld"><label for="o-remind">Nhắc trước hạn</label><input id="o-remind" name="remindBefore" maxlength="80" value="<c:out value='${org.remindBefore}'/>"></div>
        </div>
        <label class="check"><input type="checkbox" name="escalateLate" value="true" <c:if test="${org.escalateLate}">checked</c:if>> Báo lãnh đạo khi việc quá hạn</label>
        <dl class="facts sec-gap">
            <dt>Ngày làm việc</dt><dd><c:out value="${org.workDays}"/>, nghỉ trưa <c:out value="${org.lunch}"/></dd>
            <dt>Hạn mặc định</dt><dd>Khẩn <c:out value="${org.dueDefault.urgent}"/> ngày, cao <c:out value="${org.dueDefault.high}"/>, trung bình <c:out value="${org.dueDefault.med}"/>, thấp <c:out value="${org.dueDefault.low}"/></dd>
            <dt>Sổ văn bản</dt><dd><c:forEach var="b" items="${org.books}" varStatus="st"><c:out value="${b.name}"/> (số tiếp theo <c:out value="${b.next}"/>)<c:if test="${not st.last}">; </c:if></c:forEach></dd>
            <dt>Quy tắc duyệt</dt><dd>Trả lại phải có lý do; không ai được tự duyệt việc của mình</dd>
            <dt>Kết nối</dt><dd>Trục văn bản <c:out value="${org.integ.ioffice}"/>, ký số <c:out value="${org.integ.sign}"/>, email <c:out value="${org.integ.email}"/>, Zalo <c:out value="${org.integ.zalo}"/>, SMS <c:out value="${org.integ.sms}"/></dd>
            <dt>Trợ lý</dt><dd>Không đưa tài liệu mật vào trợ lý. Nơi xử lý: <c:out value="${org.ai.host}"/></dd>
        </dl>
        <div class="form-foot"><button class="btn btn-p" type="submit">Lưu cấu hình</button></div>
    </form>
</section>

<section class="card" id="ho-tro" aria-labelledby="sp-h">
    <div class="card-h"><h2 id="sp-h">Yêu cầu hỗ trợ từ đội vận hành</h2><span class="meta">Đội vận hành chỉ xem được đúng phạm vi và thời gian bạn cấp</span></div>
    <c:if test="${empty supportRequests}"><p class="empty">Chưa có yêu cầu hỗ trợ nào.</p></c:if>
    <ul class="rows"><c:forEach var="sr" items="${supportRequests}">
        <li class="row sr-row"><div class="row-t"><b><c:out value="${sr.reason}"/></b>
            <span class="row-m"><span><c:out value="${sr.by}"/></span><span><c:out value="${ui:dt(sr.at)}"/></span><span>Xin <c:out value="${sr.durReq}"/></span></span>
            <span class="perm-list"><c:forEach var="sc" items="${sr.scopeReq}"><span class="perm"><c:out value="${sc}"/></span></c:forEach></span>
            <c:if test="${sr.status eq 'granted'}"><span class="hint">Được xem đến <c:out value="${ui:dt(sr.expiresAt)}"/></span></c:if></div>
            <div class="row-a">
            <c:choose>
                <c:when test="${sr.status eq 'pending'}">
                    <form class="form sr-form" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
                        <input type="hidden" name="action" value="communeDecide"><input type="hidden" name="id" value="<c:out value='${sr.id}'/>">
                        <c:forEach var="sc" items="${sr.scopeReq}"><label class="check"><input type="checkbox" name="scope" value="<c:out value='${sc}'/>" checked> <c:out value="${sc}"/></label></c:forEach>
                        <span class="pref-inline"><label for="h-${sr.id}">Số giờ</label><input id="h-${sr.id}" name="hours" type="number" min="0.5" max="<c:out value='${sr.maxHours}'/>" step="0.5" value="<c:out value='${sr.defaultHours}'/>" required></span>
                        <span class="pref-inline"><button class="btn btn-sm btn-p" type="submit" name="decision" value="grant">Cho phép</button>
                            <button class="btn btn-sm btn-do" type="submit" name="decision" value="reject" formnovalidate>Từ chối</button></span></form>
                </c:when>
                <c:when test="${sr.status eq 'granted'}">
                    <span class="stp st-done">Đã cho phép</span>
                    <form method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
                        <input type="hidden" name="action" value="revokeSupport"><input type="hidden" name="id" value="<c:out value='${sr.id}'/>">
                        <button class="btn btn-sm btn-g" type="submit">Thu hồi ngay</button></form>
                </c:when>
                <c:otherwise><span class="stp ${sr.status eq 'rejected' ? 'st-bad' : 'st-todo'}"><c:out value="${sr.status eq 'rejected' ? 'Đã từ chối' : (sr.status eq 'expired' ? 'Hết hạn' : 'Đã thu hồi')}"/></span></c:otherwise>
            </c:choose></div></li>
    </c:forEach></ul>
</section>
</c:if>
<%@ include file="parts/footer.jspf" %>
