<%@ include file="parts/header.jspf" %>
<div class="dl">
    <img class="dl-drum" src="<c:url value='/assets/img/trong-dong.png'/>" alt="" aria-hidden="true" width="800" height="800">
    <section class="dl-card" aria-labelledby="ac-title">
        <header class="dl-head">
            <img class="dl-emblem" src="<c:url value='/assets/img/quoc-huy-160.png'/>" alt="Quốc huy Việt Nam" width="68" height="69">
            <p class="dl-auth">Ủy ban nhân dân xã Nam Đàn</p>
            <h1 id="ac-title"><c:out value="${activated ? 'Đã kích hoạt' : 'Kích hoạt tài khoản'}"/></h1>
            <p class="dl-desc"><c:out value="${activated ? 'Tài khoản đã sẵn sàng. Đăng nhập bằng email công vụ và mật khẩu vừa đặt.' : 'Bạn được lãnh đạo xã mời. Đặt mật khẩu cho lần đầu đăng nhập.'}"/></p>
        </header>
        <c:if test="${not empty errorMessage}"><p class="dl-err" role="alert"><svg class="ic ic-sm"><use href="#i-alert"/></svg><span><c:out value="${errorMessage}"/></span></p></c:if>
        <c:choose>
            <c:when test="${activated}"><a class="dl-btn dl-btn-link" href="<c:url value='/dang-nhap'/>">Đến trang đăng nhập</a></c:when>
            <c:otherwise>
            <form class="dl-form" method="post" action="<c:url value='/kich-hoat'/>">
                <input type="hidden" name="csrf" value="<c:out value='${csrf}'/>"><input type="hidden" name="token" value="<c:out value='${token}'/>">
                <div class="dl-f"><label for="pw1">Mật khẩu mới</label>
                    <div class="dl-pw"><input class="dl-in" id="pw1" name="password" type="password" autocomplete="new-password" minlength="10" maxlength="256" required aria-describedby="pw-rule">
                        <button class="dl-eye" type="button" data-toggle-password="pw1" aria-pressed="false" aria-label="Hiện mật khẩu">Hiện</button></div>
                    <span class="dl-note" id="pw-rule">Ít nhất 10 ký tự, có chữ hoa, chữ thường và chữ số.</span></div>
                <div class="dl-f"><label for="pw2">Nhập lại mật khẩu</label>
                    <input class="dl-in" id="pw2" name="password2" type="password" autocomplete="new-password" minlength="10" maxlength="256" required></div>
                <button class="dl-btn" type="submit">Đặt mật khẩu và kích hoạt</button>
            </form>
            </c:otherwise>
        </c:choose>
    </section>
</div>
<%@ include file="parts/footer.jspf" %>
