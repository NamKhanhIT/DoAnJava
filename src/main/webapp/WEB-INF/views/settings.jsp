<%@ include file="parts/header.jspf" %>
<%-- Cài đặt chung của đơn vị, cần quyền Cài đặt đơn vị --%>
<div class="phead"><div class="phead-t"><h1>Cài đặt đơn vị</h1>
    <p class="psub">Áp dụng cho mọi cán bộ của đơn vị. Muốn đổi thông báo hay giao diện của riêng mình, hãy bấm vào tên bạn ở góc phải trên.</p></div></div>
<div class="grid-2">
<div class="col">
<section class="card" aria-labelledby="gl-h">
    <div class="card-h"><h2 id="gl-h">Giờ làm việc</h2></div>
    <form class="card-b form" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
        <input type="hidden" name="action" value="saveOrgSettings"><input type="hidden" name="back" value="/cai-dat">
        <div class="gio-lam"><t:timePair field="workFrom" label="Bắt đầu" value="${org.workFrom}"/><t:timePair field="workTo" label="Kết thúc" value="${org.workTo}"/>
            <button class="btn btn-p" type="submit">Lưu giờ làm việc</button></div>
    </form>
</section>
<section class="card nhom" aria-labelledby="nh-h">
    <div class="nhom-dau"><div><h2 id="nh-h">Nhắc hạn cho cả đơn vị</h2><p>Tắt thì không ai trong đơn vị nhận hai loại nhắc dưới đây.</p></div>
        <t:congTac group="org" key="remindOn" on="${org.remindOn}" label="Nhắc hạn cho cả đơn vị" back="/cai-dat"/></div>
    <ul class="rows${org.remindOn ? '' : ' tat'}">
        <li class="row"><span>Báo người giao khi việc quá hạn</span><t:congTac group="org" key="escalateLate" on="${org.escalateLate}" off="${not org.remindOn}" label="Báo người giao khi việc quá hạn" back="/cai-dat"/></li>
        <li class="row"><span>Nhắc văn bản đến có hạn mà chưa giao việc</span><t:congTac group="org" key="remindDocs" on="${org.remindDocs}" off="${not org.remindOn}" label="Nhắc văn bản đến có hạn mà chưa giao việc" back="/cai-dat"/></li>
    </ul>
</section>
<section class="card nhom" aria-labelledby="tl-h">
    <div class="nhom-dau"><div><h2 id="tl-h">Trợ lý công vụ</h2><p>Trả lời nhanh về việc, văn bản, lịch mà người hỏi được xem. Tắt thì robot và trang trợ lý ẩn với cả đơn vị.</p></div>
        <t:congTac group="org" key="assistant" on="${org.ai.assistant}" label="Trợ lý công vụ" back="/cai-dat"/></div>
</section>
</div>
<section class="card" aria-labelledby="qd-h">
    <div class="card-h"><h2 id="qd-h">Quy định đang áp dụng</h2></div>
    <div class="card-b"><dl class="facts tt">
        <dt>Ngày làm việc</dt><dd><c:out value="${fn:replace(org.workDays, ' – ', ' đến ')}"/></dd>
        <dt>Nghỉ trưa</dt><dd><c:out value="${fn:replace(org.lunch, '–', ' đến ')}"/></dd>
        <dt>Ngày nghỉ</dt><dd><c:forEach var="h" items="${org.holidays}" varStatus="st"><c:out value="${h.n}"/>, <c:out value="${fn:toLowerCase(fn:replace(h.d, '-', '/'))}"/><c:if test="${not st.last}"><br></c:if></c:forEach></dd>
        <c:forEach var="b" items="${org.books}"><dt><c:out value="${b.name}"/></dt><dd>Số tiếp theo <c:out value="${b.next}"/></dd></c:forEach>
        <dt>Duyệt kết quả</dt><dd>Trả lại phải có lý do, không ai tự duyệt việc của mình</dd>
    </dl></div>
</section>
</div>
<%@ include file="parts/footer.jspf" %>
