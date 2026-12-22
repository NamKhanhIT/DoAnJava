<%@ include file="parts/header.jspf" %>
<div class="phead">
    <h1>Danh bạ và lịch cán bộ</h1>
    <c:if test="${quyen.contains('handover')}"><a class="btn" href="<c:url value='/ban-giao'/>"><svg class="ic" aria-hidden="true"><use href="#i-return"/></svg>Bàn giao</a></c:if>
    <c:if test="${quyen.contains('orgSettings')}"><a class="btn" href="<c:url value='/phong-ban'/>"><svg class="ic" aria-hidden="true"><use href="#i-folder"/></svg>Phòng ban</a></c:if>
    <c:if test="${not empty inviteDepts}">
    <details class="moi" id="moi">
        <summary class="btn btn-p"><svg class="ic" aria-hidden="true"><use href="#i-plus"/></svg>Mời cán bộ</summary>
        <form class="card form" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
            <input type="hidden" name="action" value="inviteUser">
            <h2>Mời cán bộ mới</h2>
            <div class="form-grid">
                <div class="fld"><label for="inv-name">Họ và tên</label><input id="inv-name" name="name" maxlength="120" autocomplete="off" required></div>
                <div class="fld"><label for="inv-email">Email công vụ</label><input id="inv-email" name="email" type="email" maxlength="200" autocomplete="off" required></div>
                <div class="fld"><label for="inv-title">Chức vụ</label><input id="inv-title" name="title" maxlength="120" placeholder="Chuyên viên"></div>
                <div class="fld"><label for="inv-dept">Phòng</label><select id="inv-dept" name="dept" required>
                    <option value="">Chọn phòng</option>
                    <c:forEach var="d" items="${inviteDepts}"><option value="<c:out value='${d.id}'/>"><c:out value="${d.name}"/></option></c:forEach></select></div>
                <div class="fld"><label for="inv-phone">Điện thoại</label><input id="inv-phone" type="tel" name="phone" maxlength="40" autocomplete="off"></div>
                <div class="fld"><label for="inv-skills">Chuyên môn</label><input id="inv-skills" name="skills" maxlength="300" placeholder="Cách nhau bằng dấu phẩy"></div>
            </div>
            <div class="form-foot"><button class="btn btn-p" type="submit">Tạo lời mời</button>
                <span class="hint">Tạo xong bạn sẽ có liên kết kích hoạt để gửi riêng cho người được mời.</span></div>
        </form>
    </details>
    </c:if>
</div>

<%-- Lịch hôm nay của mọi người, xếp theo giờ. --%>
<c:set var="homNay" value="${workspace.events.stream().filter(e -> e.start.startsWith(today) and e.status ne 'cancelled').sorted((a, b) -> a.start.compareTo(b.start)).toList()}"/>
<form method="get" class="loc" action="<c:url value='/can-bo'/>" role="search" aria-label="Tìm và lọc cán bộ" data-autosubmit>
    <div class="fld rong"><label for="directory-q">Tên, chức vụ, chuyên môn</label>
        <input type="search" id="directory-q" name="q" value="<c:out value='${param.q}'/>" maxlength="100"></div>
    <div class="fld"><label for="department">Phòng</label>
        <select id="department" name="phong">
            <option value="">Tất cả</option>
            <c:forEach var="dept" items="${depts}"><option value="<c:out value='${dept.id}'/>" <c:if test="${param.phong eq dept.id}">selected</c:if>><c:out value="${dept.name}"/></option></c:forEach>
        </select></div>
    <div class="fld"><label for="staff-state">Công việc, tài khoản</label>
        <select id="staff-state" name="loc">
            <option value="">Tất cả</option>
            <c:forEach var="o" items="${[['late','Có việc trễ hạn'],['review','Có việc chờ duyệt'],['high','Từ 5 việc trở lên'],['mid','3 đến 4 việc'],['low','Dưới 3 việc'],['active','Đang làm việc'],['invited','Chờ kích hoạt'],['suspended','Tạm ngưng']]}">
            <option value="${o[0]}" <c:if test="${param.loc eq o[0]}">selected</c:if>>${o[1]}</option></c:forEach>
        </select></div>
    <div class="fld"><label for="staff-order">Sắp xếp</label>
        <select id="staff-order" name="sap">
            <c:forEach var="o" items="${[['','Trưởng đơn vị trước'],['late','Trễ hạn nhiều nhất'],['open','Nhiều việc nhất'],['name','Họ tên']]}">
            <option value="${o[0]}" <c:if test="${param.sap eq o[0]}">selected</c:if>>${o[1]}</option></c:forEach>
        </select></div>
    <button class="btn" type="submit">Lọc</button>
    <c:if test="${not empty param.q or not empty param.phong or not empty param.loc or not empty param.sap}"><a class="btn btn-g" href="<c:url value='/can-bo'/>">Bỏ lọc</a></c:if>
</form>

<section class="card" aria-labelledby="cb-h">
    <div class="card-h">
        <h2 id="cb-h">${directory.count()} cán bộ, đang giữ ${directory.open()} việc<c:if test="${directory.late() gt 0}">, <span class="do">${directory.late()} việc trễ hạn</span></c:if></h2>
        <ul class="chu-thich" aria-label="Màu của ô việc">
            <li><span class="o mau-todo"></span>Chưa thực hiện</li><li><span class="o mau-doing"></span>Đang thực hiện</li>
            <li><span class="o mau-review"></span>Chờ duyệt</li><li><span class="o mau-late"></span>Trễ hạn</li>
        </ul>
    </div>
    <c:if test="${empty directory.groups()}"><p class="empty">Không có cán bộ nào khớp với bộ lọc.</p></c:if>
    <c:if test="${not empty directory.groups()}">
    <div class="tbl-wrap"><table class="tbl stk db">
        <caption class="sr-only">Cán bộ theo phòng, việc đang giữ và lịch hôm nay</caption>
        <thead><tr><th scope="col">Cán bộ</th><th scope="col">Liên hệ</th><th scope="col">Việc đang giữ</th><th scope="col">Lịch hôm nay</th><th scope="col"><span class="sr-only">Tài khoản</span></th></tr></thead>
        <c:forEach var="d" items="${directory.groups()}">
        <tbody>
            <tr class="phong"><th colspan="5" scope="rowgroup"><b><c:out value="${d.name()}"/></b> ${fn:length(d.members())} cán bộ<c:if test="${d.open() gt 0}">, ${d.open()} việc</c:if><c:if test="${d.late() gt 0}">, <span class="do">${d.late()} trễ hạn</span></c:if></th></tr>
            <c:forEach var="m" items="${d.members()}">
            <tr>
                <th scope="row"><span class="ten"><c:out value="${m.name}"/></span><span class="sub"><c:out value="${m.title}"/></span>
                    <c:if test="${not empty m.skills}"><span class="sub"><c:forEach var="s" items="${m.skills}" varStatus="st"><c:out value="${s}"/><c:if test="${not st.last}">, </c:if></c:forEach></span></c:if></th>
                <td><c:if test="${not empty m.phone}"><c:out value="${m.phone}"/></c:if><span class="sub"><c:out value="${m.email}"/></span></td>
                <td data-l="Việc"><c:choose>
                    <c:when test="${empty m.work}"><span class="muted">Không có</span></c:when>
                    <c:otherwise><details class="viec"><summary><span class="o-day" aria-hidden="true"><c:forEach var="task" items="${m.work}"><span class="o mau-${task.dueState eq 'late' ? 'late' : task.st}"></span></c:forEach></span>${m.open} việc<c:if test="${m.late gt 0}">, <span class="do">${m.late} trễ</span></c:if></summary>
                        <ul><c:forEach var="task" items="${m.work}"><c:url var="taskLink" value="/cong-viec/chi-tiet"><c:param name="id" value="${task.id}"/></c:url>
                            <li><a href="<c:out value='${taskLink}'/>"><c:out value="${task.title}"/></a><span class="sub ${task.dueState eq 'late' ? 'do' : ''}"><c:out value="${statuses[task.st]}"/><c:if test="${not empty task.due}">, hạn <c:out value="${ui:dt(task.due)}"/></c:if></span></li>
                        </c:forEach></ul></details></c:otherwise>
                </c:choose></td>
                <td data-l="Lịch hôm nay"><c:set var="ban" value="${false}"/>
                    <c:forEach var="e" items="${homNay}"><c:if test="${e.host eq m.id or e.att.contains(m.id)}"><c:set var="ban" value="${true}"/>
                        <c:url var="eventLink" value="/lich/chi-tiet"><c:param name="id" value="${e.id}"/></c:url>
                        <a class="hen" href="<c:out value='${eventLink}'/>"><b>${ui:hm(e.start)}</b> <c:out value="${e.title}"/></a></c:if></c:forEach>
                    <c:if test="${not ban}"><span class="muted">Không có</span></c:if></td>
                <td class="ta-r">
                    <c:if test="${m.status ne 'active'}"><span class="stp ${m.status eq 'invited' ? 'st-review' : 'st-bad'}"><c:out value="${m.statusLabel}"/></span></c:if>
                    <c:if test="${quyen.contains('handover') and m.status eq 'suspended'}">
                        <form method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
                            <input type="hidden" name="action" value="reactivate"><input type="hidden" name="id" value="<c:out value='${m.id}'/>">
                            <button class="btn btn-sm" type="submit">Khôi phục</button></form></c:if>
                    <c:if test="${handoverIds.contains(m.id)}">
                        <c:url value="/ban-giao" var="hoUrl"><c:param name="cb" value="${m.id}"/></c:url>
                        <a class="link" href="<c:out value='${hoUrl}'/>">Bàn giao<span class="sr-only"> việc của <c:out value="${m.name}"/></span></a></c:if>
                    <c:if test="${canRegrant and m.status eq 'invited'}">
                        <form method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
                            <input type="hidden" name="action" value="reinviteUser"><input type="hidden" name="id" value="<c:out value='${m.id}'/>">
                            <button class="btn btn-sm" type="submit">Tạo lại liên kết</button></form>
                        <form method="post" action="<c:url value='/thao-tac'/>" data-confirm="Hủy lời mời của cán bộ này?"><%@ include file="parts/command.jspf" %>
                            <input type="hidden" name="action" value="cancelInvitation"><input type="hidden" name="id" value="<c:out value='${m.id}'/>">
                            <button class="btn btn-sm btn-do" type="submit">Hủy lời mời</button></form></c:if>
                </td>
            </tr>
            </c:forEach>
        </tbody>
        </c:forEach>
    </table></div>
    </c:if>
    <p class="card-f muted">Trang này chỉ hiện việc và lịch bạn được xem.</p>
</section>
<%@ include file="parts/footer.jspf" %>
