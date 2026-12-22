<%@ include file="parts/header.jspf" %>
<%-- Hỗ trợ và góp ý phía xã: danh sách bên trái, form gửi bên phải --%>
<c:set var="hoTro" value="${kind eq 'support'}"/>
<div class="phead"><div class="phead-t"><h1>${hoTro ? 'Hỗ trợ' : 'Góp ý, phản ánh'}</h1>
    <p class="psub">${hoTro ? 'Gửi lỗi hoặc câu hỏi cho bộ phận quản trị và theo dõi trả lời ngay tại đây.' : 'Chỉ bạn và bộ phận quản trị đọc được nội dung bạn gửi.'}</p></div>
    <a class="btn" href="<c:url value='${hoTro ? "/gop-y" : "/ho-tro"}'/>">${hoTro ? 'Góp ý, phản ánh' : 'Yêu cầu hỗ trợ'}</a>
</div>
<div class="ht-cot">
<div class="col">
<c:if test="${not empty dataRequests}">
<section class="card ht-the" aria-labelledby="dl-h">
    <h2 id="dl-h">Quản trị xin xem dữ liệu</h2>
    <p class="meta">Quản trị chỉ xem được phần bạn cho phép, trong số giờ bạn cho phép.</p>
    <ul class="ds-xin"><c:set var="veLai" value="/ho-tro"/><c:forEach var="sr" items="${dataRequests}"><%@ include file="parts/xin-du-lieu.jspf" %></c:forEach></ul>
</section></c:if>
<section class="card list-card" aria-label="${hoTro ? 'Yêu cầu hỗ trợ' : 'Góp ý'} đã gửi">
    <t:listFilter model="${listing}" placeholder="${hoTro ? 'Tìm yêu cầu' : 'Tìm góp ý'}" minimum="0"/>
    <c:if test="${listing.total() eq 0}"><p class="empty">${not empty listing.query() or not empty listing.filter() ? 'Không có mục nào khớp.' : hoTro ? 'Chưa có yêu cầu nào. Điền form bên cạnh để gửi.' : 'Bạn chưa gửi góp ý nào.'}</p></c:if>
    <ul class="ds-phieu"><c:forEach var="tk" items="${listing.items()}">
        <c:url var="mo" value="/ho-tro/chi-tiet"><c:param name="id" value="${tk.id}"/></c:url>
        <li><a href="<c:out value='${mo}'/>"><b><c:out value="${tk.title}"/></b>
            <span class="meta"><c:out value="${tk.code}"/>, <c:out value="${fn:toLowerCase(tk.typeLabel)}"/><c:if test="${hoTro}">, mức <c:out value="${fn:toLowerCase(tk.levelLabel)}"/></c:if><c:if test="${tk.by ne account.id}">, <c:out value="${tk.byName}"/> gửi</c:if></span></a>
            <span class="phieu-tt"><span class="tt"><t:glyph st="${tk.glyph}"/><c:out value="${tk.status eq 'waiting' and tk.by eq account.id ? 'Chờ bạn trả lời' : tk.status eq 'solved' and tk.by eq account.id ? 'Đã xử lý, chờ bạn chấm' : tk.statusLabel}"/></span>
            <small>Cập nhật <c:out value="${ui:dt(tk.updatedAt)}"/></small></span></li>
    </c:forEach></ul>
    <t:pager model="${listing}"/>
</section>
</div>
<section class="card ht-the" aria-labelledby="gm-h">
    <h2 id="gm-h">${hoTro ? 'Gửi yêu cầu mới' : 'Gửi góp ý mới'}</h2>
    <form class="form" method="post" enctype="multipart/form-data" action="<c:url value='${hoTro ? "/ho-tro" : "/gop-y"}'/>"><%@ include file="parts/command.jspf" %>
        <div class="${hoTro ? 'form-grid' : ''}">
            <div class="fld"><label for="tk-type">Loại</label><select id="tk-type" name="type" required><c:forEach var="i" items="${types}"><option value="${i.key}">${i.value}</option></c:forEach></select></div>
            <c:if test="${hoTro}"><div class="fld"><label for="tk-level">Mức độ</label><select id="tk-level" name="level" required aria-describedby="tk-level-h">
                <c:forEach var="i" items="${levels}"><option value="${i.key}" ${i.key eq 'med' ? 'selected' : ''}>${i.value}</option></c:forEach></select></div></c:if>
        </div>
        <c:if test="${hoTro}"><p class="hint" id="tk-level-h">Quản trị trả lời lần đầu trong 4 giờ với việc gấp, 24 giờ với mức vừa, 72 giờ với mức thấp.</p></c:if>
        <div class="fld"><label for="tk-title">Tiêu đề</label><input id="tk-title" name="title" maxlength="200" required autocomplete="off"></div>
        <div class="fld"><label for="tk-body">Nội dung</label><textarea id="tk-body" name="body" rows="6" maxlength="5000" required placeholder="${hoTro ? 'Bạn đang làm gì, bấm vào đâu, thấy báo gì' : ''}"></textarea></div>
        <div class="fld"><label for="tk-file">Ảnh chụp màn hình, không bắt buộc</label><input id="tk-file" name="file" type="file" accept="image/png,image/jpeg,image/gif,image/webp"></div>
        <button class="btn btn-p" type="submit">${hoTro ? 'Gửi yêu cầu' : 'Gửi góp ý'}</button>
    </form>
</section>
</div>
<%@ include file="parts/footer.jspf" %>
