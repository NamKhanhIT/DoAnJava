<%@ include file="parts/header.jspf" %>
<div class="lgn">
    <div class="lg-left">
        <div class="lg-head">
            <span class="lg-brand"><span class="brand-mark" aria-hidden="true">VP</span><span class="lg-brand-t">Văn phòng thông minh</span></span>
            <span class="meta">UBND cấp xã · Bản demo học phần</span>
        </div>
        <div class="lg-wrap">
            <h1 class="lg-h1"><c:out value="${otpStep ? 'Xác nhận đăng nhập' : 'Đăng nhập'}"/></h1>
            <p class="lg-sub"><c:out value="${otpStep ? 'Nhập mã OTP gồm 6 chữ số để hoàn tất.' : 'Dùng tài khoản được cấp để kiểm thử quy trình theo vai trò.'}"/></p>
            <c:if test="${not empty errorMessage}">
                <p class="callout bad" role="alert"><svg class="ic"><use href="#i-alert"/></svg><span><c:out value="${errorMessage}"/></span></p>
            </c:if>
            <form method="post" action="<c:url value='/dang-nhap'/>" class="lg-form">
                <input type="hidden" name="csrf" value="<c:out value='${csrf}'/>">
                <c:choose>
                    <c:when test="${otpStep}">
                        <input type="hidden" name="step" value="verify">
                        <c:if test="${not empty demoOtp}">
                            <p class="lg-note">OTP mô phỏng trên máy này: <output class="lg-otp" data-demo-otp><c:out value="${demoOtp}"/></output></p>
                        </c:if>
                        <div class="fld"><label for="code">Mã OTP</label>
                            <input class="lg-input otp" id="code" name="code" type="text" inputmode="numeric" autocomplete="one-time-code"
                                   pattern="[0-9]{6}" maxlength="6" required autofocus></div>
                        <button class="lg-submit" type="submit">Xác nhận OTP</button>
                        <p class="lg-sub"><a href="<c:url value='/dang-nhap'/>">Quay lại đăng nhập</a></p>
                    </c:when>
                    <c:otherwise>
                        <input type="hidden" name="step" value="login">
                        <div class="fld"><label for="email">Email công vụ</label>
                            <input class="lg-input" id="email" name="email" type="email" autocomplete="username" maxlength="200" required autofocus placeholder="ten.cb@namdan.example"></div>
                        <div class="fld"><label for="password">Mật khẩu</label>
                            <input class="lg-input" id="password" name="password" type="password" autocomplete="current-password" maxlength="256" required></div>
                        <label class="check"><input name="remember" type="checkbox" value="true"> Giữ đăng nhập 14 ngày trên máy này</label>
                        <button class="lg-submit" type="submit">Đăng nhập</button>
                    </c:otherwise>
                </c:choose>
            </form>
            <c:if test="${not shared and not otpStep}">
                <details class="lg-demo">
                    <summary>Tài khoản kiểm thử trên máy này</summary>
                    <ul class="lg-acc">
                        <li><span>Văn thư</span><code>tam.ntt@namdan.example</code></li>
                        <li><span>Lãnh đạo</span><code>lan.ttm@namdan.example</code></li>
                        <li><span>Cán bộ</span><code>duc.hm@namdan.example</code></li>
                    </ul>
                    <p class="hint sec-gap">Mật khẩu mẫu <code class="mono">DemoNamDan!2026</code>. Mở cửa sổ riêng tư để thao tác song song nhiều vai trò.</p>
                </details>
            </c:if>
        </div>
        <div class="lg-foot"><span>Dữ liệu dựng cho đồ án · Không dùng văn bản thật</span><span>Giờ Việt Nam (UTC+7)</span></div>
    </div>
    <div class="lg-right" aria-hidden="true">
        <div class="lg-panel">
            <span class="lg-status"><i></i>Quy trình một công văn, ba vai trò</span>
            <p class="lg-quote">Từ công văn đến kết quả được duyệt, mọi bước đều có người chịu trách nhiệm và có lịch sử.</p>
            <div class="lg-window">
                <div class="lg-window-h"><b>Công văn 0451/MP-SVHTTDL</b><span class="stp st-doing">Đang xử lý</span></div>
                <ol class="lg-steps">
                    <li><i class="d-done"></i>Văn thư ghi sổ đến, lưu đề xuất<span class="mono">08:42</span></li>
                    <li><i class="d-done"></i>Lãnh đạo xác nhận, giao việc và đặt hạn<span class="mono">09:10</span></li>
                    <li><i class="d-doing"></i>Cán bộ làm checklist, nhận nhắc việc<span class="mono">Đang làm</span></li>
                    <li><i class="d-review"></i>Nộp kết quả, chờ duyệt hoặc trả bổ sung<span class="mono">Tiếp theo</span></li>
                    <li><i></i>Báo cáo đúng hạn và chấm KPI<span class="mono">Tự động</span></li>
                </ol>
            </div>
        </div>
    </div>
</div>
<%@ include file="parts/footer.jspf" %>
