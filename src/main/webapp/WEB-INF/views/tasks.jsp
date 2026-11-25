<%@ include file="parts/header.jspf" %>
<div class="phead">
    <div class="phead-t"><h1>Công việc</h1>
        <p class="psub">Việc được giao, phối hợp hoặc nằm trong phạm vi quyền xem của bạn. Màu hạn: đỏ là trễ hạn, vàng là đến hạn trong 48 giờ.</p></div>
    <c:if test="${canAssign}"><div class="actions"><a class="btn btn-p" href="<c:url value='/cong-viec/giao'/>"><svg class="ic"><use href="#i-plus"/></svg>Giao việc</a></div></c:if>
</div>

<section class="card">
    <nav class="tabs" aria-label="Phạm vi công việc">
        <c:forEach var="scope" items="${scopes}">
            <c:url value="/cong-viec" var="tabUrl"><c:param name="pham-vi" value="${scope.key}"/><c:param name="xem" value="${filter.view}"/></c:url>
            <a class="tab" href="<c:out value='${tabUrl}'/>" <c:if test="${filter.scope eq scope.key}">aria-current="page"</c:if>>
                <c:out value="${scope.value}"/><span class="sb-cnt ${scope.key eq 'late' and navCounts.late gt 0 ? 'hot' : ''}"><c:out value="${navCounts[scope.key]}"/></span></a>
        </c:forEach>
    </nav>
    <form class="toolbar" method="get" action="<c:url value='/cong-viec'/>" data-autosubmit>
        <input type="hidden" name="pham-vi" value="<c:out value='${filter.scope}'/>">
        <input type="hidden" name="xem" value="<c:out value='${filter.view}'/>">
        <div class="fld grow"><label for="q">Tên, mã hoặc nội dung</label>
            <input class="input" id="q" name="q" type="search" value="<c:out value='${param.q}'/>" maxlength="100"></div>
        <div class="fld"><label for="st">Trạng thái</label>
            <select class="select" id="st" name="st"><option value="">Tất cả</option>
                <c:forEach var="s" items="${statuses}"><option value="<c:out value='${s.key}'/>" <c:if test="${filter.status eq s.key}">selected</c:if>><c:out value="${s.value}"/></option></c:forEach>
            </select></div>
        <div class="fld"><label for="pr">Ưu tiên</label>
            <select class="select" id="pr" name="uu-tien"><option value="">Tất cả</option>
                <c:forEach var="p" items="${priorities}"><option value="<c:out value='${p.key}'/>" <c:if test="${filter.priority eq p.key}">selected</c:if>><c:out value="${p.value}"/></option></c:forEach>
            </select></div>
        <div class="fld"><label for="sort">Sắp xếp</label>
            <select class="select" id="sort" name="sap-xep">
                <option value="due" <c:if test="${filter.sort eq 'due'}">selected</c:if>>Hạn gần nhất</option>
                <option value="priority" <c:if test="${filter.sort eq 'priority'}">selected</c:if>>Ưu tiên cao trước</option>
                <option value="new" <c:if test="${filter.sort eq 'new'}">selected</c:if>>Mới giao</option>
            </select></div>
        <button class="btn btn-sm" type="submit">Lọc</button>
        <c:url value="/cong-viec" var="asList"><c:param name="pham-vi" value="${filter.scope}"/><c:param name="xem" value="list"/><c:param name="q" value="${param.q}"/><c:param name="st" value="${filter.status}"/><c:param name="uu-tien" value="${filter.priority}"/><c:param name="sap-xep" value="${filter.sort}"/></c:url>
        <c:url value="/cong-viec" var="asBoard"><c:param name="pham-vi" value="${filter.scope}"/><c:param name="xem" value="board"/><c:param name="q" value="${param.q}"/><c:param name="st" value="${filter.status}"/><c:param name="uu-tien" value="${filter.priority}"/><c:param name="sap-xep" value="${filter.sort}"/></c:url>
        <nav class="seg" aria-label="Kiểu hiển thị">
            <a href="<c:out value='${asList}'/>" <c:if test="${filter.view eq 'list'}">aria-current="page"</c:if>><svg class="ic ic-sm"><use href="#i-list"/></svg>Danh sách</a>
            <a href="<c:out value='${asBoard}'/>" <c:if test="${filter.view eq 'board'}">aria-current="page"</c:if>><svg class="ic ic-sm"><use href="#i-board"/></svg>Kanban</a>
        </nav>
    </form>

    <c:choose>
    <c:when test="${filter.view eq 'board'}">
        <div class="card-b"><div class="board">
            <c:forEach var="column" items="${columns}">
                <section class="col-k" aria-label="<c:out value='${statuses[column.key]}'/>">
                    <div class="col-h"><t:status st="${column.key}"/><span class="sb-cnt"><c:out value="${fn:length(column.value)}"/></span></div>
                    <div class="col-b">
                        <c:if test="${empty column.value}"><p class="col-empty">Không có việc</p></c:if>
                        <c:forEach var="row" items="${column.value}">
                            <c:url value="/cong-viec/chi-tiet" var="detail"><c:param name="id" value="${row.id}"/></c:url>
                            <article class="kcard ${row.dueState eq 'late' ? 'late' : ''}">
                                <span class="row-m"><span class="code"><c:out value="${row.code}"/></span><t:pri pr="${row.pr}"/></span>
                                <a class="t" href="<c:out value='${detail}'/>"><c:out value="${row.title}"/></a>
                                <c:if test="${row.clTotal gt 0}"><t:bar pct="${row.pct}" tone="${row.st eq 'done' ? 'ok' : ''}" label="${true}"/></c:if>
                                <div class="kcard-f"><t:av uid="${row.owner}"/><t:due row="${row}"/></div>
                            </article>
                        </c:forEach>
                    </div>
                </section>
            </c:forEach>
        </div></div>
    </c:when>
    <c:otherwise>
        <div class="tbl-wrap">
        <table class="tbl">
            <caption class="sr-only">Danh sách công việc theo bộ lọc</caption>
            <thead><tr><th scope="col">Công việc</th><th scope="col">Phụ trách</th><th scope="col">Tiến độ</th><th scope="col">Hạn</th><th scope="col">Trạng thái</th></tr></thead>
            <tbody>
            <c:forEach var="row" items="${tasks}">
                <c:url value="/cong-viec/chi-tiet" var="detail"><c:param name="id" value="${row.id}"/></c:url>
                <tr>
                    <th scope="row"><a class="strong" href="<c:out value='${detail}'/>"><c:out value="${row.title}"/></a>
                        <span class="sub row-m"><span class="code"><c:out value="${row.code}"/></span><t:pri pr="${row.pr}" label="${true}"/>
                        <c:if test="${not empty row.doc}"><span class="tag">Từ văn bản</span></c:if>
                        <c:if test="${not empty row.returned}"><span class="stp st-bad">Bị trả</span></c:if></span></th>
                    <td><t:av uid="${row.owner}" name="${true}"/></td>
                    <td><t:bar pct="${row.pct}" tone="${row.st eq 'done' ? 'ok' : (row.dueState eq 'late' ? 'bad' : '')}" label="${true}"/></td>
                    <td><t:due row="${row}"/><span class="sub meta"><c:out value="${ui:dt(row.due)}"/></span></td>
                    <td><t:status st="${row.st}"/></td>
                </tr>
            </c:forEach>
            </tbody>
        </table>
        </div>
        <c:if test="${empty tasks}"><p class="empty"><svg class="ic"><use href="#i-search"/></svg>Không có công việc khớp bộ lọc.</p></c:if>
    </c:otherwise>
    </c:choose>
    <div class="card-f"><c:out value="${fn:length(tasks)}"/> việc khớp bộ lọc</div>
</section>
<%@ include file="parts/footer.jspf" %>
