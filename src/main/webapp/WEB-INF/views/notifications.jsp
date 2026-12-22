<%@ include file="parts/header.jspf" %>
<div class="phead">
    <div class="phead-t"><h1>Thông báo</h1><p class="psub">${unread gt 0 ? 'Còn '.concat(unread).concat(' thông báo chưa đọc.') : 'Bạn đã đọc hết thông báo.'}</p></div>
    <c:if test="${unread gt 0}">
        <form method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
        <input type="hidden" name="back" value="<c:out value='${listing.currentUrl()}'/>">
        <input type="hidden" name="action" value="markAllRead">
        <button type="submit" class="btn"><svg class="ic"><use href="#i-check"/></svg>Đánh dấu tất cả đã đọc</button></form>
    </c:if>
</div>
<section class="card list-card">
    <t:listFilter model="${listing}" placeholder="Tìm trong thông báo" minimum="0"/>
    <c:if test="${listing.total() eq 0}"><p class="empty"><c:choose>
        <c:when test="${not empty listing.query()}">Không có thông báo phù hợp. Hãy thử từ khác.</c:when>
        <c:when test="${listing.filter() eq 'chua-doc'}">Bạn đã đọc tất cả thông báo.</c:when>
        <c:otherwise>Chưa có thông báo trong danh sách này.</c:otherwise>
    </c:choose></p></c:if>
    <ul class="notes">
    <c:forEach var="item" items="${listing.items()}">
        <%-- Trang mở ra khi bấm vào tiêu đề thông báo. --%>
        <c:set var="kind" value="${item.target.kind}"/>
        <c:set var="path" value="${kind eq 'task' ? '/cong-viec/chi-tiet' : (kind eq 'event' ? '/lich/chi-tiet' : ((kind eq 'document' or kind eq 'doc') ? '/van-ban/chi-tiet' : (kind eq 'access' ? '/uy-quyen' : (kind eq 'support' ? '/cai-dat#ho-tro' : ''))))}"/>
        <c:if test="${not empty path}"><c:url value="${path}" var="target"><c:if test="${fn:endsWith(path, '/chi-tiet')}"><c:param name="id" value="${item.target.id}"/></c:if></c:url></c:if>
        <li class="note${item.read ? '' : ' unread'}">
            <svg class="ic" aria-hidden="true"><use href="#${item.type eq 'invite' ? 'i-cal' : (item.type eq 'review' ? 'i-check' : ((item.type eq 'due' or item.type eq 'taskReminder') ? 'i-clock' : (item.type eq 'return' ? 'i-return' : (item.type eq 'doc' ? 'i-doc' : (item.type eq 'assign' ? 'i-tasks' : 'i-bell')))))}"/></svg>
            <div class="row-t">
                <span class="ten"><c:if test="${not item.read}"><span class="unseen-dot"></span><span class="sr-only">Chưa đọc: </span></c:if><c:choose><c:when test="${not empty path}"><a href="<c:out value='${target}'/>"><c:out value="${item.title}"/></a></c:when><c:otherwise><c:out value="${item.title}"/></c:otherwise></c:choose></span>
                <c:if test="${not empty item.body}"><span class="than"><c:out value="${item.body}"/></span></c:if>
                <small><c:out value="${ui:dt(item.at)}"/></small>
            </div>
            <c:if test="${not item.read}">
                <form method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
                <input type="hidden" name="back" value="<c:out value='${listing.currentUrl()}'/>">
                <input type="hidden" name="action" value="markRead"><input type="hidden" name="id" value="<c:out value='${item.id}'/>">
                <button class="btn btn-sm" type="submit">Đã đọc</button></form>
            </c:if>
        </li>
    </c:forEach>
    </ul>
    <t:pager model="${listing}"/>
</section>
<%@ include file="parts/footer.jspf" %>
