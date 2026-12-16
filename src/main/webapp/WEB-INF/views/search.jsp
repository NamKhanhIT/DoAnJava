<%@ include file="parts/header.jspf" %>
<div class="phead">
    <div class="phead-t"><h1>Tìm kiếm</h1>
        <p class="psub"><c:choose><c:when test="${fn:length(query) lt 2}">Nhập ít nhất 2 ký tự để tìm trong công việc, văn bản, lịch công tác và cán bộ.</c:when>
            <c:otherwise>Kết quả cho “<c:out value="${query}"/>” trong phạm vi bạn được xem: <c:out value="${fn:length(foundTasks) + fn:length(foundDocs) + fn:length(foundEvents) + fn:length(foundUsers)}"/> mục.</c:otherwise></c:choose></p></div>
</div>
<c:if test="${fn:length(query) ge 2}">
<div class="grid-eq">
    <section class="card">
        <div class="card-h"><h2>Công việc</h2><span class="sb-cnt"><c:out value="${fn:length(foundTasks)}"/></span></div>
        <c:if test="${empty foundTasks}"><p class="empty">Không có công việc phù hợp.</p></c:if>
        <ul class="rows"><c:forEach var="row" items="${foundTasks}">
            <c:url value="/cong-viec/chi-tiet" var="u"><c:param name="id" value="${row.id}"/></c:url>
            <li class="row"><div class="row-t"><a href="<c:out value='${u}'/>"><c:out value="${row.title}"/></a><span class="row-m"><span class="code"><c:out value="${row.code}"/></span><t:due row="${row}"/></span></div><t:status st="${row.st}"/></li>
        </c:forEach></ul>
    </section>
    <section class="card">
        <div class="card-h"><h2>Văn bản</h2><span class="sb-cnt"><c:out value="${fn:length(foundDocs)}"/></span></div>
        <c:if test="${empty foundDocs}"><p class="empty">Không có văn bản phù hợp.</p></c:if>
        <ul class="rows"><c:forEach var="doc" items="${foundDocs}">
            <c:url value="/van-ban/chi-tiet" var="u"><c:param name="id" value="${doc.id}"/></c:url>
            <li class="row"><div class="row-t"><a href="<c:out value='${u}'/>"><c:out value="${doc.title}"/></a><span class="row-m"><span class="code"><c:out value="${doc.no}"/></span><c:out value="${ui:d(doc.date)}"/></span></div>
                <span class="tag ${doc.dir eq 'in' ? '' : 'tag-acc'}"><c:out value="${doc.dir eq 'in' ? 'Đến' : 'Đi'}"/></span></li>
        </c:forEach></ul>
    </section>
    <section class="card">
        <div class="card-h"><h2>Lịch công tác</h2><span class="sb-cnt"><c:out value="${fn:length(foundEvents)}"/></span></div>
        <c:if test="${empty foundEvents}"><p class="empty">Không có lịch phù hợp.</p></c:if>
        <ul class="rows"><c:forEach var="ev" items="${foundEvents}">
            <c:url value="/lich/chi-tiet" var="u"><c:param name="id" value="${ev.id}"/></c:url>
            <li class="row"><div class="row-t"><a href="<c:out value='${u}'/>"><c:out value="${ev.title}"/></a><span class="row-m"><c:out value="${ui:dt(ev.start)}"/><c:if test="${not empty ev.place}"> · <c:out value="${ev.place}"/></c:if></span></div></li>
        </c:forEach></ul>
    </section>
    <section class="card">
        <div class="card-h"><h2>Cán bộ</h2><span class="sb-cnt"><c:out value="${fn:length(foundUsers)}"/></span></div>
        <c:if test="${empty foundUsers}"><p class="empty">Không có cán bộ phù hợp.</p></c:if>
        <ul class="rows"><c:forEach var="person" items="${foundUsers}">
            <li class="row"><div class="row-t"><a href="<c:url value='/can-bo'/>"><t:av uid="${person.id}" name="${true}"/></a>
                <span class="row-m"><c:out value="${person.title}"/> · <c:out value="${departments[person.dept]}"/></span></div>
                <span class="stp ${person.status eq 'active' ? 'st-done' : (person.status eq 'invited' ? 'st-review' : 'st-bad')}"><c:out value="${person.status eq 'active' ? 'Đang làm' : (person.status eq 'invited' ? 'Chờ kích hoạt' : (person.status eq 'cancelled' ? 'Đã hủy lời mời' : 'Tạm ngưng'))}"/></span></li>
        </c:forEach></ul>
    </section>
</div>
</c:if>
<%@ include file="parts/footer.jspf" %>
