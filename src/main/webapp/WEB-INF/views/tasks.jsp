<%@ include file="parts/header.jspf" %>
<%-- Phân trang bản danh sách: 10 việc một trang; số trang sai thì về trang 1. --%>
<c:set var="tong" value="${fn:length(tasks)}"/>
<c:set var="soTrang" value="${1}"/><c:set var="trang" value="${1}"/>
<c:forEach begin="0" end="${tong gt 0 ? tong - 1 : 0}" step="10" varStatus="s">
    <c:set var="soTrang" value="${s.count}"/>
    <c:if test="${param.trang eq s.count.toString()}"><c:set var="trang" value="${s.count}"/></c:if>
</c:forEach>
<c:set var="dau" value="${(trang - 1) * 10}"/>
<c:set var="tieuDe" value="${filter.scope eq 'mine' ? 'Việc của tôi' : filter.scope eq 'assigned' ? 'Việc tôi giao' : filter.scope eq 'review' ? 'Việc chờ tôi duyệt' : filter.scope eq 'late' ? 'Việc quá hạn' : 'Công việc của phòng ban'}"/>
<%-- Địa chỉ giữ nguyên bộ lọc; đổi kiểu xem và số trang thì nối thêm tham số. --%>
<c:url value="/cong-viec" var="loc"><c:param name="pham-vi" value="${filter.scope}"/><c:param name="q" value="${param.q}"/><c:param name="st" value="${filter.status}"/><c:param name="uu-tien" value="${filter.priority}"/><c:param name="sap-xep" value="${filter.sort}"/></c:url>

<div class="phead">
    <h1><c:out value="${tieuDe}"/></h1>
    <c:if test="${canAssign}"><a class="btn btn-p" href="<c:url value='/cong-viec/giao'/>"><svg class="ic" aria-hidden="true"><use href="#i-plus"/></svg>Giao việc</a></c:if>
</div>

<nav class="tabs" aria-label="Phạm vi công việc">
    <c:forEach var="scope" items="${scopes}">
        <c:url value="/cong-viec" var="tabUrl"><c:param name="pham-vi" value="${scope.key}"/><c:param name="xem" value="${filter.view}"/></c:url>
        <a class="tab" href="<c:out value='${tabUrl}'/>" <c:if test="${filter.scope eq scope.key}">aria-current="page"</c:if>><c:out value="${scope.value}"/>
            <span class="sb-cnt ${scope.key eq 'late' and navCounts.late gt 0 ? 'hot' : ''}"><c:out value="${navCounts[scope.key]}"/></span></a>
    </c:forEach>
</nav>

<form class="viec-loc" method="get" action="<c:url value='/cong-viec'/>" data-autosubmit>
    <input type="hidden" name="pham-vi" value="<c:out value='${filter.scope}'/>">
    <input type="hidden" name="xem" value="<c:out value='${filter.view}'/>">
    <div class="fld o-tim"><label for="q">Tên, mã hoặc nội dung</label>
        <input id="q" name="q" type="search" value="<c:out value='${param.q}'/>" maxlength="100"></div>
    <div class="fld"><label for="st">Trạng thái</label>
        <select id="st" name="st"><option value="">Tất cả</option>
            <c:forEach var="s" items="${statuses}"><option value="<c:out value='${s.key}'/>" <c:if test="${filter.status eq s.key}">selected</c:if>><c:out value="${s.value}"/></option></c:forEach>
        </select></div>
    <div class="fld o-uu-tien"><label for="pr">Ưu tiên</label>
        <select id="pr" name="uu-tien"><option value="">Tất cả</option>
            <c:forEach var="p" items="${priorities}"><option value="<c:out value='${p.key}'/>" <c:if test="${filter.priority eq p.key}">selected</c:if>><c:out value="${p.value}"/></option></c:forEach>
        </select></div>
    <div class="fld"><label for="sort">Sắp xếp</label>
        <select id="sort" name="sap-xep">
            <option value="due" <c:if test="${filter.sort eq 'due'}">selected</c:if>>Hạn gần nhất</option>
            <option value="priority" <c:if test="${filter.sort eq 'priority'}">selected</c:if>>Ưu tiên cao trước</option>
            <option value="new" <c:if test="${filter.sort eq 'new'}">selected</c:if>>Mới giao</option>
        </select></div>
    <button class="btn" type="submit">Lọc</button>
    <nav class="seg" aria-label="Kiểu hiển thị">
        <a href="<c:out value='${loc}'/>&amp;xem=list" <c:if test="${filter.view eq 'list'}">aria-current="page"</c:if>><svg class="ic ic-sm" aria-hidden="true"><use href="#i-list"/></svg>Danh sách</a>
        <a href="<c:out value='${loc}'/>&amp;xem=board" <c:if test="${filter.view eq 'board'}">aria-current="page"</c:if>><svg class="ic ic-sm" aria-hidden="true"><use href="#i-board"/></svg>Bảng</a>
    </nav>
</form>

<c:choose>
<c:when test="${filter.view eq 'board'}">
    <div class="bang-viec">
        <c:forEach var="column" items="${columns}">
            <section class="cot" aria-label="<c:out value='${statuses[column.key]}'/>">
                <h2><t:glyph st="${column.key}"/><c:out value="${statuses[column.key]}"/><span class="sb-cnt"><c:out value="${fn:length(column.value)}"/></span></h2>
                <c:if test="${empty column.value}"><p class="muted">Không có việc</p></c:if>
                <c:forEach var="row" items="${column.value}">
                    <c:url value="/cong-viec/chi-tiet" var="detail"><c:param name="id" value="${row.id}"/></c:url>
                    <a class="the-viec" href="<c:out value='${detail}'/>">
                        <b><c:out value="${row.title}"/></b>
                        <span class="meta"><t:pri pr="${row.pr}"/> <c:out value="${row.code}"/></span>
                        <c:if test="${row.clTotal gt 0 and row.st ne 'done'}"><t:bar pct="${row.pct}" tone="${row.dueState eq 'late' ? 'bad' : ''}" label="${true}"/></c:if>
                        <span class="the-chan"><span><c:out value="${people[row.owner]}" default="Chưa phân công"/></span>
                            <span class="due-${row.dueState}"><c:out value="${row.st eq 'done' ? ui:d(row.completedAt) : row.dueLabel}"/></span></span>
                        <c:if test="${row.urgent}"><span class="stp st-khan">Nhắc khẩn</span></c:if>
                        <c:if test="${not empty row.wrong}"><span class="stp st-bad">Báo giao chưa đúng</span></c:if>
                        <c:if test="${not empty row.returned}"><span class="stp st-bad">Bị trả lại</span></c:if>
                    </a>
                </c:forEach>
            </section>
        </c:forEach>
    </div>
</c:when>
<c:when test="${empty tasks}">
    <section class="card trong"><h2>Không có công việc nào khớp bộ lọc</h2>
        <c:url value="/cong-viec" var="boLoc"><c:param name="pham-vi" value="${filter.scope}"/></c:url>
        <a class="btn" href="<c:out value='${boLoc}'/>">Bỏ bộ lọc</a></section>
</c:when>
<c:otherwise>
    <section class="card tbl-wrap">
        <table class="tbl stk viec-tbl">
            <caption class="sr-only">Danh sách công việc theo bộ lọc</caption>
            <thead><tr><th scope="col">Công việc</th><th scope="col">Phụ trách</th><th scope="col">Tiến độ</th><th scope="col">Hạn</th><th scope="col">Trạng thái</th></tr></thead>
            <tbody>
            <c:forEach var="row" items="${tasks}" begin="${dau}" end="${dau + 9}">
                <c:url value="/cong-viec/chi-tiet" var="detail"><c:param name="id" value="${row.id}"/></c:url>
                <c:set var="tre" value="${row.dueState eq 'late'}"/>
                <tr>
                    <th scope="row"><a class="strong" href="<c:out value='${detail}'/>"><c:out value="${row.title}"/></a>
                        <span class="sub"><t:pri pr="${row.pr}"/> <c:out value="${row.code}"/><c:if test="${not empty row.doc}">, từ văn bản</c:if><c:if test="${not empty row.event}">, từ cuộc họp</c:if></span>
                        <c:if test="${row.urgent}"><span class="stp st-khan">Nhắc khẩn</span></c:if>
                        <c:if test="${not empty row.wrong}"><span class="stp st-bad">Báo giao chưa đúng</span></c:if>
                        <c:if test="${not empty row.returned}"><span class="stp st-bad">Bị trả lại</span></c:if></th>
                    <td data-l="Phụ trách"><c:out value="${people[row.owner]}" default="Chưa phân công"/></td>
                    <td data-l="Tiến độ"><t:bar pct="${row.pct}" tone="${tre ? 'bad' : ''}" label="${true}"/></td>
                    <td><c:choose><c:when test="${row.st eq 'done'}"><span class="muted">Đã xong</span></c:when><c:otherwise><span class="due due-${row.dueState}"><c:out value="${row.dueLabel}"/></span></c:otherwise></c:choose>
                        <span class="sub"><c:out value="${ui:dt(row.due)}"/></span></td>
                    <td><span class="tt"><t:glyph st="${row.st}" late="${tre}"/><c:out value="${statuses[row.st]}"/></span></td>
                </tr>
            </c:forEach>
            </tbody>
        </table>
    </section>
    <nav class="so-trang" aria-label="Phân trang">
        <span class="muted">Đang xem ${dau + 1} đến ${dau + 10 lt tong ? dau + 10 : tong} trong ${tong} việc</span>
        <c:if test="${soTrang gt 1}">
            <c:if test="${trang gt 1}"><a href="<c:out value='${loc}'/>&amp;trang=${trang - 1}" aria-label="Trang trước"><svg class="ic" aria-hidden="true"><use href="#i-left"/></svg></a></c:if>
            <c:forEach var="n" begin="1" end="${soTrang}"><c:choose>
                <c:when test="${n eq 1 or n eq soTrang or (n ge trang - 1 and n le trang + 1)}">
                    <a href="<c:out value='${loc}'/>&amp;trang=${n}" aria-label="Trang ${n}" <c:if test="${n eq trang}">aria-current="page"</c:if>>${n}</a></c:when>
                <c:when test="${n eq trang - 2 or n eq trang + 2}"><span>...</span></c:when>
            </c:choose></c:forEach>
            <c:if test="${trang lt soTrang}"><a href="<c:out value='${loc}'/>&amp;trang=${trang + 1}" aria-label="Trang sau"><svg class="ic" aria-hidden="true"><use href="#i-right"/></svg></a></c:if>
        </c:if>
    </nav>
</c:otherwise>
</c:choose>
<%@ include file="parts/footer.jspf" %>
