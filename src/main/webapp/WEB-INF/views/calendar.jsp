<%@ include file="parts/header.jspf" %>
<%-- Lịch công tác: ngày, tuần (lưới giờ), tháng, danh sách. Dữ liệu dựng sẵn trong Agenda.view (biến cal). --%>
<%-- Tiêu đề: tuần lấy ngày đầu và ngày cuối; ngày và tháng dùng tiêu đề có sẵn. --%>
<c:set var="dsNgay" value="${empty cal.grid ? cal.agenda : cal.grid.days}"/>
<c:set var="tieuDe" value="${cal.title}"/>
<c:if test="${cal.view eq 'tuan' or cal.view eq 'ds'}">
    <c:set var="n1" value="${dsNgay[0].date}"/><c:set var="n2" value="${dsNgay[6].date}"/>
    <c:set var="thangDau" value=" tháng ${fn:substring(n1, 5, 7) + 0}"/>
    <c:set var="tieuDe" value="${fn:substring(n1, 8, 10) + 0}${fn:substring(n1, 5, 7) eq fn:substring(n2, 5, 7) ? '' : thangDau} đến ${fn:substring(n2, 8, 10) + 0} tháng ${fn:substring(n2, 5, 7) + 0}, ${fn:substring(n2, 0, 4)}"/>
</c:if>
<c:set var="cuaToi" value="${cal.scopes[0].on}"/>
<div class="phead">
    <div class="phead-t"><h1><c:out value="${tieuDe}"/></h1>
        <p class="psub"><c:if test="${tieuDe ne cal.title}"><c:out value="${fn:substringBefore(cal.title, ' · ')}"/>, </c:if>${cal.count eq 0 ? 'chưa có' : cal.count} sự kiện ${cuaToi ? 'của bạn' : 'trong lịch chung'}</p></div>
    <div class="actions">
        <a class="btn btn-g btn-ic mui" href="<c:url value='${cal.nav.prev}'/>" aria-label="Kỳ trước"><svg class="ic" aria-hidden="true"><use href="#i-left"/></svg></a>
        <a class="btn" href="<c:url value='${cal.nav.today}'/>">Hôm nay</a>
        <a class="btn btn-g btn-ic mui" href="<c:url value='${cal.nav.next}'/>" aria-label="Kỳ sau"><svg class="ic" aria-hidden="true"><use href="#i-right"/></svg></a>
        <button class="btn btn-ic" type="button" popovertarget="lich-nho" aria-label="Chọn ngày khác"><svg class="ic" aria-hidden="true"><use href="#i-cal"/></svg></button>
        <a class="btn btn-p" href="#tao-lich"><svg class="ic" aria-hidden="true"><use href="#i-plus"/></svg>Tạo lịch</a>
    </div>
</div>

<%-- Lịch nhỏ để nhảy tới ngày bất kỳ: popover của trình duyệt, bấm ra ngoài là đóng. --%>
<section class="lich-nho" id="lich-nho" popover aria-label="Chọn ngày">
    <div class="dau-nho"><a class="btn btn-g btn-ic" href="<c:url value='${cal.mini.prev}'/>" aria-label="Tháng trước"><svg class="ic" aria-hidden="true"><use href="#i-left"/></svg></a>
        <b><c:out value="${cal.mini.title}"/></b>
        <a class="btn btn-g btn-ic" href="<c:url value='${cal.mini.next}'/>" aria-label="Tháng sau"><svg class="ic" aria-hidden="true"><use href="#i-right"/></svg></a></div>
    <div class="o-ngay">
        <c:forEach var="w" items="${cal.mini.dows}"><span aria-hidden="true"><c:out value="${w}"/></span></c:forEach>
        <c:forEach var="m" items="${cal.mini.cells}"><a class="${m.out ? 'out ' : ''}${m.today ? 'is-today ' : ''}${m.has ? 'has' : ''}" href="<c:url value='${m.href}'/>" aria-label="<c:out value='${m.label}'/>" <c:if test="${m.sel}">aria-current="date"</c:if>>${m.n}</a></c:forEach>
    </div>
</section>

<%-- Biểu mẫu tạo lịch chỉ hiện khi địa chỉ có #tao-lich (nút Tạo lịch, hoặc từ trang văn bản). --%>
<section class="card mo-khi-goi" id="tao-lich" aria-labelledby="tao-h">
    <div class="card-h"><h2 id="tao-h">Tạo lịch</h2><a class="btn btn-g btn-ic" href="#noi-dung" aria-label="Đóng biểu mẫu"><svg class="ic" aria-hidden="true"><use href="#i-close"/></svg></a></div>
    <form class="card-b form" method="post" action="<c:url value='/thao-tac'/>">
        <%@ include file="parts/command.jspf" %><input type="hidden" name="action" value="createEvent">
        <%@ include file="parts/event-fields.jspf" %>
        <div class="form-foot"><button class="btn btn-p" type="submit">Tạo lịch</button><span class="hint">Tạo xong, trang chi tiết sẽ báo nếu bị trùng giờ.</span></div>
    </form>
</section>

<nav class="tabs" aria-label="Phạm vi lịch"><c:forEach var="s" items="${cal.scopes}"><a class="tab" href="<c:url value='${s.href}'/>" <c:if test="${s.on}">aria-current="page"</c:if>><c:out value="${s.label}"/></a></c:forEach></nav>

<div class="lich-dau">
    <div class="lich-bao">
        <c:if test="${fn:length(cal.conflictsToday) gt 1}"><p class="bao-do" role="status"><svg class="ic" aria-hidden="true"><use href="#i-alert"/></svg><span>Hôm nay có <c:out value="${fn:length(cal.conflictsToday)}"/> lịch trùng giờ:
            <c:forEach var="x" items="${cal.conflictsToday}" varStatus="st"><c:out value="${x}"/>${st.last ? '.' : '; '}</c:forEach>
            <c:if test="${not (cal.view eq 'ngay' and cal.nav.current)}"><a href="<c:url value='/lich?xem=ngay'/>">Xem hôm nay</a></c:if></span></p></c:if>
        <c:if test="${not empty cal.pending}"><p><a class="link" href="#loi-moi">${fn:length(cal.pending)} lời mời chờ bạn trả lời</a></p></c:if>
    </div>
    <nav class="seg" aria-label="Kiểu xem"><c:forEach var="k" items="${cal.views}"><a href="<c:url value='${k.href}'/>" <c:if test="${k.on}">aria-current="page"</c:if>><c:out value="${k.label}"/></a></c:forEach></nav>
</div>

<%-- Trạng thái công việc để vẽ hình tròn cạnh hạn (dữ liệu lịch chỉ có mã việc). --%>
<jsp:useBean id="viecTheoMa" class="java.util.HashMap"/>
<c:forEach var="k" items="${workspace.tasks}"><c:set target="${viecTheoMa}" property="${k.id}" value="${k}"/></c:forEach>

<div class="lich-khung${empty cal.selected ? '' : ' co-ben'}">
<div class="lich-chinh">
<c:choose>
<c:when test="${not empty cal.grid}">
    <%-- Mọi sự kiện nằm trong 7 giờ đến 18 giờ thì chỉ hiện khoảng đó; có lịch ngoài giờ thì hiện cả ngày và cuộn. --%>
    <c:set var="gon" value="${true}"/>
    <c:forEach var="d" items="${cal.grid.days}"><c:forEach var="b" items="${d.blocks}"><c:if test="${b.row lt 29 or b.row + b.span gt 73}"><c:set var="gon" value="${false}"/></c:if></c:forEach></c:forEach>
    <div class="card tg-the"><div class="tg-cuon" tabindex="0" role="group" aria-label="Lưới lịch theo giờ">
    <div class="tg tg-c${cal.grid.cols}${gon ? ' tg-gon' : ''}">
        <div class="tg-head">
            <span></span>
            <c:forEach var="d" items="${cal.grid.days}"><a class="tg-dh${d.today ? ' is-today' : ''}" href="<c:url value='${d.href}'/>" aria-label="Xem ${fn:toLowerCase(d.weekday)} ngày ${d.label}${d.today ? ', hôm nay' : ''}"><c:out value="${d.weekday}"/><b>${fn:substring(d.date, 8, 10) + 0}</b></a></c:forEach>
        </div>
        <c:if test="${cal.toggles.deadlines.on}"><div class="tg-han">
            <span>Hạn</span>
            <c:forEach var="d" items="${cal.grid.days}"><div><c:forEach var="h" items="${d.deadlines}"><c:set var="k" value="${viecTheoMa[h.id]}"/><c:set var="tre" value="${(k.st eq 'todo' or k.st eq 'doing') and k.due lt now}"/>
                <a class="han${tre ? ' tre' : ''}" href="<c:url value='${h.href}'/>" title="<c:out value='${h.time}: ${h.title}'/>"><t:glyph st="${k.st}" late="${tre}"/><span><c:out value="${h.title}"/></span></a></c:forEach></div></c:forEach>
        </div></c:if>
        <div class="tg-body" data-scroll-row="29">
            <div class="tg-time" aria-hidden="true"><c:forEach var="h" items="${cal.grid.hours}"><c:if test="${not gon or (h.row ge 29 and h.row lt 73)}"><span class="gs-${h.row} gl-4">${h.label}</span></c:if></c:forEach></div>
            <c:forEach var="d" items="${cal.grid.days}">
                <div class="tg-col" role="group" aria-label="${d.weekday} ${d.label}">
                    <c:forEach var="b" items="${d.blocks}"><a class="${b.cls} gs-${b.row} gl-${b.span} ${b.lane}" href="<c:url value='${b.href}'/>" title="<c:out value='${b.time} ${b.title}'/><c:if test="${not empty b.place}">, <c:out value='${b.place}'/></c:if>"><b>${b.multiDay ? ui:dt(b.sort) : ui:hm(b.sort)}</b>
                        <span><c:out value="${b.title}"/></span><c:if test="${not empty b.clash}"><span class="sr-only">, trùng giờ với <c:out value="${b.clash}"/></span></c:if></a></c:forEach>
                    <c:if test="${d.today and cal.grid.nowRow gt 0 and (not gon or (cal.grid.nowRow ge 29 and cal.grid.nowRow lt 73))}"><span class="tg-now gs-${cal.grid.nowRow}" aria-hidden="true"></span></c:if>
                </div>
            </c:forEach>
        </div>
    </div></div></div>
</c:when>
<c:when test="${not empty cal.month}">
    <div class="card thang">
        <c:forEach var="w" items="${cal.month.dows}"><span class="thu" aria-hidden="true"><c:out value="${w}"/></span></c:forEach>
        <c:forEach var="o" items="${cal.month.cells}">
            <div class="o-thang${o.out ? ' out' : ''}${o.today ? ' is-today' : ''}">
                <a class="so" href="<c:url value='${o.href}'/>" aria-label="<c:out value='${o.label}'/>">${o.n}</a>
                <c:forEach var="it" items="${o.items}"><c:choose>
                    <c:when test="${it.kind eq 'task'}"><c:set var="k" value="${viecTheoMa[it.id]}"/><c:set var="tre" value="${(k.st eq 'todo' or k.st eq 'doing') and k.due lt now}"/>
                        <a class="han${tre ? ' tre' : ''}" href="<c:url value='${it.href}'/>" title="<c:out value='${it.time}: ${it.title}'/>"><t:glyph st="${k.st}" late="${tre}"/><span><c:out value="${it.title}"/></span></a></c:when>
                    <c:otherwise><a class="${it.cls}" href="<c:url value='${it.href}'/>" title="<c:out value='${it.time} ${it.title}'/>"><b>${ui:hm(it.sort)}</b> <span><c:out value="${it.title}"/></span><c:if test="${not empty it.clash}"><span class="sr-only">, trùng giờ</span></c:if></a></c:otherwise></c:choose></c:forEach>
                <c:if test="${o.more gt 0}"><a class="link" href="<c:url value='${o.href}'/>">Thêm ${o.more} mục</a></c:if>
            </div>
        </c:forEach>
    </div>
</c:when>
<c:otherwise>
    <div class="card ds-lich">
        <c:forEach var="g" items="${cal.agenda}"><section class="${g.today ? 'is-today' : ''}" aria-label="${g.weekday} ${g.label}">
            <a class="ngay" href="<c:url value='${g.href}'/>"><b>${fn:substring(g.date, 8, 10) + 0}</b><span><c:out value="${g.weekday}"/><c:if test="${g.today}">, hôm nay</c:if></span></a>
            <ul>
                <c:if test="${g.none}"><li class="muted trong">Không có lịch</li></c:if>
                <c:forEach var="it" items="${g.items}"><li><c:choose>
                    <c:when test="${it.kind eq 'task'}"><c:set var="k" value="${viecTheoMa[it.id]}"/><c:set var="tre" value="${(k.st eq 'todo' or k.st eq 'doing') and k.due lt now}"/>
                        <a href="<c:url value='${it.href}'/>"><span class="gio"><c:out value="${it.time}"/></span><span class="${tre ? 'do' : ''}"><c:out value="${it.title}"/></span></a><t:status st="${k.st}" late="${tre}"/></c:when>
                    <c:otherwise><a class="${fn:contains(it.cls, 'cancelled') ? 'huy' : ''}" href="<c:url value='${it.href}'/>"><span class="gio"><c:out value="${it.time}"/></span><span><b><c:out value="${it.title}"/></b><small><c:out value="${it.place}" default="Chưa có địa điểm"/></small>
                        <c:if test="${not empty it.clash}"><small class="do">Trùng giờ với <c:out value="${it.clash}"/></small></c:if></span></a>
                        <span class="stp ${it.tag eq 'Đã hủy' ? 'st-bad' : 'st-info'}"><c:out value="${fn:contains(it.cls, 'pending') ? 'Chưa trả lời' : it.tag}"/></span></c:otherwise></c:choose></li></c:forEach>
            </ul></section></c:forEach>
    </div>
</c:otherwise>
</c:choose>
<div class="lich-chan"><span>Đang hiện</span>
    <a class="chip${cal.toggles.events.on ? ' on' : ''}" href="<c:url value='${cal.toggles.events.href}'/>" aria-label="Sự kiện, ${cal.toggles.events.on ? 'đang hiện, bấm để ẩn' : 'đang ẩn, bấm để hiện'}">Sự kiện</a>
    <a class="chip${cal.toggles.deadlines.on ? ' on' : ''}" href="<c:url value='${cal.toggles.deadlines.href}'/>" aria-label="Hạn công việc, ${cal.toggles.deadlines.on ? 'đang hiện, bấm để ẩn' : 'đang ẩn, bấm để hiện'}">Hạn công việc</a>
    <c:if test="${cal.view ne 'ds'}"><span class="ghi-chu">Nền đỏ là trùng giờ, viền đứt là chưa trả lời, gạch ngang là đã hủy.</span></c:if></div>
</div>

<c:if test="${not empty cal.selected}"><c:set var="ev" value="${cal.selected}"/>
<aside class="card lich-ben" aria-labelledby="ev-h">
    <div class="card-h"><h2 id="ev-h"><c:out value="${ev.title}"/></h2>
        <a class="btn btn-g btn-ic" href="<c:url value='${cal.close}'/>" aria-label="Đóng"><svg class="ic" aria-hidden="true"><use href="#i-close"/></svg></a></div>
    <div class="card-b">
        <c:if test="${ev.status ne 'scheduled'}"><span class="stp ${ev.status eq 'cancelled' ? 'st-bad' : 'st-review'}"><c:out value="${eventStatuses[ev.status]}"/></span></c:if>
        <dl class="facts">
            <dt>Thời gian</dt><dd><c:out value="${ev.time}"/><c:if test="${not ev.multiDay}">, <c:out value="${ui:d(ev.start)}"/></c:if></dd>
            <dt>Địa điểm</dt><dd><c:out value="${ev.place}" default="Chưa có"/></dd>
            <dt>Chủ trì</dt><dd><c:out value="${people[ev.host]}"/></dd>
            <c:if test="${ev.scope eq 'personal'}"><dt>Phạm vi</dt><dd>Lịch cá nhân</dd></c:if>
        </dl>
        <c:if test="${not empty ev.conflictWith}"><p class="callout bad"><span>Trùng giờ với <c:forEach var="w" items="${ev.conflictWith}" varStatus="st"><c:out value="${w}"/>${st.last ? '.' : '; '}</c:forEach></span></p></c:if>
        <c:if test="${not empty ev.desc}"><p class="prose"><c:out value="${ev.desc}"/></p></c:if>
        <c:if test="${ev.canRespond}">
            <c:set var="rid" value="${ev.id}"/><c:set var="mine" value="${ev.myResponse}"/><c:set var="note" value="${ev.respNote[account.id]}"/><c:set var="back" value="${cal.back}"/>
            <%@ include file="parts/rsvp-form.jspf" %></c:if>
        <c:set var="lich" value="${ev}"/>
        <details><summary>${fn:length(ev.att)} người tham dự</summary><%@ include file="parts/nguoi-du.jspf" %></details>
        <c:url value="/lich/chi-tiet" var="evUrl"><c:param name="id" value="${ev.id}"/></c:url>
        <div class="actions"><a class="btn" href="<c:out value='${evUrl}'/>">Xem chi tiết</a>
            <c:if test="${ev.organiser and ev.status ne 'cancelled'}"><a class="btn" href="<c:out value='${evUrl}'/>#sua-lich">Đổi giờ</a></c:if></div>
    </div>
</aside>
</c:if>
</div>

<c:if test="${not empty cal.pending}">
<section class="card" id="loi-moi" aria-labelledby="pd-h">
    <div class="card-h"><h2 id="pd-h">Lời mời chờ bạn trả lời</h2></div>
    <ul class="rows"><c:forEach var="p" items="${cal.pending}">
        <li class="row loi-moi"><div class="row-t"><a href="<c:url value='${p.href}'/>"><c:out value="${p.title}"/></a>
            <span class="row-m"><c:out value="${ui:dt(p.start)}"/><c:if test="${not empty p.place}">, <c:out value="${p.place}"/></c:if></span></div>
            <c:set var="rid" value="${p.id}"/><c:set var="mine" value=""/><c:set var="note" value=""/><c:set var="back" value="${cal.back}"/>
            <%@ include file="parts/rsvp-form.jspf" %></li></c:forEach></ul>
</section>
</c:if>
<script src="<c:url value='/assets/chon-nguoi.js?v=${v}'/>" defer></script>
<script src="<c:url value='/assets/lich.js?v=${v}'/>" defer></script>
<%@ include file="parts/footer.jspf" %>
