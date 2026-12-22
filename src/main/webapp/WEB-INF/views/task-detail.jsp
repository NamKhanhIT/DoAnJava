<%@ include file="parts/header.jspf" %>
<c:set var="cuaToi" value="${actions.owner}"/>
<c:set var="toiGiao" value="${task.assigner eq account.id}"/>
<c:set var="nguoiDuyet" value="${people[empty task.approver ? task.assigner : task.approver]}"/>
<c:set var="nop" value="${task.submission}"/>
<c:url value="/cong-viec" var="veUrl"><c:param name="pham-vi" value="${cuaToi ? 'mine' : toiGiao ? 'assigned' : 'all'}"/></c:url>

<a class="ve" href="<c:out value='${veUrl}'/>"><svg class="ic ic-sm" aria-hidden="true"><use href="#i-left"/></svg>${cuaToi ? 'Việc của tôi' : toiGiao ? 'Việc tôi giao' : 'Công việc của phòng ban'}</a>
<div class="phead">
    <h1><c:out value="${task.title}"/></h1>
    <div class="actions">
        <c:if test="${not empty sourceDoc}"><c:url value="/van-ban/chi-tiet" var="docUrl"><c:param name="id" value="${sourceDoc.id}"/></c:url>
            <a class="btn" href="<c:out value='${docUrl}'/>"><svg class="ic" aria-hidden="true"><use href="#i-doc"/></svg>Văn bản nguồn <c:out value="${sourceDoc.no}"/></a></c:if>
        <c:if test="${not empty sourceEvent}"><c:url value="/lich/chi-tiet" var="eventUrl"><c:param name="id" value="${sourceEvent.id}"/></c:url>
            <a class="btn" href="<c:out value='${eventUrl}'/>#ket-luan"><svg class="ic" aria-hidden="true"><use href="#i-cal"/></svg>Cuộc họp nguồn</a></c:if>
        <c:if test="${actions.mayUrge}"><a class="btn btn-khan" href="#nhac-khan"><svg class="ic" aria-hidden="true"><use href="#i-alert"/></svg>Nhắc khẩn</a></c:if>
    </div>
</div>
<c:if test="${actions.mayUrge}">
<dialog class="truot" id="nhac-khan" aria-labelledby="nk-h">
    <div class="card-h"><h2 id="nk-h">Nhắc khẩn</h2><a class="btn btn-g btn-ic" href="#noi-dung" data-dong-truot aria-label="Đóng biểu mẫu"><svg class="ic" aria-hidden="true"><use href="#i-close"/></svg></a></div>
    <form class="card-b form" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
        <input type="hidden" name="action" value="urgeTask"><input type="hidden" name="id" value="<c:out value='${task.id}'/>">
        <p>Việc chuyển thành ưu tiên khẩn, đứng đầu danh sách của <b><c:out value="${people[task.owner]}"/></b> và được báo ngay, kể cả trong giờ yên lặng. Mỗi việc nhắc lại được sau 60 phút.</p>
        <div class="fld"><label for="nk-note">Lời nhắc, không bắt buộc</label><textarea id="nk-note" name="note" rows="4" maxlength="500" placeholder="Ví dụ: nộp kết quả trước 16 giờ chiều nay"></textarea></div>
        <div class="form-foot"><button class="btn btn-khan" type="submit">Gửi nhắc khẩn</button></div>
    </form>
</dialog>
</c:if>
<div class="viec-tt">
    <t:status st="${task.st}" late="${task.dueState eq 'late'}"/>
    <t:pri pr="${task.pr}"/>
    <span class="muted"><c:choose>
        <c:when test="${empty task.due}">Chưa có hạn</c:when>
        <c:when test="${task.st eq 'done'}">Xong lúc <c:out value="${ui:dt(task.completedAt)}"/>, hạn <c:out value="${ui:dt(task.due)}"/></c:when>
        <c:otherwise>Hạn <c:out value="${ui:dt(task.due)}"/>, <span class="${task.dueState eq 'late' ? 'do' : ''}"><c:out value="${fn:toLowerCase(task.dueLabel)}"/></span></c:otherwise>
    </c:choose></span>
</div>

<c:if test="${task.urgent}">
    <div class="callout khan" role="status"><svg class="ic" aria-hidden="true"><use href="#i-alert"/></svg>
        <span><b><c:out value="${people[task.urged.by]}"/> nhắc khẩn${task.urged.count gt 1 ? ' lần ' : ''}${task.urged.count gt 1 ? task.urged.count : ''}, <c:out value="${ui:dt(task.urged.at)}"/>.</b>
            <c:out value="${task.urged.note}" default="${cuaToi ? 'Cần làm ngay việc này trước các việc khác.' : 'Người phụ trách cần làm ngay việc này.'}"/></span></div>
</c:if>
<c:if test="${not empty task.wrong}">
    <div class="callout bad"><svg class="ic" aria-hidden="true"><use href="#i-alert"/></svg>
        <span><b><c:out value="${people[task.wrong.by]}"/> báo giao chưa đúng:</b> <c:out value="${task.wrong.reason}"/>
            <span class="meta"><c:out value="${ui:dt(task.wrong.at)}"/>. <c:choose>
                <c:when test="${actions.mayEdit}">Bạn sửa lại việc ở dưới. Nếu giao đã đúng, ghi trả lời rồi bấm Lưu.</c:when>
                <c:otherwise>Đang đợi người giao xem lại.</c:otherwise></c:choose></span></span></div>
</c:if>
<c:if test="${not empty task.returned}">
    <div class="callout bad"><svg class="ic" aria-hidden="true"><use href="#i-return"/></svg>
        <span><b><c:out value="${people[task.returned.by]}"/> trả lại để bổ sung:</b> <c:out value="${task.returned.reason}"/></span></div>
</c:if>

<div class="grid-2 viec-ct">
<div class="col">
    <c:if test="${not empty nop}">
    <section class="card o-viec">
        <div class="dau-muc"><h2>Kết quả nộp lần <c:out value="${nop.n}"/></h2>
            <c:if test="${nop.review.result eq 'returned'}"><span class="stp st-bad">Bị trả lại</span></c:if>
            <c:if test="${nop.review.result eq 'approved'}"><span class="stp st-done"><t:glyph st="done"/>Đã duyệt</span></c:if></div>
        <c:if test="${not empty nop.note}"><p class="prose"><c:out value="${nop.note}"/></p></c:if>
        <p class="meta"><c:out value="${people[nop.by]}"/> nộp lúc <c:out value="${ui:dt(nop.at)}"/></p>
        <c:forEach var="tep" items="${nop.files}"><%@ include file="parts/tep.jspf" %></c:forEach>
        <c:if test="${not empty nop.review and empty task.returned}"><p class="y-kien"><b><c:out value="${people[nop.review.by]}"/></b> ${nop.review.result eq 'approved' ? 'duyệt' : 'trả lại'} lúc <c:out value="${ui:dt(nop.review.at)}"/><c:if test="${not empty nop.review.reason}">: <c:out value="${nop.review.reason}"/></c:if></p></c:if>
        <c:if test="${task.subCount gt 1}">
            <details class="mo-them"><summary>Các lần nộp trước<svg class="ic" aria-hidden="true"><use href="#i-chev-down"/></svg></summary>
            <c:forEach var="s" items="${task.subs}"><c:if test="${s.n ne nop.n}">
                <div class="lan-nop"><b>Lần <c:out value="${s.n}"/></b> <span class="meta"><c:out value="${people[s.by]}"/> nộp lúc <c:out value="${ui:dt(s.at)}"/></span>
                    <c:if test="${not empty s.note}"><p class="prose"><c:out value="${s.note}"/></p></c:if>
                    <c:forEach var="tep" items="${s.files}"><%@ include file="parts/tep.jspf" %></c:forEach>
                    <c:if test="${not empty s.review}"><p class="y-kien">${s.review.result eq 'approved' ? 'Đã duyệt' : 'Bị trả lại'}<c:if test="${not empty s.review.reason}">: <c:out value="${s.review.reason}"/></c:if></p></c:if></div>
            </c:if></c:forEach></details>
        </c:if>
    </section>
    </c:if>

    <section class="card o-viec">
        <div class="dau-muc"><h2>${task.clTotal gt 0 ? 'Đầu việc cần có' : 'Yêu cầu'}</h2>
            <c:if test="${task.clTotal gt 0}"><span class="muted">${task.clDone} trên ${task.clTotal} đã xong</span></c:if></div>
        <p class="prose muted"><c:out value="${task.desc}" default="Người giao không ghi yêu cầu riêng."/></p>
        <c:if test="${task.clTotal gt 0}">
        <ul class="ds-muc">
            <c:forEach var="item" items="${task.cl}">
                <li><c:choose><c:when test="${actions.submit}">
                        <form method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
                            <input type="hidden" name="id" value="<c:out value='${task.id}'/>"><input type="hidden" name="action" value="toggleCheck">
                            <input type="hidden" name="item" value="<c:out value='${item.id}'/>">
                            <button class="o-tich ${item.done ? 'on' : ''}" type="submit" aria-pressed="${item.done}"><span class="cbox ${item.done ? 'on' : ''}"><c:if test="${item.done}"><svg class="ic" aria-hidden="true"><use href="#i-check"/></svg></c:if></span><c:out value="${item.text}"/></button>
                        </form>
                    </c:when><c:otherwise>
                        <span class="cbox ${item.done ? 'on' : ''}" aria-hidden="true"><c:if test="${item.done}"><svg class="ic"><use href="#i-check"/></svg></c:if></span><span><c:out value="${item.text}"/></span>
                    </c:otherwise></c:choose>
                    <span class="meta">${item.verified eq true ? 'Đã duyệt' : item.done ? 'Đã xong' : 'Chưa xong'}</span></li>
            </c:forEach>
        </ul></c:if>
        <c:if test="${not empty task.collabParts}">
        <h3>Người phối hợp</h3>
        <ul class="ds-muc">
            <c:forEach var="part" items="${task.collabParts}">
                <li><c:choose><c:when test="${(actions.owner or account.id eq part.uid) and (task.st eq 'todo' or task.st eq 'doing')}">
                        <form method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
                            <input type="hidden" name="id" value="<c:out value='${task.id}'/>"><input type="hidden" name="action" value="togglePart">
                            <input type="hidden" name="item" value="<c:out value='${part.uid}'/>">
                            <button class="o-tich" type="submit" aria-pressed="${part.done}"><span class="cbox ${part.done ? 'on' : ''}"><c:if test="${part.done}"><svg class="ic" aria-hidden="true"><use href="#i-check"/></svg></c:if></span>
                                <span><c:out value="${people[part.uid]}"/><span class="meta"><c:out value="${part.part}"/></span></span></button>
                        </form>
                    </c:when><c:otherwise>
                        <span class="cbox ${part.done ? 'on' : ''}" aria-hidden="true"><c:if test="${part.done}"><svg class="ic"><use href="#i-check"/></svg></c:if></span>
                        <span><c:out value="${people[part.uid]}"/><span class="meta"><c:out value="${part.part}"/></span></span>
                    </c:otherwise></c:choose>
                    <span class="meta">${part.done ? 'Đã xong' : 'Chưa xong'}</span></li>
            </c:forEach>
        </ul></c:if>
    </section>

    <%-- Tệp đã nằm trong lần nộp ở trên thì không lặp lại khi việc hết sửa được. --%>
    <c:set var="tepDaNop" value=" "/><c:forEach var="f" items="${nop.files}"><c:set var="tepDaNop" value="${tepDaNop}${f.id} "/></c:forEach>
    <c:set var="conTep" value="${false}"/><c:forEach var="f" items="${task.files}"><c:if test="${not fn:contains(tepDaNop, f.id)}"><c:set var="conTep" value="${true}"/></c:if></c:forEach>
    <c:if test="${actions.mayUpload or actions.submit or conTep}">
    <section class="card o-viec" id="nop">
        <h2>${actions.submit ? 'Nộp kết quả' : 'Tệp của công việc'}</h2>
        <c:if test="${empty task.files and not actions.submit}"><p class="muted">Chưa có tệp nào.</p></c:if>
        <c:forEach var="tep" items="${task.files}"><c:if test="${actions.mayUpload or not fn:contains(tepDaNop, tep.id)}"><%@ include file="parts/tep.jspf" %></c:if></c:forEach>
        <c:if test="${actions.mayUpload}">
            <form class="gui-tep" method="post" enctype="multipart/form-data" action="<c:url value='/tep'/>">
                <%@ include file="parts/command.jspf" %><input type="hidden" name="id" value="<c:out value='${task.id}'/>">
                <div class="fld"><label for="file">Đính kèm tệp, tối đa 5 MB</label><input id="file" name="file" type="file" required></div>
                <button class="btn" type="submit"><svg class="ic" aria-hidden="true"><use href="#i-clip"/></svg>Đính kèm</button>
            </form>
        </c:if>
        <c:choose>
        <c:when test="${actions.submit and task.clDone lt task.clTotal}">
            <p class="mem">Còn ${task.clTotal - task.clDone} đầu việc chưa xong. Đánh dấu đủ ở mục trên rồi mới nộp được.</p>
        </c:when>
        <c:when test="${actions.submit}">
            <form class="form" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
                <input type="hidden" name="id" value="<c:out value='${task.id}'/>"><input type="hidden" name="action" value="submitResult">
                <c:set var="coTep" value="${false}"/><c:forEach var="file" items="${task.files}"><c:if test="${file.stored}"><c:set var="coTep" value="${true}"/></c:if></c:forEach>
                <c:if test="${coTep}">
                    <fieldset><legend>Tệp nộp kèm</legend>
                        <c:forEach var="file" items="${task.files}"><c:if test="${file.stored}">
                            <label class="check"><input type="checkbox" name="fileId" value="<c:out value='${file.id}'/>" checked><span><c:out value="${file.name}"/></span></label>
                        </c:if></c:forEach>
                    </fieldset>
                </c:if>
                <div class="fld"><label for="note">Ghi chú kết quả</label><textarea id="note" name="note" rows="3" maxlength="4000" <c:if test="${not coTep}">required</c:if>></textarea></div>
                <div class="form-foot"><button class="btn btn-p" type="submit">Nộp kết quả</button><span class="meta"><c:out value="${nguoiDuyet}"/> sẽ nhận để duyệt.</span></div>
            </form>
        </c:when>
        </c:choose>
    </section>
    </c:if>

    <c:if test="${actions.mayEdit or actions.changeDue}">
    <details class="card sua-viec" <c:if test="${(not empty task.wrong and not cuaToi) or task.st eq 'draft'}">open</c:if>>
        <summary><h2>${not actions.mayEdit ? 'Đổi hạn' : task.st eq 'draft' ? 'Hoàn thiện bản nháp' : 'Sửa việc đã giao'}</h2><svg class="ic" aria-hidden="true"><use href="#i-chev-down"/></svg></summary>
        <form class="form" id="form-sua" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
            <input type="hidden" name="id" value="<c:out value='${task.id}'/>"><input type="hidden" name="action" value="updateTask">
            <c:if test="${actions.mayEdit}">
                <div class="fld"><label for="sua-ten">Tên công việc</label><input id="sua-ten" name="title" value="<c:out value='${task.title}'/>" maxlength="300" required></div>
                <div class="fld"><label for="sua-nd">Kết quả cần nộp</label><textarea id="sua-nd" name="desc" rows="3" maxlength="4000"><c:out value="${task.desc}"/></textarea></div>
                <div class="fld"><label for="sua-ut">Ưu tiên</label><select id="sua-ut" name="priority">
                    <c:forEach var="p" items="${priorities}"><option value="<c:out value='${p.key}'/>" <c:if test="${p.key eq task.pr}">selected</c:if>><c:out value="${p.value}"/></option></c:forEach></select></div>
            </c:if>
            <%-- Người chỉ có quyền sửa nội dung thì không đổi được phòng và người làm. --%>
            <c:if test="${toiGiao}">
                <div class="form-grid">
                    <div class="fld"><label for="sua-phong">Phòng</label><select id="sua-phong" name="dept" required>
                        <c:forEach var="p" items="${workspace.depts}"><c:if test="${not p.closed}"><option value="<c:out value='${p.id}'/>" <c:if test="${p.id eq task.dept}">selected</c:if>><c:out value="${p.name}"/></option></c:if></c:forEach></select></div>
                    <c:if test="${task.st ne 'review'}">
                    <div class="fld"><label for="sua-nguoi">Người phụ trách</label><select id="sua-nguoi" name="owner" <c:if test="${task.st ne 'draft'}">required</c:if>>
                        <option value="">Chọn cán bộ</option>
                        <c:forEach var="p" items="${workspace.depts.stream().filter(d -> not d.closed).toList()}"><optgroup label="<c:out value='${p.name}'/>" data-phong="<c:out value='${p.id}'/>">
                            <c:forEach var="u" items="${workspace.users}"><c:if test="${u.dept eq p.id and u.status eq 'active'}"><option value="<c:out value='${u.id}'/>" <c:if test="${u.id eq task.owner}">selected</c:if>><c:out value="${u.name}"/></option></c:if></c:forEach>
                        </optgroup></c:forEach></select></div>
                    </c:if>
                </div>
                <%-- Ô ẩn trống để bỏ hết người phối hợp vẫn được lưu; người đang phối hợp đứng trước --%>
                <input type="hidden" name="collab" value="">
                <c:set var="dangPhoiHop" value=" "/>
                <details class="mo-them" <c:if test="${not empty task.collab}">open</c:if>><summary>Người phối hợp<svg class="ic" aria-hidden="true"><use href="#i-chev-down"/></svg></summary>
                <div class="o-nhieu">
                    <c:forEach var="cid" items="${task.collab}"><c:set var="dangPhoiHop" value="${dangPhoiHop}${cid} "/>
                        <label class="check"><input type="checkbox" name="collab" value="<c:out value='${cid}'/>" checked><c:out value="${people[cid]}"/></label></c:forEach>
                    <c:forEach var="u" items="${workspace.users}"><c:set var="ma" value=" ${u.id} "/>
                        <c:if test="${u.status eq 'active' and u.id ne task.owner and not fn:contains(dangPhoiHop, ma)}">
                            <label class="check"><input type="checkbox" name="collab" value="<c:out value='${u.id}'/>"><c:out value="${u.name}"/></label></c:if></c:forEach>
                </div></details>
            </c:if>
            <div class="form-grid">
                <c:if test="${actions.changeDue}"><div class="fld"><label for="sua-han">Hạn xử lý</label>
                    <input id="sua-han" name="due" type="datetime-local" value="<c:out value='${task.due}'/>" <c:if test="${task.st ne 'draft'}">required</c:if>></div></c:if>
                <div class="fld"><label for="sua-ly-do">${not empty task.wrong ? 'Trả lời hoặc lý do sửa' : actions.changeDue and not empty task.due ? 'Lý do (bắt buộc khi đổi hạn)' : 'Lý do sửa'}</label>
                    <input id="sua-ly-do" name="reason" maxlength="500"></div>
            </div>
            <div class="form-foot"><button class="btn btn-p" type="submit">Lưu</button></div>
        </form>
    </details>
    </c:if>

    <section class="card o-viec">
        <h2>Trao đổi</h2>
        <c:if test="${empty task.comments}"><p class="muted">Chưa có ý kiến nào về việc này.</p></c:if>
        <c:forEach var="cm" items="${task.comments}">
            <div class="comment"><div class="comment-b"><b><c:out value="${people[cm.by]}"/></b> <span class="meta"><c:out value="${ui:dt(cm.at)}"/></span>
                <p><c:out value="${cm.text}"/></p></div></div>
        </c:forEach>
        <c:if test="${actions.mayComment}">
            <form class="gui-y" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
                <input type="hidden" name="id" value="<c:out value='${task.id}'/>"><input type="hidden" name="action" value="addComment">
                <textarea name="comment" rows="1" maxlength="2000" required aria-label="Ý kiến của bạn" placeholder="Viết ý kiến"></textarea>
                <button class="btn" type="submit">Gửi ý kiến</button>
            </form>
        </c:if>
    </section>

    <section class="card o-viec">
        <h2>Lịch sử</h2>
        <c:set var="soMuc" value="${fn:length(task.history)}"/>
        <c:if test="${soMuc eq 0}"><p class="muted">Chưa có lịch sử.</p></c:if>
        <ol class="nhat-ky"><c:forEach var="ignored" items="${task.history}" varStatus="s"><c:set var="h" value="${task.history[soMuc - s.count]}"/>
            <li><b><c:out value="${h.text}"/></b><span class="meta"><c:out value="${people[h.by]}"/>, <c:out value="${ui:dt(h.at)}"/></span></li>
        </c:forEach></ol>
    </section>
</div>

<div class="col">
    <c:choose>
    <c:when test="${actions.review}">
        <section class="card o-viec can-lam cho-ban"><h2>Đang chờ bạn duyệt</h2>
            <p><c:out value="${people[task.owner]}"/> đã <c:if test="${task.clTotal gt 0}">làm đủ ${task.clTotal} đầu việc và </c:if>nộp kết quả.</p>
            <c:url value="/cho-duyet" var="duyetUrl"><c:param name="id" value="${task.id}"/></c:url>
            <a class="btn" href="<c:out value='${duyetUrl}'/>">Xem và duyệt</a></section>
    </c:when>
    <c:when test="${task.st eq 'review'}">
        <section class="card o-viec can-lam"><h2>Đang chờ duyệt</h2><p><c:out value="${nguoiDuyet}"/> đang xem kết quả nộp lần <c:out value="${nop.n}"/>.</p></section>
    </c:when>
    <c:when test="${actions.editDraft}">
        <section class="card o-viec can-lam"><h2>Bản nháp, chỉ bạn thấy</h2>
            <c:choose><c:when test="${not empty task.owner and not empty task.due}">
                <p>Đã đủ thông tin để giao cho <c:out value="${people[task.owner]}"/>.</p>
                <form method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
                    <input type="hidden" name="id" value="<c:out value='${task.id}'/>"><input type="hidden" name="action" value="moveTask"><input type="hidden" name="target" value="todo">
                    <button class="btn btn-p" type="submit">Giao việc</button></form>
            </c:when><c:otherwise><p>Chọn người phụ trách và hạn ở ô Hoàn thiện bản nháp, rồi giao.</p></c:otherwise></c:choose></section>
    </c:when>
    <c:when test="${actions.move}">
        <section class="card o-viec can-lam"><h2>${task.st eq 'todo' ? 'Chưa bắt đầu' : 'Đang thực hiện'}</h2>
            <c:if test="${cuaToi}"><p>${task.st eq 'todo' ? 'Bấm nhận việc để người giao biết bạn đã bắt đầu.' : 'Xong các đầu việc thì nộp kết quả để duyệt.'}</p></c:if>
            <c:if test="${cuaToi and task.st eq 'doing'}"><a class="btn btn-p" href="#nop">Nộp kết quả</a></c:if>
            <form method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
                <input type="hidden" name="id" value="<c:out value='${task.id}'/>"><input type="hidden" name="action" value="moveTask">
                <button class="btn ${task.st eq 'todo' and cuaToi ? 'btn-p' : ''}" type="submit" name="target" value="${task.st eq 'todo' ? 'doing' : 'todo'}">${task.st eq 'todo' ? 'Bắt đầu thực hiện' : 'Đưa về chưa thực hiện'}</button>
            </form>
            <c:if test="${actions.mayReject}">
                <details class="mo-them"><summary>Việc này giao chưa đúng?<svg class="ic" aria-hidden="true"><use href="#i-chev-down"/></svg></summary>
                <form class="form" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
                    <input type="hidden" name="id" value="<c:out value='${task.id}'/>"><input type="hidden" name="action" value="rejectTask">
                    <div class="fld"><label for="ly-do-sai">Vì sao chưa đúng</label><textarea id="ly-do-sai" name="reason" rows="3" maxlength="2000" required placeholder="Ví dụ: việc này thuộc phòng Kinh tế"></textarea></div>
                    <button class="btn" type="submit">Báo người giao</button></form></details>
            </c:if></section>
    </c:when>
    </c:choose>

    <section class="card o-viec">
        <h2>Thông tin</h2>
        <dl class="tin">
            <div><dt>Phụ trách</dt><dd><c:out value="${people[task.owner]}" default="Chưa phân công"/></dd></div>
            <div><dt>Người giao</dt><dd><c:out value="${people[task.assigner]}"/></dd></div>
            <c:if test="${not empty task.approver and task.approver ne task.assigner}"><div><dt>Người duyệt</dt><dd><c:out value="${nguoiDuyet}"/></dd></div></c:if>
            <div><dt>Phòng</dt><dd><c:out value="${departments[task.dept]}"/></dd></div>
            <c:if test="${not empty sourceEvent}"><div><dt>Từ cuộc họp</dt><dd><a href="<c:out value='${eventUrl}'/>#ket-luan"><c:out value="${sourceEvent.title}"/></a></dd></div></c:if>
            <div><dt>Mã việc</dt><dd><c:out value="${task.code}"/></dd></div>
            <div><dt>Ngày giao</dt><dd><c:out value="${ui:dt(task.created)}"/></dd></div>
            <div><dt>Hạn xử lý</dt><dd><c:out value="${empty task.due ? 'Chưa có' : ui:dt(task.due)}"/><c:if test="${actions.changeDue}"><a href="#sua-han">Đổi hạn</a></c:if></dd></div>
        </dl>
        <c:if test="${not empty task.dueHist}">
            <details class="mo-them"><summary>Đã đổi hạn ${fn:length(task.dueHist)} lần<svg class="ic" aria-hidden="true"><use href="#i-chev-down"/></svg></summary>
            <c:forEach var="dh" items="${task.dueHist}"><p class="lan-nop">Từ <c:out value="${ui:dt(dh.from)}"/> sang <c:out value="${ui:dt(dh.to)}"/><span class="meta"><c:out value="${people[dh.by]}"/>: <c:out value="${dh.reason}"/></span></p></c:forEach></details>
        </c:if>
    </section>

    <c:if test="${task.st ne 'done' and task.st ne 'draft' and not empty task.due}">
    <details class="card sua-viec">
        <summary><h2>Nhắc tôi trước hạn</h2><span class="meta">${reminder.enabled ? 'Đang bật' : 'Đang tắt'}</span><svg class="ic" aria-hidden="true"><use href="#i-chev-down"/></svg></summary>
        <form class="form" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
            <input type="hidden" name="id" value="<c:out value='${task.id}'/>"><input type="hidden" name="action" value="setTaskReminder">
            <label class="check"><input name="enabled" type="checkbox" value="true" <c:if test="${reminder.enabled}">checked</c:if>>Bật nhắc việc này</label>
            <div class="fld"><label for="reminder-start">Bắt đầu nhắc</label><input id="reminder-start" name="start" type="datetime-local" value="<c:out value='${empty reminder.startAt ? now : reminder.startAt}'/>"></div>
            <div class="fld"><label for="reminder-interval">Nhắc lại sau (phút)</label><input id="reminder-interval" name="interval" type="number" min="15" max="10080" value="<c:out value='${empty reminder.intervalMinutes ? 60 : reminder.intervalMinutes}'/>">
                <span class="hint">Từ 15 phút đến 7 ngày. Hết hạn hoặc xong việc thì dừng nhắc.</span></div>
            <c:if test="${dueMuted}"><p class="hint">Bạn đang tắt thông báo hạn xử lý nên sẽ không được nhắc. <a href="<c:url value='/ho-so?muc=thong-bao'/>">Bật lại trong Cài đặt</a></p></c:if>
            <div class="form-foot"><button class="btn" type="submit">Lưu nhắc việc</button></div>
        </form>
    </details>
    </c:if>
</div>
</div>
<script src="<c:url value='/assets/giao-viec.js?v=${v}'/>" defer></script>
<%@ include file="parts/footer.jspf" %>
