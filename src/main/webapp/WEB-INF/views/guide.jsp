<%@ include file="parts/header.jspf" %>
<div class="phead">
    <div class="phead-t"><h1>Hướng dẫn sử dụng</h1><p class="psub">Đường đi của một công văn từ lúc đến cho tới khi có kết quả được duyệt, và việc của từng vai trò.</p></div>
</div>

<section class="card" aria-labelledby="flow-h">
    <div class="card-h"><h2 id="flow-h">Một công văn đi qua hệ thống</h2></div>
    <ol class="guide-flow">
        <li><b>Văn thư tiếp nhận</b><span>Ghi sổ đến, kiểm tra bản nháp đọc từ tệp, lưu đề xuất giao việc.</span><c:if test="${canImport}"><a href="<c:url value='/van-ban/tiep-nhan'/>">Tiếp nhận văn bản</a></c:if></li>
        <li><b>Lãnh đạo giao việc</b><span>Mở văn bản, xác nhận đề xuất, chọn người phụ trách, người phối hợp và hạn.</span><c:if test="${canAssign}"><a href="<c:url value='/cong-viec/giao'/>">Giao công việc</a></c:if></li>
        <li><b>Cán bộ thực hiện</b><span>Làm theo danh sách đầu việc, trao đổi trong việc, đặt nhắc việc cho mình.</span><a href="<c:url value='/cong-viec'><c:param name='pham-vi' value='mine'/></c:url>">Việc của tôi</a></li>
        <li><b>Nộp và duyệt</b><span>Cán bộ nộp kết quả. Người duyệt chấp nhận hoặc trả bổ sung có lý do.</span><a href="<c:url value='/cho-duyet'/>">Chờ tôi duyệt</a></li>
        <li><b>Báo cáo</b><span>Đúng hạn, trễ hạn và số lần bị trả được tính tự động thành điểm KPI.</span><a href="<c:url value='/bao-cao'/>">Báo cáo và KPI</a></li>
    </ol>
</section>

<div class="guide-grid">
    <section class="card"><div class="card-h"><h2>Chủ tịch</h2></div><div class="card-b"><ul class="guide-list">
        <li>Mở Văn bản đến, chọn công văn cần xử lý và giao cho người phụ trách.</li>
        <li>Đặt thời hạn và theo dõi tiến độ trong Việc tôi giao.</li>
        <li>Mở Chờ tôi duyệt để duyệt kết quả hoặc ghi rõ yêu cầu bổ sung.</li></ul></div></section>
    <section class="card"><div class="card-h"><h2>Phó Chủ tịch</h2></div><div class="card-b"><ul class="guide-list">
        <li>Giao việc, đổi hạn, đổi người làm trong phạm vi được ủy quyền.</li>
        <li>Duyệt hoặc trả kết quả; trả lại luôn phải có lý do.</li>
        <li>Mở Báo cáo điều hành để kiểm tra các việc trễ hạn trong phạm vi phụ trách.</li></ul></div></section>
    <section class="card"><div class="card-h"><h2>Công chức</h2></div><div class="card-b"><ul class="guide-list">
        <li>Bắt đầu ngày ở Tổng quan: việc nên làm trước, lịch hôm nay.</li>
        <li>Đánh dấu các bước đã hoàn thành, đính kèm kết quả, nộp khi đủ.</li>
        <li>Phản hồi lời mời họp ngay trên Lịch công tác.</li></ul></div></section>
</div>

<section class="card" aria-labelledby="kb-h">
    <div class="card-h"><h2 id="kb-h">Phím tắt và mẹo</h2></div>
    <div class="card-b"><dl class="facts">
        <dt><kbd>/</kbd></dt><dd>Đưa con trỏ vào ô tìm kiếm ở mọi màn</dd>
        <dt><kbd>Esc</kbd></dt><dd>Đóng thanh điều hướng trên điện thoại</dd>
        <dt>Lịch công tác</dt><dd>Chọn Ngày, Tuần, Tháng hoặc Danh sách; viền đỏ bên trái là trùng giờ</dd>
        <dt>Trợ lý hỏi nhanh</dt><dd>Hỏi “việc nào đang trễ hạn”, “tuần này có lịch gì”; trả lời từ dữ liệu bạn được xem</dd>
        <dt>Dữ liệu mô phỏng</dt><dd>Bản đồ án không dùng văn bản thật; tích hợp iOffice, ký số, Zalo đang ở chế độ mô phỏng</dd>
    </dl></div>
</section>
<%@ include file="parts/footer.jspf" %>
