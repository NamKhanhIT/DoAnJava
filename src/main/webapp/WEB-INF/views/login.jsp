<%@ include file="parts/header.jspf" %>
<%-- Đăng nhập lần đầu, quay lại, nhập sai email, bước mã 6 số (design-template: bf-login, bf-login-back, bf-login-err). --%>
<div class="lg"><div class="wrap">
  <section class="art" aria-label="Giới thiệu">
    <img class="drum-img" src="<c:url value='/assets/img/trong-dong.png'/>" alt="" width="1200" height="1200">
    <div class="intro">
      <h1>Hệ thống<br>quản lý công vụ</h1>
      <p>Dành cho chính quyền xã, phường</p>
    </div>
  </section>
  <section class="form-side" aria-labelledby="lg-title">
    <form class="form" method="post" action="<c:url value='/dang-nhap'/>">
      <input type="hidden" name="csrf" value="<c:out value='${csrf}'/>">
      <div class="lg-head">
        <img class="emblem" src="<c:url value='/assets/img/quoc-huy-160.png'/>" alt="Quốc huy nước Cộng hòa xã hội chủ nghĩa Việt Nam" width="88" height="89">
        <p class="sys"><b>Hệ thống quản lý công vụ</b><span>Dành cho chính quyền xã, phường</span></p>
        <h2 id="lg-title"><c:out value="${otpStep ? 'Xác thực đăng nhập' : 'Đăng nhập'}"/></h2>
        <c:choose>
          <c:when test="${otpStep}"><p class="lede">Nhập mã 6 số để hoàn tất đăng nhập.</p></c:when>
          <c:when test="${not empty returning and not emailInvalid}"><p class="lede back">Chào mừng quay trở lại.</p></c:when>
          <c:otherwise><p class="lede">Dùng email công vụ đã được cấp.</p></c:otherwise>
        </c:choose>
      </div>
      <c:if test="${not empty errorMessage}">
        <p class="err-box" role="alert"><svg class="ic" aria-hidden="true"><use href="#i-alert"/></svg><span><c:out value="${errorMessage}"/></span></p>
      </c:if>
      <c:choose>
        <c:when test="${otpStep}">
          <input type="hidden" name="step" value="verify">
          <c:if test="${not empty demoOtp}">
            <p class="note">Mã mô phỏng trên máy này: <output class="code-out" data-demo-otp><c:out value="${demoOtp}"/></output></p>
          </c:if>
          <div class="fields">
            <div class="field"><label for="code">Mã xác thực</label>
              <input class="inp" id="code" name="code" type="text" inputmode="numeric" autocomplete="one-time-code" pattern="[0-9]{6}" maxlength="6" required autofocus></div>
          </div>
          <button class="btn btn-primary go" type="submit">Xác nhận và vào hệ thống</button>
          <p class="note"><a class="tl" href="<c:url value='/dang-nhap'/>">Đổi tài khoản</a></p>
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
                <div class="field"><label for="email">Email công vụ</label>
                  <input class="inp" id="email" name="email" type="email" autocomplete="username" maxlength="200" required autofocus
                         value="<c:out value='${emailValue}'/>" aria-invalid="true" aria-describedby="email-err">
                  <p class="err" id="email-err"><svg class="ic" aria-hidden="true"><use href="#i-x-circle"/></svg>Email chưa đúng dạng, cần đủ tên miền, ví dụ lan.ttm@namdan.gov.vn.</p></div>
              </c:when>
              <c:otherwise>
                <div class="field"><label for="email">Email công vụ</label>
                  <input class="inp" id="email" name="email" type="email" autocomplete="username" maxlength="200" required autofocus placeholder="ten@xa.example"></div>
              </c:otherwise>
            </c:choose>
            <div class="field"><label for="password">Mật khẩu</label>
              <div class="pw"><input class="inp" id="password" name="password" type="password" autocomplete="current-password" maxlength="256" required>
                <button class="tl" type="button" data-toggle-password="password" aria-pressed="false" aria-label="Hiện mật khẩu">Hiện</button></div></div>
          </div>
          <div class="row"><label><input type="checkbox" name="remember" value="true"<c:if test="${not empty returning}"> checked</c:if>>Ghi nhớ trên máy này</label>
            <a class="tl" href="#ho-tro">Quên mật khẩu</a></div>
          <button class="btn btn-primary go" type="submit">Đăng nhập</button>
          <c:if test="${not shared}"><p class="otp">Sau đó, hệ thống hỏi mã 6 số để xác nhận.</p></c:if>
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
    </form>
  </section>
</div></div>
<%@ include file="parts/footer.jspf" %>
