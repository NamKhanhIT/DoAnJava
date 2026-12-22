<%@ include file="parts/header.jspf" %>
<%-- Bốn nhóm: duyet (việc chờ duyệt), van-ban, tra, toi. Không còn việc chờ mà có văn bản đi chờ thì mở nhóm văn bản. --%>
<c:set var="nhom" value="${param.nhom eq 'tra' or param.nhom eq 'toi' or param.nhom eq 'van-ban' or param.nhom eq 'duyet' ? param.nhom : (empty reviewTasks and not empty outDocs ? 'van-ban' : 'duyet')}"/>
<h1>Duyệt kết quả</h1>
<nav class="tabs" aria-label="Nhóm kết quả">
    <a class="tab" href="<c:url value='/cho-duyet?nhom=duyet'/>" <c:if test="${nhom eq 'duyet'}">aria-current="page"</c:if>>Chờ tôi duyệt <span class="sb-cnt">${fn:length(reviewTasks)}</span></a>
    <c:if test="${not empty outDocs or nhom eq 'van-ban'}"><a class="tab" href="<c:url value='/cho-duyet?nhom=van-ban'/>" <c:if test="${nhom eq 'van-ban'}">aria-current="page"</c:if>>Văn bản đi chờ duyệt <span class="sb-cnt">${fn:length(outDocs)}</span></a></c:if>
    <a class="tab" href="<c:url value='/cho-duyet?nhom=tra'/>" <c:if test="${nhom eq 'tra'}">aria-current="page"</c:if>>Đã trả, chờ nộp lại <span class="sb-cnt">${fn:length(returned)}</span></a>
    <a class="tab" href="<c:url value='/cho-duyet?nhom=toi'/>" <c:if test="${nhom eq 'toi'}">aria-current="page"</c:if>>Kết quả của tôi <span class="sb-cnt">${fn:length(myWaiting)}</span></a>
</nav>

<c:choose>
<c:when test="${nhom eq 'duyet' and empty selected}">
    <section class="card trong"><h2>Không có kết quả nào chờ bạn duyệt</h2>
        <p class="muted">Khi cán bộ nộp kết quả mới, việc sẽ hiện ở đây.</p>
        <a class="btn" href="<c:url value='/cong-viec'/>">Về danh sách công việc</a></section>
</c:when>
<c:when test="${nhom eq 'duyet'}">
<div class="card duyet">
    <nav class="ds-duyet" aria-label="Kết quả chờ duyệt">
        <c:forEach var="row" items="${reviewTasks}">
            <c:url value="/cho-duyet" var="mo"><c:param name="id" value="${row.id}"/></c:url>
            <a href="<c:out value='${mo}'/>#viec" <c:if test="${row.id eq selected.id}">aria-current="true"</c:if>>
                <b><c:out value="${row.title}"/></b>
                <span><span><c:out value="${people[row.owner]}"/></span><span class="due-${row.dueState}"><c:out value="${row.dueLabel}"/></span></span></a>
        </c:forEach>
    </nav>
    <c:set var="nop" value="${selected.submission}"/>
    <article id="viec" aria-labelledby="ten-viec">
        <c:url value="/cong-viec/chi-tiet" var="chiTiet"><c:param name="id" value="${selected.id}"/></c:url>
        <h2 id="ten-viec"><c:out value="${selected.title}"/></h2>
        <p class="muted"><c:out value="${people[selected.owner]}"/> nộp lần <c:out value="${nop.n}"/> lúc <c:out value="${ui:dt(nop.at)}"/>.
            <c:if test="${not empty selected.due}">Hạn <c:out value="${ui:dt(selected.due)}"/>, <span class="${selected.dueState eq 'late' ? 'do' : ''}"><c:out value="${fn:toLowerCase(selected.dueLabel)}"/></span>.</c:if>
            <a class="link" href="<c:out value='${chiTiet}'/>">Xem chi tiết việc</a></p>
        <c:forEach var="s" items="${selected.subs}"><c:if test="${s.review.result eq 'returned'}"><c:set var="lanTruoc" value="${s.review.reason}"/></c:if></c:forEach>
        <c:if test="${not empty lanTruoc}"><p class="callout"><span><b>Lần trước trả lại vì:</b> <c:out value="${lanTruoc}"/></span></p></c:if>
        <div class="doi-chieu">
            <div><h3>Yêu cầu khi giao</h3><p class="prose"><c:out value="${selected.desc}" default="Không ghi yêu cầu riêng."/></p></div>
            <div><h3>Kết quả cán bộ nộp</h3><p class="prose"><c:out value="${nop.note}" default="Không ghi chú, xem tệp nộp kèm."/></p></div>
        </div>
        <c:forEach var="tep" items="${nop.files}"><%@ include file="parts/tep.jspf" %></c:forEach>

        <form id="form-duyet" method="post" action="<c:url value='/thao-tac'/>">
            <%@ include file="parts/command.jspf" %>
            <input type="hidden" name="id" value="<c:out value='${selected.id}'/>">
            <input type="hidden" name="back" value="/cho-duyet">
            <c:if test="${not empty selected.cl}">
                <div class="dau-muc"><h3>Đầu việc</h3><span class="meta">Đánh dấu mục chưa đạt, nếu có</span></div>
                <ul class="ds-muc">
                    <c:forEach var="item" items="${selected.cl}">
                        <li><c:if test="${item.done}"><svg class="ic xong" role="img" aria-label="Đã xong"><use href="#i-check"/></svg></c:if><span><c:out value="${item.text}"/></span>
                            <label><input type="checkbox" name="items" value="<c:out value='${item.id}'/>">Cần làm lại<span class="sr-only">: <c:out value="${item.text}"/></span></label></li>
                    </c:forEach>
                </ul>
            </c:if>
            <div class="fld"><label for="nhan-xet">Nhận xét (bắt buộc khi trả lại)</label>
                <textarea id="nhan-xet" name="comment" rows="3" maxlength="4000" aria-describedby="loi-duyet"></textarea></div>
            <%-- Duyệt gửi ô comment, trả lại gửi ô reason. Có JavaScript thì duyet-viec.js đổi tên ô nhận xét theo nút bấm. --%>
            <noscript><div class="fld"><label for="ly-do">Lý do trả lại (chỉ điền khi trả lại)</label><textarea id="ly-do" name="reason" rows="2" maxlength="4000"></textarea></div></noscript>
            <p class="do" id="loi-duyet" role="alert"></p>
            <div class="nut-duyet">
                <button class="btn btn-do" type="submit" name="action" value="returnTask"><svg class="ic" aria-hidden="true"><use href="#i-return"/></svg>Trả lại để bổ sung</button>
                <button class="btn btn-p" type="submit" name="action" value="approve" data-confirm="Duyệt hoàn thành việc này?"><svg class="ic" aria-hidden="true"><use href="#i-check"/></svg>Duyệt hoàn thành</button>
            </div>
        </form>
    </article>
</div>
<script src="<c:url value='/assets/duyet-viec.js?v=${v}'/>" defer></script>
</c:when>

<c:when test="${nhom eq 'van-ban'}">
<section class="card">
    <c:if test="${empty outDocs}"><p class="empty">Không có văn bản đi nào chờ bạn duyệt.</p></c:if>
    <ul class="rows"><c:forEach var="doc" items="${outDocs}">
        <c:url value="/van-ban/chi-tiet" var="docUrl"><c:param name="id" value="${doc.id}"/></c:url>
        <li class="row"><div class="row-t"><a href="<c:out value='${docUrl}'/>"><c:out value="${doc.title}"/></a>
                <span class="meta"><c:out value="${doc.type}"/>, <c:out value="${people[doc.author]}"/> trình lúc <c:out value="${ui:dt(doc.updatedAt)}"/></span></div>
            <a class="btn" href="<c:out value='${docUrl}'/>">Xem và duyệt</a></li>
    </c:forEach></ul>
</section>
</c:when>

<c:otherwise>
<c:set var="cuaToi" value="${nhom eq 'toi'}"/>
<section class="card">
    <c:if test="${empty (cuaToi ? myWaiting : returned)}"><p class="empty">${cuaToi ? 'Bạn không có kết quả nào đang chờ duyệt.' : 'Không có việc nào đang bổ sung theo yêu cầu của bạn.'}</p></c:if>
    <ul class="rows"><c:forEach var="row" items="${cuaToi ? myWaiting : returned}">
        <c:url value="/cong-viec/chi-tiet" var="taskUrl"><c:param name="id" value="${row.id}"/></c:url>
        <li class="row"><div class="row-t"><a href="<c:out value='${taskUrl}'/>"><c:out value="${row.title}"/></a>
                <span class="meta"><c:choose>
                    <c:when test="${cuaToi}">Nộp lần <c:out value="${row.submission.n}"/> lúc <c:out value="${ui:dt(row.submission.at)}"/>, chờ <c:out value="${people[empty row.approver ? row.assigner : row.approver]}"/> duyệt</c:when>
                    <c:otherwise><c:out value="${people[row.owner]}"/> đang bổ sung. Lý do trả: <c:out value="${row.returned.reason}"/></c:otherwise></c:choose></span></div>
            <t:due row="${row}"/></li>
    </c:forEach></ul>
</section>
</c:otherwise>
</c:choose>
<%@ include file="parts/footer.jspf" %>
