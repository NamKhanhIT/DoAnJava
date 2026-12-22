<%@ include file="parts/header.jspf" %>
<div class="phead"><div class="phead-t">
    <h1><c:choose><c:when test="${fn:length(query) ge 2}">Kết quả tìm “<c:out value="${query}"/>”</c:when><c:otherwise>Tìm kiếm</c:otherwise></c:choose></h1>
    <p class="psub">Tìm trong công việc, văn bản, lịch và cán bộ bạn được xem.</p>
</div></div>
<section class="card list-card">
    <t:listFilter model="${listing}" placeholder="Tên việc, số văn bản hoặc tên cán bộ" minimum="2"/>
    <c:choose>
        <c:when test="${fn:length(query) lt 2}">
            <p class="empty">Nhập ít nhất 2 ký tự. Gõ không dấu cũng tìm được.</p>
        </c:when>
        <c:when test="${listing.total() eq 0}">
            <p class="empty">${empty listing.filter() ? 'Không tìm thấy gì. Hãy thử từ ngắn hơn hoặc từ khác.' : 'Không có kết quả trong nhóm này. Hãy xem mục Tất cả.'}</p>
        </c:when>
        <c:otherwise>
            <ul class="result-list">
                <c:forEach var="hit" items="${listing.items()}">
                    <c:set var="row" value="${hit.row()}"/>
                    <c:set var="kind" value="${hit.kind()}"/>
                    <c:url var="detail" value="${kind eq 'viec' ? '/cong-viec/chi-tiet' : kind eq 'lich' ? '/lich/chi-tiet' : kind eq 'can-bo' ? '/can-bo' : '/van-ban/chi-tiet'}"><c:if test="${kind ne 'can-bo'}"><c:param name="id" value="${row.id}"/></c:if></c:url>
                    <li>
                        <span class="result-kind ${kind}">${kind eq 'viec' ? 'Công việc' : kind eq 'lich' ? 'Lịch công tác' : kind eq 'can-bo' ? 'Cán bộ' : 'Văn bản'}</span>
                        <div>
                            <a href="<c:out value='${detail}'/>"><c:out value="${kind eq 'can-bo' ? row.name : row.title}"/></a>
                            <div class="row-m"><c:choose>
                                <c:when test="${kind eq 'viec'}"><c:out value="${row.code}"/> <t:due row="${row}"/></c:when>
                                <c:when test="${kind eq 'lich'}"><c:out value="${ui:dt(row.start)}"/><c:if test="${not empty row.place}">, <c:out value="${row.place}"/></c:if></c:when>
                                <c:when test="${kind eq 'can-bo'}"><c:out value="${row.title}"/>, <c:out value="${departments[row.dept]}"/></c:when>
                                <c:otherwise><c:out value="${row.no}"/>, ngày <c:out value="${ui:d(row.date)}"/></c:otherwise>
                            </c:choose></div>
                        </div>
                        <c:if test="${kind eq 'viec'}"><t:status st="${row.st}" late="${row.dueState eq 'late'}"/></c:if>
                        <c:if test="${kind eq 'can-bo'}"><span class="stp ${row.status eq 'active' ? 'st-done' : (row.status eq 'invited' ? 'st-review' : 'st-bad')}"><c:out value="${row.status eq 'active' ? 'Đang làm' : (row.status eq 'invited' ? 'Chờ kích hoạt' : (row.status eq 'cancelled' ? 'Đã hủy lời mời' : 'Tạm ngưng'))}"/></span></c:if>
                        <c:if test="${kind eq 'van-ban'}"><span class="tag">${row.dir eq 'in' ? 'Văn bản đến' : 'Văn bản đi'}</span></c:if>
                    </li>
                </c:forEach>
            </ul>
        </c:otherwise>
    </c:choose>
    <t:pager model="${listing}"/>
</section>
<%@ include file="parts/footer.jspf" %>
