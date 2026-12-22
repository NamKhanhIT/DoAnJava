<%@ include file="parts/header.jspf" %>
<%-- Chi tiết một phiếu, dùng chung cho người gửi, lãnh đạo xã và quản trị --%>
<c:set var="tk" value="${ticket}"/>
<c:set var="hoTro" value="${tk.kind eq 'support'}"/>
<c:set var="dong" value="${tk.status eq 'closed'}"/>
<c:set var="veLai" value="/ho-tro/chi-tiet?id=${tk.id}"/>
<a class="link ht-lui" href="<c:url value='${isAdmin ? (hoTro ? "/quan-tri/ho-tro" : "/quan-tri/gop-y") : (hoTro ? "/ho-tro" : "/gop-y")}'/>"><svg class="ic" aria-hidden="true"><use href="#i-left"/></svg>${hoTro ? 'Hỗ trợ' : 'Góp ý, phản ánh'}</a>
<div class="phead"><div class="phead-t"><h1><c:out value="${tk.title}"/></h1>
    <p class="psub"><c:out value="${tk.code}"/>, <c:out value="${tk.byName}"/> gửi <c:out value="${ui:dt(tk.at)}"/></p></div>
    <span class="tt"><t:glyph st="${tk.glyph}" late="${tk.late}"/><c:out value="${tk.statusLabel}"/></span>
</div>
<%@ include file="parts/du-lieu-xem.jspf" %>
<div class="ht-cot">
<div class="col">
<section class="card ht-the" aria-label="Trao đổi">
    <ol class="tin">
        <li><div class="tin-ai"><b><c:out value="${tk.byName}"/></b><time><c:out value="${ui:dt(tk.at)}"/></time></div>
            <p><c:out value="${tk.body}"/></p>
            <c:forEach var="f" items="${tk.files}"><c:url var="anh" value="/tep"><c:param name="id" value="${f.id}"/></c:url>
            <a class="tin-anh" href="<c:out value='${anh}'/>"><img src="<c:out value='${anh}'/>" alt="Ảnh đính kèm: <c:out value='${f.name}'/>"></a></c:forEach></li>
        <c:forEach var="m" items="${tk.messages}">
        <c:choose>
        <c:when test="${m.event}"><li class="su-kien"><c:out value="${m.byName}"/>: <c:out value="${m.text}"/> <time><c:out value="${ui:dt(m.at)}"/></time></li></c:when>
        <c:otherwise>
        <c:if test="${not empty m.text}"><li class="${m.admin ? 'qt' : ''}"><div class="tin-ai"><b><c:out value="${m.byName}"/></b><c:if test="${m.admin}"><span>Quản trị</span></c:if><time><c:out value="${ui:dt(m.at)}"/></time></div><p><c:out value="${m.text}"/></p></li></c:if>
        <c:if test="${not empty m.status}"><li class="su-kien"><c:out value="${empty m.text ? m.byName.concat(' chuyển sang') : 'Chuyển sang'}"/> <c:out value="${fn:toLowerCase(statusNames[m.status])}"/> <time><c:out value="${ui:dt(m.at)}"/></time></li></c:if>
        </c:otherwise></c:choose>
        </c:forEach>
    </ol>
</section>
<c:if test="${isSender and tk.status eq 'solved'}">
<section class="card ht-the" aria-labelledby="cd-h">
    <h2 id="cd-h">Việc này đã xong chưa?</h2>
    <p class="meta">Chấm điểm thì yêu cầu được đóng. Nếu chưa xong, hãy trả lời ở dưới để quản trị xử lý tiếp.</p>
    <form class="form" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
        <input type="hidden" name="action" value="rateTicket"><input type="hidden" name="id" value="<c:out value='${tk.id}'/>">
        <div class="fld"><label for="cd-c">Nhận xét, không bắt buộc</label><input id="cd-c" name="comment" maxlength="500"></div>
        <div class="diem" role="group" aria-label="Chấm từ 1 đến 5"><span>Chưa tốt</span><c:forEach var="n" begin="1" end="5"><button class="btn" type="submit" name="stars" value="${n}" aria-label="${n} trên 5">${n}</button></c:forEach><span>Rất tốt</span></div>
    </form>
</section></c:if>
<c:if test="${not dong}">
<section class="card ht-the" aria-labelledby="tl-h">
    <h2 id="tl-h">Trả lời</h2>
    <form class="form" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
        <input type="hidden" name="action" value="replyTicket"><input type="hidden" name="id" value="<c:out value='${tk.id}'/>">
        <div class="fld"><label class="sr-only" for="tl-t">Nội dung trả lời</label><textarea id="tl-t" name="text" rows="4" maxlength="5000" ${isAdmin ? '' : 'required'}></textarea></div>
        <div class="tl-duoi">
        <c:if test="${isAdmin}"><div class="fld"><label for="tl-s">Trạng thái sau khi gửi</label><select id="tl-s" name="status"><option value="">${tk.status eq 'new' ? 'Đang xử lý (tự chuyển)' : 'Giữ nguyên'}</option>
            <c:forEach var="i" items="${statusNames}"><c:if test="${i.key ne tk.status and (hoTro or i.key ne 'waiting')}"><option value="${i.key}">${i.value}</option></c:if></c:forEach></select></div></c:if>
        <button class="btn btn-p" type="submit">Gửi trả lời</button>
        <c:if test="${isSender}"><button class="btn" type="submit" name="status" value="closed" formnovalidate data-confirm="Đóng yêu cầu này? Đóng rồi thì không trả lời thêm được.">Đóng yêu cầu</button></c:if>
        </div>
    </form>
</section></c:if>
</div>
<aside class="col">
<section class="card ht-the" aria-labelledby="tt-h">
    <h2 id="tt-h">Thông tin</h2>
    <dl class="ht-tin">
        <div><dt>Loại</dt><dd><c:out value="${tk.typeLabel}"/></dd></div>
        <c:if test="${hoTro}"><div><dt>Mức độ</dt><dd class="${tk.level eq 'high' ? 'do' : ''}"><c:out value="${tk.levelLabel}"/></dd></div>
        <div><dt>${empty tk.firstReplyAt ? 'Hạn trả lời lần đầu' : 'Đã trả lời lần đầu'}</dt><dd class="${tk.late ? 'do' : ''}"><c:out value="${ui:dt(empty tk.firstReplyAt ? tk.replyDue : tk.firstReplyAt)}"/></dd></div></c:if>
        <c:if test="${isAdmin}"><div><dt>Người gửi</dt><dd><c:out value="${tk.byName}"/>, <c:out value="${tk.byTitle}"/></dd></div><div><dt>Đơn vị</dt><dd><c:out value="${communeName}"/></dd></div></c:if>
        <div><dt>Người xử lý</dt><dd><c:out value="${empty tk.handlerName ? 'Chưa có' : tk.handlerName}"/></dd></div>
        <c:if test="${tk.stars gt 0}"><div><dt>Người gửi chấm</dt><dd>${tk.stars}/5<c:if test="${not empty tk.comment}">, <c:out value="${tk.comment}"/></c:if></dd></div></c:if>
    </dl>
    <c:if test="${isAdmin and not dong and fn:length(handlers) gt 1}">
    <form class="chuyen" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
        <input type="hidden" name="action" value="assignTicket"><input type="hidden" name="id" value="<c:out value='${tk.id}'/>">
        <div class="fld"><label for="ch-u">Chuyển cho</label><select id="ch-u" name="handler" required><option value="">Chọn quản trị viên</option><c:forEach var="h" items="${handlers}"><c:if test="${h.id ne tk.handler}"><option value="<c:out value='${h.id}'/>"><c:out value="${h.name}"/></option></c:if></c:forEach></select></div>
        <button class="btn" type="submit">Chuyển</button></form></c:if>
</section>
<c:if test="${hoTro and (not empty dataRequests or (isAdmin and not dong))}">
<section class="card ht-the" aria-labelledby="xd-h">
    <h2 id="xd-h">Xem dữ liệu của đơn vị</h2>
    <c:if test="${not empty dataRequests}"><ul class="ds-xin"><c:forEach var="sr" items="${dataRequests}"><%@ include file="parts/xin-du-lieu.jspf" %></c:forEach></ul></c:if>
    <c:if test="${isAdmin and not dong}">
    <details class="xin-moi"<c:if test="${empty dataRequests}"> open</c:if>><summary>Xin xem dữ liệu</summary>
    <form class="form" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
        <input type="hidden" name="action" value="adminRequest"><input type="hidden" name="ticket" value="<c:out value='${tk.id}'/>"><input type="hidden" name="commune" value="<c:out value='${tk.commune}'/>"><input type="hidden" name="back" value="<c:out value='${veLai}'/>">
        <fieldset><legend>Phần cần xem</legend><c:forEach var="sc" items="${scopes}" varStatus="i"><label class="check"><input type="checkbox" name="scope" value="<c:out value='${sc}'/>" ${i.first ? 'checked' : ''}> <c:out value="${sc}"/></label></c:forEach></fieldset>
        <div class="fld hep"><label for="xd-g">Số giờ</label><input id="xd-g" name="hours" type="number" min="1" max="24" value="2" required></div>
        <div class="fld"><label for="xd-r">Lý do</label><textarea id="xd-r" name="reason" rows="3" maxlength="1000" required></textarea></div>
        <button class="btn btn-p" type="submit">Gửi cho xã</button>
        <p class="hint">Người có quyền ở xã đồng ý thì bạn mới xem được. Đóng yêu cầu là hết quyền xem.</p>
    </form></details></c:if>
</section></c:if>
</aside>
</div>
<%@ include file="parts/footer.jspf" %>
