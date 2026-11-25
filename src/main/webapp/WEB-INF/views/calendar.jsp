<%@ include file="parts/header.jspf" %>
<div class="phead">
    <div class="phead-t"><h1>Lịch công tác</h1><p class="psub">Lịch bạn chủ trì, tạo hoặc được mời tham dự. Giờ kết thúc phải sau giờ bắt đầu.</p></div>
    <div class="actions"><a class="btn btn-p" href="#tao-lich"><svg class="ic"><use href="#i-plus"/></svg>Tạo lịch</a></div>
</div>

<section aria-labelledby="week-h">
    <div class="sec-t">
        <h2 id="week-h" class="card-h-plain"><c:out value="${week.title}"/> · <c:out value="${week.total}"/> lịch</h2>
        <div class="actions">
            <c:url value="/lich" var="prevUrl"><c:param name="tuan" value="${week.prev}"/></c:url>
            <c:url value="/lich" var="nextUrl"><c:param name="tuan" value="${week.next}"/></c:url>
            <a class="btn btn-sm" href="<c:out value='${prevUrl}'/>" aria-label="Tuần trước"><svg class="ic"><use href="#i-left"/></svg></a>
            <c:if test="${not week.current}"><a class="btn btn-sm" href="<c:url value='/lich'/>">Tuần này</a></c:if>
            <a class="btn btn-sm" href="<c:out value='${nextUrl}'/>" aria-label="Tuần sau"><svg class="ic"><use href="#i-right"/></svg></a>
        </div>
    </div>
    <div class="week">
        <c:forEach var="day" items="${week.days}">
            <div class="day ${day.today ? 'today' : ''} ${day.weekend ? 'weekend' : ''}">
                <div class="day-h"><b><c:out value="${day.weekday}"/></b><span><c:out value="${day.label}"/><c:if test="${day.today}"> · Hôm nay</c:if></span></div>
                <div class="day-b">
                    <c:forEach var="ev" items="${day.events}">
                        <c:url value="/lich/chi-tiet" var="evUrl"><c:param name="id" value="${ev.id}"/></c:url>
                        <a class="ev ${ev.status} ${ev.mine eq 'declined' ? 'declined' : ''}" href="<c:out value='${evUrl}'/>">
                            <span class="m mono"><c:out value="${ev.time}"/></span>
                            <span class="t"><c:out value="${ev.title}"/></span>
                            <span class="m"><c:out value="${ev.place}"/><c:if test="${ev.status eq 'cancelled'}"> · Đã hủy</c:if><c:if test="${ev.status eq 'changed'}"> · Đã điều chỉnh</c:if></span>
                        </a>
                    </c:forEach>
                </div>
            </div>
        </c:forEach>
    </div>
</section>

<div class="grid-2">
<section class="card" id="tao-lich">
    <div class="card-h"><h2>Tạo lịch công tác</h2></div>
    <form class="card-b form" method="post" action="<c:url value='/thao-tac'/>">
        <%@ include file="parts/command.jspf" %><input type="hidden" name="action" value="createEvent">
        <%@ include file="parts/event-fields.jspf" %>
        <div class="form-foot"><button class="btn btn-p" type="submit">Tạo lịch</button></div>
    </form>
</section>
<section class="card">
    <div class="card-h"><h2>Sắp diễn ra</h2></div>
    <c:if test="${empty upcoming}"><p class="empty">Không có lịch sắp tới.</p></c:if>
    <ul class="rows">
        <c:forEach var="ev" items="${upcoming}">
            <c:url value="/lich/chi-tiet" var="evUrl"><c:param name="id" value="${ev.id}"/></c:url>
            <li class="row"><div class="row-t"><a href="<c:out value='${evUrl}'/>"><c:out value="${ev.title}"/></a>
                <span class="row-m"><svg class="ic ic-sm"><use href="#i-clock"/></svg><c:out value="${ui:dt(ev.start)}"/> · <c:out value="${ev.place}"/></span></div>
                <span class="stp ${ev.status eq 'cancelled' ? 'st-bad' : (ev.status eq 'changed' ? 'st-review' : 'st-info')}"><c:out value="${eventStatuses[ev.status]}" default="Đã lên lịch"/></span></li>
        </c:forEach>
    </ul>
</section>
</div>
<%@ include file="parts/footer.jspf" %>
