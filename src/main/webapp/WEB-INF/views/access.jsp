<%@ include file="parts/header.jspf" %>
<div class="phead">
    <div class="phead-t"><h1>Ủy quyền</h1>
        <p class="psub">Bạn chỉ cấp được quyền mình đang có, trong đúng phạm vi và thời hạn của mình.</p></div>
    <c:if test="${canRegrant}"><a class="btn btn-p" href="#cap-quyen"><svg class="ic" aria-hidden="true"><use href="#i-plus"/></svg>Cấp ủy quyền</a></c:if>
</div>

<%-- Hai bảng giống nhau: đang dùng (hoặc sắp dùng) và đã hết. --%>
<c:forEach var="cu" items="${[false, true]}">
<c:set var="so" value="${0}"/>
<c:forEach var="g" items="${grants}"><c:if test="${(g.state eq 'revoked' or g.state eq 'expired') eq cu}"><c:set var="so" value="${so + 1}"/></c:if></c:forEach>
<c:if test="${so gt 0 or not cu}">
<section class="card" aria-labelledby="uq-${cu}">
    <div class="card-h"><h2 id="uq-${cu}">${cu ? 'Đã hết hạn hoặc thu hồi' : 'Đang có hiệu lực'}</h2><span class="muted">${so} ủy quyền</span></div>
    <c:choose>
    <c:when test="${so eq 0}"><p class="empty">Chưa có ủy quyền nào liên quan đến bạn.</p></c:when>
    <c:otherwise>
    <div class="tbl-wrap"><table class="tbl stk uq">
        <thead><tr><th scope="col">Ủy quyền</th><th scope="col">Người cấp và người nhận</th><th scope="col">Quyền</th><th scope="col">Thời hạn</th><th scope="col"><span class="sr-only">Thu hồi</span></th></tr></thead>
        <tbody>
        <c:forEach var="g" items="${grants}"><c:if test="${(g.state eq 'revoked' or g.state eq 'expired') eq cu}">
            <tr>
                <th scope="row"><span class="ten"><c:out value="${g.title}"/></span><c:if test="${not empty g.reason}"><span class="sub"><c:out value="${g.reason}"/></span></c:if></th>
                <td><c:out value="${g.from eq 'platform' ? 'Bộ phận vận hành' : people[g.from]}"/><span class="sub">cấp cho <b><c:out value="${people[g.to]}"/></b></span></td>
                <td><c:forEach var="p" items="${g.permLabels}" varStatus="st"><c:out value="${p}"/><c:if test="${not st.last}">, </c:if></c:forEach><span class="sub"><c:out value="${g.dept eq '*' ? 'Toàn xã' : departments[g.dept]}"/><c:if test="${g.regrant}">, được cấp tiếp</c:if></span></td>
                <td data-l="Thời hạn"><c:out value="${ui:d(g.start)}"/><span class="sub">đến <c:out value="${empty g.end ? 'khi thu hồi' : ui:d(g.end)}"/></span></td>
                <td class="ta-r"><c:choose>
                    <c:when test="${g.state eq 'revoked'}">Đã thu hồi<span class="sub"><c:out value="${ui:dt(g.revoked.at)}"/>. <c:out value="${g.revoked.reason}"/></span></c:when>
                    <c:when test="${g.state eq 'expired'}">Hết hạn</c:when>
                    <c:otherwise>
                        <c:if test="${g.state eq 'upcoming'}"><span class="stp st-info">Chưa hiệu lực</span></c:if>
                        <c:if test="${g.canRevoke}">
                        <button class="btn btn-sm btn-do" type="button" popovertarget="th-<c:out value='${g.id}'/>">Thu hồi<span class="sr-only"> <c:out value="${g.title}"/></span></button>
                        <form class="form thu-hoi" id="th-<c:out value='${g.id}'/>" popover method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
                            <input type="hidden" name="action" value="revokeGrant"><input type="hidden" name="id" value="<c:out value='${g.id}'/>">
                            <h2>Thu hồi ủy quyền</h2>
                            <p><c:out value="${g.title}"/>, cấp cho <c:out value="${people[g.to]}"/>.</p>
                            <div class="fld"><label for="rv-<c:out value='${g.id}'/>">Lý do thu hồi</label><input id="rv-<c:out value='${g.id}'/>" name="reason" required maxlength="300" autofocus></div>
                            <div class="form-foot"><button class="btn btn-do" type="submit">Thu hồi</button><button class="btn" type="button" popovertarget="th-<c:out value='${g.id}'/>">Đóng</button></div>
                        </form></c:if></c:otherwise>
                </c:choose></td>
            </tr></c:if>
        </c:forEach>
        </tbody>
    </table></div>
    </c:otherwise>
    </c:choose>
</section>
</c:if>
</c:forEach>

<c:choose>
<c:when test="${canRegrant}">
<dialog class="truot" id="cap-quyen" aria-labelledby="ng-h">
    <div class="card-h"><h2 id="ng-h">Cấp ủy quyền mới</h2><a class="btn btn-g btn-ic" href="#noi-dung" data-dong-truot aria-label="Đóng biểu mẫu"><svg class="ic" aria-hidden="true"><use href="#i-close"/></svg></a></div>
    <form class="card-b form" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
        <input type="hidden" name="action" value="createGrant">
        <div class="form-grid">
            <div class="fld"><label for="g-to">Người nhận</label><select id="g-to" name="to" required>
                <option value="">Chọn cán bộ</option>
                <c:forEach var="u" items="${staffList}"><option value="<c:out value='${u.id}'/>"><c:out value="${u.name}"/>, <c:out value="${u.title}"/></option></c:forEach></select></div>
            <div class="fld"><label for="g-dept">Phạm vi</label><select id="g-dept" name="dept" required>
                <c:if test="${canRegrantAll}"><option value="*">Toàn xã</option></c:if>
                <c:forEach var="d" items="${not empty grantDepts ? grantDepts : workspace.depts}"><option value="<c:out value='${d.id}'/>"><c:out value="${d.name}"/></option></c:forEach></select></div>
            <div class="fld"><label for="g-start">Từ ngày</label><input id="g-start" name="start" type="date" value="<c:out value='${today}'/>" required></div>
            <div class="fld"><label for="g-end">Đến ngày</label><input id="g-end" name="end" type="date" required></div>
        </div>
        <fieldset><legend>Quyền được cấp</legend><div class="chon-quyen">
            <c:forEach var="p" items="${perms}"><c:if test="${p.key ne 'regrant'}"><label class="check"><input type="checkbox" name="perms" value="<c:out value='${p.key}'/>"> <c:out value="${p.value}"/></label></c:if></c:forEach>
            <label class="check"><input type="checkbox" name="regrant" value="true"> Cho cấp tiếp</label>
        </div></fieldset>
        <div class="form-grid">
            <div class="fld"><label for="g-title">Tên ủy quyền</label><input id="g-title" name="title" maxlength="200" placeholder="Duyệt kết quả thay khi đi công tác"></div>
            <div class="fld"><label for="g-reason">Lý do</label><input id="g-reason" name="reason" maxlength="300" required></div>
        </div>
        <div class="form-foot"><button class="btn btn-p" type="submit">Cấp ủy quyền</button></div>
    </form>
</dialog>
</c:when>
<c:otherwise><p class="muted">Bạn chưa có quyền cấp tiếp nên chỉ xem được các ủy quyền liên quan đến mình.</p></c:otherwise>
</c:choose>
<%@ include file="parts/footer.jspf" %>
