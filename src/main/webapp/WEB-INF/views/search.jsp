<%@ include file="parts/header.jspf" %>
<div class="phead"><div class="phead-t">
    <h1>Tìm kiếm</h1>
    <p class="psub">Tìm trong công việc, văn bản và lịch công tác bạn được phép xem.</p>
</div></div>
<section class="card list-card">
    <t:listFilter model="${listing}" placeholder="Nhập từ khóa, mã công việc hoặc số văn bản" minimum="2"/>
    <c:choose>
        <c:when test="${fn:length(query) lt 2}">
            <p class="empty">Nhập ít nhất 2 ký tự để bắt đầu. Bạn có thể tìm bằng tiếng Việt không dấu.</p>
        </c:when>
        <c:when test="${listing.total() eq 0}">
            <p class="empty">Không tìm thấy kết quả cho “<c:out value="${query}"/>”. Hãy thử từ khóa khác hoặc chuyển về Tất cả.</p>
        </c:when>
        <c:otherwise>
            <ul class="result-list">
                <c:forEach var="hit" items="${listing.items()}">
                    <c:set var="row" value="${hit.row()}"/>
                    <c:set var="kind" value="${hit.kind()}"/>
                    <c:url var="detail" value="${kind eq 'viec' ? '/cong-viec/chi-tiet' : kind eq 'lich' ? '/lich/chi-tiet' : '/van-ban/chi-tiet'}"><c:param name="id" value="${row.id}"/></c:url>
                    <li>
                        <span class="result-kind ${kind}">${kind eq 'viec' ? 'Công việc' : kind eq 'lich' ? 'Lịch công tác' : 'Văn bản'}</span>
                        <div>
                            <a href="<c:out value='${detail}'/>"><c:out value="${row.title}"/></a>
                            <div class="row-m"><c:choose>
                                <c:when test="${kind eq 'viec'}"><c:out value="${row.code}"/> <t:due row="${row}"/></c:when>
                                <c:when test="${kind eq 'lich'}"><c:out value="${ui:dt(row.start)}"/> <c:out value="${row.place}"/></c:when>
                                <c:otherwise><c:out value="${row.no}"/> · <c:out value="${ui:d(row.date)}"/></c:otherwise>
                            </c:choose></div>
                        </div>
                        <c:if test="${kind eq 'viec'}"><t:status st="${row.st}"/></c:if>
                        <c:if test="${kind eq 'van-ban'}"><span class="tag">${row.dir eq 'in' ? 'Đến' : 'Đi'}</span></c:if>
                    </li>
                </c:forEach>
            </ul>
        </c:otherwise>
    </c:choose>
    <t:pager model="${listing}"/>
</section>
<%@ include file="parts/footer.jspf" %>
