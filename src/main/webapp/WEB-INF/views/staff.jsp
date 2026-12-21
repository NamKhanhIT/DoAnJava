<%@ include file="parts/header.jspf" %>
<div class="staff-heading">
    <div class="phead-t">
        <h1>Cán bộ và phòng ban</h1>
        <p class="psub">Tra cứu chuyên môn và theo dõi công việc trong phạm vi bạn được xem.</p>
    </div>
    <c:if test="${isLeader}"><a class="btn" href="<c:url value='/ban-giao'/>"><svg class="ic"><use href="#i-return"/></svg>Bàn giao khi tạm ngưng</a></c:if>
<c:if test="${not empty inviteDepts}">
<details class="card staff-invite" id="moi">
    <summary><svg class="ic"><use href="#i-plus"/></svg>Mời cán bộ mới</summary>
    <form class="card-b form" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
        <input type="hidden" name="action" value="inviteUser">
        <div class="form-grid">
            <div class="fld"><label for="inv-name">Họ và tên</label><input id="inv-name" name="name" maxlength="120" required></div>
            <div class="fld"><label for="inv-email">Thư điện tử công vụ</label><input id="inv-email" name="email" type="email" maxlength="200" required placeholder="ten.cb@namdan.example"></div>
            <div class="fld"><label for="inv-title">Chức vụ</label><input id="inv-title" name="title" maxlength="120" placeholder="Chuyên viên"></div>
            <div class="fld"><label for="inv-dept">Phòng ban</label><select id="inv-dept" name="dept" required>
                <option value="">Chọn phòng ban</option>
                <c:forEach var="d" items="${inviteDepts}"><option value="<c:out value='${d.id}'/>"><c:out value="${d.name}"/></option></c:forEach></select></div>
            <div class="fld"><label for="inv-phone">Điện thoại</label><input id="inv-phone" type="tel" name="phone" maxlength="40"></div>
            <div class="fld"><label for="inv-skills">Chuyên môn</label><input id="inv-skills" name="skills" maxlength="300" placeholder="Phân cách bằng dấu phẩy"></div>
        </div>
        <p class="hint">Chỉ những phòng bạn có quyền mời mới xuất hiện. Sau khi tạo, hãy gửi riêng liên kết kích hoạt cho người được mời.</p>
        <div class="form-foot"><button class="btn btn-p" type="submit">Tạo lời mời</button></div>
    </form>
</details>
</c:if>
</div>
<section class="card directory" aria-label="Tìm và lọc cán bộ">
    <form method="get" class="form staff-filter" action="<c:url value='/can-bo'/>">
        <div class="fld"><label for="directory-q">Tìm cán bộ</label>
            <input type="search" id="directory-q" name="q" value="<c:out value='${param.q}'/>" maxlength="100" placeholder="Tên, chức vụ, chuyên môn"></div>
        <div class="fld"><label for="department">Phòng ban</label>
            <select id="department" name="phong">
                <option value="">Tất cả phòng ban</option>
                <c:forEach var="dept" items="${depts}">
                    <option value="<c:out value='${dept.id}'/>" <c:if test="${param.phong eq dept.id}">selected</c:if>><c:out value="${dept.name}"/></option>
                </c:forEach>
            </select>
        </div>
        <div class="fld"><label for="staff-state">Trạng thái và khối lượng</label>
            <select id="staff-state" name="loc">
                <option value="">Tất cả cán bộ</option>
                <optgroup label="Công việc">
                    <option value="late" <c:if test="${param.loc eq 'late'}">selected</c:if>> Có việc trễ hạn</option>
                    <option value="review" <c:if test="${param.loc eq 'review'}">selected</c:if>>Có việc chờ duyệt</option>
                    <option value="high" <c:if test="${param.loc eq 'high'}">selected</c:if>>Cao · từ 5 việc</option>
                    <option value="mid" <c:if test="${param.loc eq 'mid'}">selected</c:if>>Vừa · 3–4 việc</option>
                    <option value="low" <c:if test="${param.loc eq 'low'}">selected</c:if>>Nhẹ · 0–2 việc</option>
                </optgroup>
                <optgroup label="Tài khoản">
                    <option value="active" <c:if test="${param.loc eq 'active'}">selected</c:if>>Đang làm việc</option>
                    <option value="invited" <c:if test="${param.loc eq 'invited'}">selected</c:if>>Chờ kích hoạt</option>
                    <option value="suspended" <c:if test="${param.loc eq 'suspended'}">selected</c:if>>Tạm ngưng</option>
                </optgroup>
            </select>
        </div>
        <div class="fld"><label for="staff-order">Thứ tự trong phòng</label>
            <select id="staff-order" name="sap">
                <option value="">Trưởng đơn vị trước</option>
                <option value="late" <c:if test="${param.sap eq 'late'}">selected</c:if>>Trễ hạn nhiều nhất</option>
                <option value="open" <c:if test="${param.sap eq 'open'}">selected</c:if>>Việc mở nhiều nhất</option>
                <option value="name" <c:if test="${param.sap eq 'name'}">selected</c:if>>Họ tên A–Z</option>
            </select>
        </div>
        <div class="actions"><button class="btn btn-p" type="submit">Lọc</button>
            <a class="btn btn-g" href="<c:url value='/can-bo'/>">Đặt lại</a></div>
    </form>
    <div class="staff-totals" aria-label="Thống kê theo bộ lọc">
        <span><b>${directory.count()}</b> cán bộ · ${fn:length(directory.groups())} phòng ban</span>
        <span><b>${directory.active()}</b> đang làm việc</span>
        <span><b>${directory.open()}</b> việc đang mở</span>
        <span class="${directory.late() gt 0 ? 'due-late' : ''}"><b>${directory.late()}</b> việc trễ hạn</span>
        <span><b>${directory.waiting()}</b> chờ kích hoạt</span>
    </div>
</section>
<c:if test="${empty directory.groups()}">
    <div class="card empty">Không tìm thấy cán bộ phù hợp. <a href="<c:url value='/can-bo'/>">Xóa bộ lọc</a></div>
</c:if>
<c:forEach var="d" items="${directory.groups()}">
<details class="card staff-unit" open>
    <summary>
        <span class="unit-name"><c:out value="${d.name()}"/></span>
        <span class="meta">${fn:length(d.members())} cán bộ · ${d.open()} việc mở<c:if test="${d.late() gt 0}"> · <b class="due-late">${d.late()} trễ hạn</b></c:if></span>
        <svg class="ic" aria-hidden="true"><use href="#i-chev-down"/></svg>
    </summary>
    <ul class="staff-list">
    <c:forEach var="m" items="${d.members()}">
        <li>
            <div class="staff-info">
                <span class="av av-c${colors[m.id]}" aria-hidden="true"><c:out value="${ui:initials(m.name)}"/></span>
                <div>
                    <strong><c:out value="${m.name}"/></strong>
                    <c:if test="${m.head}"> <span class="tag">Trưởng đơn vị</span></c:if>
                    <div><c:out value="${m.title}"/></div>
                    <c:if test="${not empty m.skills}"><span class="meta"><c:forEach var="skill" items="${m.skills}" varStatus="st"><c:out value="${skill}"/><c:if test="${not st.last}">, </c:if></c:forEach></span></c:if>
                </div>
            </div>
            <div class="staff-state">
                <span class="stp ${m.status eq 'active' ? 'st-done' : m.status eq 'invited' ? 'st-review' : 'st-bad'}"><c:out value="${m.statusLabel}"/></span>
                <c:if test="${m.status eq 'active'}">
                    <span class="load load-${m.load} ${m.open eq 0 ? 'load-zero' : ''}">Khối lượng ${m.load eq 'high' ? 'cao' : m.load eq 'mid' ? 'vừa' : 'nhẹ'}</span>
                </c:if>
            </div>
            <dl class="staff-numbers">
                <div><dt>Đang mở</dt><dd>${m.open}</dd></div>
                <div class="${m.late gt 0 ? 'due-late' : ''}"><dt>Trễ hạn</dt><dd>${m.late}</dd></div>
                <div><dt>Chờ duyệt</dt><dd>${m.review}</dd></div>
                <div><dt>Đã xong</dt><dd>${m.done}</dd></div>
            </dl>
            <div class="staff-action">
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
            </div>
            <c:if test="${not empty m.work}">
                <details class="staff-work">
                    <summary>Xem ${m.open} việc đang mở</summary>
                    <ul class="rows">
                        <c:forEach var="task" items="${m.work}">
                            <c:url var="taskLink" value="/cong-viec/chi-tiet"><c:param name="id" value="${task.id}"/></c:url>
                            <li class="row">
                                <div class="row-t"><a href="<c:out value='${taskLink}'/>"><c:out value="${task.title}"/></a>
                                    <span class="row-m"><t:status st="${task.st}"/> <t:due row="${task}"/></span>
                                </div>
                                <t:bar pct="${task.pct}" label="${true}" tone="${task.dueState eq 'late' ? 'bad' : ''}"/>
                            </li>
                        </c:forEach>
                    </ul>
                </details>
            </c:if>
        </li>
    </c:forEach>
    </ul>
</details>
</c:forEach>
<%@ include file="parts/footer.jspf" %>
