<%@ include file="parts/header.jspf" %>
<%-- Thống kê, báo cáo --%>
<c:set var="tot" value="${reportTotal}"/>
<c:set var="tuyChon" value="${period.khoa() eq 'tuy-chon'}"/>
<c:set var="phamVi" value="${not empty people[reportFilter.person] ? people[reportFilter.person]
    : not empty departments[reportFilter.dept] ? departments[reportFilter.dept] : seesWholeAgency ? tenant.name : 'Công việc bạn được xem'}"/>
<c:url value="/bao-cao/xuat" var="xuatUrl"><c:param name="ky" value="${period.khoa()}"/>
    <c:if test="${tuyChon and not empty period.tu()}"><c:param name="tu" value="${period.tu()}"/></c:if>
    <c:if test="${tuyChon and not empty period.den()}"><c:param name="den" value="${period.den()}"/></c:if>
    <c:if test="${not empty reportFilter.dept}"><c:param name="phong" value="${reportFilter.dept}"/></c:if>
    <c:if test="${not empty reportFilter.person}"><c:param name="nguoi" value="${reportFilter.person}"/></c:if></c:url>
<div class="phead">
    <div class="phead-t"><h1>Báo cáo và chấm KPI</h1>
        <p class="psub">Điểm kết quả thực hiện nhiệm vụ, tính tự động từ công việc được giao. Đây là điểm tham khảo, xếp loại chính thức do lãnh đạo có thẩm quyền quyết định.</p>
        <p class="psub"><c:out value="${phamVi}"/>, số liệu đến <c:out value="${ui:hm(now)}"/> ngày <c:out value="${ui:d(now)}"/></p></div>
    <div class="actions">
        <a class="btn" href="<c:out value='${fn:replace(xuatUrl, "/bao-cao/xuat", "/bao-cao/in")}'/>">In báo cáo</a>
        <c:if test="${canExport}"><a class="btn btn-p" href="<c:out value='${xuatUrl}'/>"><svg class="ic" aria-hidden="true"><use href="#i-download"/></svg>Xuất Excel</a></c:if>
    </div>
</div>

<form class="loc" method="get" action="<c:url value='/bao-cao'/>" data-loc-bao-cao>
    <label class="fld"><span class="lbl">Kỳ báo cáo</span><select name="ky">
        <c:forEach var="k" items="${periods}"><option value="${k.khoa()}" <c:if test="${k.khoa() eq period.khoa()}">selected</c:if>><c:out value="${k.nhan()}"/></option></c:forEach>
        <option value="tuy-chon" <c:if test="${tuyChon}">selected</c:if>>Chọn ngày</option></select></label>
    <div class="fld ngay"><label for="tu">Từ ngày</label><input id="tu" name="tu" type="date" value="<c:out value='${tuyChon ? period.tu() : ""}'/>"></div>
    <div class="fld ngay"><label for="den">Đến ngày</label><input id="den" name="den" type="date" value="<c:out value='${tuyChon ? period.den() : ""}'/>"></div>
    <label class="fld"><span class="lbl">Phòng</span><select name="phong"><option value="">Tất cả phòng</option>
        <c:forEach var="d" items="${departments}"><option value="<c:out value='${d.key}'/>" <c:if test="${d.key eq reportFilter.dept}">selected</c:if>><c:out value="${d.value}"/></option></c:forEach></select></label>
    <label class="fld"><span class="lbl">Cán bộ</span><select name="nguoi"><option value="">Tất cả ${fn:length(reportPeople)} cán bộ</option>
        <c:set var="coTrongDanhSach" value="${false}"/>
        <c:forEach var="p" items="${reportPeople}"><c:if test="${p.id eq reportFilter.person}"><c:set var="coTrongDanhSach" value="${true}"/></c:if>
            <option value="<c:out value='${p.id}'/>" <c:if test="${p.id eq reportFilter.person}">selected</c:if>><c:out value="${p.name}"/></option></c:forEach>
        <%-- Người đang chọn không thuộc phòng đang chọn --%>
        <c:if test="${not empty reportFilter.person and not coTrongDanhSach}"><option value="<c:out value='${reportFilter.person}'/>" selected><c:out value="${people[reportFilter.person]}" default="Không rõ"/></option></c:if></select></label>
    <button class="btn" type="submit">Xem</button>
    <p class="do loi" role="alert" hidden>Từ ngày phải trước hoặc bằng đến ngày.</p>
</form>

<c:set var="s" value="${reportSummary}"/>
<c:choose><c:when test="${s.total eq 0}"><p class="card empty">Không có công việc nào trong phần bạn chọn. Hãy đổi kỳ, phòng hoặc cán bộ.</p></c:when><c:otherwise>
<p class="tom-tat"><c:out value="${period.khongGioiHan() ? 'Từ trước đến nay' : period.nhan()}"/>, đã làm xong <b><c:out value="${s.done}"/> trong <c:out value="${s.total}"/> việc</b>.
    <c:choose><c:when test="${s.judged gt 0}">Trong <c:out value="${s.judged}"/> việc đã đến hạn xét có <c:out value="${s.onTime}"/> việc đúng hạn, đạt <b><c:out value="${s.onTimePct}"/>%</b>.</c:when>
        <c:otherwise>Chưa có việc nào đến hạn xét.</c:otherwise></c:choose>
    <c:if test="${s.late gt 0}">Có <b class="do"><c:out value="${s.late}"/> việc trễ hạn</b><c:if test="${s.openLate eq 0}">, đã làm xong.</c:if><c:if test="${s.doneLate eq 0}">, vẫn còn mở.</c:if><c:if test="${s.openLate gt 0 and s.doneLate gt 0}">,
        gồm <c:out value="${s.doneLate}"/> việc xong trễ và <c:out value="${s.openLate}"/> việc còn mở.</c:if></c:if>
    <c:if test="${s.submitted gt 0}">Cán bộ nộp kết quả <c:out value="${s.submitted}"/> lần<c:if test="${s.returned gt 0}">, <b><c:out value="${s.returned}"/> lần bị trả bổ sung</b>.</c:if><c:if test="${s.returned eq 0}">, không lần nào bị trả.</c:if></c:if></p>

<c:if test="${not empty report}">
<section class="card" aria-labelledby="phan-bo">
    <div class="card-h"><h2 id="phan-bo">Phân bố xếp loại cán bộ</h2><span class="muted">${fn:length(report)} cán bộ có việc<c:if test="${reportGrades.ungraded gt 0}">, ${reportGrades.ungraded} người chưa xếp loại</c:if></span></div>
    <div class="card-b">
        <ul class="phan-bo"><c:forEach var="lv" items="${reportGrades.levels}"><li class="loai-${lv.key}"><b>${lv.count}</b><span><c:out value="${lv.label}"/></span></li></c:forEach></ul>
        <c:if test="${seesWholeAgency and reportGrades.overCap}"><p class="callout sec-gap" role="status"><svg class="ic" aria-hidden="true"><use href="#i-alert"/></svg><span>Số cán bộ xếp loại xuất sắc đang vượt hạn mức: không quá 20% số cán bộ hoàn thành tốt (tối đa ${reportGrades.excellentCap} người). Lãnh đạo cần cân nhắc khi chốt xếp loại.</span></p></c:if>
    </div>
</section>

<%-- dept: đang in bảng phòng hay bảng cán bộ; pre: tiền tố id của khung chi tiết --%>
<c:set var="dept" value="${false}"/><c:set var="pre" value="ct-"/>
<section class="card" aria-labelledby="theo-nguoi">
    <div class="card-h"><h2 id="theo-nguoi">Bảng chấm điểm theo cán bộ</h2><span class="muted">Sắp theo điểm từ cao xuống thấp</span></div>
    <div class="tbl-wrap"><table class="tbl kpi">
        <%@ include file="parts/kpi-head.jspf" %>
        <tbody><c:forEach var="row" items="${report}" varStatus="st"><tr><td class="c-stt">${st.count}</td><th scope="row"><t:av uid="${row.id}" name="${true}"/></th><%@ include file="parts/kpi-cells.jspf" %></tr></c:forEach></tbody>
        <c:set var="row" value="${tot}"/>
        <tfoot><tr><th scope="row" colspan="2">${fn:length(reportDepartments) eq 1 ? 'Cả phòng' : 'Toàn bộ phạm vi'}<span class="phu"><c:out value="${tot.people}"/> cán bộ, <c:out value="${tot.total}"/> việc</span></th><%@ include file="parts/kpi-cells.jspf" %></tr></tfoot>
    </table></div>
</section>
<c:forEach var="row" items="${report}"><%@ include file="parts/kpi-panel.jspf" %></c:forEach>

<c:set var="dept" value="${true}"/><c:set var="pre" value="pb-"/>
<section class="card" aria-labelledby="theo-phong">
    <div class="card-h"><h2 id="theo-phong">Tổng hợp theo phòng ban</h2><span class="muted">Điểm phòng tính trên tổng số việc của cả phòng</span></div>
    <div class="tbl-wrap"><table class="tbl kpi">
        <%@ include file="parts/kpi-head.jspf" %>
        <tbody><c:forEach var="row" items="${reportDepartments}" varStatus="st"><tr><td class="c-stt">${st.count}</td><th scope="row"><c:out value="${row.person}"/><span class="phu"><c:out value="${row.people}"/> cán bộ, <c:out value="${row.total}"/> việc</span></th><%@ include file="parts/kpi-cells.jspf" %></tr></c:forEach></tbody>
    </table></div>
</section>
<c:forEach var="row" items="${reportDepartments}"><%@ include file="parts/kpi-panel.jspf" %></c:forEach>
</c:if>

<div class="bd-hang bd-hai">
    <c:set var="tr" value="${reportTrend}"/><c:set var="dau" value="${tr.points[0]}"/><c:set var="cuoi" value="${tr.points[fn:length(tr.points) - 1]}"/>
    <section class="card bd" aria-labelledby="xu-huong">
        <h2 id="xu-huong">Việc giao vào và việc làm xong, cộng dồn</h2>
        <div class="cuon" tabindex="0" role="group" aria-label="Biểu đồ cộng dồn, cuộn ngang để xem hết">
        <svg class="xu-huong" viewBox="0 0 ${tr.width} ${tr.height}" role="img" aria-label="Từ tuần ${dau.label} đến tuần ${cuoi.label}: việc đã giao từ ${dau.assigned} lên ${cuoi.assigned}, việc đã xong từ ${dau.done} lên ${cuoi.done}, còn ${tr.open} việc mở.">
            <c:forEach var="k" items="${tr.ticks}"><line class="luoi" x1="${tr.left}" x2="${tr.right}" y1="${k.y}" y2="${k.y}"/><text x="${tr.left - 8}" y="${k.y + 4}" text-anchor="end">${k.value}</text></c:forEach>
            <polygon class="vung" points="${tr.area}"/>
            <polyline class="d-giao" points="${tr.assignedLine}"/><polyline class="d-xong" points="${tr.doneLine}"/>
            <c:forEach var="p" items="${tr.points}">
                <circle class="c-giao" cx="${p.x}" cy="${p.assignedY}" r="4"><title>Tuần ${p.label}: đã giao ${p.assigned} việc</title></circle>
                <circle class="c-xong" cx="${p.x}" cy="${p.doneY}" r="4"><title>Tuần ${p.label}: đã xong ${p.done} việc</title></circle>
                <text x="${p.x}" y="${tr.labelY}" text-anchor="middle">${p.label}</text></c:forEach>
            <text class="so" x="${tr.right + 12}" y="${tr.assignedLabelY + 5}">${tr.assigned} đã giao</text>
            <text class="so" x="${tr.right + 12}" y="${tr.doneLabelY + 5}">${tr.done} đã xong</text>
            <c:if test="${fn:length(tr.points) gt 1 and cuoi.doneY - cuoi.assignedY gt 44}"><text class="so con-mo" x="${tr.right - 8}" y="${tr.openY + 5}" text-anchor="end">${tr.open} còn mở</text></c:if>
        </svg></div>
    </section>

    <section class="card bd" aria-labelledby="trang-thai">
        <h2 id="trang-thai">Trạng thái</h2>
        <div class="tron">
            <svg width="150" height="150" viewBox="0 0 160 160" aria-hidden="true">
                <c:forEach var="p" items="${reportStatus.parts}"><c:if test="${p.count gt 0}"><circle class="cung mau-${p.key}" cx="80" cy="80" r="62" stroke-width="24" pathLength="100" stroke-dasharray="${p.dash}" stroke-dashoffset="${p.offset}"/></c:if></c:forEach>
                <text class="tong" x="80" y="84" text-anchor="middle">${reportStatus.total}</text><text x="80" y="104" text-anchor="middle">công việc</text>
            </svg>
            <ul><c:forEach var="p" items="${reportStatus.parts}"><li><span class="o mau-${p.key}"></span><span><c:out value="${statuses[p.key]}"/></span><b>${p.count}</b></li></c:forEach></ul>
        </div>
    </section>
</div>
</c:otherwise></c:choose>

<div class="bd-hang bd-ba">
    <c:if test="${not empty reportPriority}">
    <section class="card bd" aria-labelledby="uu-tien">
        <h2 id="uu-tien">Theo mức ưu tiên</h2>
        <ul class="ds-uu-tien"><c:forEach var="m" items="${reportPriority}">
            <li><div><t:pri pr="${m.key}"/><b>${m.count}</b></div>
                <div class="o-hang" aria-hidden="true"><c:forEach var="q" items="${m.squares}"><span class="o mau-${q.st}" title="<c:out value='${q.title}'/>, <c:out value='${statuses[q.st]}'/>"></span></c:forEach></div></li></c:forEach></ul>
        <ul class="chu-thich" aria-hidden="true"><c:forEach var="p" items="${reportStatus.parts}"><li><span class="o mau-${p.key}"></span><c:out value="${statuses[p.key]}"/></li></c:forEach></ul>
    </section>
    </c:if>
    <c:if test="${s.total gt 0 or reportSenders.total gt 0}">
    <section class="card bd" aria-labelledby="noi-gui">
        <h2 id="noi-gui"><c:out value="${reportSenders.total}"/> văn bản đến theo nơi gửi</h2>
        <c:choose><c:when test="${empty reportSenders.rows}"><p class="muted">Không có văn bản đến trong kỳ này.</p></c:when><c:otherwise>
        <ul class="ds-noi-gui"><c:forEach var="n" items="${reportSenders.rows}">
            <li><div><span><c:out value="${n.name}"/></span><b>${n.count}</b></div><svg class="thanh${n.other ? ' khac' : ''}" width="${n.pct}%" height="10" aria-hidden="true"></svg></li></c:forEach></ul>
        <c:if test="${not empty reportFilter.person}"><p class="hint sec-gap">Tính chung cả phòng, không theo từng cán bộ.</p></c:if>
        </c:otherwise></c:choose>
    </section>
    </c:if>
</div>

<section class="card" aria-labelledby="cach-cham">
    <div class="card-h"><h2 id="cach-cham">Cách chấm điểm</h2><span class="muted">Theo Nghị định 335/2025/NĐ-CP, áp dụng từ 01/01/2026</span></div>
    <dl class="card-b facts cach-cham">
        <dt>Điểm KPI (0 đến 100)</dt><dd>50% tỷ lệ đúng hạn, 30% tỷ lệ hoàn thành và 20% chất lượng (tỷ lệ lần nộp không bị trả). Ba phần này ứng với tiến độ, số lượng và chất lượng sản phẩm trong phần kết quả thực hiện nhiệm vụ. Chưa có việc nào chốt hạn thì chưa có điểm và chưa xếp loại.</dd>
        <dt>Mốc tính hạn</dt><dd>Việc chờ duyệt so mốc nộp gần nhất, việc đã duyệt so mốc duyệt cuối, việc đang làm so thời điểm hiện tại.</dd>
        <dt>Xếp loại</dt><dd>Từ 90 điểm là hoàn thành xuất sắc, từ 70 là hoàn thành tốt, từ 50 là hoàn thành, dưới 50 là không hoàn thành. Số xuất sắc không quá 20% số hoàn thành tốt trong cùng cơ quan.</dd>
        <dt>Kỳ theo dõi</dt><dd>Nghị định theo dõi theo tháng hoặc quý, điểm năm là trung bình cộng các kỳ. Chọn kỳ ở đầu trang: một kỳ tính các việc có ngày giao, hạn hoặc ngày xong nằm trong kỳ.</dd>
        <dt>Khác với nghị định</dt><dd>Nghị định lấy trung bình cộng ba tiêu chí số lượng, chất lượng, tiến độ. Bảng này dùng tỷ lệ 50, 30 và 20 để coi trọng tiến độ.</dd>
        <dt>Phần không chấm ở đây</dt><dd>Phẩm chất, kỷ luật và thái độ phục vụ do lãnh đạo nhận xét. Cán bộ bị kỷ luật trong năm xếp không hoàn thành nhiệm vụ dù điểm cao.</dd>
        <dt>Ai chốt xếp loại</dt><dd>Cán bộ tự đánh giá, trưởng phòng nhận xét, Chủ tịch UBND xã quyết định. Xếp loại của người đứng đầu không cao hơn xếp loại của cơ quan.</dd>
    </dl>
</section>
<script src="<c:url value='/assets/bao-cao.js?v=${v}'/>" defer></script>
<%@ include file="parts/footer.jspf" %>
