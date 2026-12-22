<%@ include file="parts/header.jspf" %>
<c:set var="den" value="${document.dir eq 'in'}"/>
<c:set var="daKetThuc" value="${document.status eq 'Đã kết thúc'}"/>
<c:set var="vaiTro" value="${{'lead':'Chủ trì','collab':'Phối hợp','inform':'Để biết'}}"/>
<a class="vb-ve" href="<c:url value='/van-ban?huong=${den ? "in" : "out"}'/>"><svg class="ic" aria-hidden="true"><use href="#i-left"/></svg>${den ? 'Văn bản đến' : 'Văn bản đi'}</a>
<div class="phead">
    <div class="phead-t">
        <p class="vb-nguon"><c:out value="${empty document.type ? 'Công văn' : document.type}"/> <c:out value="${document.no}"/><c:if test="${den}"> của <c:out value="${document.issuer}"/>, ngày <c:out value="${ui:d(document.date)}"/></c:if></p>
        <h1><c:out value="${document.title}"/></h1>
        <div class="row-m"><t:docstatus status="${document.status}"/>
            <c:if test="${not empty document.urgency and document.urgency ne 'Thường'}"><span class="stp st-bad"><c:out value="${document.urgency}"/></span></c:if>
            <c:if test="${den and not daKetThuc}"><span class="${follow.tone() eq 'late' ? 'vb-khan' : ''}"><c:out value="${follow.deadline()}"/></span></c:if></div>
    </div>
    <c:if test="${den}">
    <div class="actions">
        <c:if test="${unseen}"><form method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %><input type="hidden" name="action" value="markDocSeen">
            <input type="hidden" name="id" value="<c:out value='${document.id}'/>"><button class="btn" type="submit"><svg class="ic" aria-hidden="true"><use href="#i-check"/></svg>Đánh dấu đã đọc</button></form></c:if>
        <c:url value="/lich" var="fromDoc"><c:param name="doc" value="${document.id}"/></c:url>
        <a class="btn" href="<c:out value='${fromDoc}'/>#tao-lich"><svg class="ic" aria-hidden="true"><use href="#i-cal"/></svg>Tạo lịch liên quan</a>
        <c:if test="${not isAdmin}"><c:url value="/van-ban/soan" var="traLoi"><c:param name="traLoi" value="${document.id}"/></c:url><a class="btn" href="<c:out value='${traLoi}'/>">Soạn văn bản trả lời</a></c:if>
        <c:if test="${canAssign and not daKetThuc}"><c:url value="/cong-viec/giao" var="assign"><c:param name="doc" value="${document.id}"/></c:url>
            <a class="btn btn-p" href="<c:out value='${assign}'/>">${empty document.suggestion ? 'Giao việc từ văn bản này' : 'Xác nhận đề xuất và giao việc'}</a></c:if>
    </div>
    </c:if>
</div>
<c:forEach var="r" items="${document.routes}"><c:if test="${r.to eq account.id and not daKetThuc}">
    <p class="callout info"><svg class="ic" aria-hidden="true"><use href="#i-info"/></svg><span><c:out value="${people[r.by]}"/> chuyển văn bản này cho bạn <b>${r.role eq 'lead' ? 'chủ trì xử lý' : (r.role eq 'collab' ? 'phối hợp xử lý' : 'để biết')}</b>.<c:if test="${not empty r.note}"> Ý kiến: <c:out value="${r.note}"/></c:if></span></p>
</c:if></c:forEach>

<div class="grid-2">
<div class="col">
    <section class="card vb-doc" aria-label="Nội dung văn bản">
        <c:choose><c:when test="${not empty giay}">
            <link rel="stylesheet" href="<c:url value='/assets/css/giay.css?v=${v}'/>">
            <c:url value="/van-ban/in" var="inUrl"><c:param name="id" value="${document.id}"/></c:url><c:url value="/van-ban/word" var="wordUrl"><c:param name="id" value="${document.id}"/></c:url>
            <div class="vb-giay-dau"><h2>Nội dung văn bản</h2><div class="actions"><a class="btn" href="<c:out value='${inUrl}'/>">In</a><a class="btn" href="<c:out value='${wordUrl}'/>"><svg class="ic" aria-hidden="true"><use href="#i-download"/></svg>Tải Word</a></div></div>
            <div class="vb-giay"><t:giay g="${giay}"/></div>
            <c:set var="chiTep" value="${true}"/>
        </c:when></c:choose>
        <%@ include file="parts/van-ban-doc.jspf" %>
        <c:if test="${mayUpload and not daKetThuc}">
        <form class="vb-tai" method="post" enctype="multipart/form-data" action="<c:url value='/tep'/>">
            <%@ include file="parts/command.jspf" %><input type="hidden" name="contextType" value="document"><input type="hidden" name="id" value="<c:out value='${document.id}'/>">
            <div class="fld"><label for="file">Tải tệp ${den ? 'gốc' : 'kèm theo'} lên, tối đa 5 MB</label><input id="file" name="file" type="file" required></div>
            <button class="btn" type="submit"><svg class="ic" aria-hidden="true"><use href="#i-upload"/></svg>Tải lên</button>
        </form>
        </c:if>
        <c:if test="${not empty document.suggestion}">
        <h3 class="vb-muc">Đề xuất xử lý</h3>
        <dl class="facts">
            <dt>Việc đề xuất</dt><dd><c:out value="${document.suggestion.title}"/></dd>
            <dt>Kết quả cần nộp</dt><dd><c:out value="${document.suggestion.result}"/></dd>
            <dt>Căn cứ</dt><dd><c:out value="${document.suggestion.evidence}"/></dd>
            <dt>Hạn đề xuất</dt><dd><c:out value="${empty document.suggestion.due ? 'Cần người giao xác nhận' : ui:dt(document.suggestion.due)}"/></dd>
        </dl>
        <c:url value="/van-ban/mau" var="source"><c:param name="sample" value="${document.suggestion.sample}"/></c:url>
        <a class="vb-ve" href="<c:out value='${source}'/>"><svg class="ic" aria-hidden="true"><use href="#i-download"/></svg>Tải nội dung công văn để đối chiếu</a>
        </c:if>
    </section>

    <c:if test="${den or not empty follow.tasks() or not empty follow.events()}">
    <%-- Đã giao từ bảng nháp thì các việc hiện ở khối kết luận bên dưới, không liệt kê hai lần --%>
    <c:set var="viecORieng" value="${document.conclusion.status eq 'assigned'}"/>
    <section class="card" aria-labelledby="linked-work">
        <div class="card-h"><h2 id="linked-work">Công việc và lịch liên quan</h2>
            <c:if test="${not empty follow.tasks() and not viecORieng}"><span class="meta">Xong ${follow.done()} trên ${fn:length(follow.tasks())} việc<c:if test="${follow.late() gt 0}">, <b class="vb-khan">${follow.late()} việc trễ</b></c:if></span></c:if></div>
        <c:if test="${den and not daKetThuc}"><div class="card-b">
            <p><c:out value="${follow.hint()}"/>
            <c:if test="${not empty follow.nextId()}"><c:url var="nextLink" value="/cong-viec/chi-tiet"><c:param name="id" value="${follow.nextId()}"/></c:url>
                <a href="<c:out value='${nextLink}'/>"><c:out value="${follow.nextTitle()}"/></a></c:if></p>
            <details class="doc-brief"><summary>Tóm tắt để báo cáo giao ban</summary>
                <textarea readonly rows="6" aria-label="Nội dung tóm tắt giao ban"><c:out value="${follow.brief()}"/></textarea>
                <button type="button" class="btn btn-sm" data-copy-brief>Sao chép</button> <span role="status"></span></details>
        </div></c:if>
        <ul class="rows">
            <c:if test="${not viecORieng}"><c:forEach var="task" items="${follow.tasks()}">
                <c:url value="/cong-viec/chi-tiet" var="linked"><c:param name="id" value="${task.id}"/></c:url>
                <li class="row"><div class="row-t"><a href="<c:out value='${linked}'/>"><c:out value="${task.title}"/></a><span class="row-m"><c:out value="${people[task.owner]}" default="Chưa phân công"/><c:if test="${not empty task.due}">, hạn <c:out value="${ui:dt(task.due)}"/></c:if></span></div><t:status st="${task.st}"/></li>
            </c:forEach></c:if>
            <c:forEach var="ev" items="${follow.events()}">
                <c:url value="/lich/chi-tiet" var="linkedEv"><c:param name="id" value="${ev.id}"/></c:url>
                <li class="row"><div class="row-t"><a href="<c:out value='${linkedEv}'/>"><c:out value="${ev.title}"/></a><span class="row-m"><c:out value="${ui:dt(ev.start)}"/></span></div><span class="tag">Lịch</span></li>
            </c:forEach>
        </ul>
        <c:if test="${viecORieng}"><div class="card-f"><a class="link" href="#ket-luan">Xem các việc đã giao từ văn bản</a></div></c:if>
    </section>
    </c:if>

    <c:if test="${mayClose}">
    <section class="card">
        <div class="card-h"><h2>Kết thúc xử lý</h2></div>
        <div class="card-b">
        <c:choose><c:when test="${openTasks gt 0}"><p class="muted">Còn ${openTasks} việc chưa xong nên chưa kết thúc được văn bản.</p></c:when>
        <c:otherwise><form class="form" method="post" action="<c:url value='/thao-tac'/>" data-confirm="Kết thúc xử lý văn bản này? Sau đó không giao thêm việc được nữa.">
            <%@ include file="parts/command.jspf" %><input type="hidden" name="action" value="closeDocument">
            <input type="hidden" name="id" value="<c:out value='${document.id}'/>">
            <div class="fld"><label for="result">Kết quả xử lý</label><textarea id="result" name="result" rows="3" maxlength="4000" required></textarea></div>
            <div class="form-foot"><button class="btn" type="submit">Kết thúc văn bản</button></div>
        </form></c:otherwise></c:choose>
        </div>
    </section>
    </c:if>
</div>

<aside class="col">
<c:choose><c:when test="${den}">
    <c:if test="${daKetThuc}">
    <section class="card">
        <div class="card-h"><h2>Kết quả xử lý</h2></div>
        <div class="card-b"><p class="prose"><c:out value="${document.closed.result}"/></p>
            <c:if test="${not empty document.closed.by}"><p class="meta sec-gap"><c:out value="${people[document.closed.by]}"/> kết thúc lúc <c:out value="${ui:dt(document.closed.at)}"/>.</p></c:if></div>
    </section>
    </c:if>

    <c:if test="${mayRoute or not empty document.routes}">
    <section class="card">
        <div class="card-h"><h2>Chuyển xử lý</h2></div>
        <c:if test="${not empty document.routes}">
        <ul class="rows vb-nhan">
            <c:set var="vbChuyen" value="${document.routes[0]}"/>
            <c:forEach var="r" items="${document.routes}">
                <li class="row"><div class="row-t"><b><c:out value="${people[r.to]}"/></b><span class="row-m"><c:out value="${vaiTro[r.role]}"/></span></div>
                    <span class="meta"><c:choose><c:when test="${empty r.seenAt}">Chưa xem</c:when><c:otherwise>Đã xem <c:out value="${ui:dt(r.seenAt)}"/></c:otherwise></c:choose></span></li>
            </c:forEach>
        </ul>
        <div class="card-f"><c:if test="${not empty vbChuyen.note}"><p class="vb-chu">Ý kiến: <c:out value="${vbChuyen.note}"/></p></c:if>
            <p class="meta"><c:out value="${people[vbChuyen.by]}"/> chuyển lúc <c:out value="${ui:dt(vbChuyen.at)}"/><c:if test="${not empty document.routeHistory}">, đã chuyển lại ${fn:length(document.routeHistory)} lần</c:if>.</p></div>
        </c:if>
        <c:if test="${mayRoute}">
        <c:set var="chuTri" value="${document.recipient}"/><c:set var="phoiHop" value="${[]}"/><c:set var="deBiet" value="${[]}"/>
        <c:forEach var="r" items="${document.routes}"><c:choose>
            <c:when test="${r.role eq 'lead'}"><c:set var="chuTri" value="${r.to}"/></c:when>
            <c:when test="${r.role eq 'collab' and phoiHop.add(r.to)}"/><c:when test="${r.role eq 'inform' and deBiet.add(r.to)}"/></c:choose></c:forEach>
        <c:choose><c:when test="${empty document.routes}"><div class="card-b vb-chuyen"></c:when><c:otherwise><details class="card-b vb-chuyen"><summary>Chuyển lại cho người khác</summary></c:otherwise></c:choose>
            <form class="form" method="post" action="<c:url value='/thao-tac'/>" data-mot-vai>
                <%@ include file="parts/command.jspf" %><input type="hidden" name="action" value="routeDocument">
                <input type="hidden" name="id" value="<c:out value='${document.id}'/>">
                <div class="fld"><label for="lead">Chủ trì xử lý</label><select id="lead" name="lead" required><option value="">Chọn một người</option>
                    <c:forEach var="phong" items="${departments}"><c:if test="${not empty staffByDept[phong.key]}"><optgroup label="<c:out value='${phong.value}'/>">
                        <c:forEach var="nguoi" items="${staffByDept[phong.key]}"><option value="<c:out value='${nguoi.id}'/>" ${nguoi.id eq chuTri ? 'selected' : ''}><c:out value="${nguoi.name}"/></option></c:forEach></optgroup></c:if></c:forEach></select></div>
                <t:chonNguoi field="collab" label="Phối hợp" chosen="${phoiHop}"/>
                <t:chonNguoi field="inform" label="Để biết" chosen="${deBiet}"/>
                <div class="fld"><label for="note">Ý kiến chỉ đạo</label><textarea id="note" name="note" rows="2" maxlength="2000"></textarea></div>
                <div class="form-foot"><button class="btn btn-p" type="submit">Chuyển văn bản</button></div>
            </form>
        ${empty document.routes ? '</div>' : '</details>'}
        <c:if test="${not maySplit}"><script src="<c:url value='/assets/chon-nguoi.js?v=${v}'/>" defer></script></c:if>
        </c:if>
    </section>
    </c:if>
</c:when><c:otherwise>
    <section class="card">
        <div class="card-h"><h2>Trình duyệt và phát hành</h2></div>
        <div class="card-b form">
            <c:set var="s" value="${document.status}"/>
            <c:set var="buoc" value="${fn:startsWith(s, 'Đã ban hành') ? 5 : fn:startsWith(s, 'Đã ký') ? 4 : s eq 'Đã duyệt nội dung' ? 3 : s eq 'Chờ trình duyệt' ? 2 : 1}"/>
            <ol class="vb-buoc">
            <c:forEach var="ten" items="${['Dự thảo','Trình duyệt','Duyệt nội dung','Ký duyệt','Cấp số và phát hành']}" varStatus="vs">
                <li class="${vs.count le buoc ? 'xong' : ''}"><t:glyph st="${vs.count le buoc ? 'done' : 'todo'}"/>${ten}<c:if test="${vs.count le buoc}"><span class="sr-only"> (đã xong)</span></c:if></li>
            </c:forEach>
            </ol>
            <c:if test="${not empty soat and buoc le 3 and (author or mayReview)}"><t:soatThe ds="${soat}"/></c:if>
            <c:if test="${author and s eq 'Dự thảo'}">
                <form class="actions" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %><input type="hidden" name="action" value="transitionOutgoing">
                <input type="hidden" name="id" value="<c:out value='${document.id}'/>">
                <c:url value="/van-ban/soan" var="edit"><c:param name="id" value="${document.id}"/></c:url><a class="btn" href="<c:out value='${edit}'/>">Sửa bản thảo</a>
                <button class="btn btn-p" type="submit" name="transition" value="submit">Trình duyệt</button></form>
            </c:if>
            <c:if test="${mayReview and s eq 'Đã duyệt nội dung'}">
                <form method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %><input type="hidden" name="action" value="transitionOutgoing">
                <input type="hidden" name="id" value="<c:out value='${document.id}'/>">
                <button class="btn btn-p" type="submit" name="transition" value="sign-simulated">Ký duyệt</button></form>
            </c:if>
            <c:if test="${mayIssue and fn:startsWith(s, 'Đã ký')}">
                <form method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %><input type="hidden" name="action" value="transitionOutgoing">
                <input type="hidden" name="id" value="<c:out value='${document.id}'/>">
                <button class="btn btn-p" type="submit" name="transition" value="issue-simulated">Cấp số và phát hành</button></form>
            </c:if>
            <c:if test="${mayReview and s eq 'Chờ trình duyệt'}">
                <form class="form" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %><input type="hidden" name="action" value="transitionOutgoing">
                <input type="hidden" name="id" value="<c:out value='${document.id}'/>">
                <div class="fld"><label for="doc-reason">Nhận xét, bắt buộc khi trả lại</label><textarea id="doc-reason" name="reason" rows="2" required></textarea></div>
                <div class="form-foot"><button class="btn btn-p" type="submit" name="transition" value="approve" formnovalidate>Duyệt nội dung</button>
                    <button class="btn btn-do" type="submit" name="transition" value="return">Trả lại</button></div></form>
            </c:if>
            <c:if test="${not empty document.history}">
                <ol class="timeline"><c:forEach var="item" items="${document.history}">
                    <li><div class="tl-c"><b><c:out value="${people[item.by]}"/></b><br><c:out value="${empty item.text ? item.action : item.text}"/><br><span class="tl-m"><c:out value="${ui:dt(item.at)}"/></span></div></li>
                </c:forEach></ol>
            </c:if>
        </div>
    </section>
</c:otherwise></c:choose>

    <section class="card">
        <div class="card-h"><h2>Thông tin khác</h2></div>
        <div class="card-b"><dl class="facts">
            <c:if test="${den and not empty document.book}"><dt>Sổ</dt><dd><c:out value="${document.book}"/></dd></c:if>
            <dt>Nguồn</dt><dd><c:out value="${document.source}" default="Nội bộ"/></dd>
            <c:if test="${den and not empty document.seenBy}"><dt>Đã đọc</dt><dd><c:forEach var="sid" items="${document.seenBy}" varStatus="vs"><c:out value="${people[sid]}" default="Người đã chuyển đơn vị"/>${vs.last ? '' : ', '}</c:forEach></dd></c:if>
        </dl></div>
    </section>
</aside>
</div>
<c:if test="${den}">
    <c:set var="ketLuanLoai" value="doc"/><c:set var="ketLuanMa" value="${document.id}"/><c:set var="ketLuan" value="${document.conclusion}"/><c:set var="ketLuanGoc" value="${document.summary}"/>
    <%@ include file="parts/bang-nhap.jspf" %>
</c:if>
<%@ include file="parts/footer.jspf" %>
