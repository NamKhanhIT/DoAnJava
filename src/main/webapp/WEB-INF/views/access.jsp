<%@ include file="parts/header.jspf" %>
<div class="phead">
    <div class="phead-t"><h1>Tài khoản và ủy quyền</h1>
        <p class="psub">Quyền đi theo chuỗi ủy quyền: chỉ cấp được trong phạm vi và thời hạn mình đang có. Mọi lần cấp và thu hồi đều có người chịu trách nhiệm và lý do.</p></div>
</div>

<section class="card" aria-labelledby="gr-h">
    <div class="card-h"><h2 id="gr-h">Ủy quyền liên quan đến bạn</h2><span class="meta"><c:out value="${fn:length(grants)}"/> ủy quyền</span></div>
    <c:if test="${empty grants}"><p class="empty">Chưa có ủy quyền nào trong phạm vi của bạn.</p></c:if>
    <ul class="rows">
    <c:forEach var="g" items="${grants}">
        <li class="row gr-row ${g.state ne 'active' ? 'is-off' : ''}">
            <div class="row-t"><b><c:out value="${g.title}"/></b>
                <span class="row-m">
                    <c:choose><c:when test="${g.from eq 'platform'}"><span>Đội cung cấp phần mềm</span></c:when><c:otherwise><t:av uid="${g.from}" name="${true}"/></c:otherwise></c:choose>
                    <span aria-hidden="true">cấp cho</span><span class="sr-only">cấp cho</span><t:av uid="${g.to}" name="${true}"/>
                    <span class="tag"><c:out value="${g.dept eq '*' ? 'Toàn xã' : departments[g.dept]}"/></span>
                    <span><c:out value="${ui:d(g.start)}"/> đến <c:out value="${empty g.end ? 'không thời hạn' : ui:d(g.end)}"/></span></span>
                <span class="perm-list"><c:forEach var="p" items="${g.permLabels}"><span class="perm"><c:out value="${p}"/></span></c:forEach>
                    <c:if test="${g.regrant}"><span class="perm perm-re">Được cấp tiếp</span></c:if></span>
                <c:if test="${not empty g.reason}"><span class="hint"><c:out value="${g.reason}"/></span></c:if>
                <c:if test="${g.state eq 'revoked'}"><span class="hint">Thu hồi lúc <c:out value="${ui:dt(g.revoked.at)}"/>: <c:out value="${g.revoked.reason}"/></span></c:if>
            </div>
            <div class="row-a">
                <span class="stp ${g.state eq 'active' ? 'st-done' : (g.state eq 'upcoming' ? 'st-info' : 'st-bad')}"><c:out value="${g.stateLabel}"/></span>
                <c:if test="${g.canRevoke and (g.state eq 'active' or g.state eq 'upcoming')}">
                <details class="revoke"><summary class="btn btn-sm btn-g">Thu hồi</summary>
                    <form class="form" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
                        <input type="hidden" name="action" value="revokeGrant"><input type="hidden" name="id" value="<c:out value='${g.id}'/>">
                        <div class="fld"><label for="rv-${g.id}">Lý do thu hồi</label><input id="rv-${g.id}" name="reason" required maxlength="300"></div>
                        <button class="btn btn-sm btn-do" type="submit">Xác nhận thu hồi</button></form></details>
                </c:if>
            </div>
        </li>
    </c:forEach>
    </ul>
</section>

<div class="grid-2">
<c:choose>
<c:when test="${canRegrant}">
<section class="card" id="cap-quyen" aria-labelledby="ng-h">
    <div class="card-h"><h2 id="ng-h">Cấp ủy quyền mới</h2></div>
    <form class="card-b form" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
        <input type="hidden" name="action" value="createGrant">
        <div class="form-grid">
            <div class="fld"><label for="g-to">Người nhận</label><select id="g-to" name="to" required>
                <c:forEach var="u" items="${staffList}"><option value="<c:out value='${u.id}'/>"><c:out value="${u.name}"/>, <c:out value="${u.title}"/></option></c:forEach></select></div>
            <div class="fld"><label for="g-dept">Phạm vi phòng</label><select id="g-dept" name="dept" required>
                <c:if test="${canRegrantAll}"><option value="*">Toàn xã</option></c:if>
                <c:forEach var="d" items="${not empty grantDepts ? grantDepts : workspace.depts}"><option value="<c:out value='${d.id}'/>"><c:out value="${d.name}"/></option></c:forEach></select></div>
            <div class="fld"><label for="g-start">Từ ngày</label><input id="g-start" name="start" type="date" value="<c:out value='${today}'/>" required></div>
            <div class="fld"><label for="g-end">Đến ngày</label><input id="g-end" name="end" type="date" required></div>
        </div>
        <div class="fld"><label for="g-title">Tên ủy quyền</label><input id="g-title" name="title" maxlength="200" placeholder="Ví dụ: Duyệt kết quả thay khi đi công tác"></div>
        <fieldset class="fld perm-pick"><legend>Quyền được cấp</legend>
            <c:forEach var="p" items="${perms}"><c:if test="${p.key ne 'regrant'}"><label class="check"><input type="checkbox" name="perms" value="<c:out value='${p.key}'/>"> <c:out value="${p.value}"/></label></c:if></c:forEach>
        </fieldset>
        <label class="check"><input type="checkbox" name="regrant" value="true"> Cho phép người nhận cấp tiếp các quyền này</label>
        <div class="fld"><label for="g-reason">Lý do</label><input id="g-reason" name="reason" maxlength="300" required></div>
        <p class="hint">Không cấp được rộng hơn, lâu hơn hay ngoài phạm vi bạn đang có; không được tự cấp cho mình.</p>
        <div class="form-foot"><button class="btn btn-p" type="submit">Cấp ủy quyền</button></div>
    </form>
</section>
</c:when>
<c:otherwise>
<section class="card"><div class="card-b"><p class="callout info"><svg class="ic"><use href="#i-alert"/></svg><span>Bạn chưa có quyền cấp tiếp, nên chỉ xem được các ủy quyền liên quan đến mình.</span></p></div></section>
</c:otherwise>
</c:choose>

<section class="card" aria-labelledby="ss-h">
    <div class="card-h"><h2 id="ss-h">Phiên đăng nhập của bạn</h2></div>
    <ul class="rows"><c:forEach var="s" items="${sessions}">
        <li class="row"><div class="row-t"><b><c:out value="${s.dev}"/><c:if test="${s.current}"> <span class="tag">Phiên này</span></c:if></b>
            <span class="row-m"><span>Bắt đầu <c:out value="${ui:dt(fn:substring(s.last, 0, 16))}"/></span></span></div>
            <c:if test="${not s.current}"><form class="row-a" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
                <input type="hidden" name="action" value="revokeSession"><input type="hidden" name="id" value="<c:out value='${s.id}'/>">
                <button class="btn btn-sm btn-g" type="submit">Đăng xuất phiên này</button></form></c:if></li>
    </c:forEach></ul>
</section>
</div>
<%@ include file="parts/footer.jspf" %>
