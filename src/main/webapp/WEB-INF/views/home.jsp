<%@ include file="parts/header.jspf" %>
<%-- Tổng quan --%>
<c:set var="b" value="${board}"/>
<c:set var="cuaMinh" value="${b.scope eq 'mine'}"/>
<c:url value="/cong-viec" var="uMo"><c:param name="pham-vi" value="${b.scope}"/></c:url>
<c:url value="/cong-viec" var="uTre"><c:param name="pham-vi" value="late"/></c:url>
<c:url value="/cong-viec" var="uCuaToi"><c:param name="pham-vi" value="mine"/></c:url>
<c:url value="/viec-can-xu-ly" var="uXuLy"/>
<c:url value="/cho-duyet" var="uDuyet"/>
<c:url value="/van-ban" var="uVanBan"><c:param name="huong" value="in"/></c:url>
<c:url value="/van-ban" var="uChuaDoc"><c:param name="huong" value="in"/><c:param name="chua-doc" value="1"/></c:url>

<section class="chao" aria-labelledby="chao-h">
    <svg class="nen" viewBox="0 0 460 176" preserveAspectRatio="none" aria-hidden="true"><path d="M0 176C70 120 150 118 230 134S390 128 460 92V176z"/></svg>
    <img class="may" src="<c:url value='/assets/img/dam-may.svg'/>" alt="" width="84" height="34">
    <div class="loi">
        <h1 id="chao-h"><c:out value="${b.greeting}"/>, <c:out value="${ui:given(account.name)}"/></h1>
        <p><c:choose>
            <c:when test="${b.openTotal eq 0}">${cuaMinh ? 'Bạn không có việc nào đang mở.' : 'Hiện không có việc nào đang mở.'}</c:when>
            <c:otherwise>${cuaMinh ? 'Bạn có' : 'Bạn đang theo dõi'} <a href="<c:out value='${uMo}'/>">${b.openTotal} việc đang mở</a><c:if test="${b.lateTotal gt 0}">, trong đó <a class="tre" href="<c:out value='${cuaMinh ? uXuLy : uTre}'/>">${b.lateTotal} việc trễ hạn</a></c:if>.</c:otherwise>
        </c:choose>
        <c:if test="${b.reviewTotal gt 0 or b.unreadCount gt 0}"> Có <c:if test="${b.reviewTotal gt 0}"><a href="<c:out value='${uDuyet}'/>">${b.reviewTotal} kết quả chờ duyệt</a></c:if><c:if test="${b.reviewTotal gt 0 and b.unreadCount gt 0}"> và </c:if><c:if test="${b.unreadCount gt 0}"><a href="<c:out value='${uChuaDoc}'/>">${b.unreadCount} văn bản chưa đọc</a></c:if>.</c:if></p>
        <div class="actions">
            <a class="btn" href="<c:out value='${uXuLy}'/>">Xem việc cần xử lý</a>
            <c:choose>
                <c:when test="${canAssign}"><a class="btn btn-p" href="<c:url value='/cong-viec/giao'/>"><svg class="ic" aria-hidden="true"><use href="#i-plus"/></svg>Giao việc</a></c:when>
                <c:when test="${canImport}"><a class="btn btn-p" href="<c:url value='/van-ban/tiep-nhan'/>"><svg class="ic" aria-hidden="true"><use href="#i-upload"/></svg>Tiếp nhận văn bản</a></c:when>
                <c:otherwise><a class="btn btn-p" href="<c:out value='${uCuaToi}'/>">Việc của tôi</a></c:otherwise>
            </c:choose>
        </div>
    </div>
    <%-- todayLabel: "Thứ Ba, ngày 22 tháng 12 năm 2026" --%>
    <c:set var="ngay" value="${fn:substringAfter(b.todayLabel, ', ')}"/>
    <time class="gio" datetime="${fn:substring(now, 0, 19)}" data-dong-ho>
        <b data-gio>${fn:substring(now, 11, 16)}</b>
        <span><strong>${fn:substringBefore(b.todayLabel, ', ')}</strong>, ${fn:substringBefore(ngay, ' tháng')}<br>tháng ${fn:substringAfter(ngay, 'tháng ')}</span>
    </time>
    <img class="nguoi" src="<c:url value='/assets/img/can-bo-chao.svg'/>" alt="" width="232" height="136">
</section>

<%-- Việc đang bị nhắc khẩn đứng trước mọi thứ khác --%>
<c:forEach var="row" items="${b.urged}">
    <c:url value="/cong-viec/chi-tiet" var="u"><c:param name="id" value="${row.id}"/></c:url>
    <div class="callout khan"><svg class="ic" aria-hidden="true"><use href="#i-alert"/></svg>
        <span><b><c:out value="${people[row.urged.by]}"/> nhắc khẩn:</b> <a href="<c:out value='${u}'/>"><c:out value="${row.title}"/></a>
            <small><c:out value="${row.dueLabel}"/><c:if test="${not empty row.urged.note}">. <c:out value="${row.urged.note}"/></c:if></small></span>
        <a class="btn btn-khan" href="<c:out value='${u}'/>">Làm ngay</a></div>
</c:forEach>

<div class="hang">
    <section class="the rong" aria-labelledby="han-h">
        <c:choose>
        <c:when test="${b.openTotal eq 0}">
            <div class="dau"><h2 id="han-h">Hạn của việc đang mở</h2></div>
            <p class="muted">${cuaMinh ? 'Việc được giao cho bạn sẽ hiện ở đây theo ngày đến hạn.' : 'Việc đã giao sẽ hiện ở đây theo ngày đến hạn.'}</p>
        </c:when>
        <c:otherwise>
            <div class="dau"><h2 id="han-h">Hạn của ${b.openTotal} việc đang mở</h2>
                <ul class="chu-thich">
                    <li><span class="o mau-todo"></span>Chưa thực hiện</li><li><span class="o mau-doing"></span>Đang thực hiện</li>
                    <li><span class="o mau-review"></span>Chờ duyệt</li><li><span class="o mau-late"></span>Trễ hạn</li>
                </ul></div>
            <%-- Cột hẹp thì ngày tháng xuống dòng --%>
            <c:set var="day" value=""/>
            <c:forEach var="d" items="${b.dueDays}"><c:if test="${d.count gt 6}"><c:set var="day" value=" day"/></c:if></c:forEach>
            <ul class="han${day}">
                <c:forEach var="d" items="${b.dueDays}">
                    <li class="${d.key}"><b><span class="sr-only"><c:out value="${d.longLabel}"/>: </span>${d.count}<span class="sr-only"> việc</span></b>
                        <span class="chong"><c:forEach var="sq" items="${d.squares}"><c:url value="/cong-viec/chi-tiet" var="u"><c:param name="id" value="${sq.id}"/></c:url><c:set var="ten"><c:out value="${sq.title}"/>, ${sq.tone eq 'late' ? 'trễ hạn, ' : ''}${fn:toLowerCase(statuses[sq.st])}</c:set><a class="mau-${sq.tone}" href="<c:out value='${u}'/>" title="${ten}" aria-label="${ten}"></a></c:forEach></span>
                        <span class="ngay" aria-hidden="true"><c:out value="${d.label}"/><c:if test="${not empty d.date}"><br>${fn:replace(d.date, '/', '/<wbr>')}</c:if></span></li>
                </c:forEach>
            </ul>
            <p class="ghi">Mỗi ô là một việc. <c:out value="${b.dueNote}"/></p>
        </c:otherwise>
        </c:choose>
    </section>
    <section class="the" aria-labelledby="lich-h"><%@ include file="parts/lich-hom-nay.jspf" %></section>
</div>

<c:if test="${b.status.total gt 0}">
<div class="hang">
    <section class="the" aria-labelledby="tt-h">
        <div class="dau"><h2 id="tt-h">${cuaMinh ? 'Trạng thái việc của bạn' : 'Trạng thái công việc'}</h2></div>
        <div class="vong">
            <svg width="168" height="168" viewBox="0 0 160 160" aria-hidden="true">
                <c:forEach var="p" items="${b.status.parts}"><c:if test="${p.count gt 0}"><circle class="cung mau-${p.key}" cx="80" cy="80" r="62" stroke-width="24" pathLength="100" stroke-dasharray="${p.dash}" stroke-dashoffset="${p.offset}"/></c:if></c:forEach>
                <text class="so" x="80" y="84" text-anchor="middle">${b.status.total}</text>
                <text x="80" y="104" text-anchor="middle">công việc</text>
            </svg>
            <ul><c:forEach var="p" items="${b.status.parts}"><li><span class="o mau-${p.key}"></span><span><c:out value="${statuses[p.key]}"/></span><b>${p.count}</b></li></c:forEach></ul>
        </div>
    </section>
    <section class="the vua" aria-labelledby="tuan-h">
        <div class="dau"><h2 id="tuan-h">${cuaMinh ? 'Việc được giao và hoàn thành theo tuần' : 'Giao mới và hoàn thành theo tuần'}</h2>
            <ul class="chu-thich"><li><span class="o mau-doing"></span>${cuaMinh ? 'Được giao' : 'Giao mới'}</li><li><span class="o mau-done"></span>Hoàn thành</li></ul></div>
        <ul class="tuan"><c:forEach var="t" items="${b.weekly.columns}">
            <li title="Tuần từ ${t.label}: giao ${t.assigned}, hoàn thành ${t.done}">
                <span class="sr-only">Tuần từ ${t.label}: giao ${t.assigned}, hoàn thành ${t.done}</span>
                <span class="cap" aria-hidden="true">
                    <span><c:if test="${t.assigned gt 0}">${t.assigned}<svg class="mau-doing" height="${t.assignedH}"></svg></c:if></span>
                    <span><c:if test="${t.done gt 0}">${t.done}<svg class="mau-done" height="${t.doneH}"></svg></c:if></span>
                </span>
                <span class="ngay" aria-hidden="true">${fn:replace(t.label, '/', '/<wbr>')}</span></li>
        </c:forEach></ul>
    </section>
</div>
</c:if>

<%-- Danh sách nào rỗng thì không hiện. --%>
<div class="hang">
    <c:if test="${not empty b.myOpen}">
    <section class="the" aria-labelledby="toi-h">
        <div class="dau"><h2 id="toi-h">Việc bạn cần làm</h2><a class="link" href="<c:out value='${uCuaToi}'/>">Xem tất cả</a></div>
        <ul class="ds"><c:forEach var="row" items="${b.myOpen}">
            <c:url value="/cong-viec/chi-tiet" var="u"><c:param name="id" value="${row.id}"/></c:url>
            <li><t:glyph st="${row.st}" late="${row.dueState eq 'late'}"/><div><a href="<c:out value='${u}'/>"><c:out value="${row.title}"/></a>
                <small class="${row.dueState eq 'late' ? 'do' : ''}"><c:out value="${row.dueLabel}"/></small>
                <c:if test="${not empty row.returned}"><small><span class="do">Bị trả lại:</span> <c:out value="${row.returned.reason}"/></small></c:if></div></li>
        </c:forEach></ul>
    </section>
    </c:if>
    <c:if test="${not empty b.unassignedDocs}">
    <section class="the" aria-labelledby="vb-h">
        <div class="dau"><h2 id="vb-h">Văn bản đến chưa giao</h2>
            <c:choose><c:when test="${fn:length(b.unassignedDocs) gt 4}"><a class="link" href="<c:out value='${uXuLy}'/>#chua-giao">Xem cả ${fn:length(b.unassignedDocs)} văn bản</a></c:when>
            <c:otherwise><a class="link" href="<c:out value='${uVanBan}'/>">Mở kho văn bản</a></c:otherwise></c:choose></div>
        <ul class="ds"><c:forEach var="doc" items="${b.unassignedDocs}" end="3">
            <c:url value="/van-ban/chi-tiet" var="u"><c:param name="id" value="${doc.id}"/></c:url>
            <li><div><a href="<c:out value='${u}'/>"><c:out value="${doc.title}"/></a>
                <small><c:out value="${doc.no}"/>, <c:out value="${doc.issuer}"/></small></div></li>
        </c:forEach></ul>
    </section>
    </c:if>
    <%-- Người chỉ xem việc của mình: hai danh sách ngắn xếp chồng bên phải. --%>
    <c:if test="${cuaMinh}"><div class="cot"></c:if>
    <c:if test="${not empty b.recentSubs}">
    <section class="the" aria-labelledby="nop-h">
        <div class="dau"><h2 id="nop-h">${cuaMinh ? 'Kết quả đang chờ duyệt' : 'Vừa nộp kết quả'}</h2>
            <c:if test="${b.reviewTotal gt 0}"><a class="link" href="<c:out value='${uDuyet}'/>">Duyệt</a></c:if></div>
        <ul class="ds"><c:forEach var="row" items="${b.recentSubs}">
            <c:url value="/cong-viec/chi-tiet" var="u"><c:param name="id" value="${row.id}"/></c:url>
            <li><t:glyph st="review"/><div><a href="<c:out value='${u}'/>"><c:out value="${row.title}"/></a>
                <small><c:out value="${row.owner eq account.id ? 'Bạn' : people[row.owner]}"/> ${row.again ? 'nộp lại' : 'nộp'} lúc <c:out value="${row.when}"/></small></div></li>
        </c:forEach></ul>
    </section>
    </c:if>
    <c:if test="${cuaMinh and not empty b.unreadDocs}">
    <section class="the" aria-labelledby="doc-h">
        <div class="dau"><h2 id="doc-h">Văn bản đến chưa đọc</h2><a class="link" href="<c:out value='${uChuaDoc}'/>">Xem tất cả</a></div>
        <ul class="ds"><c:forEach var="doc" items="${b.unreadDocs}">
            <c:url value="/van-ban/chi-tiet" var="u"><c:param name="id" value="${doc.id}"/></c:url>
            <li><div><a href="<c:out value='${u}'/>"><c:out value="${doc.title}"/></a>
                <small><c:out value="${doc.no}"/>, <c:out value="${doc.issuer}"/></small></div></li>
        </c:forEach></ul>
    </section>
    </c:if>
    <c:if test="${cuaMinh}"></div></c:if>
</div>
<script src="<c:url value='/assets/dong-ho.js?v=${v}'/>" defer></script>
<%@ include file="parts/footer.jspf" %>
