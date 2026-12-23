<%@ include file="parts/header.jspf" %>
<%-- Đăng nhập: email và mật khẩu, lần đầu hỏi thêm email nhận mã, sau đó mã 6 số --%>
<c:set var="quenThuoc" value="${not empty returning and not emailInvalid}"/>
<c:set var="emailDaNhap" value="${pageContext.request.method eq 'POST' ? param.email : ''}"/>
<c:set var="canHoTro" value="${otpStep or emailStep}"/>
<%@ include file="parts/lang-dau.jspf" %>
<form method="post" action="<c:url value='/dang-nhap'/>" data-validate-after>
  <input type="hidden" name="csrf" value="<c:out value='${csrf}'/>">
  <h1><c:out value="${otpStep ? 'Nhập mã xác thực' : emailStep ? 'Email nhận mã' : 'Đăng nhập'}"/></h1>
  <c:if test="${not empty errorMessage}"><p class="callout bad" role="alert"><svg class="ic" aria-hidden="true"><use href="#i-alert"/></svg><span><c:out value="${errorMessage}"/></span></p></c:if>
  <c:choose>
    <c:when test="${emailStep}">
      <input type="hidden" name="step" value="email">
      <p>Tài khoản này chưa có email nhận mã. Nhập email bạn đang dùng, từ lần sau mã sẽ gửi thẳng về đó.</p>
      <div class="fld">
        <label for="email-ma">Email của bạn</label>
        <input id="email-ma" name="email" type="email" autocomplete="email" spellcheck="false" enterkeyhint="send" maxlength="200" required autofocus
               pattern="[^@\s]+@[^@\s]+\.[^@\s.]+" value="<c:out value="${param.step eq 'email' ? param.email : ''}"/>" data-error="email-ma-err">
        <p class="loi" id="email-ma-err">Nhập email đủ tên miền, ví dụ ten@gmail.com.</p>
      </div>
      <button class="btn btn-p to" type="submit">Gửi mã</button>
      <p class="giua"><a class="link" href="<c:url value='/dang-nhap?khac=1'/>">Dùng tài khoản khác</a></p>
    </c:when>
    <c:when test="${otpStep}">
      <input type="hidden" name="step" value="verify">
      <c:if test="${not empty demoOtp}"><p class="ma-mau">Mã của bạn trên máy này: <output data-demo-otp><c:out value="${demoOtp}"/></output></p></c:if>
      <c:if test="${empty demoOtp and not empty mailedTo}"><p class="ma-mau">Mã đã gửi về <b><c:out value="${mailedTo}"/></b>. Mã dùng được trong 5 phút.</p></c:if>
      <div class="fld">
        <label for="code">Mã 6 số</label>
        <input id="code" data-otp name="code" type="text" inputmode="numeric" autocomplete="one-time-code" enterkeyhint="done"
               pattern="[0-9]{6}" maxlength="6" required autofocus aria-describedby="code-hint" data-error="code-err">
        <span class="hint" id="code-hint">Gồm 6 chữ số, không có khoảng trắng.</span>
        <p class="loi" id="code-err">Nhập đủ 6 chữ số của mã xác thực.</p>
      </div>
      <button class="btn btn-p to" type="submit">Xác nhận</button>
      <p class="giua"><a class="link" href="<c:url value='/dang-nhap?khac=1'/>">Dùng tài khoản khác</a></p>
    </c:when>
    <c:otherwise>
      <input type="hidden" name="step" value="login">
      <c:choose>
        <c:when test="${quenThuoc}">
          <div class="nguoi-cu"><span class="av av-lg" aria-hidden="true"><c:out value="${returning.initials}"/></span>
            <div><b><c:out value="${returning.name}"/></b><span><c:out value="${returning.email}"/></span></div>
            <a class="link" href="<c:url value='/dang-nhap?khac=1'/>">Đổi tài khoản</a></div>
          <input type="hidden" name="email" value="<c:out value='${returning.email}'/>">
        </c:when>
        <c:otherwise>
          <div class="fld">
            <label for="email">Email đăng nhập</label>
            <input id="email" name="email" type="email" autocomplete="username" spellcheck="false" enterkeyhint="next" maxlength="200" required
                   placeholder="ten@donvi.example" pattern="[^@\s]+@[^@\s]+\.[^@\s.]+" value="<c:out value='${emailDaNhap}'/>" data-error="email-err"
                   <c:if test="${empty emailDaNhap or emailInvalid}">autofocus</c:if> <c:if test="${emailInvalid}">aria-invalid="true" aria-describedby="email-err"</c:if>>
            <p class="loi" id="email-err" <c:if test="${emailInvalid}">data-server-err</c:if>>Nhập email đủ tên miền, ví dụ ten@donvi.example.</p>
          </div>
        </c:otherwise>
      </c:choose>
      <div class="fld">
        <label for="password">Mật khẩu</label>
        <div class="mat-khau">
          <input id="password" name="password" type="password" autocomplete="current-password" enterkeyhint="done" maxlength="256" required data-error="pw-err"
                 <c:if test="${quenThuoc or (not empty emailDaNhap and not emailInvalid)}">autofocus</c:if>>
          <button type="button" data-toggle-password="password" aria-pressed="false" aria-label="Hiện mật khẩu">Hiện</button>
        </div>
        <p class="loi" id="pw-err">Nhập mật khẩu của tài khoản.</p>
      </div>
      <div class="hang">
        <label><input type="checkbox" name="remember" value="true" <c:if test="${not empty param.remember}">checked</c:if>>Ghi nhớ tài khoản</label>
        <a class="link" href="#ho-tro">Quên mật khẩu</a>
      </div>
      <button class="btn btn-p to" type="submit">Đăng nhập</button>
      <c:if test="${not shared}">
        <details class="mau">
          <summary>Tài khoản mẫu trên máy này</summary>
          <dl>
            <dt>Chủ tịch</dt><dd>khanh.nn@namdan.example</dd>
            <dt>Phó Chủ tịch</dt><dd>mao.ns@namdan.example</dd>
            <dt>Chuyên viên</dt><dd>quyen.nh@namdan.example</dd>
            <dt>Văn thư</dt><dd>truc.ptt@namdan.example</dd>
            <dt>Quản trị</dt><dd>hanhchinhso@pmcv.com</dd>
            <dt>Mật khẩu</dt><dd>DemoNamDan!2026</dd>
          </dl>
          <p>Muốn mở nhiều tài khoản cùng lúc, hãy dùng cửa sổ riêng tư.</p>
        </details>
      </c:if>
    </c:otherwise>
  </c:choose>
</form>
<%@ include file="parts/lang-chan.jspf" %>
<%@ include file="parts/footer.jspf" %>
