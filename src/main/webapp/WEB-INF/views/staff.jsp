<%@ include file="parts/header.jspf" %>
<div class="phead">
    <div class="phead-t"><h1>Cán bộ và phòng ban</h1>
        <p class="psub">Ai đang làm gì, ai đang quá tải. Số việc chỉ tính trên các việc trong phạm vi bạn được xem.</p></div>
    <c:if test="${isLeader}"><div class="actions"><a class="btn" href="<c:url value='/ban-giao'/>"><svg class="ic"><use href="#i-return"/></svg>Bàn giao khi tạm ngưng</a></div></c:if>
</div>

<c:forEach var="d" items="${depts}">
<section class="card" aria-labelledby="d-${d.id}">
    <div class="card-h"><h2 id="d-${d.id}"><c:out value="${d.name}"/></h2>
        <span class="meta"><c:out value="${fn:length(d.members)}"/> cán bộ, <c:out value="${d.open}"/> việc đang mở<c:if test="${d.late gt 0}">, <b class="due-late"><c:out value="${d.late}"/> trễ hạn</b></c:if></span></div>
    <div class="tbl-wrap">
    <table class="tbl staff-tbl">
        <caption class="sr-only">Cán bộ thuộc <c:out value="${d.name}"/></caption>
        <thead><tr><th scope="col">Cán bộ</th><th scope="col">Chức vụ</th><th scope="col">Trạng thái</th>
            <th scope="col" class="ta-r">Đang mở</th><th scope="col" class="ta-r">Trễ</th><th scope="col" class="ta-r">Chờ duyệt</th>
            <th scope="col" class="ta-r">Đã xong</th><th scope="col">Khối lượng</th><th scope="col"><span class="sr-only">Thao tác</span></th></tr></thead>
        <tbody>
        <c:forEach var="m" items="${d.members}">
            <tr><th scope="row"><span class="who"><span class="av av-c${colors[m.id]}" aria-hidden="true"><c:out value="${ui:initials(m.name)}"/></span>
                <span><c:out value="${m.name}"/><c:if test="${m.head}"> <span class="tag">Trưởng đơn vị</span></c:if></span></span></th>
                <td><c:out value="${m.title}"/><c:if test="${not empty m.skills}"><br><span class="meta"><c:forEach var="s" items="${m.skills}" varStatus="st"><c:out value="${s}"/><c:if test="${not st.last}">, </c:if></c:forEach></span></c:if></td>
                <td><span class="stp ${m.status eq 'active' ? 'st-done' : (m.status eq 'invited' ? 'st-review' : 'st-bad')}"><c:out value="${m.statusLabel}"/></span></td>
                <td class="ta-r num"><c:out value="${m.open}"/></td>
                <td class="ta-r num ${m.late gt 0 ? 'due-late' : ''}"><c:out value="${m.late}"/></td>
                <td class="ta-r num"><c:out value="${m.review}"/></td>
                <td class="ta-r num"><c:out value="${m.done}"/></td>
                <td><span class="load load-${m.load}"><c:out value="${m.load eq 'high' ? 'Cao' : (m.load eq 'mid' ? 'Vừa' : 'Nhẹ')}"/></span></td>
                <td class="ta-r">
                    <c:if test="${isLeader and m.status eq 'suspended'}">
                        <form method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
                            <input type="hidden" name="action" value="reactivate"><input type="hidden" name="id" value="<c:out value='${m.id}'/>">
                            <button class="btn btn-sm" type="submit">Khôi phục</button></form></c:if>
                    <c:if test="${isLeader and m.status eq 'active' and m.id ne account.id}">
                        <c:url value="/ban-giao" var="hoUrl"><c:param name="cb" value="${m.id}"/></c:url>
                        <a class="btn btn-sm btn-g" href="<c:out value='${hoUrl}'/>">Bàn giao</a></c:if>
                    <c:if test="${canRegrant and m.status eq 'invited'}">
                        <div class="actions">
                            <form method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
                                <input type="hidden" name="action" value="reinviteUser"><input type="hidden" name="id" value="<c:out value='${m.id}'/>">
                                <button class="btn btn-sm" type="submit">Tạo lại liên kết</button></form>
                            <form method="post" action="<c:url value='/thao-tac'/>" data-confirm="Hủy lời mời của cán bộ này?"><%@ include file="parts/command.jspf" %>
                                <input type="hidden" name="action" value="cancelInvitation"><input type="hidden" name="id" value="<c:out value='${m.id}'/>">
                                <button class="btn btn-sm btn-do" type="submit">Hủy lời mời</button></form>
                        </div>
                    </c:if>
                </td></tr>
        </c:forEach>
        </tbody>
    </table>
    </div>
</section>
</c:forEach>

<c:if test="${canRegrant}">
<section class="card" id="moi" aria-labelledby="inv-h">
    <div class="card-h"><h2 id="inv-h">Mời cán bộ mới</h2><span class="meta">Tạo tài khoản chờ kích hoạt, gửi liên kết riêng cho người được mời</span></div>
    <form class="card-b form" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
        <input type="hidden" name="action" value="inviteUser">
        <div class="form-grid">
            <div class="fld"><label for="inv-name">Họ và tên</label><input id="inv-name" name="name" maxlength="120" required></div>
            <div class="fld"><label for="inv-email">Email công vụ</label><input id="inv-email" name="email" type="email" maxlength="200" required placeholder="ten.cb@namdan.example"></div>
            <div class="fld"><label for="inv-title">Chức vụ</label><input id="inv-title" name="title" maxlength="120" placeholder="Chuyên viên"></div>
            <div class="fld"><label for="inv-dept">Phòng ban</label><select id="inv-dept" name="dept" required>
                <c:forEach var="d" items="${not empty inviteDepts ? inviteDepts : depts}"><option value="<c:out value='${d.id}'/>"><c:out value="${d.name}"/></option></c:forEach></select></div>
            <div class="fld"><label for="inv-phone">Điện thoại</label><input id="inv-phone" name="phone" maxlength="40"></div>
            <div class="fld"><label for="inv-skills">Chuyên môn</label><input id="inv-skills" name="skills" maxlength="300" placeholder="Phân cách bằng dấu phẩy"></div>
        </div>
        <p class="hint">Bạn chỉ mời được vào phòng mà bạn có quyền cấp tiếp. Liên kết kích hoạt hết hạn sau 24 giờ.</p>
        <div class="form-foot"><button class="btn btn-p" type="submit">Tạo lời mời</button></div>
    </form>
</section>
</c:if>
<%@ include file="parts/footer.jspf" %>
