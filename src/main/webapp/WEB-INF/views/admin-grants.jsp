<%@ include file="parts/header.jspf" %>
<%-- Cấp và thu hồi quyền quản trị --%>
<div class="phead"><div class="phead-t"><h1>Cấp quyền</h1>
  <p class="psub">Quản trị viên chỉ thấy phần việc được cấp quyền. Bạn chỉ cấp được quyền mình đang có.</p></div></div>
<c:forEach var="cu" items="${[false, true]}">
<c:set var="so" value="${0}"/>
<c:forEach var="g" items="${grants}"><c:if test="${(g.state eq 'revoked' or g.state eq 'expired') eq cu}"><c:set var="so" value="${so + 1}"/></c:if></c:forEach>
<c:if test="${so gt 0}">
<section class="card" aria-labelledby="cq-${cu}">
  <div class="card-h"><h2 id="cq-${cu}">${cu ? 'Đã hết hạn hoặc thu hồi' : 'Đang có hiệu lực'}</h2></div>
  <div class="tbl-wrap"><table class="tbl stk uq">
    <thead><tr><th scope="col">Người nhận</th><th scope="col">Quyền</th><th scope="col">Người cấp</th><th scope="col">Thời hạn</th><th scope="col"><span class="sr-only">Thu hồi</span></th></tr></thead>
    <tbody><c:forEach var="g" items="${grants}"><c:if test="${(g.state eq 'revoked' or g.state eq 'expired') eq cu}"><tr>
      <th scope="row"><span class="ten"><c:out value="${people[g.to]}"/></span><span class="sub"><c:out value="${g.title}"/></span></th>
      <td><c:forEach var="p" items="${g.permLabels}" varStatus="st"><c:out value="${p}"/><c:if test="${not st.last}">, </c:if></c:forEach><c:if test="${not empty g.reason}"><span class="sub"><c:out value="${g.reason}"/></span></c:if></td>
      <td data-l="Người cấp"><c:out value="${g.from eq 'platform' ? 'Có sẵn' : people[g.from]}"/></td>
      <td data-l="Thời hạn"><c:out value="${ui:d(g.start)}"/><span class="sub">đến <c:out value="${empty g.end ? 'khi thu hồi' : ui:d(g.end)}"/></span></td>
      <td class="ta-r"><c:choose>
        <c:when test="${g.state eq 'revoked'}">Đã thu hồi<span class="sub"><c:out value="${ui:dt(g.revoked.at)}"/>. <c:out value="${g.revoked.reason}"/></span></c:when>
        <c:when test="${g.state eq 'expired'}">Hết hạn</c:when>
        <c:when test="${g.canRevoke}">
          <button class="btn btn-sm btn-do" type="button" popovertarget="th-<c:out value='${g.id}'/>">Thu hồi<span class="sr-only"> quyền của <c:out value="${people[g.to]}"/></span></button>
          <form class="form thu-hoi" id="th-<c:out value='${g.id}'/>" popover method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
            <input type="hidden" name="action" value="revokeGrant"><input type="hidden" name="back" value="/quan-tri/cap-quyen"><input type="hidden" name="id" value="<c:out value='${g.id}'/>">
            <h2>Thu hồi quyền</h2><p><c:out value="${g.title}"/>, cấp cho <c:out value="${people[g.to]}"/>.</p>
            <div class="fld"><label for="rv-<c:out value='${g.id}'/>">Lý do thu hồi</label><input id="rv-<c:out value='${g.id}'/>" name="reason" required maxlength="300" autofocus></div>
            <div class="form-foot"><button class="btn btn-do" type="submit">Thu hồi</button><button class="btn" type="button" popovertarget="th-<c:out value='${g.id}'/>">Đóng</button></div>
          </form></c:when>
        <c:when test="${g.state eq 'upcoming'}">Chưa hiệu lực</c:when>
      </c:choose></td>
    </tr></c:if></c:forEach></tbody>
  </table></div>
</section></c:if>
</c:forEach>
<section class="card" aria-labelledby="cm-h">
  <div class="card-h"><h2 id="cm-h">Cấp quyền mới</h2></div>
  <c:choose>
  <c:when test="${empty staffList}"><p class="empty"><span>Chưa có quản trị viên nào khác đang hoạt động.<c:if test="${quyen.contains('qtTaiKhoan')}"> <a class="link" href="<c:url value='/quan-tri/tai-khoan'/>">Thêm quản trị viên</a></c:if></span></p></c:when>
  <c:otherwise>
  <form class="card-b form" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
    <input type="hidden" name="action" value="createGrant"><input type="hidden" name="dept" value="*"><input type="hidden" name="back" value="/quan-tri/cap-quyen">
    <div class="form-grid">
      <div class="fld"><label for="g-to">Người nhận</label><select id="g-to" name="to" required><option value="">Chọn quản trị viên</option>
        <c:forEach var="u" items="${staffList}"><option value="<c:out value='${u.id}'/>"><c:out value="${u.name}"/>, <c:out value="${u.title}"/></option></c:forEach></select></div>
      <div class="fld"><label for="g-title">Tên lần cấp</label><input id="g-title" name="title" maxlength="200" placeholder="Trực hỗ trợ tháng này"></div>
      <div class="fld"><label for="g-start">Từ ngày</label><input id="g-start" name="start" type="date" value="<c:out value='${today}'/>" required></div>
      <div class="fld"><label for="g-end">Đến ngày</label><input id="g-end" name="end" type="date" required></div>
    </div>
    <fieldset><legend>Quyền được cấp</legend><div class="chon-quyen"><c:forEach var="p" items="${perms}">
      <label class="check"><input type="checkbox" name="perms" value="${p.key}"> <c:out value="${p.value}"/></label></c:forEach></div>
      <p class="hint">Người có quyền Cấp quyền quản trị được cấp lại các quyền trong lần cấp này cho người khác.</p></fieldset>
    <div class="fld"><label for="g-reason">Lý do</label><input id="g-reason" name="reason" maxlength="300" required></div>
    <div class="form-foot"><button class="btn btn-p" type="submit">Cấp quyền</button></div>
  </form></c:otherwise></c:choose>
</section>
<%@ include file="parts/footer.jspf" %>
