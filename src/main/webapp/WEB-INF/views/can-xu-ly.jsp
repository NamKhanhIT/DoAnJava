<%@ include file="parts/header.jspf" %>
<%-- Bản tối giản để có trang chạy được; giao diện viết sau. Dữ liệu lấy từ Dashboard.build. --%>
<div class="phead"><div class="phead-t"><h1>Việc cần xử lý</h1><p class="psub"><c:out value="${board.todayLabel}"/></p></div></div>
<section class="card"><div class="card-h"><h2>Kết quả chờ bạn duyệt</h2></div>
    <ul class="rows"><c:forEach var="row" items="${board.review}">
        <c:url value="/cho-duyet" var="link"><c:param name="id" value="${row.id}"/></c:url>
        <li class="row"><a href="<c:out value='${link}'/>"><c:out value="${row.title}"/></a> <c:out value="${row.dueText}"/></li>
    </c:forEach></ul></section>
<section class="card"><div class="card-h"><h2>Việc đã trễ hạn</h2></div>
    <ul class="rows"><c:forEach var="row" items="${board.lateTasks}">
        <c:url value="/cong-viec/chi-tiet" var="link"><c:param name="id" value="${row.id}"/></c:url>
        <li class="row"><a href="<c:out value='${link}'/>"><c:out value="${row.title}"/></a> <c:out value="${row.dueLabel}"/></li>
    </c:forEach></ul></section>
<section class="card"><div class="card-h"><h2>Văn bản đến chưa giao</h2></div>
    <ul class="rows"><c:forEach var="doc" items="${board.unassignedDocs}">
        <c:url value="/cong-viec/giao" var="link"><c:param name="doc" value="${doc.id}"/></c:url>
        <li class="row"><a href="<c:out value='${link}'/>"><c:out value="${doc.title}"/></a> <c:out value="${ui:d(doc.due)}"/></li>
    </c:forEach></ul></section>
<%@ include file="parts/footer.jspf" %>
