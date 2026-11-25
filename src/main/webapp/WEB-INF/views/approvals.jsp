<%@ include file="parts/header.jspf" %>
<div class="phead">
    <div class="phead-t"><h1>Chờ tôi duyệt</h1>
        <p class="psub">Kết quả cán bộ đã nộp và đang chờ bạn duyệt hoặc trả bổ sung. Duyệt nhanh tại đây, hoặc mở việc để xem checklist và tệp đính kèm.</p></div>
</div>

<div class="stats">
    <div class="stat warn"><span class="stat-v"><c:out value="${fn:length(reviewTasks)}"/></span><span class="stat-l">kết quả chờ bạn duyệt</span></div>
    <div class="stat"><span class="stat-v"><c:out value="${fn:length(returned)}"/></span><span class="stat-l">việc bạn đã trả, đang bổ sung</span></div>
    <div class="stat"><span class="stat-v"><c:out value="${fn:length(myWaiting)}"/></span><span class="stat-l">kết quả của bạn đang chờ người khác</span></div>
</div>

<section class="card" aria-labelledby="rv-h">
    <div class="card-h"><h2 id="rv-h">Cần bạn quyết định</h2><span class="meta">Hạn sớm nhất ở trên</span></div>
    <c:if test="${empty reviewTasks}"><p class="empty"><svg class="ic"><use href="#i-check"/></svg>Không có kết quả nào chờ bạn duyệt.</p></c:if>
    <ul class="rows">
    <c:forEach var="row" items="${reviewTasks}">
        <c:url value="/cong-viec/chi-tiet" var="taskUrl"><c:param name="id" value="${row.id}"/></c:url>
        <li class="row rv-row">
            <div class="row-t"><a href="<c:out value='${taskUrl}'/>"><c:out value="${row.title}"/></a>
                <span class="row-m"><span class="code"><c:out value="${row.code}"/></span><t:pri pr="${row.pr}"/><t:av uid="${row.owner}" name="${true}"/>
                    <span>Checklist <c:out value="${row.clDone}"/>/<c:out value="${row.clTotal}"/></span><t:due row="${row}"/></span></div>
            <div class="row-a">
                <form method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
                    <input type="hidden" name="action" value="approve"><input type="hidden" name="id" value="<c:out value='${row.id}'/>">
                    <input type="hidden" name="back" value="/cho-duyet"><input type="hidden" name="comment" value="">
                    <button class="btn btn-sm btn-p" type="submit" data-confirm="Duyệt hoàn thành việc này?">Duyệt</button></form>
                <a class="btn btn-sm" href="<c:out value='${taskUrl}'/>#duyet">Trả bổ sung</a>
            </div>
        </li>
    </c:forEach>
    </ul>
</section>

<div class="grid-2">
<section class="card" aria-labelledby="rt-h">
    <div class="card-h"><h2 id="rt-h">Bạn đã trả lại, đang chờ nộp lại</h2></div>
    <c:if test="${empty returned}"><p class="empty">Không có việc nào đang bổ sung theo yêu cầu của bạn.</p></c:if>
    <ul class="rows"><c:forEach var="row" items="${returned}">
        <c:url value="/cong-viec/chi-tiet" var="taskUrl"><c:param name="id" value="${row.id}"/></c:url>
        <li class="row"><div class="row-t"><a href="<c:out value='${taskUrl}'/>"><c:out value="${row.title}"/></a>
            <span class="row-m"><t:av uid="${row.owner}" name="${true}"/><span>Lý do: <c:out value="${row.returned.reason}"/></span></span></div>
            <t:status st="${row.st}"/></li>
    </c:forEach></ul>
</section>
<section class="card" aria-labelledby="mw-h">
    <div class="card-h"><h2 id="mw-h">Kết quả của bạn đang chờ duyệt</h2></div>
    <c:if test="${empty myWaiting}"><p class="empty">Bạn không có kết quả nào đang chờ duyệt.</p></c:if>
    <ul class="rows"><c:forEach var="row" items="${myWaiting}">
        <c:url value="/cong-viec/chi-tiet" var="taskUrl"><c:param name="id" value="${row.id}"/></c:url>
        <li class="row"><div class="row-t"><a href="<c:out value='${taskUrl}'/>"><c:out value="${row.title}"/></a>
            <span class="row-m"><span>Người duyệt</span><t:av uid="${empty row.approver ? row.assigner : row.approver}" name="${true}"/></span></div>
            <t:due row="${row}"/></li>
    </c:forEach></ul>
</section>
</div>
<%@ include file="parts/footer.jspf" %>
