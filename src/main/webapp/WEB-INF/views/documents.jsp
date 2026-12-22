<%@ include file="parts/header.jspf" %>
<div class="phead">
    <div class="phead-t"><h1>Kho văn bản</h1></div>
    <div class="actions">
        <a class="btn" href="<c:url value='/van-ban/soan'/>"><svg class="ic" aria-hidden="true"><use href="#i-send"/></svg>Soạn văn bản đi</a>
        <c:if test="${canImport}"><a class="btn btn-p" href="<c:url value='/van-ban/tiep-nhan'/>"><svg class="ic" aria-hidden="true"><use href="#i-upload"/></svg>Tiếp nhận văn bản</a></c:if>
    </div>
</div>
<nav class="tabs" aria-label="Loại văn bản">
    <a class="tab" href="<c:url value='/van-ban?huong=in'/>" <c:if test="${docTab eq 'in'}">aria-current="page"</c:if>>Văn bản đến<span class="sb-cnt">${docCounts['in']}</span></a>
    <a class="tab" href="<c:url value='/van-ban?huong=out'/>" <c:if test="${docTab eq 'out'}">aria-current="page"</c:if>>Văn bản đi<span class="sb-cnt">${docCounts.out}</span></a>
    <a class="tab" href="<c:url value='/van-ban?chua-doc=1'/>" <c:if test="${docTab eq 'unseen'}">aria-current="page"</c:if>>Chưa đọc<span class="sb-cnt">${docCounts.unseen}</span></a>
</nav>
<%-- Điện thoại: chưa chọn thì hiện danh sách, đã chọn (?id=) thì chỉ hiện văn bản kèm nút quay lại. --%>
<div class="card vb-kho${empty param.id ? '' : ' dang-xem'}">
<section class="vb-ds" aria-label="Danh sách văn bản">
    <form method="get" role="search" action="<c:url value='/van-ban'/>">
        <c:if test="${docTab eq 'in' or docTab eq 'out'}"><input type="hidden" name="huong" value="${docTab}"></c:if>
        <c:if test="${docTab eq 'unseen'}"><input type="hidden" name="chua-doc" value="1"></c:if>
        <input class="input" name="q" type="search" value="<c:out value='${param.q}'/>" maxlength="100" aria-label="Tìm theo số ký hiệu, trích yếu, cơ quan" placeholder="Số ký hiệu, trích yếu, cơ quan">
    </form>
    <c:if test="${empty docs}"><p class="vb-rong">${empty param.q ? 'Chưa có văn bản nào.' : 'Không tìm thấy văn bản khớp từ khóa.'}</p></c:if>
    <ul>
    <c:forEach var="row" items="${docs}">
        <c:url value="/van-ban" var="xem"><c:if test="${docTab eq 'unseen'}"><c:param name="chua-doc" value="1"/></c:if><c:if test="${docTab eq 'in' or docTab eq 'out'}"><c:param name="huong" value="${docTab}"/></c:if><c:if test="${not empty param.q}"><c:param name="q" value="${param.q}"/></c:if><c:param name="trang" value="${list.number()}"/><c:param name="id" value="${row.id}"/></c:url>
        <li><a class="${row.unseen ? 'moi' : ''}" href="<c:out value='${xem}'/>" <c:if test="${row.id eq document.id}">aria-current="true"</c:if>>
            <span class="vb-hang"><span class="vb-so"><c:out value="${row.no}"/></span><time datetime="<c:out value='${row.date}'/>"><c:out value="${fn:substring(ui:d(row.date), 0, 5)}"/></time></span>
            <span class="vb-ten"><c:if test="${row.unseen}"><span class="sr-only">Chưa đọc: </span></c:if><c:out value="${row.title}"/></span>
            <span class="vb-phu"><c:out value="${row.dir eq 'in' ? row.issuer : row.to}"/>. <c:out value="${row.status}"/><c:if test="${fn:startsWith(row.urgency, 'Khẩn') or fn:startsWith(row.urgency, 'Hỏa tốc')}">. <b class="vb-khan"><c:out value="${row.urgency}"/></b></c:if><c:if test="${row.dir eq 'in' and not empty row.due and row.status ne 'Đã kết thúc'}">. <span class="vb-han">Hạn <c:out value="${fn:substring(ui:d(row.due), 0, 5)}"/></span></c:if></span></a></li>
    </c:forEach>
    </ul>
    <c:if test="${list.total() gt 0}">
    <div class="vb-trang"><span>${list.first()} đến ${list.last()} trong ${list.total()} văn bản</span>
        <c:url value="/van-ban" var="trang"><c:if test="${docTab eq 'unseen'}"><c:param name="chua-doc" value="1"/></c:if><c:if test="${docTab eq 'in' or docTab eq 'out'}"><c:param name="huong" value="${docTab}"/></c:if><c:if test="${not empty param.q}"><c:param name="q" value="${param.q}"/></c:if><c:param name="trang" value=""/></c:url>
        <span class="vb-hang"><c:if test="${list.number() gt 1}"><a href="<c:out value='${trang}${list.number() - 1}'/>"><svg class="ic" aria-hidden="true"><use href="#i-left"/></svg>Trước</a></c:if>
        <c:if test="${list.number() lt list.pages()}"><a href="<c:out value='${trang}${list.number() + 1}'/>">Trang sau<svg class="ic" aria-hidden="true"><use href="#i-right"/></svg></a></c:if></span></div>
    </c:if>
</section>
<article class="vb-xem" aria-label="Văn bản đang xem">
<c:choose><c:when test="${empty document}"><p class="muted">Chọn một văn bản để xem.</p></c:when><c:otherwise>
    <a class="vb-ve" href="<c:out value='${trang}${list.number()}'/>"><svg class="ic" aria-hidden="true"><use href="#i-left"/></svg>Danh sách</a>
    <c:url value="/van-ban/chi-tiet" var="chiTiet"><c:param name="id" value="${document.id}"/></c:url>
    <p class="vb-nguon"><c:out value="${empty document.type ? 'Công văn' : document.type}"/> <c:out value="${document.no}"/><c:if test="${document.dir eq 'in'}"> của <c:out value="${document.issuer}"/></c:if></p>
    <h2><a href="<c:out value='${chiTiet}'/>"><c:out value="${document.title}"/></a></h2>
    <%@ include file="parts/van-ban-doc.jspf" %>
    <div class="actions vb-nut">
        <c:set var="giaoDuoc" value="${document.dir eq 'in' and canAssign and document.status ne 'Đã kết thúc'}"/>
        <c:if test="${giaoDuoc}"><c:url value="/cong-viec/giao" var="assign"><c:param name="doc" value="${document.id}"/></c:url>
            <a class="btn btn-p" href="<c:out value='${assign}'/>">Giao việc từ văn bản này</a></c:if>
        <a class="btn${giaoDuoc ? '' : ' btn-p'}" href="<c:out value='${chiTiet}'/>">${document.dir eq 'in' ? 'Mở để xử lý' : 'Mở văn bản'}</a>
        <c:if test="${document.dir eq 'in'}"><c:url value="/lich" var="fromDoc"><c:param name="doc" value="${document.id}"/></c:url>
            <a class="btn" href="<c:out value='${fromDoc}'/>#tao-lich"><svg class="ic" aria-hidden="true"><use href="#i-cal"/></svg>Tạo lịch liên quan</a></c:if>
        <c:if test="${unseen}"><form method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %><input type="hidden" name="action" value="markDocSeen">
            <input type="hidden" name="id" value="<c:out value='${document.id}'/>"><button class="btn" type="submit">Đánh dấu đã đọc</button></form></c:if>
    </div>
</c:otherwise></c:choose>
</article>
</div>
<%@ include file="parts/footer.jspf" %>
