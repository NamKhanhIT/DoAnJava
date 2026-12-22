<%@ include file="parts/header.jspf" %>
<%-- Trang giới thiệu công khai, mở tại / (khi chưa đăng nhập) và /gioi-thieu. --%>
<div class="ck">
<%@ include file="parts/public-header.jspf" %>
<div class="ck-than">
  <h1>Quản lý văn bản, công việc và lịch cho UBND xã</h1>
  <p class="ck-mo">Lãnh đạo giao việc, cán bộ nộp kết quả, văn thư theo dõi văn bản trên cùng một phần mềm, dùng được trên máy tính và điện thoại.</p>
  <div class="ck-viec">
    <section>
      <h2><svg class="ic ic-lg" aria-hidden="true"><use href="#i-inbox"/></svg>Văn bản đến và đi</h2>
      <p>Ghi sổ theo số ký hiệu, theo dõi ai đã đọc, giao việc ngay từ văn bản và trình duyệt dự thảo.</p>
    </section>
    <section>
      <h2><svg class="ic ic-lg" aria-hidden="true"><use href="#i-tasks"/></svg>Giao việc</h2>
      <p>Rõ phòng, người phụ trách, đầu việc và hạn. Kết quả chưa đạt thì trả lại để bổ sung.</p>
    </section>
    <section>
      <h2><svg class="ic ic-lg" aria-hidden="true"><use href="#i-cal"/></svg>Lịch công tác</h2>
      <p>Xem theo ngày, tuần, tháng. Phần mềm báo khi hai cuộc họp trùng giờ.</p>
    </section>
    <section>
      <h2><svg class="ic ic-lg" aria-hidden="true"><use href="#i-chart"/></svg>Thống kê và bàn giao</h2>
      <p>Tổng hợp việc đúng hạn theo cán bộ, ủy quyền có thời hạn và bàn giao khi cán bộ nghỉ.</p>
    </section>
  </div>
  <div class="ck-ghi">
    <p>Phần mềm do Nguyễn Nam Khánh phát triển và vận hành độc lập, không phải cổng dịch vụ công của cơ quan nhà nước. Tên cán bộ, văn bản và công việc đang hiển thị là dữ liệu minh họa.</p>
    <p>Mỗi người chỉ xem và làm được phần việc trong phạm vi của mình. Chỉ người được cấp tài khoản mới đăng nhập được, xem thêm ở <a href="<c:url value='/chinh-sach'/>">Chính sách bảo mật</a>.</p>
  </div>
</div>
<%@ include file="parts/public-footer.jspf" %>
</div>
<%@ include file="parts/footer.jspf" %>
