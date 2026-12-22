<%@ include file="parts/header.jspf" %>
<%-- Phiếu hỗ trợ hoặc góp ý của mọi đơn vị --%>
<c:set var="hoTro" value="${kind eq 'support'}"/>
<div class="phead"><div class="phead-t"><h1>${hoTro ? 'Hỗ trợ' : 'Góp ý, phản ánh'}</h1>
  <p class="psub">${hoTro ? 'Trả lời lần đầu trong 4 giờ với việc gấp, 24 giờ với mức vừa, 72 giờ với mức thấp.' : 'Người gửi được báo mỗi khi bạn trả lời hoặc đổi trạng thái.'}</p></div></div>
<%@ include file="parts/du-lieu-xem.jspf" %>
<section class="card list-card" aria-label="Danh sách phiếu">
  <t:listFilter model="${listing}" placeholder="${hoTro ? 'Tìm yêu cầu, người gửi, đơn vị' : 'Tìm góp ý, người gửi, đơn vị'}" minimum="0"/>
  <c:if test="${listing.total() eq 0}"><p class="empty">${not empty listing.query() or not empty listing.filter() ? 'Không có phiếu nào khớp.' : hoTro ? 'Chưa có xã nào gửi yêu cầu hỗ trợ.' : 'Chưa có góp ý nào.'}</p></c:if>
  <ul class="ds-phieu"><c:forEach var="tk" items="${listing.items()}"><%@ include file="parts/dong-phieu.jspf" %></c:forEach></ul>
  <t:pager model="${listing}"/>
</section>
<c:if test="${not empty dataRequests}">
<section class="card ht-the" aria-labelledby="dl-h">
  <h2 id="dl-h">Đang xin xem dữ liệu</h2>
  <ul class="ds-xin"><c:set var="veLai" value="/quan-tri/ho-tro"/><c:forEach var="sr" items="${dataRequests}"><%@ include file="parts/xin-du-lieu.jspf" %></c:forEach></ul>
</section></c:if>
<%@ include file="parts/footer.jspf" %>
