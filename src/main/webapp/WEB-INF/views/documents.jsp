<%@ include file="parts/header.jspf" %>
<div class="phead">
    <div class="phead-t"><h1>Văn bản</h1><p class="psub">Sổ văn bản đến từ iOffice (mô phỏng) và văn bản đi do xã soạn thảo.</p></div>
    <div class="actions">
        <c:if test="${canImport}"><a class="btn btn-p" href="<c:url value='/van-ban/tiep-nhan'/>"><svg class="ic"><use href="#i-inbox"/></svg>Tiếp nhận văn bản</a></c:if>
        <a class="btn" href="<c:url value='/van-ban/soan'/>"><svg class="ic"><use href="#i-send"/></svg>Soạn văn bản đi</a>
    </div>
</div>
<section class="card">
    <nav class="tabs" aria-label="Loại văn bản">
        <a class="tab" href="<c:url value='/van-ban'/>" <c:if test="${empty param.huong and empty param['chua-doc']}">aria-current="page"</c:if>>Tất cả<span class="sb-cnt"><c:out value="${docCounts.all}"/></span></a>
        <c:url value="/van-ban" var="inUrl"><c:param name="huong" value="in"/></c:url>
        <a class="tab" href="<c:out value='${inUrl}'/>" <c:if test="${param.huong eq 'in'}">aria-current="page"</c:if>><svg class="ic ic-sm"><use href="#i-inbox"/></svg>Văn bản đến<span class="sb-cnt"><c:out value="${docCounts.in}"/></span></a>
        <c:url value="/van-ban" var="outUrl"><c:param name="huong" value="out"/></c:url>
        <a class="tab" href="<c:out value='${outUrl}'/>" <c:if test="${param.huong eq 'out'}">aria-current="page"</c:if>><svg class="ic ic-sm"><use href="#i-send"/></svg>Văn bản đi<span class="sb-cnt"><c:out value="${docCounts.out}"/></span></a>
        <c:url value="/van-ban" var="unseenUrl"><c:param name="chua-doc" value="1"/></c:url>
        <a class="tab" href="<c:out value='${unseenUrl}'/>" <c:if test="${param['chua-doc'] eq '1'}">aria-current="page"</c:if>>Chưa đọc<span class="sb-cnt ${docCounts.unseen gt 0 ? 'hot' : ''}"><c:out value="${docCounts.unseen}"/></span></a>
    </nav>
    <form class="toolbar" method="get" action="<c:url value='/van-ban'/>">
        <input type="hidden" name="huong" value="<c:out value='${param.huong}'/>">
        <input type="hidden" name="chua-doc" value="<c:out value='${param["chua-doc"]}'/>">
        <div class="fld grow"><label for="q">Số/ký hiệu, trích yếu, cơ quan</label>
            <input class="input" id="q" name="q" type="search" value="<c:out value='${param.q}'/>" maxlength="100"></div>
        <button class="btn btn-sm" type="submit">Tìm</button>
    </form>
    <div class="tbl-wrap">
    <table class="tbl">
        <caption class="sr-only">Sổ văn bản</caption>
        <thead><tr><th scope="col">Văn bản</th><th scope="col">Cơ quan / nơi nhận</th><th scope="col">Ngày</th><th scope="col">Hạn</th><th scope="col">Trạng thái</th></tr></thead>
        <tbody>
        <c:forEach var="row" items="${docs}">
            <c:url value="/van-ban/chi-tiet" var="detail"><c:param name="id" value="${row.id}"/></c:url>
            <tr>
                <th scope="row"><c:if test="${row.unseen}"><span class="unseen-dot" title="Chưa đọc"></span><span class="sr-only">Chưa đọc: </span></c:if><a class="strong" href="<c:out value='${detail}'/>"><c:out value="${row.title}"/></a>
                    <span class="sub row-m"><span class="tag ${row.dir eq 'in' ? '' : 'tag-acc'}"><c:out value="${row.dir eq 'in' ? 'Đến' : 'Đi'}"/></span><span class="code"><c:out value="${row.no}"/></span>
                    <c:if test="${fn:startsWith(row.urgency, 'Khẩn') or fn:startsWith(row.urgency, 'Hỏa tốc')}"><span class="stp st-bad"><c:out value="${row.urgency}"/></span></c:if></span></th>
                <td><c:out value="${row.dir eq 'in' ? row.issuer : row.to}"/></td>
                <td class="num"><c:out value="${ui:d(row.date)}"/></td>
                <td class="num"><c:out value="${empty row.due ? '—' : ui:d(row.due)}"/></td>
                <td><t:docstatus status="${row.status}"/></td>
            </tr>
        </c:forEach>
        </tbody>
    </table>
    </div>
    <c:if test="${empty docs}"><p class="empty"><svg class="ic"><use href="#i-search"/></svg>Không có văn bản khớp bộ lọc.</p></c:if>
    <div class="card-f"><c:out value="${fn:length(docs)}"/> văn bản</div>
</section>
<%@ include file="parts/footer.jspf" %>
