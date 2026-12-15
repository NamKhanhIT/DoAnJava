<%@ include file="parts/header.jspf" %>
<div class="phead">
    <div class="phead-t"><p class="eyebrow">Lãnh đạo giao việc</p><h1>Giao công việc</h1>
        <p class="psub">Người phụ trách chính và hạn là bắt buộc khi giao. Có thể lưu bản nháp khi chưa đủ thông tin; bản nháp chỉ người giao nhìn thấy.</p></div>
    <a class="btn btn-g" href="<c:url value='/cong-viec'/>">Danh sách công việc</a>
</div>
<div class="grid-2">
<form class="card" method="post" action="<c:url value='/thao-tac'/>">
    <div class="card-h"><h2>Nội dung giao việc</h2></div>
    <div class="card-b form">
        <%@ include file="parts/command.jspf" %>
        <input type="hidden" name="action" value="createTask">
        <input type="hidden" name="doc" value="<c:out value='${sourceDoc.id}'/>">
        <div class="fld"><label for="title">Tên công việc</label>
            <input id="title" name="title" value="<c:out value='${sourceDoc.suggestion.title}'/>" maxlength="300" required></div>
        <div class="fld"><label for="description">Nội dung và kết quả cần nộp</label>
            <textarea id="description" name="description" rows="4" maxlength="4000"><c:out value="${sourceDoc.suggestion.result}"/></textarea></div>
        <div class="form-grid">
            <div class="fld"><label for="dept">Phòng phụ trách</label>
                <c:set var="deptOptions" value="${not empty assignDepts ? assignDepts : workspace.depts}"/>
                <c:set var="defaultDept" value="${not empty sourceDoc ? sourceDoc.dept : account.dept}"/>
                <select id="dept" name="dept" required>
                    <c:forEach var="dept" items="${deptOptions}">
                        <option value="<c:out value='${dept.id}'/>" <c:if test="${dept.id eq defaultDept}">selected</c:if>><c:out value="${dept.name}"/></option>
                    </c:forEach>
                </select></div>
            <div class="fld"><label for="owner">Người phụ trách chính</label>
                <select id="owner" name="owner" required>
                    <option value="">Chọn cán bộ</option>
                    <c:forEach var="person" items="${workspace.users}">
                        <c:if test="${person.status eq 'active'}"><option value="<c:out value='${person.id}'/>"><c:out value="${person.name}"/> · <c:out value="${departments[person.dept]}"/></option></c:if>
                    </c:forEach>
                </select></div>
            <div class="fld"><label for="due">Hạn xử lý</label>
                <input id="due" name="due" type="datetime-local" value="<c:out value='${sourceDoc.suggestion.due}'/>" min="<c:out value='${now}'/>" required></div>
            <div class="fld"><label for="priority">Mức ưu tiên</label><select id="priority" name="priority">
                <c:forEach var="p" items="${priorities}"><option value="<c:out value='${p.key}'/>" <c:if test="${p.key eq 'med'}">selected</c:if>><c:out value="${p.value}"/></option></c:forEach>
            </select></div>
        </div>
        <div class="fld"><label for="collab">Cán bộ phối hợp</label>
            <select id="collab" name="collab" multiple size="5" aria-describedby="collab-help">
                <c:forEach var="person" items="${workspace.users}">
                    <c:if test="${person.status eq 'active'}"><option value="<c:out value='${person.id}'/>"><c:out value="${person.name}"/></option></c:if>
                </c:forEach>
            </select>
            <span class="hint" id="collab-help">Giữ Ctrl để chọn nhiều người. Mỗi người phối hợp có một phần việc riêng.</span></div>
        <div class="fld"><label for="checklist">Checklist, mỗi dòng một mục</label>
            <textarea id="checklist" name="checklist" rows="5" maxlength="2000" aria-describedby="cl-help"></textarea>
            <span class="hint" id="cl-help">Cán bộ phải hoàn thành đủ checklist mới nộp được kết quả.</span></div>
    </div>
    <div class="card-f form-foot">
        <button class="btn btn-p" type="submit" name="save" value="publish">Giao việc</button>
        <button class="btn" type="submit" name="save" value="draft" formnovalidate>Lưu bản nháp</button>
    </div>
</form>
<aside class="col">
    <c:choose>
    <c:when test="${not empty sourceDoc}">
        <section class="card">
            <div class="card-h"><h2>Văn bản nguồn</h2><span class="tag tag-sim">Phân tích mô phỏng</span></div>
            <div class="card-b">
                <dl class="facts">
                    <dt>Số/ký hiệu</dt><dd class="mono"><c:out value="${sourceDoc.no}"/></dd>
                    <dt>Cơ quan</dt><dd><c:out value="${sourceDoc.issuer}"/></dd>
                    <dt>Trích yếu</dt><dd><c:out value="${sourceDoc.title}"/></dd>
                    <c:if test="${not empty sourceDoc.suggestion.evidence}"><dt>Căn cứ</dt><dd><c:out value="${sourceDoc.suggestion.evidence}"/></dd></c:if>
                </dl>
                <c:if test="${sourceDoc.suggestion.needsReview}">
                    <p class="callout"><svg class="ic"><use href="#i-alert"/></svg><span>Văn bản chưa ghi rõ mốc tính hạn. Hãy xác nhận hạn trước khi giao, hoặc lưu bản nháp.</span></p>
                </c:if>
            </div>
        </section>
    </c:when>
    <c:otherwise>
        <section class="card"><div class="card-h"><h2>Gợi ý</h2></div>
            <div class="card-b"><p class="muted">Để giao việc từ công văn, mở văn bản đến và chọn <b>Xác nhận đề xuất và giao việc</b>. Thông tin trích xuất sẽ được điền sẵn.</p></div></section>
    </c:otherwise>
    </c:choose>
</aside>
</div>
<%@ include file="parts/footer.jspf" %>
