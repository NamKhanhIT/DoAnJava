<%@ include file="parts/header.jspf" %>
<%-- Trang Chính sách và Minh bạch (/chinh-sach): bố cục 2 cột bất đối xứng, ngôn từ chính sách nghiêm túc và dễ hiểu. --%>
<div class="pub">
  <%@ include file="parts/public-header.jspf" %>

  <section class="pol-head" aria-labelledby="pol-title">
    <div class="pub-in">
      <p class="pol-kicker">Chính sách công bố · phanmemcongvu.com</p>
      <h1 id="pol-title">Chính sách bảo mật và Cam kết minh bạch</h1>
      <p class="pub-lead">
        Tài liệu này nêu rõ đơn vị phát triển Phần mềm Quản lý công vụ, tính độc lập của trang web, phạm vi tiếp nhận thông tin và các nguyên tắc bảo vệ dữ liệu đối với người sử dụng.
      </p>
    </div>
  </section>

  <div class="pub-in pol-layout">
    <aside class="pol-rail" aria-label="Mục lục và thông tin chính sách">
      <nav class="pol-toc" aria-label="Mục lục chính sách" data-scrollspy>
        <p class="pol-rail-label">Nội dung chính sách</p>
        <a href="#muc-1"><span>01</span>Giới thiệu phần mềm và đơn vị phát triển</a>
        <a href="#muc-2"><span>02</span>Xác nhận tính độc lập của trang web</a>
        <a href="#muc-3"><span>03</span>Phạm vi hoạt động và cam kết an toàn</a>
        <a href="#muc-4"><span>04</span>Bảo vệ dữ liệu và quyền riêng tư</a>
        <a href="#muc-5"><span>05</span>Thông tin liên hệ và xác minh</a>
      </nav>

      <dl class="pol-meta">
        <div><dt>Đơn vị phát triển</dt><dd>Nguyễn Nam Khánh</dd></div>
        <div><dt>Tên miền áp dụng</dt><dd><code>phanmemcongvu.com</code></dd></div>
        <div><dt>Tính chất</dt><dd>Phần mềm độc lập, không thuộc cơ quan nhà nước</dd></div>
        <div><dt>Dữ liệu hiện tại</dt><dd>Dữ liệu mô phỏng thử nghiệm</dd></div>
        <div><dt>Cập nhật gần nhất</dt><dd>07/12/2026</dd></div>
      </dl>
    </aside>

    <div class="pol-body">
      <article class="pol-clause" id="muc-1" tabindex="-1" aria-labelledby="h-muc-1">
        <span class="pol-num" aria-hidden="true">01</span>
        <h2 id="h-muc-1">Giới thiệu phần mềm và đơn vị phát triển</h2>
        <p>
          <strong>Phần mềm Quản lý công vụ</strong> là phần mềm quản lý điều hành công việc nội bộ do <strong>Nguyễn Nam Khánh</strong> phát triển và trực tiếp quản lý vận hành. Sản phẩm hỗ trợ các nghiệp vụ quản lý văn bản đến và đi, giao việc, theo dõi tiến độ, lịch công tác, báo cáo KPI, ủy quyền và bàn giao công việc, hướng tới triển khai phục vụ các đơn vị cấp xã trong tương lai.
        </p>
        <p>
          Trang web tại địa chỉ <code>https://phanmemcongvu.com</code> được sử dụng để giới thiệu sản phẩm và vận hành môi trường thử nghiệm cho người được cấp tài khoản đánh giá tính năng.
        </p>
      </article>

      <article class="pol-clause" id="muc-2" tabindex="-1" aria-labelledby="h-muc-2">
        <span class="pol-num" aria-hidden="true">02</span>
        <h2 id="h-muc-2">Xác nhận tính độc lập của trang web</h2>
        <p>
          Trang web <code>phanmemcongvu.com</code> là địa chỉ vận hành phần mềm độc lập do Nguyễn Nam Khánh sở hữu và quản trị. Trang web <strong>không thuộc, không đại diện và không phải là cổng thông tin điện tử hay cổng dịch vụ công của cơ quan nhà nước</strong> hoặc bất kỳ Ủy ban nhân dân xã, phường nào. Các cổng thông tin chính thức của cơ quan nhà nước Việt Nam sử dụng tên miền <code>.gov.vn</code>.
        </p>
        <p>
          Toàn bộ tên đơn vị, danh sách cán bộ, văn bản và công việc đang hiển thị trong môi trường thử nghiệm hiện tại đều là dữ liệu mô phỏng, không chứa thông tin cá nhân của công dân hay hồ sơ thật của cơ quan nhà nước.
        </p>
      </article>

      <article class="pol-clause" id="muc-3" tabindex="-1" aria-labelledby="h-muc-3">
        <span class="pol-num" aria-hidden="true">03</span>
        <h2 id="h-muc-3">Phạm vi hoạt động và cam kết an toàn người dùng</h2>
        <p>
          Phần mềm vận hành theo giới hạn rõ ràng nhằm đảm bảo minh bạch và an toàn cho mọi người truy cập:
        </p>
        <div class="pol-table-wrap">
          <table class="pol-matrix">
            <thead>
              <tr>
                <th scope="col">Phạm vi hoạt động của phần mềm</th>
                <th scope="col">Những điều hệ thống không bao giờ thực hiện</th>
              </tr>
            </thead>
            <tbody>
              <tr>
                <td>Cấp tài khoản thử nghiệm và tài khoản nội bộ trực tiếp cho người tham gia sử dụng, đánh giá phần mềm.</td>
                <td>Không mở đăng ký đại trà cho công dân và không tiếp nhận hồ sơ thủ tục hành chính công trên trang web.</td>
              </tr>
              <tr>
                <td>Hỗ trợ theo dõi văn bản, giao việc, lịch công tác, báo cáo KPI và luồng bàn giao trong phạm vi đơn vị.</td>
                <td>Không thu phí trực tuyến, không yêu cầu chuyển khoản và không thu thập số thẻ hay tài khoản ngân hàng.</td>
              </tr>
              <tr>
                <td>Chỉ ghi nhận thông tin tối thiểu để xác thực tài khoản được cấp và hỗ trợ thu hồi, xóa theo yêu cầu.</td>
                <td>Không bao giờ yêu cầu số CCCD/CMND, mã OTP ngân hàng hay mật khẩu của Cổng Dịch vụ công Quốc gia và VNeID.</td>
              </tr>
            </tbody>
          </table>
        </div>
      </article>

      <article class="pol-clause" id="muc-4" tabindex="-1" aria-labelledby="h-muc-4">
        <span class="pol-num" aria-hidden="true">04</span>
        <h2 id="h-muc-4">Bảo vệ dữ liệu và quyền riêng tư</h2>
        <dl class="pol-tech-dl">
          <div>
            <dt>Kết nối an toàn</dt>
            <dd>Toàn bộ truy cập vào <code>phanmemcongvu.com</code> được mã hóa trong quá trình truyền tải nhằm bảo vệ thông tin đăng nhập và dữ liệu làm việc của người dùng.</dd>
          </div>
          <div>
            <dt>Không quảng cáo và không theo dõi</dt>
            <dd>Trang web không gắn quảng cáo, không chèn mã theo dõi hành vi của bên thứ ba và chỉ tải tài nguyên trực tiếp từ máy chủ của hệ thống.</dd>
          </div>
          <div>
            <dt>Lưu trữ có kiểm soát</dt>
            <dd>Thông tin tài khoản được cấp chỉ phục vụ việc đăng nhập và sử dụng các tính năng của phần mềm; tuyệt đối không mua bán, chia sẻ hay chuyển giao cho bên thứ ba.</dd>
          </div>
          <div>
            <dt>Quyền chỉnh sửa và xóa dữ liệu</dt>
            <dd>Người được cấp tài khoản có thể yêu cầu cập nhật, khóa tạm thời hoặc xóa hoàn toàn thông tin tài khoản thử nghiệm bất cứ lúc nào thông qua kênh liên hệ ở mục 05.</dd>
          </div>
        </dl>
      </article>

      <article class="pol-clause" id="muc-5" tabindex="-1" aria-labelledby="h-muc-5">
        <span class="pol-num" aria-hidden="true">05</span>
        <h2 id="h-muc-5">Thông tin liên hệ và xác minh</h2>
        <p>
          Mọi yêu cầu xác minh thông tin, hỗ trợ tài khoản hoặc phản hồi liên quan đến <strong>Phần mềm Quản lý công vụ</strong> và tên miền <code>phanmemcongvu.com</code>, vui lòng liên hệ trực tiếp đơn vị phát triển:
        </p>
        <dl class="pub-contact-dl pol-verify-dl">
          <div><dt>Đơn vị phát triển</dt><dd>Nguyễn Nam Khánh</dd></div>
          <div><dt>Zalo và Điện thoại</dt><dd><a href="https://zalo.me/0369769365">0369 769 365</a></dd></div>
          <div><dt>Thư điện tử chính thức</dt><dd><a href="mailto:nguyennamkhanh2795@gmail.com">nguyennamkhanh2795@<wbr>gmail.com</a></dd></div>
          <div><dt>Địa chỉ trang web</dt><dd><code>https://phanmemcongvu.com</code></dd></div>
        </dl>
        <div class="pub-actions">
          <a class="pub-btn" href="<c:url value='/gioi-thieu'/>">Về trang giới thiệu</a>
          <a class="pub-btn pub-btn-primary" href="<c:url value='/dang-nhap'/>">Đăng nhập hệ thống</a>
        </div>
      </article>
    </div>
  </div>

  <%@ include file="parts/public-footer.jspf" %>
</div>
<%@ include file="parts/footer.jspf" %>
