<%@ include file="parts/header.jspf" %>
<%-- Danh sách phòng ban, mỗi phòng có khung sửa trượt ra bên phải --%>
<div class="phead">
    <div class="phead-t"><h1>Phòng ban</h1>
        <p class="psub">Mỗi cán bộ thuộc một phòng. Giao việc, báo cáo và ủy quyền đều tính theo phòng.</p></div>
    <a class="btn btn-p" href="#them-phong"><svg class="ic" aria-hidden="true"><use href="#i-plus"/></svg>Thêm phòng ban</a>
</div>

<section class="card" aria-label="Danh sách phòng ban">
    <div class="tbl-wrap"><table class="tbl stk pb">
        <thead><tr><th scope="col">Phòng</th><th scope="col">Trưởng phòng</th><th scope="col">Cán bộ</th><th scope="col">Việc đang làm</th><th scope="col"><span class="sr-only">Thao tác</span></th></tr></thead>
        <tbody>
        <c:forEach var="d" items="${phong}">
            <tr>
                <th scope="row"><span class="ten"><c:out value="${d.name}"/></span><span class="sub">Ký hiệu <c:out value="${d.code}"/></span></th>
                <td data-l="Trưởng phòng"><c:choose><c:when test="${not empty d.head}"><c:out value="${people[d.head]}"/></c:when><c:otherwise><span class="muted">Chưa có</span></c:otherwise></c:choose></td>
                <td data-l="Cán bộ"><c:choose><c:when test="${empty d.members}"><span class="muted">Chưa có ai</span></c:when>
                    <c:otherwise><c:url var="nguoiUrl" value="/can-bo"><c:param name="phong" value="${d.id}"/></c:url><a class="link" href="<c:out value='${nguoiUrl}'/>">${fn:length(d.members)} người</a></c:otherwise></c:choose></td>
                <td data-l="Việc đang làm">${d.open} việc<c:if test="${d.late gt 0}">, <span class="do">${d.late} trễ hạn</span></c:if></td>
                <td class="ta-r"><c:choose>
                    <c:when test="${d.closed}"><span class="stp st-bad">Ngừng dùng</span>
                        <form method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
                            <input type="hidden" name="action" value="openDept"><input type="hidden" name="id" value="<c:out value='${d.id}'/>">
                            <button class="btn btn-sm" type="submit">Mở lại<span class="sr-only"> <c:out value="${d.name}"/></span></button></form></c:when>
                    <c:otherwise><a class="btn btn-sm" href="#phong-<c:out value='${d.id}'/>">Sửa<span class="sr-only"> <c:out value="${d.name}"/></span></a>
                        <c:if test="${empty d.members}">
                        <form method="post" action="<c:url value='/thao-tac'/>" data-confirm="Ngừng dùng phòng này? Công việc và văn bản cũ vẫn được giữ."><%@ include file="parts/command.jspf" %>
                            <input type="hidden" name="action" value="closeDept"><input type="hidden" name="id" value="<c:out value='${d.id}'/>">
                            <button class="btn btn-sm btn-do" type="submit">Ngừng dùng<span class="sr-only"> <c:out value="${d.name}"/></span></button></form></c:if></c:otherwise>
                </c:choose></td>
            </tr>
        </c:forEach>
        </tbody>
    </table></div>
    <p class="card-f muted">Phòng còn người thì chưa ngừng dùng được. Hãy chuyển họ sang phòng khác trước.</p>
</section>

<c:set var="d" value="${null}"/>
<dialog class="truot" id="them-phong" aria-labelledby="them-phong-h">
    <div class="card-h"><h2 id="them-phong-h">Thêm phòng ban</h2><a class="btn btn-g btn-ic" href="#noi-dung" data-dong-truot aria-label="Đóng biểu mẫu"><svg class="ic" aria-hidden="true"><use href="#i-close"/></svg></a></div>
    <%@ include file="parts/phong-form.jspf" %>
</dialog>
<c:forEach var="d" items="${phong}"><c:if test="${not d.closed}">
<dialog class="truot" id="phong-<c:out value='${d.id}'/>" aria-labelledby="phong-h-<c:out value='${d.id}'/>">
    <div class="card-h"><h2 id="phong-h-<c:out value='${d.id}'/>">Sửa phòng ban</h2><a class="btn btn-g btn-ic" href="#noi-dung" data-dong-truot aria-label="Đóng biểu mẫu"><svg class="ic" aria-hidden="true"><use href="#i-close"/></svg></a></div>
    <%@ include file="parts/phong-form.jspf" %>
</dialog></c:if></c:forEach>
<%@ include file="parts/footer.jspf" %>
