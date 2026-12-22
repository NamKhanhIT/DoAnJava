<%@ include file="parts/header.jspf" %>
<%-- Soạn văn bản đi: tờ giấy A4 bên trái là chỗ gõ, thông tin văn bản bên phải --%>
<link rel="stylesheet" href="<c:url value='/assets/css/giay.css?v=${v}'/>">
<a class="vb-ve" href="<c:url value='/van-ban?huong=out'/>"><svg class="ic" aria-hidden="true"><use href="#i-left"/></svg>Văn bản đi</a>
<div class="phead"><div class="phead-t"><h1>${empty draft.id ? 'Soạn văn bản đi' : 'Sửa bản dự thảo'}</h1></div>
    <div class="actions"><a class="btn" href="#chon-mau"><svg class="ic" aria-hidden="true"><use href="#i-doc"/></svg>Chọn mẫu</a></div></div>

<dialog class="truot" id="chon-mau" aria-labelledby="mau-h">
    <div class="card-h"><h2 id="mau-h">Chọn mẫu văn bản</h2><a class="btn btn-g btn-ic" href="#noi-dung" data-dong-truot aria-label="Đóng danh sách mẫu"><svg class="ic" aria-hidden="true"><use href="#i-close"/></svg></a></div>
    <div class="card-b mau-vb">
        <p class="muted">Mẫu theo Phụ lục III Nghị định 30/2020/NĐ-CP. Dấu … là chỗ cần điền.</p>
        <c:forEach var="loai" items="${loaiVanBan}">
        <section><h3><c:out value="${loai}"/></h3><ul><c:forEach var="m" items="${mauVanBan}"><c:if test="${m.loai eq loai}">
            <li><a href="<c:url value='/van-ban/soan?mau=${m.ma}'/>" data-mau="<c:out value='${m.ma}'/>"><b><c:out value="${m.ten}"/></b><span><c:out value="${m.moTa}"/></span></a></li></c:if></c:forEach></ul></section>
        </c:forEach>
    </div>
</dialog>

<form class="soan" method="post" action="<c:url value='/thao-tac'/>" data-soan data-giay="<c:url value='/van-ban/giay'/>" data-moi="${empty draft}" data-cac-mau="<c:out value='${mauJson}'/>">
<%@ include file="parts/command.jspf" %>
<input type="hidden" name="action" value="saveOutgoing">
<input type="hidden" name="id" value="<c:out value='${draft.id}'/>">
<input type="hidden" name="date" value="<c:out value='${empty draft.date ? today : draft.date}'/>">
<div class="soan-trai">
    <div class="soan-thanh" role="toolbar" aria-label="Công cụ soạn thảo" hidden>
        <button type="button" data-lenh="bold" title="Đậm (Ctrl+B)"><b>Đậm</b></button>
        <button type="button" data-lenh="italic" title="Nghiêng (Ctrl+I)"><i>Nghiêng</i></button><span class="vach"></span>
        <button type="button" data-chen="cancu">Căn cứ</button><button type="button" data-chen="dieu">Điều</button><button type="button" data-chen="bang">Bảng</button>
        <span class="trong-bang" hidden><button type="button" data-bang="them-hang">Thêm hàng</button><button type="button" data-bang="them-cot">Thêm cột</button><button type="button" data-bang="xoa-hang">Xóa hàng</button><button type="button" data-bang="xoa-cot">Xóa cột</button></span><span class="vach"></span>
        <button type="button" data-lui title="Hoàn tác (Ctrl+Z)">Hoàn tác</button><button type="button" data-toi title="Làm lại (Ctrl+Y)">Làm lại</button>
        <button type="button" class="cho-trong" data-cho-trong hidden></button>
    </div>
    <div class="soan-nen"><t:giay g="${giay}"/></div>
    <div class="fld soan-tho"><label for="body">Nội dung, mỗi dòng một đoạn</label><textarea id="body" name="body" rows="24" maxlength="20000" required><c:out value="${draft.body}"/></textarea></div>
</div>
<aside class="soan-phai">
    <section class="card"><div class="card-h"><h2>Thông tin văn bản</h2></div>
        <div class="card-b form">
            <div class="fld"><label for="type">Loại văn bản</label><select id="type" name="type" required>
                <c:set var="docType" value="${empty draft.type ? 'Công văn' : draft.type}"/>
                <c:forEach var="t" items="${loaiVanBan}"><option <c:if test="${docType eq t}">selected</c:if>><c:out value="${t}"/></option></c:forEach></select></div>
            <div class="fld"><label for="title">Trích yếu</label><textarea id="title" name="title" rows="2" required maxlength="300" placeholder="Ví dụ: Phối hợp tổ chức giải chạy"><c:out value="${draft.title}"/></textarea></div>
            <div class="fld" data-kinh-gui><label for="kinhGui">Kính gửi</label><textarea id="kinhGui" name="kinhGui" rows="2" maxlength="1000" aria-describedby="kg-ghi"><c:out value="${draft.kinhGui}"/></textarea><small id="kg-ghi" class="hint">Nhiều nơi thì cách nhau bằng dấu chấm phẩy.</small></div>
            <div class="fld"><label for="to">Nơi nhận khác</label><textarea id="to" name="to" rows="3" maxlength="2000" aria-describedby="nn-ghi"><c:out value="${draft.to}"/></textarea><small id="nn-ghi" class="hint">Dòng Như trên và Lưu: VT được thêm tự động.</small></div>
            <div class="fld"><label for="dept">Phòng soạn</label><select id="dept" name="dept" required>
                <c:set var="deptList" value="${not empty assignDepts ? assignDepts : workspace.depts}"/>
                <c:set var="phongDaCo" value="${false}"/><c:set var="phongChon" value="${empty draft.dept ? account.dept : draft.dept}"/>
                <c:forEach var="dept" items="${deptList}"><c:if test="${dept.id eq phongChon}"><c:set var="phongDaCo" value="${true}"/></c:if>
                    <option value="<c:out value='${dept.id}'/>" <c:if test="${dept.id eq phongChon}">selected</c:if>><c:out value="${dept.name}"/></option></c:forEach>
                <c:if test="${not phongDaCo}"><option value="<c:out value='${phongChon}'/>" selected><c:out value="${departments[phongChon]}"/></option></c:if></select></div>
            <div class="fld"><label for="approver">Người duyệt và ký</label><select id="approver" name="approver" required>
                <option value="">Chọn người ký</option>
                <c:forEach var="person" items="${not empty approverCandidates ? approverCandidates : workspace.users}"><c:if test="${person.id ne account.id and person.status eq 'active'}">
                    <option value="<c:out value='${person.id}'/>" <c:if test="${person.id eq draft.approver}">selected</c:if>><c:out value="${person.name}"/>, <c:out value="${person.title}"/></option>
                </c:if></c:forEach></select></div>
            <div class="fld"><label for="thamQuyen">Thẩm quyền ban hành</label><select id="thamQuyen" name="thamQuyen">
                <option value="">Ủy ban nhân dân xã (TM.)</option><option value="CT" <c:if test="${draft.thamQuyen eq 'CT'}">selected</c:if>>Chủ tịch Ủy ban nhân dân xã</option></select></div>
            <div class="fld"><label for="urgency">Độ khẩn</label><select id="urgency" name="urgency">
                <c:forEach var="k" items="${doKhan}"><option <c:if test="${draft.urgency eq k}">selected</c:if>><c:out value="${k}"/></option></c:forEach></select></div>
            <div class="fld"><label for="summary">Tóm tắt, không bắt buộc</label><textarea id="summary" name="summary" rows="2" maxlength="2000"><c:out value="${draft.summary}"/></textarea></div>
        </div></section>
    <section class="card" aria-live="polite"><div class="card-h"><h2>Soát thể thức</h2></div><div class="card-b"><t:soatThe ds="${soat}"/></div></section>
    <p class="hint">Số và ngày ban hành do văn thư cấp sau khi lãnh đạo ký.</p>
    <div class="soan-luu"><button class="btn" type="submit">Lưu dự thảo</button><button class="btn btn-p" type="submit" name="trinh" value="1">Lưu và trình duyệt</button></div>
</aside>
</form>
<script src="<c:url value='/assets/soan-van-ban.js?v=${v}'/>" defer></script>
<%@ include file="parts/footer.jspf" %>
