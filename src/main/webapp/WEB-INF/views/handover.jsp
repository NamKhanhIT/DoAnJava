<%@ include file="parts/header.jspf" %>
<div class="phead">
    <div class="phead-t"><h1>Bàn giao</h1>
        <p class="psub">Khi cán bộ nghỉ hoặc chuyển công tác, bạn chuyển việc đang mở cho người khác rồi tạm ngưng tài khoản. Dữ liệu cũ vẫn được giữ.</p></div>
</div>

<div class="grid-2">
<div class="col">
<section class="card" aria-labelledby="pick-h">
    <div class="card-h"><h2 id="pick-h">1. Chọn cán bộ</h2></div>
    <form class="card-b" method="get" action="<c:url value='/ban-giao'/>" data-autosubmit>
        <div class="fld"><label for="cb">Cán bộ cần bàn giao</label><select id="cb" name="cb">
            <option value="">Chọn cán bộ</option>
            <c:forEach var="u" items="${staffList}"><option value="<c:out value='${u.id}'/>" <c:if test="${u.id eq leaving.id}">selected</c:if>><c:out value="${u.name}"/>, <c:out value="${u.title}"/></option></c:forEach>
        </select></div>
        <noscript><button class="btn sec-gap" type="submit">Xem việc cần bàn giao</button></noscript>
    </form>
</section>

<c:if test="${not empty leaving}">
<form class="card" method="post" action="<c:url value='/thao-tac'/>" data-confirm="Chuyển toàn bộ việc và tạm ngưng tài khoản ${fn:escapeXml(leaving.name)}?">
    <%@ include file="parts/command.jspf" %><input type="hidden" name="action" value="confirmHandover">
    <input type="hidden" name="uid" value="<c:out value='${leaving.id}'/>">
    <div class="card-h"><h2>2. Chọn người nhận từng việc</h2><span class="muted">${fn:length(handoverItems)} việc đang mở</span></div>
    <c:if test="${empty handoverItems}"><p class="empty"><c:out value="${leaving.name}"/> không có việc đang mở, chỉ cần xác nhận để tạm ngưng tài khoản.</p></c:if>
    <ul class="rows">
    <c:forEach var="it" items="${handoverItems}">
        <li class="row nhan-viec"><input type="hidden" name="task" value="<c:out value='${it.id}'/>">
            <div class="row-t"><b><c:out value="${it.title}"/></b>
                <span class="row-m"><c:out value="${it.role}"/>, ${fn:toLowerCase(statuses[it.st])}<c:if test="${not empty it.due}">, hạn <c:out value="${ui:dt(it.due)}"/></c:if></span></div>
            <div class="fld"><label class="sr-only" for="to-<c:out value='${it.id}'/>">Người nhận <c:out value="${it.title}"/></label>
                <select id="to-<c:out value='${it.id}'/>" name="to-<c:out value='${it.id}'/>" required>
                    <option value="">Chọn người nhận</option>
                    <c:forEach var="c" items="${it.candidates}"><option value="<c:out value='${c.id}'/>"><c:out value="${c.name}"/>, <c:out value="${c.title}"/></option></c:forEach>
                </select></div></li>
    </c:forEach>
    </ul>
    <div class="card-h ke-tren"><h2>3. Xác nhận</h2></div>
    <div class="card-b form">
        <div class="fld"><label for="ho-reason">Lý do bàn giao</label><input id="ho-reason" name="reason" maxlength="300" placeholder="Nghỉ thai sản từ 01/01/2027" required></div>
        <div class="fld"><label for="ho-approver">Người duyệt thay</label>
            <select id="ho-approver" name="approver" aria-describedby="ho-approver-help">
                <option value="">Tôi duyệt thay</option>
                <c:forEach var="c" items="${approverCandidates}"><option value="<c:out value='${c.id}'/>"><c:out value="${c.name}"/>, <c:out value="${c.title}"/></option></c:forEach>
            </select><span class="hint" id="ho-approver-help">Chỉ cần chọn khi cán bộ này đang duyệt việc hoặc văn bản do chính bạn làm.</span></div>
        <div class="form-foot"><button class="btn btn-p" type="submit">Bàn giao và tạm ngưng tài khoản</button></div>
    </div>
</form>
</c:if>
</div>

<aside class="col">
<section class="card" aria-labelledby="last-h">
    <div class="card-h"><h2 id="last-h">Lần bàn giao gần nhất</h2></div>
    <div class="card-b">
    <c:choose>
        <c:when test="${empty lastHandover}"><p class="muted">Chưa có lần bàn giao nào.</p></c:when>
        <c:otherwise>
            <dl class="facts tt"><dt>Người bàn giao</dt><dd><c:out value="${people[lastHandover.uid]}"/></dd>
                <dt>Người quyết định</dt><dd><c:out value="${people[lastHandover.approvedBy]}"/></dd>
                <dt>Lúc</dt><dd><c:out value="${ui:dt(lastHandover.at)}"/></dd>
                <dt>Lý do</dt><dd><c:out value="${lastHandover.reason}" default="Không ghi"/></dd>
                <c:forEach var="i" items="${lastHandover.items}"><dt>${i.kind eq 'owner' ? 'Nhận phụ trách' : 'Nhận phối hợp'}</dt><dd><c:out value="${people[i.choice]}"/></dd></c:forEach></dl>
        </c:otherwise>
    </c:choose>
    </div>
</section>
<section class="card" aria-labelledby="note-h">
    <div class="card-h"><h2 id="note-h">Cần biết</h2></div>
    <ul class="card-b gach">
        <li>Người nhận phải đang làm việc và cùng phòng với việc.</li>
        <li>Tài khoản tạm ngưng bị đăng xuất khỏi mọi máy.</li>
        <li>Muốn mở lại, bạn vào <a href="<c:url value='/can-bo?loc=suspended'/>">Danh bạ và lịch cán bộ</a> rồi bấm Khôi phục.</li>
    </ul>
</section>
</aside>
</div>
<%@ include file="parts/footer.jspf" %>
