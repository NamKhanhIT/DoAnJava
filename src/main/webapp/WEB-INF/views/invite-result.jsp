<%@ include file="parts/header.jspf" %>
<c:set var="activationPort" value="${(pageContext.request.scheme eq 'http' and pageContext.request.serverPort eq 80) or (pageContext.request.scheme eq 'https' and pageContext.request.serverPort eq 443) ? '' : ':'.concat(pageContext.request.serverPort)}"/>
<c:set var="activationUrl" value="${pageContext.request.scheme}://${pageContext.request.serverName}${activationPort}${pageContext.request.contextPath}/kich-hoat?token=${invited.activation.token}"/>
<div class="dl">
    <img class="dl-drum" src="<c:url value='/assets/img/trong-dong.png'/>" alt="" aria-hidden="true" width="800" height="800">
    <section class="dl-card" aria-labelledby="iv-title">
        <header class="dl-head">
            <p class="dl-auth"><c:out value="${invited.role eq 'ct' or invited.role eq 'pct' ? 'Tài khoản lãnh đạo xã' : 'Mời cán bộ mới'}"/></p>
            <h1 id="iv-title">Đã tạo lời mời</h1>
            <p class="dl-desc"><c:out value="${invited.name}"/> (<c:out value="${invited.email}"/>) đang chờ kích hoạt.</p>
        </header>
        <div class="dl-f"><label for="iv-link">Liên kết kích hoạt</label>
            <input class="dl-in" id="iv-link" autocomplete="off" aria-describedby="iv-note" type="text" readonly value="<c:out value='${activationUrl}'/>"></div>
        <p class="dl-note" id="iv-note">Sao chép liên kết trước khi rời trang. Gửi riêng liên kết này cho người được mời qua kênh nội bộ. Liên kết dùng một lần, hết hạn lúc
            <b><c:out value="${not empty inviteExpiresVn ? inviteExpiresVn : ui:dt(fn:substring(invited.activation.expiresAt, 0, 16)).concat(' (giờ UTC)')}"/></b>.</p>
        <a class="dl-btn dl-btn-link" href="<c:url value='${inviteBack}'/>"><c:out value="${inviteBack eq '/can-bo' ? 'Về Cán bộ và phòng ban' : 'Về trang của xã'}"/></a>
    </section>
</div>
<%@ include file="parts/footer.jspf" %>
