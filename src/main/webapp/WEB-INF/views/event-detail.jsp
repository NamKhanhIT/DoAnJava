<%@ include file="parts/header.jspf" %>
<div class="phead">
    <div class="phead-t"><p class="eyebrow">Lịch công tác</p><h1><c:out value="${event.title}"/></h1>
        <div class="row-m"><span class="stp ${event.status eq 'cancelled' ? 'st-bad' : (event.status eq 'changed' ? 'st-review' : 'st-info')}"><c:out value="${eventStatuses[event.status]}" default="Đã lên lịch"/></span>
            <span><svg class="ic ic-sm"><use href="#i-clock"/></svg> <c:out value="${ui:dt(event.start)}"/> – <c:out value="${ui:hm(event.end)}"/></span>
            <c:if test="${not empty event.place}"><span><svg class="ic ic-sm"><use href="#i-pin"/></svg> <c:out value="${event.place}"/></span></c:if>
            <span class="tag"><c:out value="${event.scope eq 'personal' ? 'Cá nhân (chỉ bạn xem được)' : 'Lịch chung'}"/></span></div></div>
    <a class="btn btn-g" href="<c:url value='/lich'/>">Lịch công tác</a>
</div>
<c:if test="${not empty event.conflictWith}">
<p class="callout bad" role="alert"><svg class="ic"><use href="#i-alert"/></svg><span><b>Cảnh báo trùng giờ:</b>
    lịch này (<c:out value="${event.time}"/>, <c:out value="${ui:d(event.start)}"/>) trùng khung giờ với
    <c:forEach var="w" items="${event.conflictWith}" varStatus="st"><b><c:out value="${w}"/></b><c:if test="${not st.last}">; </c:if></c:forEach>.
    Hệ thống chỉ cảnh báo, bạn quyết định giữ nguyên hay đổi giờ<c:if test="${event.organiser}"> ở mục Cập nhật lịch bên dưới</c:if>.</span></p>
</c:if>
<div class="grid-2">
<div class="col">
    <section class="card">
        <div class="card-h"><h2>Phản hồi lời mời</h2></div>
        <div class="card-b">
        <c:choose>
            <c:when test="${event.status eq 'cancelled'}"><p class="callout bad"><svg class="ic"><use href="#i-alert"/></svg><span>Lịch đã hủy.</span></p></c:when>
            <c:when test="${event.canRespond}">
                <c:set var="mine" value="${event.myResponse}"/>
                <p>Phản hồi của bạn: <b><c:out value="${rsvp[mine]}" default="Chưa phản hồi"/></b></p>
                <form class="form-foot" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %><input type="hidden" name="action" value="respond">
                    <input type="hidden" name="id" value="<c:out value='${event.id}'/>">
                    <button class="btn ${mine eq 'accepted' ? 'btn-ok' : ''}" type="submit" name="response" value="accepted" aria-pressed="${mine eq 'accepted'}">Tham dự</button>
                    <button class="btn ${mine eq 'tentative' or mine eq 'maybe' ? 'btn-s' : ''}" type="submit" name="response" value="tentative" aria-pressed="${mine eq 'tentative' or mine eq 'maybe'}">Chờ</button>
                    <button class="btn ${mine eq 'declined' ? 'btn-do' : ''}" type="submit" name="response" value="declined" aria-pressed="${mine eq 'declined'}">Từ chối</button>
                </form>
                <p class="hint">Chọn Chờ khi chưa chắc tham dự. Lịch bạn đã từ chối không còn tính vào cảnh báo trùng giờ.</p>
            </c:when>
            <c:when test="${event.organiser}"><p>Bạn là người tổ chức lịch này, không cần phản hồi tham dự.</p></c:when>
            <c:otherwise><p>Bạn không có trong danh sách tham dự nên không phản hồi được.</p></c:otherwise>
        </c:choose>
        <c:if test="${not empty event.desc}"><p class="prose sec-gap"><c:out value="${event.desc}"/></p></c:if>
        </div>
    </section>
    <c:if test="${event.status ne 'cancelled' and event.organiser}">
    <section class="card">
        <div class="card-h"><h2>Cập nhật lịch</h2></div>
        <form class="card-b form" method="post" action="<c:url value='/thao-tac'/>">
            <%@ include file="parts/command.jspf" %><input type="hidden" name="action" value="updateEvent">
            <input type="hidden" name="id" value="<c:out value='${event.id}'/>">
            <%@ include file="parts/event-fields.jspf" %>
            <div class="fld"><label for="edit-reason">Lý do thay đổi</label><input id="edit-reason" name="reason"></div>
            <div class="form-foot"><button class="btn btn-p" type="submit">Lưu chỉnh sửa</button></div>
        </form>
    </section>
    <section class="card">
        <div class="card-h"><h2>Hủy lịch</h2></div>
        <form class="card-b form" method="post" action="<c:url value='/thao-tac'/>" data-confirm="Hủy lịch này? Người tham dự sẽ nhận thông báo."><%@ include file="parts/command.jspf" %><input type="hidden" name="action" value="cancelEvent">
            <input type="hidden" name="id" value="<c:out value='${event.id}'/>">
            <div class="fld"><label for="cancel-reason">Lý do hủy</label><input id="cancel-reason" name="reason" required></div>
            <div class="form-foot"><button class="btn btn-do" type="submit">Hủy lịch</button></div></form>
    </section>
    </c:if>
</div>
<aside class="col">
    <section class="card">
        <div class="card-h"><h2>Thành phần</h2><span class="meta"><c:out value="${fn:length(event.att)}"/> người</span></div>
        <div class="card-b">
            <dl class="facts"><dt>Chủ trì</dt><dd><t:av uid="${event.host}" name="${true}"/></dd></dl>
            <ul class="cl sec-gap">
                <c:forEach var="aid" items="${event.att}">
                    <li><t:av uid="${aid}" name="${true}"/><span class="cl-t"></span>
                        <c:set var="r" value="${event.resp[aid]}"/>
                        <span class="stp ${r eq 'accepted' ? 'st-done' : (r eq 'declined' ? 'st-bad' : (r eq 'tentative' or r eq 'maybe' ? 'st-review' : 'st-todo'))}"><c:out value="${rsvp[r]}" default="Chưa phản hồi"/></span></li>
                </c:forEach>
            </ul>
        </div>
    </section>
    <c:if test="${not empty event.history}">
    <section class="card"><div class="card-h"><h2>Lịch sử điều chỉnh</h2></div>
        <div class="card-b"><ol class="timeline"><c:forEach var="h" items="${event.history}">
            <li><div class="tl-c"><c:out value="${h.text}" default="${h.reason}"/> · <c:out value="${people[h.by]}"/><br><span class="tl-m"><c:out value="${ui:dt(h.at)}"/></span></div></li>
        </c:forEach></ol></div></section>
    </c:if>
</aside>
</div>
<%@ include file="parts/footer.jspf" %>
