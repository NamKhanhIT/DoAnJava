<%@ include file="parts/header.jspf" %>
<div class="phead">
    <div class="phead-t">
        <p class="eyebrow"><c:out value="${document.dir eq 'in' ? 'Văn bản đến' : 'Văn bản đi'}"/> · <span class="code"><c:out value="${document.no}"/></span></p>
        <h1><c:out value="${document.title}"/></h1>
        <div class="row-m"><t:docstatus status="${document.status}"/>
            <c:if test="${not empty document.urgency and document.urgency ne 'Thường'}"><span class="stp st-bad"><c:out value="${document.urgency}"/></span></c:if></div>
    </div>
    <c:if test="${document.dir eq 'in'}">
    <div class="actions">
        <c:if test="${canAssign}"><c:url value="/cong-viec/giao" var="assign"><c:param name="doc" value="${document.id}"/></c:url>
            <a class="btn btn-p" href="<c:out value='${assign}'/>"><svg class="ic"><use href="#i-plus"/></svg>${not empty follow.tasks() ? 'Giao thêm công việc' : empty document.suggestion ? 'Giao việc từ văn bản' : 'Xác nhận đề xuất và giao việc'}</a></c:if>
        <c:url value="/lich" var="fromDoc"><c:param name="doc" value="${document.id}"/></c:url>
        <a class="btn" href="<c:out value='${fromDoc}'/>#tao-lich"><svg class="ic"><use href="#i-cal"/></svg>Tạo lịch liên quan</a>
        <c:if test="${unseen}">
            <form method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %><input type="hidden" name="action" value="markDocSeen">
            <input type="hidden" name="id" value="<c:out value='${document.id}'/>"><button class="btn" type="submit"><svg class="ic"><use href="#i-check"/></svg>Đánh dấu đã đọc</button></form>
        </c:if>
    </div>
    </c:if>
</div>

<c:if test="${document.dir eq 'in'}">
    <section class="card doc-follow" aria-labelledby="next-action">
        <div>
            <div class="doc-follow-head">
                <h2 id="next-action">Việc cần làm tiếp theo</h2>
                <span class="doc-deadline doc-${follow.tone()}"><c:out value="${follow.deadline()}"/></span>
            </div>
            <p><c:out value="${follow.hint()}"/></p>
            <c:if test="${not empty follow.nextId()}">
                <c:url var="nextLink" value="/cong-viec/chi-tiet"><c:param name="id" value="${follow.nextId()}"/></c:url>
                <a class="doc-next-link" href="<c:out value='${nextLink}'/>"><c:out value="${follow.nextTitle()}"/> →</a>
            </c:if>
            <details class="doc-brief">
                <summary>Tóm tắt giao ban</summary>
                <textarea readonly rows="6" aria-label="Nội dung tóm tắt giao ban"><c:out value="${follow.brief()}"/></textarea>
                <button type="button" class="btn btn-sm" data-copy-brief>Sao chép tóm tắt</button>
                <span role="status"></span>
            </details>
        </div>
        <div class="doc-progress">
            <strong>Tiến độ trong phạm vi bạn xem</strong>
            <c:choose>
                <c:when test="${not empty follow.tasks()}">
                    <progress aria-label="Số công việc hoàn thành" max="${fn:length(follow.tasks())}" value="${follow.done()}"></progress>
                    <span>${follow.done()}/${fn:length(follow.tasks())} việc hoàn thành · ${follow.late()} trễ hạn</span>
                    <c:if test="${follow.pending() gt 0}"><strong>${follow.pending()} việc chờ bạn duyệt</strong></c:if>
                </c:when>
                <c:otherwise><span>Chưa có công việc trong danh sách</span></c:otherwise>
            </c:choose>
            <a href="#linked-work">${fn:length(follow.events())} lịch liên quan · Xem danh sách ↓</a>
        </div>
    </section>
</c:if>
<div class="grid-2">
<div class="col">
    <section class="card">
        <div class="card-h"><h2>Trích yếu và nội dung</h2></div>
        <div class="card-b">
            <c:if test="${not empty document.summary}"><p class="prose"><c:out value="${document.summary}"/></p></c:if>
            <c:if test="${not empty document.body}"><p class="prose"><c:out value="${document.body}"/></p></c:if>
            <c:if test="${empty document.summary and empty document.body}"><p class="muted">Chưa có nội dung tóm tắt.</p></c:if>
        </div>
        <c:if test="${not empty document.files}"><div class="card-f"><ul class="cl">
            <c:forEach var="file" items="${document.files}"><li><svg class="ic"><use href="#i-clip"/></svg><span class="cl-t"><c:choose><c:when test="${file.stored}">
                <c:url value="/tep" var="download"><c:param name="id" value="${file.id}"/></c:url><a href="<c:out value='${download}'/>"><c:out value="${file.name}"/></a>
            </c:when><c:otherwise><c:out value="${file.name}"/></c:otherwise></c:choose></span><span class="meta"><c:out value="${file.size}"/></span></li></c:forEach>
        </ul></div></c:if>
    </section>

    <c:if test="${document.dir eq 'in'}">
    <section class="card">
        <div class="card-h"><h2>Đề xuất xử lý</h2></div>
        <div class="card-b">
            <c:choose>
            <c:when test="${not empty document.suggestion}">
                <dl class="facts">
                    <dt>Nhiệm vụ đề xuất</dt><dd><b><c:out value="${document.suggestion.title}"/></b></dd>
                    <dt>Kết quả cần nộp</dt><dd><c:out value="${document.suggestion.result}"/></dd>
                    <dt>Căn cứ</dt><dd><c:out value="${document.suggestion.evidence}"/></dd>
                    <dt>Hạn đề xuất</dt><dd><c:out value="${empty document.suggestion.due ? 'Cần xác nhận' : ui:dt(document.suggestion.due)}"/></dd>
                </dl>
                <c:if test="${document.suggestion.needsReview}"><p class="callout"><svg class="ic"><use href="#i-alert"/></svg><span>Văn bản chưa ghi rõ mốc tính hạn. Người giao việc cần xác nhận hạn trước khi giao.</span></p></c:if>
                <c:url value="/van-ban/mau" var="source"><c:param name="sample" value="${document.suggestion.sample}"/></c:url>
                <p class="meta"><a href="<c:out value='${source}'/>"><svg class="ic ic-sm"><use href="#i-download"/></svg> Tải nội dung công văn để đối chiếu</a></p>
            </c:when>
            <c:otherwise><p class="muted">Chưa có đề xuất. Hãy đối chiếu yêu cầu và hạn xử lý trong văn bản gốc.</p></c:otherwise>
            </c:choose>
        </div>
    </section>
    </c:if>
    <c:if test="${document.dir eq 'in' or not empty document.tasks or not empty document.events}">
    <section class="card">
        <div class="card-h"><h2 id="linked-work">Công việc và lịch liên quan</h2></div>
        <c:if test="${empty follow.tasks() and empty follow.events()}"><p class="empty">Chưa có công việc hoặc lịch liên quan trong phạm vi bạn được xem.</p></c:if>
        <ul class="rows">
            <c:forEach var="task" items="${follow.tasks()}">
                    <c:url value="/cong-viec/chi-tiet" var="linked"><c:param name="id" value="${task.id}"/></c:url>
                    <li class="row"><div class="row-t"><a href="<c:out value='${linked}'/>"><c:out value="${task.title}"/></a><span class="row-m"><t:av uid="${task.owner}" name="${true}"/></span></div><t:status st="${task.st}"/></li>
            </c:forEach>
            <c:forEach var="ev" items="${follow.events()}">
                    <c:url value="/lich/chi-tiet" var="linkedEv"><c:param name="id" value="${ev.id}"/></c:url>
                    <li class="row"><div class="row-t"><a href="<c:out value='${linkedEv}'/>"><c:out value="${ev.title}"/></a><span class="row-m"><svg class="ic ic-sm"><use href="#i-cal"/></svg><c:out value="${ui:dt(ev.start)}"/></span></div><span class="tag">Lịch</span></li>
            </c:forEach>
        </ul>
    </section>
    </c:if>

    <c:if test="${document.dir eq 'out'}">
    <section class="card">
        <div class="card-h"><h2>Trình duyệt và phát hành</h2></div>
        <div class="card-b form">
            <ol class="lg-steps">
                <c:set var="s" value="${document.status}"/>
                <li><i class="d-done"></i>Dự thảo</li>
                <li><i class="${s eq 'Dự thảo' ? '' : 'd-done'}"></i>Trình duyệt</li>
                <li><i class="${s eq 'Đã duyệt nội dung' or fn:startsWith(s, 'Đã ký') or fn:startsWith(s, 'Đã ban hành') ? 'd-done' : ''}"></i>Duyệt nội dung</li>
                <li><i class="${fn:startsWith(s, 'Đã ký') or fn:startsWith(s, 'Đã ban hành') ? 'd-done' : ''}"></i>Ký duyệt</li>
                <li><i class="${fn:startsWith(s, 'Đã ban hành') ? 'd-done' : ''}"></i>Cấp số và phát hành</li>
            </ol>
            <div class="actions">
                <c:if test="${author and document.status eq 'Dự thảo'}">
                    <c:url value="/van-ban/soan" var="edit"><c:param name="id" value="${document.id}"/></c:url>
                    <a class="btn" href="<c:out value='${edit}'/>">Sửa bản thảo</a>
                    <form method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %><input type="hidden" name="action" value="transitionOutgoing">
                    <input type="hidden" name="id" value="<c:out value='${document.id}'/>">
                    <button class="btn btn-p" type="submit" name="transition" value="submit">Trình duyệt</button></form>
                </c:if>
                <c:if test="${(mayIssue or mayReview) and fn:startsWith(document.status, 'Đã ký')}">
                    <form method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %><input type="hidden" name="action" value="transitionOutgoing">
                    <input type="hidden" name="id" value="<c:out value='${document.id}'/>">
                    <button class="btn btn-p" type="submit" name="transition" value="issue-simulated">Cấp số và phát hành</button></form>
                </c:if>
                <c:if test="${mayReview and document.status eq 'Đã duyệt nội dung'}">
                    <form method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %><input type="hidden" name="action" value="transitionOutgoing">
                    <input type="hidden" name="id" value="<c:out value='${document.id}'/>">
                    <button class="btn btn-p" type="submit" name="transition" value="sign-simulated">Ký duyệt</button></form>
                </c:if>
            </div>
            <c:if test="${mayReview and document.status eq 'Chờ trình duyệt'}">
                <form class="form" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %><input type="hidden" name="action" value="transitionOutgoing">
                <input type="hidden" name="id" value="<c:out value='${document.id}'/>">
                <div class="fld"><label for="doc-reason">Nhận xét hoặc lý do trả</label><textarea id="doc-reason" name="reason" rows="2"></textarea></div>
                <div class="form-foot"><button class="btn btn-ok" type="submit" name="transition" value="approve">Duyệt nội dung</button>
                    <button class="btn btn-do" type="submit" name="transition" value="return">Trả bản thảo</button></div></form>
            </c:if>
            <c:if test="${not empty document.history}">
                <ol class="timeline"><c:forEach var="item" items="${document.history}">
                    <li><div class="tl-c"><b><c:out value="${people[item.by]}"/></b> · <c:out value="${empty item.text ? item.action : item.text}"/><br><span class="tl-m"><c:out value="${ui:dt(item.at)}"/></span></div></li>
                </c:forEach></ol>
            </c:if>
        </div>
    </section>
    </c:if>
</div>
<aside class="col">
    <section class="card">
        <div class="card-h"><h2>Thông tin văn bản</h2></div>
        <div class="card-b"><dl class="facts">
            <dt>Số/ký hiệu</dt><dd class="mono"><c:out value="${document.no}"/></dd>
            <dt>Loại</dt><dd><c:out value="${document.type}" default="Công văn"/></dd>
            <c:choose><c:when test="${document.dir eq 'in'}">
                <dt>Cơ quan ban hành</dt><dd><c:out value="${document.issuer}"/></dd>
                <dt>Ngày ban hành</dt><dd><c:out value="${ui:d(document.date)}"/></dd>
                <c:if test="${not empty document.received}"><dt>Ngày nhận</dt><dd><c:out value="${ui:dt(document.received)}"/></dd></c:if>
                <c:if test="${not empty document.inNo}"><dt>Số đến</dt><dd class="mono"><c:out value="${document.inNo}"/> · <c:out value="${document.book}"/></dd></c:if>
                <dt>Hạn xử lý</dt><dd><c:out value="${empty document.due ? 'Cần xác nhận' : ui:dt(document.due)}"/></dd>
                <c:if test="${not empty document.recipient}"><dt>Người nhận</dt><dd><t:av uid="${document.recipient}" name="${true}"/></dd></c:if>
            </c:when><c:otherwise>
                <dt>Ngày văn bản</dt><dd><c:out value="${ui:d(document.date)}"/></dd>
                <dt>Nơi nhận</dt><dd><c:out value="${document.to}"/></dd>
                <c:if test="${not empty document.author}"><dt>Người soạn</dt><dd><t:av uid="${document.author}" name="${true}"/></dd></c:if>
                <c:if test="${not empty document.approver}"><dt>Người duyệt</dt><dd><t:av uid="${document.approver}" name="${true}"/></dd></c:if>
            </c:otherwise></c:choose>
            <dt>Nguồn</dt><dd><c:out value="${document.source}" default="Nội bộ"/></dd>
        </dl></div>
    </section>
    <c:if test="${document.dir eq 'in' and not empty document.seenBy}">
    <section class="card">
        <div class="card-h"><h2>Đã đọc</h2><span class="meta"><c:out value="${fn:length(document.seenBy)}"/> người</span></div>
        <div class="card-b"><div class="actions"><c:forEach var="sid" items="${document.seenBy}"><t:av uid="${sid}"/></c:forEach></div></div>
    </section>
    </c:if>
</aside>
</div>
<%@ include file="parts/footer.jspf" %>
