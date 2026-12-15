<%@ include file="parts/header.jspf" %>
<div class="phead">
    <div class="phead-t">
        <p class="eyebrow"><span class="code"><c:out value="${task.code}"/></span> · <c:out value="${departments[task.dept]}"/></p>
        <h1><c:out value="${task.title}"/></h1>
        <div class="row-m"><t:status st="${task.st}"/><t:pri pr="${task.pr}" label="${true}"/><t:due row="${task}"/>
            <c:if test="${not empty sourceDoc}"><c:url value="/van-ban/chi-tiet" var="docUrl"><c:param name="id" value="${sourceDoc.id}"/></c:url>
                <a class="tag" href="<c:out value='${docUrl}'/>">Văn bản nguồn <c:out value="${sourceDoc.no}"/></a></c:if></div>
    </div>
    <c:if test="${actions.move}">
        <form class="actions" method="post" action="<c:url value='/thao-tac'/>">
            <%@ include file="parts/command.jspf" %>
            <input type="hidden" name="id" value="<c:out value='${task.id}'/>"><input type="hidden" name="action" value="moveTask">
            <button class="btn ${task.st eq 'todo' ? 'btn-p' : ''}" type="submit" name="target" value="${task.st eq 'todo' ? 'doing' : 'todo'}">
                <c:out value="${task.st eq 'todo' ? 'Bắt đầu thực hiện' : 'Đưa về chưa thực hiện'}"/></button>
        </form>
    </c:if>
</div>

<c:if test="${not empty task.returned}">
    <p class="callout bad" role="status"><svg class="ic"><use href="#i-return"/></svg><span><b>Yêu cầu bổ sung:</b> <c:out value="${task.returned.reason}"/></span></p>
</c:if>

<div class="grid-2">
<div class="col">
    <section class="card">
        <div class="card-h"><h2>Nội dung và kết quả cần nộp</h2></div>
        <div class="card-b"><p class="prose"><c:out value="${task.desc}" default="Chưa có mô tả."/></p></div>
    </section>

    <section class="card">
        <div class="card-h"><h2>Checklist</h2><span class="meta"><c:out value="${task.clDone}"/>/<c:out value="${task.clTotal}"/> mục đã xong</span></div>
        <div class="card-b">
            <c:if test="${task.clTotal gt 0}"><t:bar pct="${task.pct}" tone="${task.pct eq 100 ? 'ok' : ''}" label="${true}"/></c:if>
            <c:if test="${empty task.cl}"><p class="muted">Việc này chưa có mục checklist.</p></c:if>
            <ul class="cl">
                <c:forEach var="item" items="${task.cl}">
                    <li class="${item.done ? 'done' : ''}">
                        <c:choose><c:when test="${actions.submit}">
                            <form method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
                                <input type="hidden" name="id" value="<c:out value='${task.id}'/>"><input type="hidden" name="action" value="toggleCheck">
                                <input type="hidden" name="item" value="<c:out value='${item.id}'/>">
                                <button class="cbox ${item.done ? 'on' : ''}" type="submit" aria-pressed="${item.done}" aria-label="<c:out value='${item.done ? "Bỏ đánh dấu" : "Đánh dấu xong"}'/>: <c:out value='${item.text}'/>"><svg class="ic"><use href="#i-check"/></svg></button>
                            </form>
                        </c:when><c:otherwise>
                            <span class="cbox ${item.done ? 'on' : ''}" aria-hidden="true"><svg class="ic"><use href="#i-check"/></svg></span>
                        </c:otherwise></c:choose>
                        <span class="cl-t"><c:out value="${item.text}"/><span class="sr-only"> · <c:out value="${item.done ? 'đã xong' : 'chưa xong'}"/></span></span>
                        <c:if test="${item.verified eq true}"><span class="tag">Đã xác nhận</span></c:if>
                    </li>
                </c:forEach>
            </ul>
            <c:if test="${not empty task.collabParts}">
                <h3 class="sec-gap">Phần việc phối hợp</h3>
                <ul class="cl">
                    <c:forEach var="part" items="${task.collabParts}">
                        <li class="${part.done ? 'done' : ''}">
                            <c:choose><c:when test="${(actions.owner or account.id eq part.uid) and (task.st eq 'todo' or task.st eq 'doing')}">
                                <form method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
                                    <input type="hidden" name="id" value="<c:out value='${task.id}'/>"><input type="hidden" name="action" value="togglePart">
                                    <input type="hidden" name="item" value="<c:out value='${part.uid}'/>">
                                    <button class="cbox ${part.done ? 'on' : ''}" type="submit" aria-pressed="${part.done}" aria-label="Đổi trạng thái phần việc của <c:out value='${people[part.uid]}'/>"><svg class="ic"><use href="#i-check"/></svg></button>
                                </form>
                            </c:when><c:otherwise><span class="cbox ${part.done ? 'on' : ''}" aria-hidden="true"><svg class="ic"><use href="#i-check"/></svg></span></c:otherwise></c:choose>
                            <span class="cl-t"><c:out value="${part.part}" default="Phần phối hợp"/></span><t:av uid="${part.uid}" name="${true}"/>
                        </li>
                    </c:forEach>
                </ul>
            </c:if>
        </div>
    </section>

    <c:if test="${actions.submit or actions.mayUpload or not empty task.files}">
    <section class="card">
        <div class="card-h"><h2>Hồ sơ kết quả</h2></div>
        <div class="card-b form">
            <c:if test="${not empty task.files}"><ul class="cl">
                <c:forEach var="file" items="${task.files}">
                    <li><svg class="ic"><use href="#i-clip"/></svg><span class="cl-t"><c:choose><c:when test="${file.stored}">
                        <c:url value="/tep" var="download"><c:param name="id" value="${file.id}"/></c:url>
                        <a href="<c:out value='${download}'/>"><c:out value="${file.name}"/></a>
                    </c:when><c:otherwise><c:out value="${file.name}"/></c:otherwise></c:choose></span>
                    <span class="meta"><c:out value="${file.size}"/></span><c:if test="${not file.stored}"><span class="tag tag-sim">Tệp mẫu</span></c:if></li>
                </c:forEach>
            </ul></c:if>
            <c:if test="${actions.mayUpload}">
                <form class="form-foot" method="post" enctype="multipart/form-data" action="<c:url value='/tep'/>">
                    <%@ include file="parts/command.jspf" %><input type="hidden" name="id" value="<c:out value='${task.id}'/>">
                    <div class="fld"><label for="file">Đính kèm tệp, tối đa 5 MiB</label><input id="file" name="file" type="file" required></div>
                    <button class="btn btn-sm" type="submit"><svg class="ic"><use href="#i-clip"/></svg>Đính kèm</button>
                </form>
            </c:if>
            <c:if test="${actions.submit}">
                <form class="form" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
                    <input type="hidden" name="id" value="<c:out value='${task.id}'/>"><input type="hidden" name="action" value="submitResult">
                    <div class="fld"><label for="note">Ghi chú kết quả</label><textarea id="note" name="note" rows="3" maxlength="4000"></textarea></div>
                    <c:set var="hasStoredFiles" value="${false}"/><c:forEach var="file" items="${task.files}"><c:if test="${file.stored}"><c:set var="hasStoredFiles" value="${true}"/></c:if></c:forEach>
                    <c:if test="${hasStoredFiles}">
                        <fieldset><legend>Chọn tệp đã đính kèm để nộp</legend>
                            <c:forEach var="file" items="${task.files}"><c:if test="${file.stored}">
                                <label class="check"><input type="checkbox" name="fileId" value="<c:out value='${file.id}'/>"> <c:out value="${file.name}"/></label>
                            </c:if></c:forEach>
                        </fieldset>
                    </c:if>
                    <c:if test="${task.clDone lt task.clTotal}"><p class="hint">Cần hoàn thành đủ <c:out value="${task.clTotal}"/> mục checklist trước khi nộp.</p></c:if>
                    <div class="form-foot"><button class="btn btn-p" type="submit">Nộp kết quả</button></div>
                </form>
            </c:if>
        </div>
    </section>
    </c:if>

    <c:if test="${actions.review}">
    <section class="card" id="duyet">
        <div class="card-h"><h2>Duyệt kết quả lần <c:out value="${task.subCount}"/></h2></div>
        <div class="card-b grid-eq">
            <form class="form" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
                <input type="hidden" name="id" value="<c:out value='${task.id}'/>"><input type="hidden" name="action" value="approve">
                <div class="fld"><label for="approve-comment">Nhận xét khi duyệt</label><textarea id="approve-comment" name="comment" rows="3"></textarea></div>
                <div class="form-foot"><button class="btn btn-ok" type="submit"><svg class="ic"><use href="#i-check"/></svg>Duyệt hoàn thành</button></div>
            </form>
            <form class="form" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
                <input type="hidden" name="id" value="<c:out value='${task.id}'/>"><input type="hidden" name="action" value="returnTask">
                <div class="fld"><label for="return-reason">Lý do trả bổ sung</label><textarea id="return-reason" name="reason" rows="3" required></textarea></div>
                <c:if test="${not empty task.cl}">
                    <fieldset><legend>Checklist cần làm lại</legend>
                        <c:forEach var="item" items="${task.cl}">
                            <label class="check"><input type="checkbox" name="items" value="<c:out value='${item.id}'/>"> <c:out value="${item.text}"/></label>
                        </c:forEach>
                    </fieldset>
                </c:if>
                <div class="form-foot"><button class="btn btn-do" type="submit"><svg class="ic"><use href="#i-return"/></svg>Trả bổ sung</button></div>
            </form>
        </div>
    </section>
    </c:if>

    <section class="card">
        <div class="card-h"><h2>Trao đổi</h2><span class="meta"><c:out value="${fn:length(task.comments)}"/> ý kiến</span></div>
        <div class="card-b">
            <c:forEach var="cm" items="${task.comments}">
                <div class="comment"><t:av uid="${cm.by}"/>
                    <div class="comment-b"><b><c:out value="${people[cm.by]}"/></b> <span class="meta"><c:out value="${ui:dt(cm.at)}"/></span>
                        <p><c:out value="${cm.text}"/></p></div></div>
            </c:forEach>
            <c:if test="${actions.mayComment}">
            <form class="form" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
                <input type="hidden" name="id" value="<c:out value='${task.id}'/>"><input type="hidden" name="action" value="addComment">
                <div class="fld"><label for="comment">Thêm ý kiến</label><textarea id="comment" name="comment" rows="2" maxlength="2000" required></textarea></div>
                <div class="form-foot"><button class="btn btn-sm" type="submit"><svg class="ic"><use href="#i-chat"/></svg>Gửi ý kiến</button></div>
            </form>
            </c:if>
        </div>
    </section>

    <section class="card">
        <div class="card-h"><h2>Lịch sử và các lần nộp</h2></div>
        <div class="card-b">
            <ol class="timeline">
                <c:forEach var="s" items="${task.subs}">
                    <li class="${s.review.result eq 'returned' ? 'ret' : (s.review.result eq 'approved' ? 'ok' : 'sub')}"><div class="tl-c">
                        <b>Nộp lần <c:out value="${s.n}"/></b> · <c:out value="${people[s.by]}"/>
                        <c:if test="${s.review.result eq 'returned'}"><span class="stp st-bad">Bị trả</span></c:if>
                        <c:if test="${s.review.result eq 'approved'}"><span class="stp st-done">Đã duyệt</span></c:if>
                        <c:if test="${not empty s.note}"><p class="prose"><c:out value="${s.note}"/></p></c:if>
                        <c:if test="${not empty s.files}"><ul class="cl">
                            <c:forEach var="fid" items="${s.files}"><c:forEach var="file" items="${task.files}"><c:if test="${file.id eq fid}">
                                <li><svg class="ic ic-sm"><use href="#i-clip"/></svg><span class="cl-t"><c:choose><c:when test="${file.stored}">
                                    <c:url value="/tep" var="subDl"><c:param name="id" value="${file.id}"/></c:url><a href="<c:out value='${subDl}'/>"><c:out value="${file.name}"/></a>
                                </c:when><c:otherwise><c:out value="${file.name}"/></c:otherwise></c:choose></span></li>
                            </c:if></c:forEach></c:forEach>
                        </ul></c:if>
                        <c:if test="${not empty s.review.reason}"><p class="meta"><c:out value="${s.review.result eq 'approved' ? 'Nhận xét' : 'Lý do'}"/>: <c:out value="${s.review.reason}"/></p></c:if>
                        <c:if test="${not empty s.review.comment}"><p class="meta">Nhận xét: <c:out value="${s.review.comment}"/></p></c:if>
                        <span class="tl-m"><c:out value="${ui:dt(s.at)}"/></span></div></li>
                </c:forEach>
                <c:forEach var="h" items="${task.history}">
                    <li><div class="tl-c"><c:out value="${h.text}"/> · <c:out value="${people[h.by]}"/><br><span class="tl-m"><c:out value="${ui:dt(h.at)}"/></span></div></li>
                </c:forEach>
            </ol>
            <c:if test="${empty task.subs and empty task.history}"><p class="muted">Chưa có lịch sử.</p></c:if>
        </div>
    </section>
</div>

<div class="col">
    <section class="card">
        <div class="card-h"><h2>Thông tin</h2></div>
        <div class="card-b">
            <dl class="facts">
                <dt>Phụ trách</dt><dd><t:av uid="${task.owner}" name="${true}"/></dd>
                <dt>Người giao</dt><dd><t:av uid="${task.assigner}" name="${true}"/></dd>
                <c:if test="${not empty task.approver and task.approver ne task.assigner}"><dt>Người duyệt</dt><dd><t:av uid="${task.approver}" name="${true}"/></dd></c:if>
                <c:if test="${not empty task.collab}"><dt>Phối hợp</dt><dd><c:forEach var="cid" items="${task.collab}" varStatus="loop"><t:av uid="${cid}" name="${true}"/><c:if test="${not loop.last}"><br></c:if></c:forEach></dd></c:if>
                <dt>Hạn xử lý</dt><dd><c:out value="${empty task.due ? 'Cần xác nhận' : ui:dt(task.due)}"/></dd>
                <dt>Ngày giao</dt><dd><c:out value="${ui:dt(task.created)}"/></dd>
                <c:if test="${not empty task.completedAt}"><dt>Hoàn thành</dt><dd><c:out value="${ui:dt(task.completedAt)}"/></dd></c:if>
                <dt>Số lần nộp</dt><dd><c:out value="${task.subCount}"/></dd>
            </dl>
        </div>
    </section>

    <c:if test="${actions.changeDue}">
    <section class="card">
        <div class="card-h"><h2><c:out value="${actions.editDraft ? 'Hoàn thiện bản nháp' : 'Đổi hạn xử lý'}"/></h2></div>
        <div class="card-b">
            <form class="form" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
                <input type="hidden" name="id" value="<c:out value='${task.id}'/>"><input type="hidden" name="action" value="updateTask">
                <c:if test="${actions.editDraft}">
                    <div class="fld"><label for="draft-owner">Người phụ trách</label><select id="draft-owner" name="owner">
                        <option value="">Chưa phân công</option>
                        <c:forEach var="person" items="${workspace.users}">
                            <c:if test="${person.status eq 'active' and person.dept eq task.dept}"><option value="<c:out value='${person.id}'/>" <c:if test="${person.id eq task.owner}">selected</c:if>><c:out value="${person.name}"/></option></c:if>
                        </c:forEach>
                    </select></div>
                </c:if>
                <div class="fld"><label for="new-due">Hạn mới</label><input id="new-due" name="due" type="datetime-local" value="<c:out value='${task.due}'/>" required></div>
                <div class="fld"><label for="due-reason">Lý do thay đổi</label><input id="due-reason" name="reason" required maxlength="500"></div>
                <div class="form-foot"><button class="btn btn-sm" type="submit">Lưu thay đổi</button></div>
            </form>
            <c:if test="${actions.editDraft and not empty task.owner and not empty task.due}">
                <form class="form-foot" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
                    <input type="hidden" name="id" value="<c:out value='${task.id}'/>"><input type="hidden" name="action" value="moveTask"><input type="hidden" name="target" value="todo">
                    <button class="btn btn-s" type="submit">Giao việc từ bản nháp</button></form>
            </c:if>
            <c:if test="${not empty task.dueHist}">
                <h3 class="sec-gap">Lịch sử đổi hạn</h3>
                <ul class="cl"><c:forEach var="dh" items="${task.dueHist}"><li><span class="cl-t meta"><c:out value="${ui:dt(dh.from)}"/> → <c:out value="${ui:dt(dh.to)}"/><br><c:out value="${dh.reason}"/> · <c:out value="${people[dh.by]}"/></span></li></c:forEach></ul>
            </c:if>
        </div>
    </section>
    </c:if>

    <c:if test="${task.st ne 'done' and task.st ne 'draft' and not empty task.due}">
    <section class="card">
        <div class="card-h"><h2>Nhắc việc cá nhân</h2><c:if test="${reminder.enabled}"><span class="stp st-info">Đang bật</span></c:if></div>
        <div class="card-b">
            <form class="form" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
                <input type="hidden" name="id" value="<c:out value='${task.id}'/>"><input type="hidden" name="action" value="setTaskReminder">
                <label class="check"><input name="enabled" type="checkbox" value="true" <c:if test="${reminder.enabled}">checked</c:if>> Bật nhắc việc trước hạn</label>
                <div class="form-grid">
                    <div class="fld"><label for="reminder-start">Bắt đầu nhắc</label><input id="reminder-start" name="start" type="datetime-local" value="<c:out value='${empty reminder.startAt ? now : reminder.startAt}'/>"></div>
                    <div class="fld"><label for="reminder-interval">Chu kỳ (phút)</label><input id="reminder-interval" name="interval" type="number" min="15" max="10080" value="<c:out value='${empty reminder.intervalMinutes ? 60 : reminder.intervalMinutes}'/>"></div>
                </div>
                <p class="hint">Từ 15 phút đến 7 ngày. Nhắc dừng khi việc hoàn thành hoặc quá hạn.</p>
                <c:if test="${dueMuted}"><p class="hint">Bạn đang tắt thông báo “Sắp đến hạn / quá hạn” nên sẽ không được nhắc. <a href="<c:url value='/cai-dat'/>#thong-bao">Bật lại trong Cấu hình</a></p></c:if>
                <div class="form-foot"><button class="btn btn-sm" type="submit">Lưu nhắc việc</button></div>
            </form>
        </div>
    </section>
    </c:if>
</div>
</div>
<%@ include file="parts/footer.jspf" %>
