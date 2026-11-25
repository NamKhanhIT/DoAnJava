<%@ include file="parts/header.jspf" %>
<div class="phead">
    <div class="phead-t"><p class="eyebrow">Văn thư</p><h1>Tiếp nhận văn bản đến</h1>
        <p class="psub">Kiểm tra kết quả trích xuất, sửa nếu cần rồi ghi sổ. Hệ thống chặn ghi trùng theo số/ký hiệu, cơ quan gửi và ngày văn bản.</p></div>
    <a class="btn btn-g" href="<c:url value='/van-ban'/>">Sổ văn bản</a>
</div>
<nav class="tabs" aria-label="Công văn mẫu">
    <c:url value="/van-ban/tiep-nhan" var="dated"><c:param name="mau" value="dated"/></c:url>
    <c:url value="/van-ban/tiep-nhan" var="review"><c:param name="mau" value="review"/></c:url>
    <a class="tab" href="<c:out value='${dated}'/>" <c:if test="${sample.key eq 'dated'}">aria-current="page"</c:if>>Mẫu có hạn ghi rõ</a>
    <a class="tab" href="<c:out value='${review}'/>" <c:if test="${sample.key eq 'review'}">aria-current="page"</c:if>>Mẫu cần xác nhận hạn</a>
</nav>
<div class="grid-2">
<form class="card" method="post" action="<c:url value='/thao-tac'/>">
    <div class="card-h"><h2>Thông tin ghi sổ</h2></div>
    <div class="card-b form">
        <%@ include file="parts/command.jspf" %>
        <input type="hidden" name="action" value="registerIncoming">
        <input type="hidden" name="variant" value="<c:out value='${sample.key}'/>">
        <div class="form-grid">
            <div class="fld"><label for="no">Số/ký hiệu</label><input id="no" name="no" value="<c:out value='${sample.reference}'/>" maxlength="200" required></div>
            <div class="fld"><label for="issued">Ngày ban hành</label><input id="issued" name="issued" type="date" value="<c:out value='${today}'/>" required></div>
        </div>
        <div class="fld"><label for="issuer">Cơ quan gửi</label><input id="issuer" name="issuer" value="Cơ quan cấp tỉnh mô phỏng" required></div>
        <div class="fld"><label for="title">Trích yếu</label><input id="title" name="title" value="<c:out value='${sample.title}'/>" maxlength="300" required></div>
        <div class="fld"><label for="due">Hạn ghi nhận</label>
            <input id="due" name="due" type="datetime-local" value="<c:out value='${sample.key eq "dated" ? tomorrow : ""}'/>" aria-describedby="due-note">
            <span class="hint" id="due-note">Để trống khi văn bản còn cần xác nhận mốc tính hạn — hồ sơ sẽ mang nhãn <b>Cần xác nhận</b>.</span></div>
    </div>
    <div class="card-f form-foot"><button class="btn btn-p" type="submit"><svg class="ic"><use href="#i-inbox"/></svg>Ghi sổ đến</button></div>
</form>
<aside class="col">
    <section class="card">
        <div class="card-h"><h2>Kết quả phân tích</h2><span class="tag tag-sim">Mô phỏng AI</span></div>
        <div class="card-b">
            <dl class="facts">
                <dt>Tóm tắt</dt><dd><c:out value="${sample.summary}"/></dd>
                <dt>Nhiệm vụ đề xuất</dt><dd><c:out value="${sample.task}"/></dd>
                <dt>Kết quả cần nộp</dt><dd><c:out value="${sample.result}"/></dd>
                <dt>Căn cứ</dt><dd><c:out value="${sample.evidence}"/></dd>
            </dl>
            <c:if test="${sample.key eq 'review'}"><p class="callout"><svg class="ic"><use href="#i-alert"/></svg><span>Văn bản tính hạn từ ngày xác nhận tiếp nhận. Hạn chỉ được đưa vào công việc khi người giao việc xác nhận.</span></p></c:if>
        </div>
        <div class="card-f"><c:url value="/van-ban/mau" var="source"><c:param name="sample" value="${sample.key}"/></c:url>
            <a href="<c:out value='${source}'/>"><svg class="ic ic-sm"><use href="#i-download"/></svg> Tải nội dung công văn mẫu</a></div>
    </section>
    <p class="callout info"><svg class="ic"><use href="#i-spark"/></svg><span>Kết quả phân tích chỉ là bản nháp có dẫn chứng. AI không tự giao việc; người có quyền xác nhận ở bước sau.</span></p>
</aside>
</div>
<%@ include file="parts/footer.jspf" %>
