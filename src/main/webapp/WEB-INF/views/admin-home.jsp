<%@ include file="parts/header.jspf" %>
<%-- Tổng quan quản trị: việc cần làm, tình hình các xã, thao tác gần đây --%>
<div class="phead"><div class="phead-t"><h1>Tổng quan</h1>
  <p class="psub">${openCount gt 0 ? 'Có '.concat(openCount).concat(' phiếu đang chờ bạn xử lý.') : 'Không có phiếu nào đang chờ bạn.'}</p></div></div>
<div class="qt-cot">
<div class="qt-chinh col">
<section class="card list-card" aria-labelledby="vl-h">
  <div class="card-h"><h2 id="vl-h">Việc cần làm</h2></div>
  <c:if test="${openCount eq 0 and empty noLeader and empty endingGrants}"><p class="empty">Hôm nay chưa có việc gì.</p></c:if>
  <ul class="ds-phieu">
  <c:forEach var="tk" items="${openTickets}"><%@ include file="parts/dong-phieu.jspf" %></c:forEach>
  <c:forEach var="x" items="${noLeader}"><c:url var="mo" value="/quan-tri/xa"><c:param name="id" value="${x.id}"/></c:url>
    <li><a href="<c:out value='${mo}'/>"><b><c:out value="${x.display}"/> chưa có tài khoản lãnh đạo</b><span class="meta">Tạo tài khoản thì xã mới bắt đầu dùng được</span></a></li></c:forEach>
  <c:forEach var="g" items="${endingGrants}">
    <li><a href="<c:url value='${quyen.contains("qtCapQuyen") ? "/quan-tri/cap-quyen" : "/ho-so?muc=quyen"}'/>"><b>Quyền "<c:out value="${g.title}"/>" sắp hết hạn</b><span class="meta">Của <c:out value="${adminNames[g.to]}"/>, đến hết <c:out value="${ui:d(g.end)}"/></span></a></li></c:forEach>
  </ul>
</section>
<c:if test="${quyen.contains('qtDonVi')}">
<section class="card" aria-labelledby="xa-h">
  <div class="card-h"><h2 id="xa-h">Tình hình các xã</h2><a href="<c:url value='/quan-tri/xa'/>">Quản lý đơn vị</a></div>
  <%@ include file="parts/bang-xa.jspf" %>
</section></c:if>
</div>
<section class="card qt-phu" aria-labelledby="gd-h">
  <div class="qt-dau"><h2 id="gd-h">Gần đây</h2><a class="link" href="<c:url value='/quan-tri/nhat-ky'/>">Xem nhật ký</a></div>
  <c:if test="${empty logs}"><p class="qt-trong">Chưa có thao tác nào.</p></c:if>
  <ul class="qt-gan"><c:forEach var="l" items="${logs}">
    <li><c:out value="${l.action}"/><c:if test="${not empty l.object}">: <c:out value="${l.object}"/></c:if><small><c:out value="${l.actor}"/>, <c:out value="${ui:dt(l.at)}"/></small></li></c:forEach></ul>
</section>
</div>
<%@ include file="parts/footer.jspf" %>
