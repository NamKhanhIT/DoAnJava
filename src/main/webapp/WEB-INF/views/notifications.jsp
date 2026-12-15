<%@ include file="parts/header.jspf" %>
<c:set var="unreadFilter" value="${param.loc eq 'chua-doc'}"/>
<div class="phead">
    <div class="phead-t"><h1>Thông báo</h1><p class="psub"><c:out value="${unread}"/> thông báo chưa đọc. Nhắc việc, giao việc, yêu cầu duyệt và lời mời họp đều hiện ở đây.</p></div>
    <c:if test="${unread gt 0}">
        <form method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
        <c:if test="${unreadFilter}"><input type="hidden" name="back" value="/thong-bao?loc=chua-doc"></c:if>
        <input type="hidden" name="action" value="markAllRead">
        <button type="submit" class="btn"><svg class="ic"><use href="#i-check"/></svg>Đánh dấu tất cả đã đọc</button></form>
    </c:if>
</div>
<c:url var="unreadUrl" value="/thong-bao"><c:param name="loc" value="chua-doc"/></c:url>
<section class="card">
    <nav class="card-h" aria-label="Lọc thông báo">
        <a class="btn btn-sm ${unreadFilter ? '' : 'btn-p'}" aria-current="${not unreadFilter}" href="<c:url value='/thong-bao'/>">Tất cả (${fn:length(notes)})</a>
        <a class="btn btn-sm ${unreadFilter ? 'btn-p' : ''}" aria-current="${unreadFilter}" href="<c:out value='${unreadUrl}'/>">Chưa đọc (${unread})</a>
    </nav>
    <c:if test="${unreadFilter and not empty notes and unread eq 0}"><p class="empty">Bạn đã đọc tất cả thông báo.</p></c:if>
    <c:if test="${empty notes}"><p class="empty"><svg class="ic"><use href="#i-bell"/></svg>Chưa có thông báo trong phạm vi của bạn.</p></c:if>
    <ul class="notes">
    <c:forEach var="item" items="${notes}">
        <c:if test="${not unreadFilter or not item.read}">
        <li class="note ${item.read ? '' : 'unread'}">
            <span class="note-i" aria-hidden="true"><svg class="ic"><use href="#${item.type eq 'invite' ? 'i-cal' : (item.type eq 'review' ? 'i-check' : (item.type eq 'due' ? 'i-clock' : (item.type eq 'return' ? 'i-return' : (item.type eq 'doc' ? 'i-doc' : (item.type eq 'assign' ? 'i-tasks' : 'i-bell')))))}"/></svg></span>
            <div class="row-t">
                <span class="note-t"><c:if test="${not item.read}"><span class="sr-only">Chưa đọc: </span></c:if><c:out value="${item.title}"/></span>
                <c:if test="${not empty item.body}"><span class="note-b"><c:out value="${item.body}"/></span></c:if>
                <span class="row-m"><span><c:out value="${ui:dt(item.at)}"/></span>
                <c:choose>
                    <c:when test="${item.target.kind eq 'task'}"><c:url value="/cong-viec/chi-tiet" var="target"><c:param name="id" value="${item.target.id}"/></c:url><a href="<c:out value='${target}'/>">Mở công việc</a></c:when>
                    <c:when test="${item.target.kind eq 'event'}"><c:url value="/lich/chi-tiet" var="target"><c:param name="id" value="${item.target.id}"/></c:url><a href="<c:out value='${target}'/>">Mở lịch</a></c:when>
                    <c:when test="${item.target.kind eq 'document' or item.target.kind eq 'doc'}"><c:url value="/van-ban/chi-tiet" var="target"><c:param name="id" value="${item.target.id}"/></c:url><a href="<c:out value='${target}'/>">Mở văn bản</a></c:when>
                </c:choose></span>
            </div>
            <c:if test="${not item.read}">
                <form method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
        <c:if test="${unreadFilter}"><input type="hidden" name="back" value="/thong-bao?loc=chua-doc"></c:if>
        <input type="hidden" name="action" value="markRead"><input type="hidden" name="id" value="<c:out value='${item.id}'/>">
                <button class="btn btn-sm btn-g" type="submit">Đã đọc</button></form>
            </c:if>
        </li>
        </c:if>
    </c:forEach>
    </ul>
</section>
<%@ include file="parts/footer.jspf" %>
