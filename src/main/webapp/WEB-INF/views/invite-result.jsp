<%@ include file="parts/header.jspf" %>
<%-- Sau khi mời: hiện liên kết kích hoạt để người mời tự gửi --%>
<c:set var="activationPort" value="${(pageContext.request.scheme eq 'http' and pageContext.request.serverPort eq 80) or (pageContext.request.scheme eq 'https' and pageContext.request.serverPort eq 443) ? '' : ':'.concat(pageContext.request.serverPort)}"/>
<c:set var="activationUrl" value="${pageContext.request.scheme}://${pageContext.request.serverName}${activationPort}${pageContext.request.contextPath}/kich-hoat?token=${invited.activation.token}"/>
<%@ include file="parts/lang-dau.jspf" %>
<h1>Đã tạo lời mời</h1>
<p class="mo-dau"><b><c:out value="${invited.name}"/></b> (<c:out value="${invited.email}"/>) đang chờ kích hoạt${invited.role eq 'ct' or invited.role eq 'pct' ? ' tài khoản lãnh đạo' : ''}.</p>
<div class="fld doc-brief">
  <label for="iv-link">Liên kết kích hoạt</label>
  <textarea id="iv-link" rows="3" readonly autocomplete="off" spellcheck="false" aria-describedby="iv-note"><c:out value="${activationUrl}"/></textarea>
  <div class="sao-chep"><button class="btn" type="button" data-copy-brief>Sao chép liên kết</button><span role="status"></span></div>
</div>
<p class="hint" id="iv-note">Gửi riêng liên kết này cho người được mời trước khi rời trang. Liên kết dùng một lần, hết hạn lúc
  <b><c:out value="${not empty inviteExpiresVn ? inviteExpiresVn : ui:dt(fn:substring(invited.activation.expiresAt, 0, 16)).concat(' (giờ UTC)')}"/></b>.</p>
<a class="btn btn-p to" href="<c:url value='${inviteBack}'/>"><c:out value="${inviteBack eq '/can-bo' ? 'Về Danh bạ và lịch cán bộ' : inviteBack eq '/quan-tri/tai-khoan' ? 'Về Tài khoản' : 'Về trang của đơn vị'}"/></a>
<%@ include file="parts/lang-chan.jspf" %>
<%@ include file="parts/footer.jspf" %>
