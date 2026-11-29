<%@ include file="parts/header.jspf" %>
<%-- Kích hoạt tài khoản (cùng bố cục đăng nhập) và liên kết quá 24 giờ (design-template/pages/bf-expired.html). --%>
<c:choose><c:when test="${expired}">
<div class="lgx"><div class="xwrap">
  <div class="xbar"><b>Hệ thống quản lý công vụ</b></div>
  <section class="panel card g-sat" aria-labelledby="ex-title">
    <h1 id="ex-title">Liên kết kích hoạt đã hết hạn</h1>
    <p>Liên kết chỉ dùng được trong 24 giờ. Anh, chị cần xin một liên kết mới để kích hoạt tài khoản.</p>
    <dl>
      <dt>Tài khoản</dt><dd><c:out value="${expiredEmail}"/></dd>
      <dt>Gửi lúc</dt><dd><c:out value="${sentAt}"/></dd>
      <dt>Hết hạn lúc</dt><dd><c:out value="${expiresAt}"/></dd>
    </dl>
    <div class="row"><a class="btn btn-primary" href="https://zalo.me/0369769365">Xin liên kết mới qua Zalo</a><a class="btn btn-quiet" href="<c:url value='/dang-nhap'/>">Về trang đăng nhập</a></div>
    <p class="small">Bộ phận phần mềm sẽ gửi liên kết mới về email công vụ của anh, chị. Có thể liên hệ Nguyễn Nam Khánh qua Zalo 0369 769 365 hoặc email nguyennamkhanh2795@gmail.com.</p>
  </section>
</div></div>
</c:when><c:otherwise>
<div class="lg"><div class="wrap">
  <section class="art" aria-label="Giới thiệu">
    <img class="drum-img" src="<c:url value='/assets/img/trong-dong.png'/>" alt="" width="1200" height="1200">
    <div class="intro"><h1>Hệ thống<br>quản lý công vụ</h1><p>Dành cho chính quyền xã, phường</p></div>
  </section>
  <section class="form-side" aria-labelledby="ac-title">
    <div class="form">
      <div class="lg-head">
        <img class="emblem" src="<c:url value='/assets/img/quoc-huy-160.png'/>" alt="Quốc huy nước Cộng hòa xã hội chủ nghĩa Việt Nam" width="88" height="89">
        <p class="sys"><b>Hệ thống quản lý công vụ</b><span>Dành cho chính quyền xã, phường</span></p>
        <h2 id="ac-title"><c:out value="${activated ? 'Đã kích hoạt' : 'Kích hoạt tài khoản'}"/></h2>
        <p class="lede"><c:out value="${activated ? 'Tài khoản đã sẵn sàng. Đăng nhập bằng email công vụ và mật khẩu vừa đặt.' : 'Đặt mật khẩu cho lần đầu đăng nhập. Liên kết dùng được trong 24 giờ.'}"/></p>
      </div>
      <c:if test="${not empty errorMessage}"><p class="err-box" role="alert"><svg class="ic" aria-hidden="true"><use href="#i-alert"/></svg><span><c:out value="${errorMessage}"/></span></p></c:if>
      <c:choose>
        <c:when test="${activated}"><a class="btn btn-primary go" href="<c:url value='/dang-nhap'/>">Đến trang đăng nhập</a></c:when>
        <c:otherwise>
        <form method="post" action="<c:url value='/kich-hoat'/>">
          <input type="hidden" name="csrf" value="<c:out value='${csrf}'/>"><input type="hidden" name="token" value="<c:out value='${token}'/>">
          <div class="fields">
            <div class="field"><label for="pw1">Mật khẩu mới</label>
              <div class="pw"><input class="inp" id="pw1" name="password" type="password" autocomplete="new-password" minlength="10" maxlength="256" required aria-describedby="pw-rule">
                <button class="tl" type="button" data-toggle-password="pw1" aria-pressed="false" aria-label="Hiện mật khẩu">Hiện</button></div>
              <p class="note" id="pw-rule">Ít nhất 10 ký tự, có chữ hoa, chữ thường và chữ số.</p></div>
            <div class="field"><label for="pw2">Nhập lại mật khẩu</label>
              <input class="inp" id="pw2" name="password2" type="password" autocomplete="new-password" minlength="10" maxlength="256" required></div>
          </div>
          <button class="btn btn-primary go" type="submit">Đặt mật khẩu và kích hoạt</button>
        </form>
        </c:otherwise>
      </c:choose>
      <%@ include file="parts/login-help.jspf" %>
    </div>
  </section>
</div></div>
</c:otherwise></c:choose>
<%@ include file="parts/footer.jspf" %>
