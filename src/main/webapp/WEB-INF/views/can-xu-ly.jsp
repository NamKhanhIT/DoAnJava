<%@ include file="parts/header.jspf" %>
<%-- Việc cần xử lý: kết quả chờ duyệt, việc trễ hạn, văn bản đến chưa giao --%>
<c:set var="b" value="${board}"/>
<div class="phead"><div class="phead-t"><h1>Việc cần xử lý</h1><p class="psub"><c:out value="${b.todayLabel}"/></p></div>
    <div class="actions">
        <c:if test="${canImport}"><a class="btn" href="<c:url value='/van-ban/tiep-nhan'/>"><svg class="ic" aria-hidden="true"><use href="#i-upload"/></svg>Tiếp nhận văn bản</a></c:if>
        <c:if test="${canAssign}"><a class="btn btn-p" href="<c:url value='/cong-viec/giao'/>"><svg class="ic" aria-hidden="true"><use href="#i-plus"/></svg>Giao việc</a></c:if>
    </div>
</div>
<div class="hai-cot">
    <div class="card bang-viec">
        <c:if test="${b.todoCount eq 0}">
            <section><h2>Không có việc nào chờ bạn xử lý</h2>
                <p class="muted">${b.scope eq 'mine' ? 'Kết quả cần bạn duyệt và việc trễ hạn của bạn sẽ hiện ở đây.' : 'Kết quả chờ duyệt, việc trễ hạn và văn bản chưa giao sẽ hiện ở đây.'}</p></section>
        </c:if>
        <c:if test="${not empty b.review}">
        <section aria-labelledby="duyet-h">
            <h2 id="duyet-h">Kết quả chờ bạn duyệt <span>${fn:length(b.review)}</span></h2>
            <table class="tbl stk">
                <thead><tr><th scope="col">Công việc</th><th scope="col">Người nộp</th><th scope="col">Hạn</th><th scope="col">Xử lý</th></tr></thead>
                <tbody><c:forEach var="row" items="${b.review}">
                    <c:url value="/cho-duyet" var="u"><c:param name="id" value="${row.id}"/></c:url>
                    <tr><th scope="row"><a class="strong" href="<c:out value='${u}'/>"><c:out value="${row.title}"/></a></th>
                        <td data-l="Người nộp"><c:out value="${people[row.owner]}"/></td>
                        <td data-l="Hạn"><c:choose><c:when test="${row.dueState eq 'late'}"><span class="do"><c:out value="${row.dueLabel}"/></span></c:when><c:otherwise><c:out value="${row.dueText}"/></c:otherwise></c:choose></td>
                        <td><a class="btn btn-p btn-sm" href="<c:out value='${u}'/>">Xem, duyệt</a></td></tr>
                </c:forEach></tbody>
            </table>
        </section>
        </c:if>
        <c:if test="${not empty b.lateTasks}">
        <section aria-labelledby="tre-h">
            <h2 id="tre-h">Việc đã trễ hạn <span>${fn:length(b.lateTasks)}</span></h2>
            <table class="tbl stk">
                <thead><tr><th scope="col">Công việc</th><th scope="col">Phụ trách</th><th scope="col">Hạn</th><th scope="col">Xử lý</th></tr></thead>
                <tbody><c:forEach var="row" items="${b.lateTasks}">
                    <c:url value="/cong-viec/chi-tiet" var="u"><c:param name="id" value="${row.id}"/></c:url>
                    <tr><th scope="row"><a class="strong" href="<c:out value='${u}'/>"><c:out value="${row.title}"/></a>
                            <span class="sub"><c:out value="${statuses[row.st]}"/><c:if test="${row.st eq 'doing' and row.clTotal gt 0}">, xong ${row.pct}%</c:if></span>
                            <c:if test="${row.urgent}"><span class="stp st-khan">Nhắc khẩn</span></c:if></th>
                        <td data-l="Phụ trách"><c:out value="${people[row.owner]}" default="Chưa phân công"/></td>
                        <td data-l="Hạn"><span class="do" title="Hạn <c:out value='${row.dueText}'/>"><c:out value="${row.dueLabel}"/></span></td>
                        <td><div class="hai-nut"><a class="btn btn-sm" href="<c:out value='${u}'/>">Mở việc</a>
                            <c:if test="${row.assigner eq account.id and row.owner ne account.id and not empty row.owner and (row.st eq 'todo' or row.st eq 'doing') and not row.urgent}">
                            <form method="post" action="<c:url value='/thao-tac'/>" data-confirm="Nhắc khẩn việc này? Việc sẽ đứng đầu danh sách của người phụ trách."><%@ include file="parts/command.jspf" %>
                                <input type="hidden" name="action" value="urgeTask"><input type="hidden" name="back" value="/viec-can-xu-ly"><input type="hidden" name="id" value="<c:out value='${row.id}'/>">
                                <button class="btn btn-khan btn-sm" type="submit">Nhắc khẩn</button></form></c:if></div></td></tr>
                </c:forEach></tbody>
            </table>
        </section>
        </c:if>
        <c:if test="${not empty b.unassignedDocs}">
        <section aria-labelledby="chua-giao">
            <h2 id="chua-giao">Văn bản đến chưa giao <span>${fn:length(b.unassignedDocs)}</span></h2>
            <table class="tbl stk">
                <thead><tr><th scope="col">Trích yếu</th><th scope="col">Nơi gửi</th><th scope="col">Hạn</th><th scope="col">Xử lý</th></tr></thead>
                <tbody><c:forEach var="doc" items="${b.unassignedDocs}">
                    <c:url value="/van-ban/chi-tiet" var="u"><c:param name="id" value="${doc.id}"/></c:url>
                    <c:url value="/cong-viec/giao" var="uGiao"><c:param name="doc" value="${doc.id}"/></c:url>
                    <tr><th scope="row"><a class="strong" href="<c:out value='${u}'/>"><c:out value="${doc.title}"/></a><span class="sub"><c:out value="${doc.no}"/></span></th>
                        <td data-l="Nơi gửi"><c:out value="${doc.issuer}"/></td>
                        <td data-l="Hạn"><c:choose><c:when test="${empty doc.due}">Không ghi hạn</c:when><c:otherwise><span class="${doc.due lt today ? 'do' : ''}"><c:out value="${ui:d(doc.due)}"/></span></c:otherwise></c:choose></td>
                        <td><a class="btn btn-p btn-sm" href="<c:out value='${uGiao}'/>">Giao việc</a></td></tr>
                </c:forEach></tbody>
            </table>
        </section>
        </c:if>
    </div>
    <div class="ben">
        <section aria-labelledby="lich-h"><%@ include file="parts/lich-hom-nay.jspf" %></section>
        <c:if test="${b.openTotal gt 0}">
        <section aria-labelledby="mo-h">
            <h2 id="mo-h">${b.openTotal} việc đang mở, theo hạn</h2>
            <ul class="theo-han"><c:forEach var="d" items="${b.dueDays}">
                <li class="${d.key}"><span><c:out value="${d.longLabel}"/></span>
                    <span class="hinh"><c:forEach var="sq" items="${d.squares}"><t:glyph st="${sq.st}" late="${sq.tone eq 'late'}"/></c:forEach></span>
                    <b>${d.count}<span class="sr-only"> việc</span></b></li>
            </c:forEach></ul>
            <ul class="chu-thich"><li><t:glyph st="todo"/>Chưa thực hiện</li><li><t:glyph st="doing"/>Đang thực hiện</li><li><t:glyph st="review"/>Chờ duyệt</li></ul>
            <c:if test="${not empty b.dueNote}"><p class="ghi"><c:out value="${b.dueNote}"/></p></c:if>
        </section>
        </c:if>
    </div>
</div>
<%@ include file="parts/footer.jspf" %>
