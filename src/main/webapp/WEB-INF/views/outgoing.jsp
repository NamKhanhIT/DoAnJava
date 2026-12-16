<%@ include file="parts/header.jspf" %>
<div class="phead">
    <div class="phead-t"><p class="eyebrow">Văn bản đi</p><h1><c:out value="${empty draft ? 'Soạn văn bản đi' : 'Sửa bản dự thảo'}"/></h1>
        <p class="psub">Người duyệt phải khác người soạn. Bản chính thức vẫn ký, đóng dấu và lưu tại văn thư.</p></div>
    <a class="btn btn-g" href="<c:url value='/van-ban'/>">Sổ văn bản</a>
</div>
<form class="card page-narrow" method="post" action="<c:url value='/thao-tac'/>">
    <div class="card-b form">
        <%@ include file="parts/command.jspf" %>
        <input type="hidden" name="action" value="saveOutgoing">
        <input type="hidden" name="id" value="<c:out value='${draft.id}'/>">
        <div class="fld"><label for="title">Trích yếu</label><input id="title" name="title" value="<c:out value='${draft.title}'/>" required maxlength="300"></div>
        <div class="form-grid">
            <div class="fld"><label for="type">Loại văn bản</label><select id="type" name="type" required>
                <c:set var="docType" value="${empty draft.type ? 'Công văn' : draft.type}"/>
                <c:forEach var="t" items="${fn:split('Công văn,Báo cáo,Kế hoạch,Phương án,Tờ trình,Thông báo,Giấy mời,Quyết định', ',')}">
                    <option value="<c:out value='${t}'/>" <c:if test="${docType eq t}">selected</c:if>><c:out value="${t}"/></option>
                </c:forEach>
            </select></div>
            <div class="fld"><label for="date">Ngày văn bản</label><input id="date" name="date" type="date" value="<c:out value='${empty draft.date ? today : draft.date}'/>" required></div>
            <div class="fld"><label for="dept">Phòng soạn</label><select id="dept" name="dept" required>
                <c:set var="deptList" value="${not empty assignDepts ? assignDepts : workspace.depts}"/>
                <c:forEach var="dept" items="${deptList}">
                    <option value="<c:out value='${dept.id}'/>" <c:if test="${dept.id eq (empty draft.dept ? account.dept : draft.dept)}">selected</c:if>><c:out value="${dept.name}"/></option>
                </c:forEach>
            </select></div>
            <div class="fld"><label for="approver">Người duyệt</label><select id="approver" name="approver" required>
                <option value="">Chọn người được phân quyền duyệt</option>
                <c:forEach var="person" items="${not empty approverCandidates ? approverCandidates : workspace.users}"><c:if test="${person.id ne account.id and person.status eq 'active'}">
                    <option value="<c:out value='${person.id}'/>" <c:if test="${person.id eq draft.approver}">selected</c:if>><c:out value="${person.name}"/> · <c:out value="${person.title}"/></option>
                </c:if></c:forEach>
            </select></div>
        </div>
        <div class="fld"><label for="to">Nơi nhận</label><input id="to" name="to" value="<c:out value='${draft.to}'/>" required placeholder="Ví dụ: Sở Nội vụ; Lưu: VT"></div>
        <div class="fld"><label for="summary">Tóm tắt</label><textarea id="summary" name="summary" rows="2"><c:out value="${draft.summary}"/></textarea></div>
        <div class="fld"><label for="body">Nội dung dự thảo</label><textarea id="body" name="body" rows="12" required><c:out value="${draft.body}"/></textarea></div>
    </div>
    <div class="card-f form-foot"><button class="btn btn-p" type="submit">Lưu dự thảo</button><span class="hint">Sau khi lưu, mở văn bản và chọn Trình duyệt.</span></div>
</form>
<%@ include file="parts/footer.jspf" %>
