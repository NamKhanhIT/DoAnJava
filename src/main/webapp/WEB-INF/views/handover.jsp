<%@ include file="parts/header.jspf" %>
<div class="phead">
    <div class="phead-t"><h1>Bàn giao khi tạm ngưng</h1>
        <p class="psub">Khi một cán bộ nghỉ hoặc chuyển công tác: chọn người nhận cho từng việc đang mở, xác nhận, hệ thống chuyển việc và tạm ngưng tài khoản. Dữ liệu cũ vẫn được giữ.</p></div>
</div>

<ol class="steps" aria-label="Các bước bàn giao">
    <li class="${empty leaving ? 'on' : 'done'}"><b>Chọn cán bộ</b><span>Người cần tạm ngưng</span></li>
    <li class="${empty leaving ? '' : 'on'}"><b>Chọn người nhận</b><span>Cùng phòng với từng việc</span></li>
    <li><b>Xác nhận</b><span>Chuyển việc, khóa đăng nhập</span></li>
</ol>

<div class="grid-2">
<div class="col">
<section class="card" aria-labelledby="pick-h">
    <div class="card-h"><h2 id="pick-h">Cán bộ cần bàn giao</h2></div>
    <form class="card-b form" method="get" action="<c:url value='/ban-giao'/>" data-autosubmit>
        <div class="fld"><label for="cb">Chọn cán bộ</label><select id="cb" name="cb">
            <option value="">Chọn một cán bộ đang làm việc</option>
            <c:forEach var="u" items="${staffList}"><option value="<c:out value='${u.id}'/>" <c:if test="${u.id eq leaving.id}">selected</c:if>><c:out value="${u.name}"/>, <c:out value="${u.title}"/></option></c:forEach>
        </select></div>
        <noscript><div class="form-foot"><button class="btn" type="submit">Xem việc cần bàn giao</button></div></noscript>
    </form>
</section>

<c:if test="${not empty leaving}">
<section class="card" aria-labelledby="ho-h">
    <div class="card-h"><h2 id="ho-h">Việc đang mở của <c:out value="${leaving.name}"/></h2><span class="meta"><c:out value="${fn:length(handoverItems)}"/> việc</span></div>
    <form class="card-b form" method="post" action="<c:url value='/thao-tac'/>" data-confirm="Chuyển toàn bộ việc và tạm ngưng tài khoản ${fn:escapeXml(leaving.name)}?">
        <%@ include file="parts/command.jspf" %><input type="hidden" name="action" value="confirmHandover">
        <input type="hidden" name="uid" value="<c:out value='${leaving.id}'/>">
        <c:if test="${empty handoverItems}"><p class="callout info"><svg class="ic"><use href="#i-check"/></svg><span>Cán bộ này không có việc đang mở. Xác nhận sẽ tạm ngưng tài khoản ngay.</span></p></c:if>
        <ul class="ho-list">
        <c:forEach var="it" items="${handoverItems}">
            <li><input type="hidden" name="task" value="<c:out value='${it.id}'/>">
                <div class="row-t"><b><c:out value="${it.title}"/></b>
                    <span class="row-m"><span class="code"><c:out value="${it.code}"/></span><t:status st="${it.st}"/><span class="tag"><c:out value="${it.role}"/></span>
                        <c:if test="${not empty it.due}"><span>Hạn <c:out value="${ui:dt(it.due)}"/></span></c:if></span></div>
                <div class="fld"><label for="to-${it.id}">Người nhận</label>
                    <select id="to-${it.id}" name="to-${it.id}" required>
                        <option value="">Chọn người nhận</option>
                        <c:forEach var="c" items="${it.candidates}"><option value="<c:out value='${c.id}'/>"><c:out value="${c.name}"/>, <c:out value="${c.title}"/></option></c:forEach>
                    </select></div></li>
        </c:forEach>
        </ul>
        <div class="fld"><label for="ho-approver">Người duyệt thay cho việc của bạn</label>
            <select id="ho-approver" name="approver" aria-describedby="ho-approver-help">
                <option value="">Không cần</option>
                <c:forEach var="c" items="${approverCandidates}"><option value="<c:out value='${c.id}'/>"><c:out value="${c.name}"/>, <c:out value="${c.title}"/></option></c:forEach>
            </select><p class="hint" id="ho-approver-help">Bạn sẽ duyệt thay cán bộ này. Chỉ chọn người khác khi cán bộ này đang duyệt việc hoặc văn bản do chính bạn thực hiện.</p></div>
        <div class="fld"><label for="ho-reason">Lý do</label><input id="ho-reason" name="reason" maxlength="300" placeholder="Ví dụ: nghỉ thai sản từ 01/12/2026" required></div>
        <div class="form-foot"><button class="btn btn-p" type="submit">Xác nhận bàn giao và tạm ngưng</button></div>
    </form>
</section>
</c:if>
</div>

<aside class="col">
<section class="card" aria-labelledby="last-h">
    <div class="card-h"><h2 id="last-h">Lần bàn giao gần nhất</h2></div>
    <div class="card-b">
    <c:choose>
        <c:when test="${empty lastHandover}"><p class="muted">Chưa có lần bàn giao nào.</p></c:when>
        <c:otherwise>
            <dl class="facts"><dt>Người bàn giao</dt><dd><t:av uid="${lastHandover.uid}" name="${true}"/></dd>
                <dt>Người quyết định</dt><dd><t:av uid="${lastHandover.approvedBy}" name="${true}"/></dd>
                <dt>Thời điểm</dt><dd><c:out value="${ui:dt(lastHandover.at)}"/></dd>
                <dt>Lý do</dt><dd><c:out value="${lastHandover.reason}" default="Không ghi"/></dd></dl>
            <ul class="cl sec-gap"><c:forEach var="i" items="${lastHandover.items}">
                <li><span class="cl-t"><c:out value="${i.kind eq 'owner' ? 'Phụ trách chính' : 'Phối hợp'}"/></span><t:av uid="${i.choice}" name="${true}"/></li>
            </c:forEach></ul>
        </c:otherwise>
    </c:choose>
    </div>
</section>
<section class="card"><div class="card-b">
    <p class="callout info"><svg class="ic"><use href="#i-alert"/></svg><span>Người nhận phải đang làm việc và cùng phòng với việc. Tài khoản bị tạm ngưng sẽ mất mọi phiên đăng nhập; lãnh đạo khôi phục được ở màn Cán bộ và phòng ban.</span></p>
</div></section>
</aside>
</div>
<%@ include file="parts/footer.jspf" %>
