<%@ include file="parts/header.jspf" %>
<div class="phead">
    <div class="phead-t"><h1>Hướng dẫn</h1>
        <p class="psub">Văn bản hoặc cuộc họp sinh ra việc, việc được giao, làm xong thì nộp, duyệt rồi vào báo cáo. Bạn đọc phần mình cần.</p></div>
</div>

<div class="hd">
<nav class="hd-muc" aria-label="Các phần hướng dẫn">
    <c:forEach var="m" items="${[['van-ban','Văn bản đến'],['hop','Kết luận họp'],['giao','Giao việc'],['lam','Làm việc được giao'],['duyet','Duyệt kết quả'],['van-ban-di','Văn bản đi'],['lich','Lịch công tác'],['bao-cao','Báo cáo theo kỳ'],['phong-ban','Phòng ban'],['vang','Khi đi vắng'],['meo','Trợ lý và mẹo']]}"><a href="#${m[0]}">${m[1]}</a></c:forEach>
</nav>
<div class="card hd-bai">
<section id="van-ban">
    <h2>Văn bản đến</h2>
    <ol>
        <li>Văn thư vào Tiếp nhận văn bản, thả tệp gốc vào. Phần mềm tự điền số ký hiệu, nơi gửi, trích yếu, hạn và nhiệm vụ, văn thư kiểm tra lại rồi ghi sổ.</li>
        <li>Người có quyền mở văn bản và chuyển xử lý: chọn một người chủ trì, thêm người phối hợp và người nhận để biết. Người được chuyển ở phòng khác cũng xem được văn bản đó.</li>
        <li>Giao việc ngay từ văn bản, hoặc tách nội dung chỉ đạo thành nhiều việc như với kết luận họp.</li>
        <li>Khi mọi việc của văn bản đã hoàn thành, ghi kết quả xử lý và kết thúc văn bản.</li>
    </ol>
    <p><a class="link" href="<c:url value='/van-ban?huong=in'/>">Mở Văn bản đến</a><c:if test="${canImport}"><a class="link" href="<c:url value='/van-ban/tiep-nhan'/>">Tiếp nhận văn bản</a></c:if></p>
</section>
<section id="hop">
    <h2>Tách kết luận họp thành việc</h2>
    <ol>
        <li>Người chủ trì mở lịch họp và dán nội dung kết luận vào.</li>
        <li>Phần mềm tách thành từng dòng việc, điền sẵn phòng, người và hạn nếu trong câu có ghi.</li>
        <li>Xem lại từng dòng. Mỗi việc cần đúng một phòng và một người phụ trách. Dòng nào không cần giao thì bỏ chọn, thiếu thì thêm dòng.</li>
        <li>Giao một lần cho tất cả. Còn một dòng sai thì chưa dòng nào được giao, bạn sửa rồi giao lại.</li>
    </ol>
    <p>Chưa giao ngay thì lưu nháp để làm tiếp sau.</p>
    <p><a class="link" href="<c:url value='/lich'/>">Mở Lịch của tôi</a></p>
</section>
<section id="giao">
    <h2>Giao việc</h2>
    <ul>
        <li>Ghi rõ kết quả cần nộp và các đầu việc. Cán bộ phải làm đủ đầu việc mới nộp được.</li>
        <li>Hạn gợi ý đã bỏ thứ Bảy, Chủ nhật và ngày nghỉ của đơn vị.</li>
        <li>Khi chọn người, bạn thấy mỗi cán bộ đang giữ bao nhiêu việc và bao nhiêu việc trễ.</li>
        <li>Giao rồi vẫn sửa được tên việc, người làm và hạn, nhưng phải ghi lý do.</li>
        <li>Nếu cán bộ báo giao chưa đúng, bạn nhận thông báo kèm lý do. Sửa lại việc thì báo đó được gỡ.</li>
    </ul>
    <p><c:if test="${canAssign}"><a class="link" href="<c:url value='/cong-viec/giao'/>">Giao việc mới</a></c:if><a class="link" href="<c:url value='/cong-viec?pham-vi=assigned'/>">Việc tôi giao</a></p>
</section>
<section id="lam">
    <h2>Làm việc được giao</h2>
    <ol>
        <li>Mở Việc của tôi. Việc trễ hạn có hạn màu đỏ.</li>
        <li>Việc không thuộc phần mình thì báo giao chưa đúng và ghi lý do. Chỉ người phụ trách báo được, và phải báo trước khi nộp kết quả.</li>
        <li>Đánh dấu từng đầu việc khi làm xong, trao đổi ngay trong việc nếu cần hỏi thêm.</li>
        <li>Đính kèm tệp và nộp kết quả. Nếu bị trả lại, xem lý do, bổ sung rồi nộp lần nữa.</li>
    </ol>
    <p><a class="link" href="<c:url value='/cong-viec?pham-vi=mine'/>">Việc của tôi</a><a class="link" href="<c:url value='/viec-can-xu-ly'/>">Việc cần xử lý</a></p>
</section>
<section id="duyet">
    <h2>Duyệt kết quả</h2>
    <p>Mở Chờ tôi duyệt, xem tệp và từng đầu việc rồi duyệt hoàn thành hoặc trả lại để bổ sung. Trả lại phải ghi lý do. Không ai được duyệt việc của chính mình.</p>
    <p><a class="link" href="<c:url value='/cho-duyet'/>">Chờ tôi duyệt</a></p>
</section>
<section id="van-ban-di">
    <h2>Văn bản đi</h2>
    <p>Soạn văn bản, trình lãnh đạo duyệt rồi cấp số. Bản chính thức vẫn được ký, đóng dấu và lưu tại văn thư.</p>
    <p><a class="link" href="<c:url value='/van-ban?huong=out'/>">Mở Văn bản đi</a></p>
</section>
<section id="lich">
    <h2>Lịch công tác</h2>
    <p>Lịch của tôi có các cuộc họp bạn dự và hạn việc của bạn, Lịch chung là lịch cả đơn vị. Xem được theo ngày, tuần, tháng hoặc danh sách. Bạn trả lời lời mời ngay trên lịch, và được báo khi hai lịch trùng giờ.</p>
    <p><a class="link" href="<c:url value='/lich?pham-vi=chung'/>">Mở Lịch chung</a></p>
</section>
<section id="bao-cao">
    <h2>Báo cáo theo kỳ</h2>
    <p>Chọn tháng, quý, năm hoặc từ ngày đến ngày, rồi chọn phòng và cán bộ. Báo cáo tách riêng việc xong đúng hạn và việc xong trễ. Điểm xếp loại chỉ để tham khảo.</p>
    <p><a class="link" href="<c:url value='/bao-cao'/>">Mở Báo cáo, chấm KPI</a></p>
</section>
<section id="phong-ban">
    <h2>Phòng ban</h2>
    <ul>
        <li>Người có quyền Cài đặt đơn vị cho cả xã được thêm, sửa và ngừng dùng phòng ban.</li>
        <li>Mỗi phòng có tên và ký hiệu riêng. Ký hiệu được ghi vào số văn bản đi.</li>
        <li>Chuyển một người sang phòng khác thì việc đang mở của người đó đi theo.</li>
        <li>Phòng còn người hoặc còn việc đang mở thì chưa ngừng dùng được.</li>
    </ul>
    <c:if test="${quyen.contains('orgSettings')}"><p><a class="link" href="<c:url value='/phong-ban'/>">Mở Phòng ban</a></p></c:if>
</section>
<section id="vang">
    <h2>Khi đi vắng</h2>
    <ul>
        <li>Vắng vài ngày: cấp Ủy quyền cho người làm thay, có ngày bắt đầu, ngày kết thúc và lý do. Thu hồi được bất cứ lúc nào.</li>
        <li>Nghỉ hẳn hoặc chuyển công tác: lãnh đạo dùng Bàn giao để chuyển hết việc đang mở rồi tạm ngưng tài khoản.</li>
    </ul>
    <p><a class="link" href="<c:url value='/uy-quyen'/>">Mở Ủy quyền</a><c:if test="${quyen.contains('handover')}"><a class="link" href="<c:url value='/ban-giao'/>">Mở Bàn giao</a></c:if></p>
</section>
<section id="meo">
    <h2>Trợ lý và mẹo</h2>
    <ul>
        <li>Bấm vào robot ở góc phải dưới để hỏi, ví dụ “việc nào đang trễ hạn”. Trợ lý chỉ tra trong dữ liệu bạn được xem. Thêm tệp Word hoặc PDF vào khung hỏi để trợ lý tóm tắt.</li>
        <li>Mỗi trang có nút Cách dùng ở góc phải trên, bấm vào để xem các bước của riêng trang đó.</li>
        <li>Phím <kbd>/</kbd> đưa con trỏ vào ô tìm kiếm, phím <kbd>Esc</kbd> đóng menu trên điện thoại.</li>
        <li>Chữ nhỏ quá hoặc muốn nền tối thì bấm vào tên bạn ở góc phải trên, chọn Giao diện.</li>
        <li>Phần mềm nhắc trước hạn 3 ngày, 24 giờ và 3 giờ. Mốc nào không cần thì tắt ở mục Thông báo, cũng trong menu tên bạn.</li>
    </ul>
    <p><a class="link" href="<c:url value='/tro-ly'/>">Mở trang trợ lý</a><a class="link" href="<c:url value='/ho-tro'/>">Gửi yêu cầu hỗ trợ</a></p>
</section>
</div>
</div>
<%@ include file="parts/footer.jspf" %>
