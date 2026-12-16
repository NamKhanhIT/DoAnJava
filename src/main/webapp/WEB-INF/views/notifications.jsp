<%@ include file="parts/header.jspf" %>
<div class="phead">
    <div class="phead-t"><h1>Thông báo</h1><p class="psub"><c:out value="${unread}"/> thông báo chưa đọc. Nhắc việc, giao việc, yêu cầu duyệt và lời mời họp đều hiện ở đây.</p></div>
    <c:if test="${unread gt 0}">
        <form method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
        <input type="hidden" name="back" value="<c:out value='${listing.currentUrl()}'/>">
        <input type="hidden" name="action" value="markAllRead">
        <button type="submit" class="btn"><svg class="ic"><use href="#i-check"/></svg>Đánh dấu tất cả đã đọc</button></form>
    </c:if>
</div>
<section class="card list-card">
    <t:listFilter model="${listing}" placeholder="Tìm trong tiêu đề và nội dung thông báo" minimum="0"/>
    <c:if test="${listing.total() eq 0}"><p class="empty"><c:choose>
        <c:when test="${not empty listing.query()}">Không có thông báo phù hợp. Hãy thử từ khóa khác hoặc đặt lại bộ lọc.</c:when>
        <c:when test="${listing.filter() eq 'chua-doc'}">Bạn đã đọc tất cả thông báo.</c:when>
        <c:otherwise>Chưa có thông báo trong danh sách này.</c:otherwise>
    </c:choose></p></c:if>
    <ul class="notes">
    <c:forEach var="item" items="${listing.items()}">
        <li class="note ${item.read ? '' : 'unread'}">
            <span class="note-i" aria-hidden="true"><svg class="ic"><use href="#${item.type eq 'invite' ? 'i-cal' : (item.type eq 'review' ? 'i-check' : ((item.type eq 'due' or item.type eq 'taskReminder') ? 'i-clock' : (item.type eq 'return' ? 'i-return' : (item.type eq 'doc' ? 'i-doc' : (item.type eq 'assign' ? 'i-tasks' : 'i-bell')))))}"/></svg></span>
            <div class="row-t">
                <span class="note-t"><c:if test="${not item.read}"><span class="sr-only">Chưa đọc: </span></c:if><c:out value="${item.title}"/></span>
                <c:if test="${not empty item.body}"><span class="note-b"><c:out value="${item.body}"/></span></c:if>
                <span class="row-m"><span><c:out value="${ui:dt(item.at)}"/></span>
                <c:choose>
                    <c:when test="${item.target.kind eq 'task'}"><c:url value="/cong-viec/chi-tiet" var="target"><c:param name="id" value="${item.target.id}"/></c:url><a href="<c:out value='${target}'/>">Mở công việc</a></c:when>
                    <c:when test="${item.target.kind eq 'event'}"><c:url value="/lich/chi-tiet" var="target"><c:param name="id" value="${item.target.id}"/></c:url><a href="<c:out value='${target}'/>">Mở lịch</a></c:when>
                    <c:when test="${item.target.kind eq 'document' or item.target.kind eq 'doc'}"><c:url value="/van-ban/chi-tiet" var="target"><c:param name="id" value="${item.target.id}"/></c:url><a href="<c:out value='${target}'/>">Mở văn bản</a></c:when>
                    <c:when test="${item.target.kind eq 'access'}"><a href="<c:url value='/uy-quyen'/>">Mở ủy quyền</a></c:when>
                    <c:when test="${item.target.kind eq 'support'}"><a href="<c:url value='/cai-dat#ho-tro'/>">Mở yêu cầu hỗ trợ</a></c:when>
                </c:choose></span>
            </div>
            <c:if test="${not item.read}">
                <form method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
        <input type="hidden" name="back" value="<c:out value='${listing.currentUrl()}'/>">
        <input type="hidden" name="action" value="markRead"><input type="hidden" name="id" value="<c:out value='${item.id}'/>">
                <button class="btn btn-sm btn-g" type="submit">Đã đọc</button></form>
            </c:if>
        </li>
    </c:forEach>
    </ul>
    <t:pager model="${listing}"/>
</section>
<%@ include file="parts/footer.jspf" %>
