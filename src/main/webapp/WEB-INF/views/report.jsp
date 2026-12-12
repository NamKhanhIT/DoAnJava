<%@ include file="parts/header.jspf" %>
<c:set var="tot" value="${reportTotal}"/>
<div class="phead">
    <div class="phead-t"><h1>Báo cáo và chấm KPI</h1>
        <p class="psub">Chỉ số theo người phụ trách trong phạm vi bạn được xem. Việc chờ duyệt so mốc nộp gần nhất; việc hoàn thành so mốc duyệt cuối; việc đang mở so thời điểm hiện tại.</p></div>
    <c:if test="${canExport}"><div class="actions"><a class="btn" href="<c:url value='/bao-cao/xuat'/>"><svg class="ic"><use href="#i-download"/></svg>Xuất CSV</a></div></c:if>
</div>

<div class="stats">
    <div class="stat"><span class="stat-v"><c:out value="${tot.total}"/></span><span class="stat-l">việc đã giao</span></div>
    <div class="stat ok"><span class="stat-v"><c:out value="${tot.onTimePct}"/>%</span><span class="stat-l">đúng hạn (<c:out value="${tot.onTime}"/>/<c:out value="${tot.onTime + tot.late}"/> việc đã chốt)</span></div>
    <div class="stat bad"><span class="stat-v"><c:out value="${tot.late}"/></span><span class="stat-l">việc trễ hạn</span></div>
    <div class="stat warn"><span class="stat-v"><c:out value="${tot.returned}"/></span><span class="stat-l">lần bị trả bổ sung</span></div>
</div>

<section class="card">
    <div class="card-h"><h2>Bảng chấm điểm theo cán bộ</h2><span class="meta">Sắp theo điểm KPI</span></div>
    <div class="tbl-wrap">
    <table class="tbl">
        <caption class="sr-only">Chỉ số và điểm KPI theo người phụ trách</caption>
        <thead><tr><th scope="col">Phụ trách</th><th scope="col" class="ta-r">Được giao</th><th scope="col" class="ta-r">Đang mở</th>
            <th scope="col" class="ta-r">Chờ duyệt</th><th scope="col" class="ta-r">Đã duyệt</th><th scope="col">Đúng hạn</th><th scope="col" class="ta-r">Trễ</th>
            <th scope="col" class="ta-r">Bị trả</th><th scope="col">Điểm KPI</th><th scope="col">Xếp loại tham khảo</th></tr></thead>
        <tbody>
        <c:forEach var="row" items="${report}">
            <tr><th scope="row"><t:av uid="${row.id}" name="${true}"/></th>
                <td class="ta-r num"><c:out value="${row.total}"/></td><td class="ta-r num"><c:out value="${row.open}"/></td>
                <td class="ta-r num"><c:out value="${row.review}"/></td><td class="ta-r num"><c:out value="${row.approved}"/></td>
                <td><t:bar pct="${row.onTimePct}" tone="ok" label="${true}"/></td>
                <td class="ta-r num ${row.late gt 0 ? 'due-late' : ''}"><c:out value="${row.late}"/></td>
                <td class="ta-r num"><c:out value="${row.returned}"/>/<c:out value="${row.submitted}"/></td>
                <td><span class="score ${row.score ge 90 ? 'score-a' : (row.score ge 75 ? 'score-b' : (row.score ge 50 ? 'score-c' : 'score-d'))}"><c:out value="${row.score}"/></span></td>
                <td><c:out value="${row.rating}"/></td></tr>
        </c:forEach>
        </tbody>
        <c:if test="${not empty report}">
        <tfoot><tr><th scope="row"><c:out value="${tot.person}"/></th>
            <td class="ta-r num"><c:out value="${tot.total}"/></td><td class="ta-r num"><c:out value="${tot.open}"/></td>
            <td class="ta-r num"><c:out value="${tot.review}"/></td><td class="ta-r num"><c:out value="${tot.approved}"/></td>
            <td class="num"><c:out value="${tot.onTimePct}"/>%</td><td class="ta-r num"><c:out value="${tot.late}"/></td>
            <td class="ta-r num"><c:out value="${tot.returned}"/>/<c:out value="${tot.submitted}"/></td>
            <td><span class="score ${tot.score ge 90 ? 'score-a' : (tot.score ge 75 ? 'score-b' : (tot.score ge 50 ? 'score-c' : 'score-d'))}"><c:out value="${tot.score}"/></span></td><td><c:out value="${tot.rating}"/></td></tr></tfoot>
        </c:if>
    </table>
    </div>
    <c:if test="${empty report}"><p class="empty">Chưa có dữ liệu báo cáo trong phạm vi của bạn.</p></c:if>
    <div class="card-f formula">
        <b>Cách tính điểm KPI (0–100):</b> 50% tỷ lệ đúng hạn + 30% tỷ lệ hoàn thành + 20% chất lượng (tỷ lệ lần nộp không bị trả).
        Chưa có việc nào thì điểm là 0. Điểm của phòng ban tính trên tổng số liệu của cả phòng.
        Xếp loại tham khảo: từ 90 Hoàn thành xuất sắc, từ 75 Hoàn thành tốt, từ 50 Hoàn thành, dưới 50 Chưa hoàn thành.
        Đây là công thức của bản demo; bản chính thức cần chốt chính sách đánh giá với người phụ trách nghiệp vụ.
    </div>
</section>

<section class="card" aria-labelledby="dept-h">
    <div class="card-h"><h2 id="dept-h">Tổng hợp theo phòng ban</h2><span class="meta">Sắp theo điểm KPI</span></div>
    <div class="tbl-wrap">
    <table class="tbl">
        <caption class="sr-only">Chỉ số và điểm KPI theo phòng ban</caption>
        <thead><tr><th scope="col">Phòng ban</th><th scope="col" class="ta-r">Được giao</th><th scope="col" class="ta-r">Đang mở</th>
            <th scope="col" class="ta-r">Chờ duyệt</th><th scope="col" class="ta-r">Đã duyệt</th><th scope="col">Đúng hạn</th><th scope="col" class="ta-r">Trễ</th>
            <th scope="col" class="ta-r">Bị trả</th><th scope="col">Điểm KPI</th><th scope="col">Xếp loại tham khảo</th></tr></thead>
        <tbody>
        <c:forEach var="row" items="${reportDepartments}">
            <tr><th scope="row"><c:out value="${row.person}"/></th>
                <td class="ta-r num"><c:out value="${row.total}"/></td><td class="ta-r num"><c:out value="${row.open}"/></td>
                <td class="ta-r num"><c:out value="${row.review}"/></td><td class="ta-r num"><c:out value="${row.approved}"/></td>
                <td><t:bar pct="${row.onTimePct}" tone="ok" label="${true}"/></td>
                <td class="ta-r num ${row.late gt 0 ? 'due-late' : ''}"><c:out value="${row.late}"/></td>
                <td class="ta-r num"><c:out value="${row.returned}"/>/<c:out value="${row.submitted}"/></td>
                <td><span class="score ${row.score ge 90 ? 'score-a' : (row.score ge 75 ? 'score-b' : (row.score ge 50 ? 'score-c' : 'score-d'))}"><c:out value="${row.score}"/></span></td>
                <td><c:out value="${row.rating}"/></td></tr>
        </c:forEach>
        </tbody>
    </table>
    </div>
    <c:if test="${empty reportDepartments}"><p class="empty">Chưa có dữ liệu phòng ban trong phạm vi của bạn.</p></c:if>
</section>
<%@ include file="parts/footer.jspf" %>
