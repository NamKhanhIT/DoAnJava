<%@ include file="parts/header.jspf" %>
<%-- Trang giới thiệu công khai (HTTP 200 tại / và /gioi-thieu): nền ngà + trống đồng xoay gốc, lưới đường kẻ mảnh. --%>
<div class="pub">
  <%@ include file="parts/public-header.jspf" %>

  <section class="pub-hero" aria-labelledby="pub-title">
    <img class="drum-img" src="<c:url value='/assets/img/trong-dong.png'/>" alt="" width="1200" height="1200">
    <div class="pub-in pub-hero-grid">
      <div class="pub-hero-copy">
        <h1 id="pub-title">Phần mềm Quản lý công vụ</h1>
        <p class="pub-lead">
          Giải pháp quản lý văn bản, giao việc, lịch công tác và báo cáo điều hành do Nguyễn Nam Khánh xây dựng, định hướng hoàn thiện để triển khai phục vụ các đơn vị cấp xã trong tương lai.
        </p>
        <div class="pub-actions">
          <a class="pub-btn pub-btn-primary pub-btn-lg" href="<c:url value='/dang-nhap'/>">Đăng nhập hệ thống</a>
          <a class="pub-btn pub-btn-policy pub-btn-lg" href="<c:url value='/chinh-sach'/>">Chính sách và Minh bạch</a>
        </div>
        <button class="motion-btn" type="button" data-toggle-motion>Tạm dừng nền xoay</button>
      </div>

      <aside class="pub-ledger" aria-labelledby="ledger-title">
        <h2 id="ledger-title">Thông tin công bố</h2>
        <dl>
          <div><dt>Tên miền</dt><dd><code>phanmemcongvu.com</code></dd></div>
          <div><dt>Đơn vị phát triển</dt><dd>Nguyễn Nam Khánh</dd></div>
          <div><dt>Phạm vi áp dụng</dt><dd>Phần mềm quản lý độc lập, không phải cổng dịch vụ công của cơ quan nhà nước</dd></div>
          <div><dt>Dữ liệu vận hành</dt><dd>Chỉ phục vụ tài khoản được cấp và dữ liệu thử nghiệm, không thu thập giấy tờ cá nhân hay thông tin ngân hàng</dd></div>
        </dl>
        <a class="pub-text-link" href="<c:url value='/chinh-sach'/>">Xem đầy đủ Chính sách và Minh bạch<svg class="ic" aria-hidden="true"><use href="#i-arrow"/></svg></a>
      </aside>
    </div>
  </section>

  <section class="pub-sec" aria-labelledby="feat-title">
    <div class="pub-in">
      <div class="pub-sec-head">
        <h2 id="feat-title">Bốn phân hệ nghiệp vụ đang hoàn thiện</h2>
        <p>Thiết kế tập trung vào nhịp làm việc hằng ngày tại cấp xã: rõ đầu mối phụ trách, rõ hạn xử lý và sử dụng thống nhất trên máy tính lẫn điện thoại.</p>
      </div>
      <ol class="pub-matrix-grid">
        <li>
          <span class="pub-num" aria-hidden="true">01</span>
          <h3>Quản lý văn bản đến và đi</h3>
          <p>Tiếp nhận, ghi sổ văn bản theo số ký hiệu, theo dõi trạng thái đọc, gắn công việc phát sinh và quản lý tiến trình dự thảo, trình duyệt.</p>
        </li>
        <li>
          <span class="pub-num" aria-hidden="true">02</span>
          <h3>Giao việc và kiểm soát tiến độ</h3>
          <p>Phân công rõ phòng ban, người chủ trì, danh mục đầu việc kiểm tra, nộp kết quả, trả bổ sung và nhắc hạn xử lý kịp thời.</p>
        </li>
        <li>
          <span class="pub-num" aria-hidden="true">03</span>
          <h3>Lịch công tác tập trung</h3>
          <p>Theo dõi lịch theo ngày, tuần, tháng và danh sách; cảnh báo trùng giờ họp, quản lý phản hồi tham dự và hiển thị hạn công việc trên cùng lịch.</p>
        </li>
        <li>
          <span class="pub-num" aria-hidden="true">04</span>
          <h3>Báo cáo KPI, ủy quyền và bàn giao</h3>
          <p>Tổng hợp tỷ lệ đúng hạn và chất lượng xử lý, hỗ trợ ủy quyền có thời hạn đúng phạm vi và bàn giao công việc rõ ràng khi cán bộ tạm ngưng.</p>
        </li>
      </ol>
    </div>
  </section>

  <section class="pub-sec pub-sec-ivory" aria-labelledby="about-title">
    <div class="pub-in pub-split">
      <div>
        <div class="pub-sec-head">
          <h2 id="about-title">Nguyên tắc vận hành và định hướng triển khai</h2>
          <p>Phần mềm được hoàn thiện theo hướng gọn nhẹ, rõ trách nhiệm và đảm bảo an toàn thông tin trước khi đưa vào áp dụng thực tế tại các đơn vị.</p>
        </div>
        <ul class="pub-spec-list">
          <li><b>Phân quyền rõ ràng</b><span>Mỗi vai trò như lãnh đạo, văn thư hay cán bộ chuyên môn chỉ truy cập và thao tác đúng trong phạm vi công việc được giao.</span></li>
          <li><b>Bảo vệ thông tin tài khoản</b><span>Mọi phiên làm việc đi qua kết nối bảo mật; trang web không chèn quảng cáo, không gắn công cụ theo dõi và không chia sẻ thông tin cho bên thứ ba.</span></li>
          <li><b>Dữ liệu rành mạch</b><span>Môi trường hiện tại chỉ dùng dữ liệu mô phỏng để kiểm tra nghiệp vụ và sẵn sàng cấu hình riêng theo yêu cầu từng địa phương khi triển khai.</span></li>
        </ul>
      </div>

      <aside class="pub-contact" id="lien-he" aria-labelledby="contact-title">
        <h3 id="contact-title">Liên hệ đơn vị phát triển</h3>
        <p class="pub-contact-sub">Mọi câu hỏi về phần mềm, tài khoản thử nghiệm hoặc xác minh thông tin xin liên hệ trực tiếp:</p>
        <dl class="pub-contact-dl">
          <div><dt>Đơn vị phát triển</dt><dd>Nguyễn Nam Khánh</dd></div>
          <div><dt>Zalo</dt><dd><a href="https://zalo.me/0369769365">0369 769 365</a></dd></div>
          <div><dt>Thư điện tử</dt><dd><a href="mailto:nguyennamkhanh2795@gmail.com">nguyennamkhanh2795@<wbr>gmail.com</a></dd></div>
        </dl>
        <div class="pub-contact-actions">
          <a class="pub-btn pub-btn-policy" href="<c:url value='/chinh-sach'/>">Chính sách và Minh bạch</a>
          <a class="pub-btn pub-btn-primary" href="<c:url value='/dang-nhap'/>">Đăng nhập</a>
        </div>
      </aside>
    </div>
  </section>

  <%@ include file="parts/public-footer.jspf" %>
</div>
<%@ include file="parts/footer.jspf" %>
