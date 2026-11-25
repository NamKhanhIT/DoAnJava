<%@ include file="parts/header.jspf" %>
<div class="dl">
    <img class="dl-drum" src="<c:url value='/assets/img/trong-dong.png'/>" alt="" aria-hidden="true" width="800" height="800">
    <section class="dl-card" aria-labelledby="dl-title">
        <header class="dl-head">
            <img class="dl-emblem" src="<c:url value='/assets/img/quoc-huy-160.png'/>" alt="Quốc huy Việt Nam" width="68" height="69">
            <p class="dl-auth">Ủy ban nhân dân xã Nam Đàn</p>
            <h1 id="dl-title"><c:out value="${otpStep ? 'Xác thực đăng nhập' : 'Đăng nhập'}"/></h1>
            <p class="dl-desc"><c:out value="${otpStep ? 'Nhập mã 6 số để hoàn tất đăng nhập.' : 'Truy cập hệ thống điều hành công việc của xã.'}"/></p>
        </header>
        <c:if test="${not empty errorMessage}">
            <p class="dl-err" role="alert"><svg class="ic ic-sm"><use href="#i-alert"/></svg><span><c:out value="${errorMessage}"/></span></p>
        </c:if>
        <form method="post" action="<c:url value='/dang-nhap'/>" class="dl-form">
            <input type="hidden" name="csrf" value="<c:out value='${csrf}'/>">
            <c:choose>
                <c:when test="${otpStep}">
                    <input type="hidden" name="step" value="verify">
                    <c:if test="${not empty demoOtp}">
                        <p class="dl-note">Mã mô phỏng trên máy này: <output class="dl-code" data-demo-otp><c:out value="${demoOtp}"/></output></p>
                    </c:if>
                    <div class="dl-f"><label for="code">Mã xác thực</label>
                        <input class="dl-in dl-otp" id="code" name="code" type="text" inputmode="numeric" autocomplete="one-time-code"
                               pattern="[0-9]{6}" maxlength="6" required autofocus></div>
                    <button class="dl-btn" type="submit">Xác nhận và vào hệ thống</button>
                    <a class="dl-link" href="<c:url value='/dang-nhap'/>">Đổi tài khoản</a>
                </c:when>
                <c:otherwise>
                    <input type="hidden" name="step" value="login">
                    <div class="dl-f"><label for="email">Email công vụ</label>
                        <input class="dl-in" id="email" name="email" type="email" autocomplete="username" maxlength="200" required autofocus
                               placeholder="ten.cb@namdan.example"></div>
                    <div class="dl-f"><label for="password">Mật khẩu</label>
                        <div class="dl-pw"><input class="dl-in" id="password" name="password" type="password" autocomplete="current-password" maxlength="256" required>
                            <button class="dl-eye" type="button" data-toggle-password="password" aria-pressed="false" aria-label="Hiện mật khẩu">Hiện</button></div></div>
                    <label class="dl-remember"><input name="remember" type="checkbox" value="true"> Ghi nhớ đăng nhập 14 ngày trên máy này</label>
                    <button class="dl-btn" type="submit">Đăng nhập</button>
                    <p class="dl-note dl-center">${shared ? 'Mỗi thành viên dùng mật khẩu riêng được gửi kín.' : 'Sau mật khẩu, hệ thống hỏi mã xác thực 6 số.'}</p>
                </c:otherwise>
            </c:choose>
        </form>
        <c:if test="${not shared and not otpStep}">
            <details class="dl-demo">
                <summary>Tài khoản kiểm thử trên máy này</summary>
                <ul class="dl-acc">
                    <li><span>Văn thư</span><code>tam.ntt@namdan.example</code></li>
                    <li><span>Lãnh đạo</span><code>lan.ttm@namdan.example</code></li>
                    <li><span>Cán bộ</span><code>duc.hm@namdan.example</code></li>
                    <li><span>Quản trị nền tảng</span><code>bao.tq@dev.example</code></li>
                </ul>
                <p class="dl-note">Mật khẩu mẫu <code>DemoNamDan!2026</code>. Mở cửa sổ riêng tư để thử song song nhiều vai trò.</p>
            </details>
        </c:if>
        <footer class="dl-support">
            <div><b>Hỗ trợ tài khoản</b><span>Văn phòng HĐND và UBND xã</span></div>
            <span class="dl-time">Giờ Việt Nam (UTC+7)</span>
        </footer>
    </section>
    <p class="dl-caption">Hệ thống dành cho cán bộ được cấp quyền.</p>
</div>
<%@ include file="parts/footer.jspf" %>
