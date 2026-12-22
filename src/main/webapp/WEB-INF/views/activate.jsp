<%@ include file="parts/header.jspf" %>
<%-- Kích hoạt tài khoản từ liên kết mời. Bốn trường hợp: đã quá 24 giờ, đã xong, liên kết sai, đặt mật khẩu. --%>
<c:set var="canHoTro" value="${true}"/>
<%@ include file="parts/lang-dau.jspf" %>
<c:choose>
  <c:when test="${expired}">
    <h1>Liên kết đã hết hạn</h1>
    <p class="mo-dau">Liên kết kích hoạt chỉ dùng được trong 24 giờ. Hãy xin liên kết mới, Nguyễn Nam Khánh sẽ gửi về email của bạn.</p>
    <dl class="facts">
      <dt>Tài khoản</dt><dd><c:out value="${expiredEmail}"/></dd>
      <dt>Gửi lúc</dt><dd><c:out value="${sentAt}"/></dd>
      <dt>Hết hạn lúc</dt><dd><c:out value="${expiresAt}"/></dd>
    </dl>
    <a class="btn btn-p to" href="https://zalo.me/0369769365">Xin liên kết mới qua Zalo</a>
    <p class="giua"><a class="link" href="<c:url value='/dang-nhap'/>">Về trang đăng nhập</a></p>
  </c:when>
  <c:when test="${activated}">
    <h1>Đã kích hoạt</h1>
    <p class="mo-dau">Tài khoản đã sẵn sàng. Hãy đăng nhập bằng email và mật khẩu vừa đặt.</p>
    <a class="btn btn-p to" href="<c:url value='/dang-nhap'/>">Đến trang đăng nhập</a>
  </c:when>
  <c:otherwise>
    <h1>Kích hoạt tài khoản</h1>
    <c:if test="${not empty errorMessage}"><p class="callout bad" role="alert"><svg class="ic" aria-hidden="true"><use href="#i-alert"/></svg><span><c:out value="${errorMessage}"/></span></p></c:if>
    <c:choose>
      <c:when test="${not inviteValid}"><a class="btn btn-p to" href="<c:url value='/dang-nhap'/>">Về trang đăng nhập</a></c:when>
      <c:otherwise>
      <form method="post" action="<c:url value='/kich-hoat'/>" data-validate-after>
        <input type="hidden" name="csrf" value="<c:out value='${csrf}'/>"><input type="hidden" name="token" value="<c:out value='${token}'/>">
        <div class="fld">
          <label for="pw1">Mật khẩu mới</label>
          <div class="mat-khau">
            <input id="pw1" name="password" type="password" autocomplete="new-password" enterkeyhint="next" minlength="10" maxlength="256" required autofocus
                   pattern="(?=.*\d)(?=.*[a-z])(?=.*[A-Z]).{10,}" aria-describedby="pw-rule" data-error="pw1-err">
            <button type="button" data-toggle-password="pw1" aria-pressed="false" aria-label="Hiện mật khẩu">Hiện</button>
          </div>
          <span class="hint" id="pw-rule">Ít nhất 10 ký tự, có chữ hoa, chữ thường và chữ số.</span>
          <p class="loi" id="pw1-err">Mật khẩu chưa đủ 10 ký tự hoặc thiếu chữ hoa, chữ thường, chữ số.</p>
        </div>
        <div class="fld">
          <label for="pw2">Nhập lại mật khẩu</label>
          <input id="pw2" name="password2" type="password" autocomplete="new-password" enterkeyhint="done" minlength="10" maxlength="256" required data-error="pw2-err">
          <p class="loi" id="pw2-err">Hai mật khẩu chưa trùng nhau.</p>
        </div>
        <button class="btn btn-p to" type="submit">Đặt mật khẩu và kích hoạt</button>
      </form>
      </c:otherwise>
    </c:choose>
  </c:otherwise>
</c:choose>
<%@ include file="parts/lang-chan.jspf" %>
<%@ include file="parts/footer.jspf" %>
