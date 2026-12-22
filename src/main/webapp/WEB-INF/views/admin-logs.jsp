<%@ include file="parts/header.jspf" %>
<%-- Nhật ký khu quản trị --%>
<div class="phead"><div class="phead-t"><h1>Nhật ký</h1>
  <p class="psub">${quyen.contains('qtNhatKy') ? 'Thao tác của mọi quản trị viên, mới nhất ở trên.' : 'Thao tác của bạn, mới nhất ở trên.'}</p></div></div>
<section class="card list-card" aria-label="Nhật ký thao tác">
  <t:listFilter model="${listing}" placeholder="Tìm theo người, thao tác, đối tượng" minimum="0"/>
  <c:choose><c:when test="${empty listing.items()}"><p class="empty">Không có thao tác nào.</p></c:when><c:otherwise>
  <div class="tbl-wrap"><table class="tbl stk qt-nhat-ky">
    <caption class="sr-only">Nhật ký thao tác</caption>
    <thead><tr><th scope="col">Thời gian</th><th scope="col">Người làm</th><th scope="col">Thao tác</th><th scope="col">Đối tượng</th></tr></thead>
    <tbody><c:forEach var="l" items="${listing.items()}">
      <tr><td><c:out value="${ui:dt(l.at)}"/></td><td><c:out value="${l.actor}"/></td><th scope="row"><c:out value="${l.action}"/></th><td><c:out value="${l.object}"/></td></tr>
    </c:forEach></tbody>
  </table></div>
  <t:pager model="${listing}"/>
  </c:otherwise></c:choose>
</section>
<%@ include file="parts/footer.jspf" %>
