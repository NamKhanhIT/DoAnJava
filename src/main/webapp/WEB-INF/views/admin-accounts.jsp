<%@ include file="parts/header.jspf" %>
<%-- Tài khoản của mọi đơn vị --%>
<div class="phead"><div class="phead-t"><h1>Tài khoản</h1>
  <p class="psub">Tạo lại liên kết kích hoạt, khóa hoặc đăng xuất tài khoản khi xã nhờ. Mật khẩu của người dùng không ai xem được.</p></div></div>
<div class="qt-cot">
<section class="card list-card qt-chinh" aria-label="Danh sách tài khoản">
  <t:listFilter model="${listing}" placeholder="Tìm theo tên, email, đơn vị" minimum="0"/>
  <c:if test="${listing.total() eq 0}"><p class="empty">Không có tài khoản nào khớp.</p></c:if>
  <c:if test="${listing.total() gt 0}">
  <div class="tbl-wrap"><table class="tbl stk qt-bang qt-tk">
    <caption class="sr-only">Danh sách tài khoản</caption>
    <thead><tr><th scope="col">Người dùng</th><th scope="col">Đơn vị</th><th scope="col">Trạng thái</th><th scope="col">Đăng nhập gần nhất</th><th scope="col"><span class="sr-only">Thao tác</span></th></tr></thead>
    <tbody><c:forEach var="u" items="${listing.items()}"><tr>
      <th scope="row"><span class="ten"><c:out value="${u.name}"/></span><span class="sub"><c:out value="${u.email}"/></span></th>
      <td><c:out value="${u.unit}"/><span class="sub"><c:out value="${u.title}"/></span></td>
      <td class="${u.status eq 'suspended' ? 'do' : ''}"><c:out value="${u.statusLabel}"/></td>
      <td data-l="Đăng nhập gần nhất"><c:out value="${empty u.last ? 'Chưa có' : ui:dt(u.last)}"/><c:if test="${u.sessions gt 0}"><span class="sub">Đang mở ${u.sessions} thiết bị</span></c:if></td>
      <td class="ta-r"><c:if test="${u.mayTouch}">
        <form class="qt-nut" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
          <input type="hidden" name="id" value="<c:out value='${u.id}'/>"><input type="hidden" name="back" value="<c:out value='${listing.currentUrl()}'/>">
          <c:choose>
          <c:when test="${u.status eq 'invited'}"><button class="btn btn-sm" name="action" value="reinviteUser">Tạo lại liên kết</button></c:when>
          <c:when test="${u.lockedByAdmin}"><button class="btn btn-sm" name="action" value="unlockUser">Mở khóa</button></c:when>
          <c:when test="${u.status eq 'active'}">
            <c:if test="${u.sessions gt 0}"><button class="btn btn-sm" name="action" value="logoutUser" data-confirm="Đăng xuất <c:out value='${u.name}'/> khỏi mọi thiết bị?">Đăng xuất</button></c:if>
            <button class="btn btn-sm btn-do" name="action" value="lockUser" data-confirm="Khóa tài khoản của <c:out value='${u.name}'/>? Người này bị đăng xuất ngay và không đăng nhập lại được.">Khóa</button></c:when>
          </c:choose></form></c:if></td>
    </tr></c:forEach></tbody>
  </table></div></c:if>
  <t:pager model="${listing}"/>
</section>
<section class="card qt-phu" aria-labelledby="tq-h">
  <h2 id="tq-h">Thêm quản trị viên</h2>
  <form class="form" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
    <input type="hidden" name="action" value="inviteAdmin">
    <div class="fld"><label for="tq-n">Họ và tên</label><input id="tq-n" name="name" required maxlength="200" autocomplete="off"></div>
    <div class="fld"><label for="tq-e">Email</label><input id="tq-e" name="email" type="email" required maxlength="200" autocomplete="off"></div>
    <div class="fld"><label for="tq-t">Công việc phụ trách</label><input id="tq-t" name="title" maxlength="200" autocomplete="off" placeholder="Cán bộ hỗ trợ"></div>
    <button class="btn btn-p" type="submit">Thêm quản trị viên</button>
    <p class="hint">Người mới chưa có quyền nào. Họ kích hoạt xong thì vào Cấp quyền để giao phần việc.</p>
  </form>
</section>
</div>
<%@ include file="parts/footer.jspf" %>
