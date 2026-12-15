<%@ include file="parts/header.jspf" %>
<%-- Kích hoạt tài khoản (cùng nền trống đồng xoay gốc, bỏ Quốc huy) và liên kết quá 24 giờ. --%>
<c:choose><c:when test="${expired}">
<div class="lgx"><div class="xwrap">
  <div class="xbar"><b>Phần mềm Quản lý công vụ</b></div>
  <%@ include file="parts/sen.jspf" %>
  <section class="panel card g-sat" aria-labelledby="ex-title">
    <h1 id="ex-title">Liên kết kích hoạt đã hết hạn</h1>
    <p>Liên kết chỉ dùng được trong 24 giờ. Anh, chị cần xin một liên kết mới để kích hoạt tài khoản.</p>
    <dl>
      <dt>Tài khoản</dt><dd><c:out value="${expiredEmail}"/></dd>
      <dt>Gửi lúc</dt><dd><c:out value="${sentAt}"/></dd>
      <dt>Hết hạn lúc</dt><dd><c:out value="${expiresAt}"/></dd>
    </dl>
    <div class="row"><a class="btn btn-primary" href="https://zalo.me/0369769365">Xin liên kết mới qua Zalo</a><a class="btn btn-quiet" href="<c:url value='/dang-nhap'/>">Về trang đăng nhập</a><a class="btn btn-quiet" href="<c:url value='/chinh-sach'/>">Chính sách và Minh bạch</a></div>
    <p class="small">Nguyễn Nam Khánh sẽ hỗ trợ gửi liên kết mới về email tài khoản của anh, chị qua Zalo 0369 769 365 hoặc email nguyennamkhanh2795@gmail.com.</p>
  </section>
</div></div>
</c:when><c:otherwise>
<div class="lg"><div class="wrap">
  <section class="art" aria-label="Giới thiệu phần mềm">
    <img class="drum-img" src="<c:url value='/assets/img/trong-dong.png'/>" alt="" width="1200" height="1200">
    <div class="intro">
      <h1>Phần mềm<br>Quản lý công vụ</h1>
      <p>Giải pháp quản lý văn bản, công việc và lịch công tác do Nguyễn Nam Khánh phát triển, định hướng triển khai cho các xã.</p>
    </div>
    <div class="art-foot">
      <nav aria-label="Liên kết công khai">
        <a href="<c:url value='/'/>">Trang giới thiệu</a>
        <span class="sep" aria-hidden="true">/</span>
        <a href="<c:url value='/chinh-sach'/>">Chính sách và Minh bạch</a>
      </nav>
      <button class="motion-btn" type="button" data-toggle-motion>Tạm dừng nền xoay</button>
    </div>
  </section>
  <section class="form-side" aria-labelledby="ac-title">
    <%@ include file="parts/sen.jspf" %>
    <div class="form">
      <div class="lg-head">
        <p class="sys"><b>Phần mềm Quản lý công vụ</b><span>Phát triển bởi Nguyễn Nam Khánh, định hướng triển khai cho các xã</span></p>
        <h2 id="ac-title"><c:out value="${activated ? 'Đã kích hoạt' : 'Kích hoạt tài khoản'}"/></h2>
        <p class="lede"><c:out value="${activated ? 'Tài khoản đã sẵn sàng. Đăng nhập bằng email và mật khẩu vừa đặt.' : 'Đặt mật khẩu cho lần đầu đăng nhập. Liên kết dùng được trong 24 giờ.'}"/></p>
      </div>
      <c:if test="${not empty errorMessage}"><p class="err-box" role="alert"><svg class="ic" aria-hidden="true"><use href="#i-alert"/></svg><span><c:out value="${errorMessage}"/></span></p></c:if>
      <c:choose>
        <c:when test="${activated}"><a class="btn btn-primary go" href="<c:url value='/dang-nhap'/>">Đến trang đăng nhập</a></c:when>
        <c:when test="${not inviteValid}"><a class="btn btn-primary go" href="<c:url value='/dang-nhap'/>">Về trang đăng nhập</a></c:when>
        <c:otherwise>
        <form method="post" action="<c:url value='/kich-hoat'/>" data-validate-after>
          <input type="hidden" name="csrf" value="<c:out value='${csrf}'/>"><input type="hidden" name="token" value="<c:out value='${token}'/>">
          <div class="fields">
            <div class="field">
              <label for="pw1">Mật khẩu mới</label>
              <span class="hint" id="pw-rule">Ít nhất 10 ký tự, có chữ hoa, chữ thường và chữ số.</span>
              <div class="pw">
                <input class="inp" id="pw1" name="password" type="password" autocomplete="new-password"
                       enterkeyhint="next" minlength="10" maxlength="256" required
                       pattern="(?=.*\d)(?=.*[a-z])(?=.*[A-Z]).{10,}"
                       aria-describedby="pw-rule" data-error="pw1-client-err">
                <button class="tl" type="button" data-toggle-password="pw1" aria-pressed="false" aria-label="Hiện mật khẩu">Hiện</button>
              </div>
              <p class="err field-err" id="pw1-client-err"><svg class="ic" aria-hidden="true"><use href="#i-x-circle"/></svg><span>Mật khẩu cần tối thiểu 10 ký tự, gồm chữ hoa, chữ thường và chữ số.</span></p>
            </div>
            <div class="field">
              <label for="pw2">Nhập lại mật khẩu</label>
              <input class="inp" id="pw2" name="password2" type="password" autocomplete="new-password"
                     enterkeyhint="done" minlength="10" maxlength="256" required data-error="pw2-client-err">
              <p class="err field-err" id="pw2-client-err"><svg class="ic" aria-hidden="true"><use href="#i-x-circle"/></svg><span>Vui lòng nhập lại đúng mật khẩu mới.</span></p>
            </div>
          </div>
          <button class="btn btn-primary go" type="submit">Đặt mật khẩu và kích hoạt</button>
        </form>
        </c:otherwise>
      </c:choose>
      <%@ include file="parts/login-help.jspf" %>
      <div class="form-foot">
        <p class="form-note">Liên kết kích hoạt dành riêng cho tài khoản nội bộ trên phanmemcongvu.com.</p>
        <div class="form-links">
          <a class="tl" href="<c:url value='/'/>">Trang giới thiệu</a>
          <a class="tl" href="<c:url value='/chinh-sach'/>">Chính sách và Minh bạch</a>
        </div>
      </div>
    </div>
  </section>
</div></div>
</c:otherwise></c:choose>
<%@ include file="parts/footer.jspf" %>
