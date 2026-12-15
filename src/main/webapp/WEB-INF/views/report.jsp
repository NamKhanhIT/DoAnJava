<%@ include file="parts/header.jspf" %>
<c:set var="tot" value="${reportTotal}"/>
<div class="phead">
    <div class="phead-t"><h1>Báo cáo và chấm KPI</h1>
        <p class="psub">Điểm kết quả thực hiện nhiệm vụ, tính tự động từ công việc được giao trong phạm vi bạn được xem. Đây là điểm tham khảo; xếp loại chính thức do lãnh đạo có thẩm quyền quyết định.</p></div>
    <c:if test="${canExport}"><div class="actions"><a class="btn" href="<c:url value='/bao-cao/xuat'/>"><svg class="ic"><use href="#i-download"/></svg>Xuất Excel</a></div></c:if>
</div>

<div class="stats kpi-stats">
    <div class="stat"><span class="stat-v"><c:out value="${tot.approved}"/>/<c:out value="${tot.total}"/></span><span class="stat-l">việc đã hoàn thành (<c:out value="${tot.donePct}"/>%)</span></div>
    <div class="stat ok"><span class="stat-v"><c:out value="${tot.onTimePct}"/>%</span><span class="stat-l">đúng hạn (<c:out value="${tot.onTime}"/>/<c:out value="${tot.onTime + tot.late}"/> việc đã chốt)</span></div>
    <div class="stat bad"><span class="stat-v"><c:out value="${tot.late}"/></span><span class="stat-l">việc trễ hạn</span></div>
    <div class="stat warn"><span class="stat-v"><c:out value="${tot.returned}"/></span><span class="stat-l">lần bị trả bổ sung</span></div>
</div>

<section class="card" aria-labelledby="grade-h">
    <div class="card-h"><h2 id="grade-h">Phân bố xếp loại cán bộ</h2><span class="meta"><c:out value="${fn:length(report)}"/> cán bộ có việc trong phạm vi</span></div>
    <div class="card-b">
        <ul class="grade-dist">
            <c:forEach var="lv" items="${reportGrades.levels}">
                <li class="grade-${lv.key}"><b class="num"><c:out value="${lv.count}"/></b><span><c:out value="${lv.label}"/></span></li>
            </c:forEach>
        </ul>
        <c:if test="${seesWholeAgency and reportGrades.overCap}"><p class="callout sec-gap" role="status"><svg class="ic"><use href="#i-alert"/></svg>
            <span>Số cán bộ xếp loại xuất sắc đang vượt hạn mức: không quá 20% số cán bộ hoàn thành tốt (tối đa <c:out value="${reportGrades.excellentCap}"/> người). Lãnh đạo cần cân nhắc khi chốt xếp loại.</span></p></c:if>
    </div>
</section>

<section class="card" aria-labelledby="kpi-h">
    <div class="card-h"><h2 id="kpi-h">Bảng chấm điểm theo cán bộ</h2><span class="meta">Sắp theo điểm từ cao xuống thấp</span></div>
    <div class="tbl-wrap">
    <table class="tbl kpi-tbl">
        <caption class="sr-only">Điểm KPI và các chỉ số theo người phụ trách</caption>
        <%@ include file="parts/kpi-head.jspf" %>
        <tbody>
        <c:set var="pre" value="ct-"/><c:forEach var="row" items="${report}" varStatus="st">
            <tr><td class="kpi-no num"><c:out value="${st.count}"/></td><th scope="row"><t:av uid="${row.id}" name="${true}"/></th><%@ include file="parts/kpi-cells.jspf" %></tr>
        </c:forEach>
        </tbody>
        <c:if test="${not empty report}"><c:set var="row" value="${tot}"/>
        <tfoot><tr><th scope="row" colspan="2">Toàn bộ phạm vi<span class="kpi-sub"><c:out value="${tot.people}"/> cán bộ, <c:out value="${tot.total}"/> việc</span></th><%@ include file="parts/kpi-cells.jspf" %></tr></tfoot>
        </c:if>
    </table>
    </div>
    <c:if test="${empty report}"><p class="empty">Chưa có dữ liệu báo cáo trong phạm vi của bạn.</p></c:if>
</section>

<section class="card" aria-labelledby="dept-h">
    <div class="card-h"><h2 id="dept-h">Tổng hợp theo phòng ban</h2><span class="meta">Điểm phòng tính trên tổng số việc của cả phòng</span></div>
    <div class="tbl-wrap">
    <table class="tbl kpi-tbl">
        <caption class="sr-only">Điểm KPI và các chỉ số theo phòng ban</caption>
        <c:set var="dept" value="${true}"/><c:set var="pre" value="pb-"/><%@ include file="parts/kpi-head.jspf" %>
        <tbody>
        <c:forEach var="row" items="${reportDepartments}" varStatus="st">
            <tr><td class="kpi-no num"><c:out value="${st.count}"/></td><th scope="row"><c:out value="${row.person}"/><span class="kpi-sub"><c:out value="${row.people}"/> cán bộ, <c:out value="${row.total}"/> việc</span></th><%@ include file="parts/kpi-cells.jspf" %></tr>
        </c:forEach>
        </tbody>
    </table>
    </div>
    <c:if test="${empty reportDepartments}"><p class="empty">Chưa có dữ liệu phòng ban trong phạm vi của bạn.</p></c:if>
</section>

<%-- Khung bên xem chi tiết việc: popover của trình duyệt, không cần JavaScript; bấm ngoài khung hoặc Esc để đóng. --%>
<c:set var="dept" value="${false}"/><c:set var="pre" value="ct-"/>
<c:forEach var="row" items="${report}"><%@ include file="parts/kpi-panel.jspf" %></c:forEach>
<c:set var="dept" value="${true}"/><c:set var="pre" value="pb-"/>
<c:forEach var="row" items="${reportDepartments}"><%@ include file="parts/kpi-panel.jspf" %></c:forEach>

<section class="card" aria-labelledby="rule-h">
    <div class="card-h"><h2 id="rule-h">Cách chấm điểm</h2><span class="meta">Theo Nghị định 335/2025/NĐ-CP, áp dụng từ 01/01/2026</span></div>
    <dl class="card-b facts">
        <dt>Điểm KPI (0–100)</dt><dd>50% tỷ lệ đúng hạn + 30% tỷ lệ hoàn thành + 20% chất lượng (tỷ lệ lần nộp không bị trả). Ba phần này ứng với tiến độ, số lượng và chất lượng sản phẩm trong phần kết quả thực hiện nhiệm vụ. Chưa có việc nào chốt hạn (đã duyệt hoặc đã trễ) thì điểm là 0 và chưa xếp loại.</dd>
        <dt>Mốc tính hạn</dt><dd>Việc chờ duyệt so mốc nộp gần nhất; việc đã duyệt so mốc duyệt cuối; việc đang làm so thời điểm hiện tại.</dd>
        <dt>Xếp loại</dt><dd>Từ 90 điểm: hoàn thành xuất sắc. Từ 70: hoàn thành tốt. Từ 50: hoàn thành. Dưới 50: không hoàn thành. Số xuất sắc không quá 20% số hoàn thành tốt trong cùng cơ quan.</dd>
        <dt>Kỳ theo dõi</dt><dd>Nghị định theo dõi theo tháng hoặc quý; điểm năm là trung bình cộng các kỳ. Kết quả quý dùng để chi thu nhập tăng thêm và tiền thưởng. Trang này tính trên mọi việc trong phạm vi, chưa chia theo kỳ.</dd>
        <dt>Khác với nghị định</dt><dd>Nghị định lấy trung bình cộng ba tiêu chí số lượng, chất lượng, tiến độ (mỗi tiêu chí ngang nhau). Phần mềm dùng trọng số 50/30/20 theo yêu cầu của dự án để nhấn mạnh tiến độ.</dd>
        <dt>Phần hệ thống không chấm</dt><dd>Tiêu chí chung (phẩm chất, kỷ luật, thái độ phục vụ) do lãnh đạo nhận xét. Cán bộ bị kỷ luật trong năm xếp không hoàn thành nhiệm vụ dù điểm cao.</dd>
        <dt>Ai chốt xếp loại</dt><dd>Cán bộ tự đánh giá, trưởng phòng nhận xét, Chủ tịch UBND xã quyết định. Xếp loại của người đứng đầu không cao hơn xếp loại của cơ quan.</dd>
    </dl>
</section>
<%@ include file="parts/footer.jspf" %>
