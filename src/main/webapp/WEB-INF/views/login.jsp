<%@ include file="parts/header.jspf" %>
<%-- Đăng nhập tài khoản đã cấp: giữ nền ngà + trống đồng xoay gốc của bf-login, bỏ Quốc huy, không dùng hộp/pill thừa. --%>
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
  <section class="form-side" aria-labelledby="lg-title">
    <%@ include file="parts/sen.jspf" %>
    <form class="form" method="post" action="<c:url value='/dang-nhap'/>" data-validate-after>
      <input type="hidden" name="csrf" value="<c:out value='${csrf}'/>">
      <div class="lg-head">
        <p class="sys"><b>Phần mềm Quản lý công vụ</b><span>Phát triển bởi Nguyễn Nam Khánh, định hướng triển khai cho các xã</span></p>
        <h2 id="lg-title"><c:out value="${otpStep ? 'Xác thực đăng nhập' : 'Đăng nhập'}"/></h2>
        <c:choose>
          <c:when test="${otpStep}"><p class="lede">Nhập mã 6 số để hoàn tất đăng nhập.</p></c:when>
          <c:when test="${not empty returning and not emailInvalid}"><p class="lede back">Chào mừng quay trở lại.</p></c:when>
          <c:otherwise><p class="lede">Dùng email và mật khẩu tài khoản đã được cấp.</p></c:otherwise>
        </c:choose>
      </div>
      <c:if test="${not empty errorMessage}">
        <p class="err-box" role="alert"><svg class="ic" aria-hidden="true"><use href="#i-alert"/></svg><span><c:out value="${errorMessage}"/></span></p>
      </c:if>
      <c:choose>
        <c:when test="${otpStep}">
          <input type="hidden" name="step" value="verify">
          <c:if test="${not empty demoOtp}">
            <p class="demo otp">Mã mô phỏng trên máy này: <output class="code-out" data-demo-otp><c:out value="${demoOtp}"/></output></p>
          </c:if>
          <div class="fields">
            <div class="field">
              <label for="code">Mã xác thực</label>
              <span class="hint" id="code-hint">Gồm 6 chữ số, không có khoảng trắng.</span>
              <input class="inp" id="code" data-otp name="code" type="text" inputmode="numeric" autocomplete="one-time-code"
                     enterkeyhint="done" pattern="[0-9]{6}" maxlength="6" required autofocus
                     aria-describedby="code-hint" data-error="code-client-err">
              <p class="err field-err" id="code-client-err"><svg class="ic" aria-hidden="true"><use href="#i-x-circle"/></svg><span>Nhập đủ 6 chữ số của mã xác thực.</span></p>
            </div>
          </div>
          <button class="btn btn-primary go" type="submit">Xác nhận và vào hệ thống</button>
          <p class="form-links"><a class="tl" href="<c:url value='/dang-nhap?khac=1'/>">Đổi tài khoản</a></p>
        </c:when>
        <c:otherwise>
          <input type="hidden" name="step" value="login">
          <div class="fields">
            <c:choose>
              <c:when test="${not empty returning and not emailInvalid}">
                <div class="who-saved"><span class="av" aria-hidden="true"><c:out value="${returning.initials}"/></span>
                  <div><b><c:out value="${returning.name}"/></b><span><c:out value="${returning.email}"/></span></div>
                  <a class="tl" href="<c:url value='/dang-nhap?khac=1'/>">Tài khoản khác</a></div>
                <input type="hidden" name="email" value="<c:out value='${returning.email}'/>">
              </c:when>
              <c:when test="${emailInvalid}">
                <div class="field">
                  <label for="email">Email đăng nhập</label>
                  <input class="inp" id="email" name="email" type="email" autocomplete="username" spellcheck="false"
                         enterkeyhint="next" maxlength="200" required autofocus
                         pattern="[^@\s]+@[^@\s]+\.[^@\s.]+"
                         value="<c:out value='${emailValue}'/>" aria-invalid="true" aria-describedby="email-err" data-error="email-err">
                  <p class="err" id="email-err" data-server-err><svg class="ic" aria-hidden="true"><use href="#i-x-circle"/></svg><span>Email chưa đúng dạng, cần đủ tên miền như ten@donvi.example.</span></p>
                </div>
              </c:when>
              <c:otherwise>
                <div class="field">
                  <label for="email">Email đăng nhập</label>
                  <input class="inp" id="email" name="email" type="email" autocomplete="username" spellcheck="false"
                         enterkeyhint="next" maxlength="200" required autofocus placeholder="ten@donvi.example"
                         pattern="[^@\s]+@[^@\s]+\.[^@\s.]+" data-error="email-client-err">
                  <p class="err field-err" id="email-client-err"><svg class="ic" aria-hidden="true"><use href="#i-x-circle"/></svg><span>Nhập đúng địa chỉ email có tên miền, ví dụ ten@donvi.example.</span></p>
                </div>
              </c:otherwise>
            </c:choose>
            <div class="field">
              <label for="password">Mật khẩu</label>
              <div class="pw">
                <input class="inp" id="password" name="password" type="password" autocomplete="current-password"
                       enterkeyhint="done" maxlength="256" required data-error="pw-client-err">
                <button class="tl" type="button" data-toggle-password="password" aria-pressed="false" aria-label="Hiện mật khẩu">Hiện</button>
              </div>
              <p class="err field-err" id="pw-client-err"><svg class="ic" aria-hidden="true"><use href="#i-x-circle"/></svg><span>Vui lòng nhập mật khẩu của tài khoản.</span></p>
            </div>
          </div>
          <div class="row"><label><input type="checkbox" name="remember" value="true">Ghi nhớ đăng nhập 14 ngày trên máy này</label>
            <a class="tl" href="#ho-tro">Quên mật khẩu</a></div>
          <button class="btn btn-primary go" type="submit">Đăng nhập</button>
          <c:if test="${not shared}"><p class="otp">Sau bước này, hệ thống hỏi mã 6 số để xác nhận.</p></c:if>
          <c:if test="${not shared}">
            <details class="demo">
              <summary>Tài khoản kiểm thử trên máy này</summary>
              <ul>
                <li><span>Văn thư</span><code>tam.ntt@namdan.example</code></li>
                <li><span>Lãnh đạo</span><code>lan.ttm@namdan.example</code></li>
                <li><span>Cán bộ</span><code>duc.hm@namdan.example</code></li>
                <li><span>Quản trị nền tảng</span><code>bao.tq@dev.example</code></li>
              </ul>
              <p>Mật khẩu mẫu <code>DemoNamDan!2026</code>. Mở cửa sổ riêng tư để thử song song nhiều vai trò.</p>
            </details>
          </c:if>
        </c:otherwise>
      </c:choose>
      <%@ include file="parts/login-help.jspf" %>
      <div class="form-foot">
        <p class="form-note">Trang phần mềm độc lập, không phải cổng dịch vụ công của cơ quan nhà nước.</p>
        <div class="form-links">
          <a class="tl" href="<c:url value='/'/>">Trang giới thiệu</a>
          <a class="tl" href="<c:url value='/chinh-sach'/>">Chính sách và Minh bạch</a>
        </div>
      </div>
    </form>
  </section>
</div></div>
<%@ include file="parts/footer.jspf" %>
