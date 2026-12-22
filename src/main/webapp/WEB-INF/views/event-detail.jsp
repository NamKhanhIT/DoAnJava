<%@ include file="parts/header.jspf" %>
<%-- Chi tiết lịch công tác --%>
<c:set var="daHuy" value="${event.status eq 'cancelled'}"/><c:set var="suaDuoc" value="${event.organiser and not daHuy}"/>
<a class="ve" href="<c:url value='/lich?ngay=${fn:substring(event.start, 0, 10)}'/>"><svg class="ic ic-sm" aria-hidden="true"><use href="#i-left"/></svg>Lịch công tác</a>
<div class="phead">
    <div class="phead-t"><h1><c:out value="${event.title}"/></h1>
        <p class="psub"><c:out value="${event.multiDay ? '' : ui:d(event.start)}"/><c:if test="${not event.multiDay}">, </c:if><c:out value="${event.time}"/><c:if test="${not empty event.place}">, <c:out value="${event.place}"/></c:if></p></div>
    <div class="actions">
        <c:if test="${suaDuoc}"><a class="btn" href="#sua-lich">Sửa lịch</a><a class="btn btn-do" href="#huy-lich">Hủy lịch</a></c:if>
    </div>
</div>
<c:if test="${daHuy}"><p class="callout bad"><svg class="ic" aria-hidden="true"><use href="#i-alert"/></svg><span>Lịch này đã hủy.</span></p></c:if>
<c:if test="${not empty event.conflictWith}"><p class="callout bad" role="alert"><svg class="ic" aria-hidden="true"><use href="#i-alert"/></svg><span>Trùng giờ với <c:forEach var="w" items="${event.conflictWith}" varStatus="st"><b><c:out value="${w}"/></b>${st.last ? '.' : '; '}</c:forEach>
    <c:if test="${suaDuoc}"><a href="#sua-lich">Đổi giờ</a></c:if></span></p></c:if>

<c:if test="${suaDuoc}">
<dialog class="truot" id="sua-lich" aria-labelledby="sua-h">
    <div class="card-h"><h2 id="sua-h">Sửa lịch</h2><a class="btn btn-g btn-ic" href="#noi-dung" data-dong-truot aria-label="Đóng biểu mẫu"><svg class="ic" aria-hidden="true"><use href="#i-close"/></svg></a></div>
    <form class="card-b form" method="post" action="<c:url value='/thao-tac'/>" enctype="multipart/form-data">
        <%@ include file="parts/command.jspf" %><input type="hidden" name="action" value="updateEvent"><input type="hidden" name="id" value="<c:out value='${event.id}'/>">
        <%@ include file="parts/event-fields.jspf" %>
        <div class="fld"><label for="edit-reason">Lý do thay đổi (bắt buộc khi đổi giờ)</label><input id="edit-reason" name="reason" maxlength="500"></div>
        <div class="form-foot"><button class="btn btn-p" type="submit">Lưu thay đổi</button><span class="hint">Đổi giờ thì mọi người phải trả lời lại.</span></div>
    </form>
</dialog>
<dialog class="truot" id="huy-lich" aria-labelledby="huy-h">
    <div class="card-h"><h2 id="huy-h">Hủy lịch</h2><a class="btn btn-g btn-ic" href="#noi-dung" data-dong-truot aria-label="Đóng biểu mẫu"><svg class="ic" aria-hidden="true"><use href="#i-close"/></svg></a></div>
    <form class="card-b form" method="post" action="<c:url value='/thao-tac'/>" data-confirm="Hủy lịch này? Người tham dự sẽ nhận thông báo.">
        <%@ include file="parts/command.jspf" %><input type="hidden" name="action" value="cancelEvent"><input type="hidden" name="id" value="<c:out value='${event.id}'/>">
        <div class="fld"><label for="cancel-reason">Lý do hủy</label><input id="cancel-reason" name="reason" maxlength="500" required></div>
        <div class="form-foot"><button class="btn btn-do" type="submit">Hủy lịch</button></div></form>
</dialog>
</c:if>

<div class="grid-2">
<div class="col">
    <section class="card" aria-labelledby="tt-h">
        <div class="card-h"><h2 id="tt-h">Thông tin</h2><c:if test="${event.status eq 'changed'}"><span class="stp st-review">Đã đổi giờ<c:if test="${not empty event.origStart}">, trước là <c:out value="${ui:dt(event.origStart)}"/></c:if></span></c:if></div>
        <div class="card-b"><dl class="facts">
            <dt>Thời gian</dt><dd><c:out value="${event.time}"/><c:if test="${not event.multiDay}">, <c:out value="${ui:d(event.start)}"/></c:if></dd>
            <dt>Địa điểm</dt><dd><c:out value="${event.place}" default="Chưa có"/></dd>
            <dt>Chủ trì</dt><dd><c:out value="${people[event.host]}"/></dd>
            <dt>Ai xem được</dt><dd>${event.scope eq 'personal' ? 'Chỉ chủ trì và người tạo' : 'Người được mời cùng xem'}</dd>
            <c:if test="${not empty event.desc}"><dt>Ghi chú</dt><dd class="prose"><c:out value="${event.desc}"/></dd></c:if>
        </dl></div>
    </section>
    <c:if test="${event.canRespond}">
    <section class="card" aria-labelledby="tl-h">
        <div class="card-h"><h2 id="tl-h">Bạn có tham dự không?</h2></div>
        <div class="card-b"><c:set var="rid" value="${event.id}"/><c:set var="mine" value="${event.myResponse}"/><c:set var="note" value="${event.respNote[account.id]}"/><c:set var="back" value=""/>
            <%@ include file="parts/rsvp-form.jspf" %></div>
    </section>
    </c:if>
    <c:if test="${not empty event.docs or not empty event.files}">
    <section class="card" aria-labelledby="vb-h">
        <div class="card-h"><h2 id="vb-h">Giấy mời và văn bản kèm theo</h2></div>
        <ul class="rows"><c:set var="soThay" value="0"/>
            <c:forEach var="x" items="${workspace.docs}"><c:if test="${event.docs.contains(x.id)}"><c:set var="soThay" value="${soThay + 1}"/><c:url value="/van-ban/chi-tiet" var="vbUrl"><c:param name="id" value="${x.id}"/></c:url>
                <li class="row"><div class="row-t"><a href="<c:out value='${vbUrl}'/>"><c:out value="${x.title}"/></a><span class="row-m"><span><c:out value="${x.type}" default="Văn bản"/><c:if test="${not empty x.no}"> <c:out value="${x.no}"/></c:if></span><c:if test="${x.dir eq 'in' and not empty x.issuer}"><span><c:out value="${x.issuer}"/></span></c:if></span></div></li></c:if></c:forEach>
            <c:forEach var="tepLich" items="${event.files}"><c:url value="/tep" var="tepUrl"><c:param name="id" value="${tepLich.id}"/></c:url>
                <li class="row"><div class="row-t"><c:choose><c:when test="${tepLich.stored}"><a href="<c:out value='${tepUrl}'/>" data-xem-tep="<c:out value='${tepLich.id}'/>" data-ten="<c:out value='${tepLich.name}'/>"><c:out value="${tepLich.name}"/></a></c:when><c:otherwise><c:out value="${tepLich.name}"/></c:otherwise></c:choose></div></li></c:forEach>
        </ul>
        <c:if test="${fn:length(event.docs) gt soThay}"><p class="card-f muted">${fn:length(event.docs) - soThay} văn bản nằm ngoài phạm vi bạn được xem.</p></c:if>
    </section>
    </c:if>
</div>
<aside class="col">
    <section class="card" aria-labelledby="nd-h">
        <div class="card-h"><h2 id="nd-h">Người tham dự</h2><span class="meta">${fn:length(event.att)} người</span></div>
        <div class="card-b"><c:set var="lich" value="${event}"/><%@ include file="parts/nguoi-du.jspf" %></div>
    </section>
    <c:if test="${not empty event.history}">
    <section class="card" aria-labelledby="ls-h"><div class="card-h"><h2 id="ls-h">Lịch sử</h2></div>
        <div class="card-b"><ol class="timeline"><c:forEach var="h" items="${event.history}">
            <li><div class="tl-c"><c:choose><c:when test="${h.type eq 'respond'}">Trả lời: <c:out value="${rsvp[h.text]}" default="${h.text}"/></c:when><c:otherwise><c:out value="${h.text}" default="${h.reason}"/></c:otherwise></c:choose>
                <div class="tl-m"><c:out value="${people[h.by]}"/>, <c:out value="${ui:dt(h.at)}"/></div></div></li></c:forEach></ol></div></section>
    </c:if>
</aside>
</div>

<c:set var="ketLuanLoai" value="event"/><c:set var="ketLuanMa" value="${event.id}"/><c:set var="ketLuan" value="${event.conclusion}"/>
<%@ include file="parts/bang-nhap.jspf" %>
<c:if test="${suaDuoc}">
    <%-- Bảng nháp đang mở đã tự nạp chon-nguoi.js. --%>
    <c:if test="${bnDaGiao or not maySplit}"><script src="<c:url value='/assets/chon-nguoi.js?v=${v}'/>" defer></script></c:if>
    <script src="<c:url value='/assets/chon-tep.js?v=${v}'/>" defer></script>
    <script src="<c:url value='/assets/lich.js?v=${v}'/>" defer></script>
</c:if>
<%@ include file="parts/footer.jspf" %>
