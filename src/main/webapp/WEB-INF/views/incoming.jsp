<%@ include file="parts/header.jspf" %>
<a class="vb-ve" href="<c:url value='/van-ban?huong=in'/>"><svg class="ic" aria-hidden="true"><use href="#i-left"/></svg>Kho văn bản</a>
<div class="phead"><div class="phead-t"><h1>Tiếp nhận văn bản đến</h1></div></div>
<div class="grid-2">
<form class="card" method="post" action="<c:url value='/thao-tac'/>" enctype="multipart/form-data" data-tiep-nhan>
    <div class="tha-lon" data-tha>
        <span class="hinh-tep" aria-hidden="true">VB</span>
        <p><b data-ten-tep>Thả tệp văn bản vào đây</b><span class="hint" data-trang-thai role="status">Tệp Word (.docx), PDF hoặc .txt sẽ được đọc để điền sẵn các ô bên dưới. Tệp được lưu cùng văn bản khi ghi sổ.</span></p>
        <label class="btn btn-p">Chọn tệp<input class="sr-only" type="file" name="files" accept=".pdf,.doc,.docx,.txt,image/png,image/jpeg"></label>
    </div>
    <div class="card-h"><h2>Thông tin ghi sổ</h2></div>
    <div class="card-b form">
        <%@ include file="parts/command.jspf" %>
        <input type="hidden" name="action" value="registerIncoming">
        <input type="hidden" name="variant" value="<c:out value='${sample.key}'/>">
        <div class="form-grid">
            <div class="fld"><label for="no">Số, ký hiệu</label><input id="no" name="no" value="<c:out value='${sample.reference}'/>" maxlength="200" required placeholder="Ví dụ: 3204/SVHTTDL-QLVH"></div>
            <div class="fld"><label for="issued">Ngày ban hành</label><input id="issued" name="issued" type="date" value="<c:out value='${today}'/>" required></div>
        </div>
        <div class="fld"><label for="issuer">Cơ quan gửi</label><input id="issuer" name="issuer" value="${empty sample ? '' : 'UBND tỉnh Nghệ An'}" required></div>
        <div class="fld"><label for="title">Trích yếu</label><input id="title" name="title" value="<c:out value='${sample.title}'/>" maxlength="300" required></div>
        <div class="fld"><label for="summary">Tóm tắt nội dung</label><textarea id="summary" name="summary" rows="6" maxlength="4000" aria-describedby="summary-note"><c:out value="${sample.summary}"/></textarea>
            <span class="hint" id="summary-note">Ghi các yêu cầu chính, mỗi ý một dòng. Lãnh đạo dùng phần này để tách việc.</span></div>
        <div class="fld vb-o-han"><label for="due">Hạn xử lý</label>
            <input id="due" name="due" type="datetime-local" value="<c:out value='${sample.key eq "dated" ? tomorrow : ""}'/>" aria-describedby="due-note">
            <span class="hint" id="due-note">Để trống nếu văn bản không ghi hạn.</span></div>
    </div>
    <div class="card-f form-foot"><button class="btn btn-p" type="submit">Ghi sổ đến</button><span class="hint">Kiểm tra lại các ô vừa điền trước khi ghi sổ.</span></div>
</form>
<aside class="col">
    <section class="card" aria-labelledby="nd-h" data-tep-den hidden>
        <div class="card-h"><h2 id="nd-h">Nội dung tệp</h2><button class="btn btn-sm" type="button" data-xem-lon>Xem cỡ lớn</button></div>
        <div class="xem-den" data-noi-dung></div>
    </section>
    <section class="card" aria-labelledby="nv-h" data-viec-den hidden>
        <div class="card-h"><h2 id="nv-h">Nhiệm vụ tìm thấy</h2></div>
        <ul class="rows viec-den"></ul>
        <p class="card-f muted">Các ý này đã được ghi vào phần tóm tắt. Lãnh đạo dùng chúng để tách và giao việc sau khi văn bản vào sổ.</p>
    </section>
    <section class="card">
        <details class="mau-cv"<c:if test="${not empty sample}"> open</c:if>><summary>Chưa có tệp, dùng công văn mẫu</summary>
        <c:if test="${not empty sample}"><p class="card-b"><a href="<c:url value='/van-ban/tiep-nhan'/>">Bỏ mẫu, tự nhập</a></p></c:if>
        <ul class="rows">
        <c:forEach var="m" items="${samples}">
            <c:url value="/van-ban/tiep-nhan" var="mauUrl"><c:param name="mau" value="${m.key}"/></c:url>
            <li class="row"><div class="row-t"><a href="<c:out value='${mauUrl}'/>" <c:if test="${m eq sample}">aria-current="true"</c:if>><c:out value="${m.title}"/></a>
                <span class="row-m">${m.key eq 'dated' ? 'Có ghi rõ hạn' : 'Hạn cần xác nhận'}</span></div><c:if test="${m eq sample}"><span class="tag tag-acc">Đang dùng</span></c:if></li>
        </c:forEach>
        </ul>
        <c:if test="${not empty sample}">
        <div class="card-f">
            <dl class="facts">
                <dt>Việc đề xuất</dt><dd><c:out value="${sample.task}"/></dd>
                <dt>Kết quả cần nộp</dt><dd><c:out value="${sample.result}"/></dd>
                <dt>Căn cứ</dt><dd><c:out value="${sample.evidence}"/></dd>
            </dl>
            <c:url value="/van-ban/mau" var="source"><c:param name="sample" value="${sample.key}"/></c:url>
            <a class="vb-ve" href="<c:out value='${source}'/>"><svg class="ic" aria-hidden="true"><use href="#i-download"/></svg>Tải nội dung công văn</a>
        </div>
        </c:if>
        </details>
    </section>
</aside>
</div>
<script src="<c:url value='/assets/tiep-nhan.js?v=${v}'/>" defer></script>
<%@ include file="parts/footer.jspf" %>
