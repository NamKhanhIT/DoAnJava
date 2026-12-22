<%@ include file="parts/header.jspf" %>
<%-- Chính sách bảo mật (/chinh-sach). Mục lục bên phải tự sáng theo mục đang đọc nhờ app.js (data-scrollspy). --%>
<div class="ck">
<%@ include file="parts/public-header.jspf" %>
<div class="ck-than ck-chinh-sach">
  <div class="ck-dau">
    <h1>Chính sách bảo mật</h1>
    <p class="ck-mo">Phần mềm do Nguyễn Nam Khánh phát triển và vận hành độc lập, không phải cổng dịch vụ công của cơ quan nhà nước.</p>
  </div>
  <nav class="ck-muc-luc" aria-label="Mục lục" data-scrollspy>
    <a href="#muc-1">Phần mềm và người phát triển</a>
    <a href="#muc-2">Không thuộc cơ quan nhà nước</a>
    <a href="#muc-3">Thông tin được lưu</a>
    <a href="#muc-4">Điều phần mềm không yêu cầu</a>
    <a href="#muc-5">Cách bảo vệ dữ liệu</a>
    <a href="#muc-6">Quyền của người dùng</a>
    <a href="#muc-7">Liên hệ</a>
  </nav>
  <div class="ck-muc">
    <section id="muc-1" tabindex="-1">
      <h2>Phần mềm và người phát triển</h2>
      <p>${tenPhanMem} là phần mềm quản lý công việc nội bộ do Nguyễn Nam Khánh phát triển và trực tiếp vận hành, hướng tới phục vụ các xã, phường. Phần mềm hỗ trợ văn bản đến và đi, giao việc, lịch công tác, báo cáo, ủy quyền và bàn giao.</p>
      <p>Trang <b>https://phanmemcongvu.com</b> dùng để giới thiệu phần mềm và phục vụ người được cấp tài khoản.</p>
    </section>
    <section id="muc-2" tabindex="-1">
      <h2>Không thuộc cơ quan nhà nước</h2>
      <p>Trang phanmemcongvu.com do Nguyễn Nam Khánh sở hữu và quản trị. Trang <b>không thuộc, không đại diện và không phải là cổng thông tin điện tử hay cổng dịch vụ công của cơ quan nhà nước</b> hoặc của bất kỳ Ủy ban nhân dân xã, phường nào. Cổng chính thức của cơ quan nhà nước dùng tên miền .gov.vn.</p>
      <p>Tên đơn vị, cán bộ, văn bản và công việc đang hiển thị là dữ liệu minh họa. Tên cán bộ là hư cấu, không có thông tin cá nhân của công dân hay hồ sơ thật.</p>
    </section>
    <section id="muc-3" tabindex="-1">
      <h2>Thông tin được lưu</h2>
      <p>Chỉ lưu thông tin tối thiểu để xác thực tài khoản được cấp và để dùng các chức năng của phần mềm. Tài khoản được cấp trực tiếp cho người dùng, không mở đăng ký đại trà.</p>
    </section>
    <section id="muc-4" tabindex="-1">
      <h2>Điều phần mềm không yêu cầu</h2>
      <p>Không hỏi số CCCD hay CMND, số thẻ, tài khoản hay mã xác minh ngân hàng, mật khẩu VNeID hay Cổng Dịch vụ công Quốc gia. Không thu phí, không yêu cầu chuyển khoản và không nhận hồ sơ thủ tục hành chính.</p>
    </section>
    <section id="muc-5" tabindex="-1">
      <h2>Cách bảo vệ dữ liệu</h2>
      <p>Dữ liệu được mã hóa khi truyền. Trang không có quảng cáo, không gắn mã theo dõi của bên thứ ba, mọi nội dung đều lấy từ chính trang này. Thông tin tài khoản không được mua bán, chia sẻ hay chuyển giao cho bên thứ ba.</p>
    </section>
    <section id="muc-6" tabindex="-1">
      <h2>Quyền của người dùng</h2>
      <p>Người được cấp tài khoản có thể yêu cầu sửa, khóa hoặc xóa thông tin tài khoản bất cứ lúc nào theo cách liên hệ bên dưới.</p>
    </section>
    <section id="muc-7" tabindex="-1">
      <h2>Liên hệ</h2>
      <p>Cần xác minh thông tin, hỗ trợ tài khoản hoặc góp ý, hãy liên hệ trực tiếp người phát triển.</p>
      <dl class="facts">
        <dt>Người phát triển</dt><dd>Nguyễn Nam Khánh</dd>
        <dt>Zalo, điện thoại</dt><dd><a href="https://zalo.me/0369769365">0369 769 365</a></dd>
        <dt>Email</dt><dd><a href="mailto:nguyennamkhanh2795@gmail.com">nguyennamkhanh2795@gmail.com</a></dd>
        <dt>Cập nhật</dt><dd>22/12/2026</dd>
      </dl>
    </section>
  </div>
</div>
<%@ include file="parts/public-footer.jspf" %>
</div>
<%@ include file="parts/footer.jspf" %>
