<%@ include file="parts/header.jspf" %>
<div class="phead">
    <div class="phead-t"><h1>Lịch công tác</h1>
        <p class="psub">${cal.scopes[0].on ? 'Lịch bạn chủ trì, tạo hoặc được mời' : 'Lịch chung của đơn vị'}. Sự kiện (họp, làm việc) khác với hạn công việc.</p></div>
    <div class="actions"><a class="btn btn-p" href="#tao-lich"><svg class="ic"><use href="#i-plus"/></svg>Tạo lịch</a></div>
</div>

<div class="cal-bar">
    <div class="cal-nav">
        <a class="btn btn-sm" href="<c:url value='${cal.nav.today}'/>" <c:if test="${cal.nav.current}">aria-disabled="true"</c:if>>Hôm nay</a>
        <a class="btn btn-sm btn-ic" href="<c:url value='${cal.nav.prev}'/>" aria-label="Kỳ trước"><svg class="ic ic-sm"><use href="#i-left"/></svg></a>
        <a class="btn btn-sm btn-ic" href="<c:url value='${cal.nav.next}'/>" aria-label="Kỳ sau"><svg class="ic ic-sm"><use href="#i-right"/></svg></a>
        <h2 class="cal-title"><c:out value="${cal.title}"/></h2>
        <span class="meta"><c:out value="${cal.count}"/> sự kiện</span>
    </div>
    <div class="cal-modes">
        <nav class="seg" aria-label="Phạm vi lịch"><c:forEach var="s" items="${cal.scopes}">
            <a href="<c:url value='${s.href}'/>" <c:if test="${s.on}">aria-current="page"</c:if>><c:out value="${s.label}"/></a></c:forEach></nav>
        <nav class="seg" aria-label="Kiểu xem"><c:forEach var="v" items="${cal.views}">
            <a href="<c:url value='${v.href}'/>" <c:if test="${v.on}">aria-current="page"</c:if>><c:out value="${v.label}"/></a></c:forEach></nav>
    </div>
</div>
<div class="cal-filters">
    <span class="meta">Hiển thị</span>
    <a class="chip ${cal.toggles.events.on ? 'on' : ''}" href="<c:url value='${cal.toggles.events.href}'/>" aria-label="Sự kiện: ${cal.toggles.events.on ? 'đang hiện, bấm để ẩn' : 'đang ẩn, bấm để hiện'}"><span class="key key-ev" aria-hidden="true"></span>Sự kiện</a>
    <a class="chip ${cal.toggles.deadlines.on ? 'on' : ''}" href="<c:url value='${cal.toggles.deadlines.href}'/>" aria-label="Hạn công việc: ${cal.toggles.deadlines.on ? 'đang hiện, bấm để ẩn' : 'đang ẩn, bấm để hiện'}"><span class="key key-task" aria-hidden="true"></span>Hạn công việc</a>
    <span class="cal-legend">Viền đỏ bên trái: trùng giờ. Viền đứt: chưa phản hồi. Gạch ngang: đã hủy.</span>
</div>

<c:if test="${fn:length(cal.conflictsToday) gt 1}">
<p class="callout" role="status"><svg class="ic"><use href="#i-alert"/></svg><span><b>Hôm nay bạn có <c:out value="${fn:length(cal.conflictsToday)}"/> sự kiện trùng giờ:</b>
    <c:forEach var="c" items="${cal.conflictsToday}" varStatus="st"><c:out value="${c}"/><c:if test="${not st.last}">; </c:if></c:forEach>.
    Hệ thống chỉ cảnh báo, bạn quyết định giữ hay đổi.</span></p>
</c:if>

<div class="cal-layout">
<div class="cal-main">
<c:choose>
<c:when test="${not empty cal.grid}">
    <div class="tg-wrap">
    <div class="tg tg-c${cal.grid.cols}">
        <div class="tg-head">
            <span class="tg-corner"></span>
            <c:forEach var="d" items="${cal.grid.days}">
                <a class="tg-dh ${d.today ? 'is-today' : ''} ${d.weekend ? 'weekend' : ''}" href="<c:url value='${d.href}'/>" aria-label="Xem ngày ${d.weekday} ${d.label}">
                    <span><c:out value="${cal.grid.cols eq 1 ? d.weekday : d.abbr}"/></span><b><c:out value="${d.label}"/></b></a>
            </c:forEach>
            <span class="tg-lab">Hạn</span>
            <c:forEach var="d" items="${cal.grid.days}">
                <div class="tg-dl"><c:forEach var="t" items="${d.deadlines}">
                    <a class="${t.cls}" href="<c:url value='${t.href}'/>" title="${fn:escapeXml(t.title)}"><span class="evt-t"><c:out value="${t.time}"/> · <c:out value="${t.title}"/></span></a>
                </c:forEach></div>
            </c:forEach>
        </div>
        <div class="tg-body" tabindex="0" aria-label="Lịch theo giờ, cuộn để xem cả ngày" data-scroll-row="${cal.grid.nowRow ge 37 and cal.grid.nowRow le 76 ? cal.grid.nowRow - 8 : 29}">
            <div class="tg-time" aria-hidden="true"><c:forEach var="h" items="${cal.grid.hours}"><span class="gs-${h.row} gl-4"><c:out value="${h.label}"/></span></c:forEach></div>
            <c:forEach var="d" items="${cal.grid.days}">
                <div class="tg-col ${d.today ? 'is-today' : ''}" role="list" aria-label="${d.weekday} ${d.label}">
                    <c:forEach var="b" items="${d.blocks}">
                        <a class="${b.cls} gs-${b.row} gl-${b.span} ${b.lane}" href="<c:url value='${b.href}'/>" role="listitem">
                            <span class="evt-m num"><c:out value="${b.time}"/></span><span class="evt-t"><c:out value="${b.title}"/></span>
                            <c:if test="${b.span ge 4 and not empty b.place}"><span class="evt-m"><c:out value="${b.place}"/></span></c:if></a>
                    </c:forEach>
                    <c:if test="${d.today and cal.grid.nowRow gt 0}"><span class="tg-now gs-${cal.grid.nowRow}" aria-hidden="true"></span></c:if>
                </div>
            </c:forEach>
        </div>
    </div>
    </div>
</c:when>
<c:when test="${not empty cal.month}">
    <div class="cal-m" role="grid" aria-label="${fn:escapeXml(cal.title)}">
        <c:forEach var="w" items="${cal.month.dows}"><span class="cal-dow" role="columnheader"><c:out value="${w}"/></span></c:forEach>
        <c:forEach var="c" items="${cal.month.cells}">
            <div class="mc ${c.out ? 'out' : ''} ${c.today ? 'is-today' : ''} ${c.sel ? 'sel' : ''}" role="gridcell">
                <a class="mc-n num" href="<c:url value='${c.href}'/>" aria-label="${fn:escapeXml(c.label)}"><c:out value="${c.n}"/></a>
                <c:forEach var="it" items="${c.items}">
                    <a class="${it.cls}" href="<c:url value='${it.href}'/>" title="${fn:escapeXml(it.title)}"><span class="evt-t"><c:out value="${it.kind eq 'task' ? it.time : fn:substring(it.time, 0, 5)}"/> <c:out value="${it.title}"/></span></a>
                </c:forEach>
                <c:if test="${c.more gt 0}"><a class="mc-more" href="<c:url value='${c.href}'/>">+<c:out value="${c.more}"/> nữa</a></c:if>
            </div>
        </c:forEach>
    </div>
</c:when>
<c:otherwise>
    <div class="cal-ag" role="list" aria-label="Lịch dạng danh sách theo tuần">
        <c:forEach var="g" items="${cal.agenda}">
            <section class="ag-day ${g.today ? 'is-today' : ''}" role="listitem" aria-label="${g.weekday} ${g.label}">
                <a class="ag-date" href="<c:url value='${g.href}'/>"><b class="num"><c:out value="${g.label}"/></b><span><c:out value="${g.weekday}"/><c:if test="${g.today}">, hôm nay</c:if></span></a>
                <div class="ag-list">
                    <c:if test="${g.none}"><span class="ag-empty">Không có lịch</span></c:if>
                    <c:forEach var="it" items="${g.items}">
                        <a class="ag-it ${it.cls}" href="<c:url value='${it.href}'/>"><span class="ag-time num"><c:out value="${it.time}"/></span>
                            <span class="ag-main"><span class="ag-title"><c:out value="${it.title}"/></span><span class="ag-place"><c:out value="${empty it.place ? 'Chưa có địa điểm' : it.place}"/></span></span>
                            <span class="ag-tag"><c:out value="${it.tag}"/></span></a>
                    </c:forEach>
                </div>
            </section>
        </c:forEach>
    </div>
</c:otherwise>
</c:choose>
</div>

<aside class="cal-side">
    <c:if test="${not empty cal.selected}"><c:set var="ev" value="${cal.selected}"/>
    <section class="card" aria-labelledby="ev-h">
        <div class="card-h"><h2 id="ev-h"><c:out value="${ev.title}"/></h2>
            <a class="btn btn-sm btn-g btn-ic" href="<c:url value='${cal.close}'/>" aria-label="Đóng chi tiết"><svg class="ic ic-sm"><use href="#i-close"/></svg></a></div>
        <div class="card-b ev-side">
            <div class="row-m"><span class="stp ${ev.status eq 'cancelled' ? 'st-bad' : (ev.status eq 'changed' ? 'st-review' : 'st-info')}"><c:out value="${eventStatuses[ev.status]}" default="Đã lên lịch"/></span>
                <span class="tag"><c:out value="${ev.scope eq 'personal' ? 'Cá nhân' : 'Lịch chung'}"/></span></div>
            <dl class="facts">
                <dt>Thời gian</dt><dd><b class="num"><c:out value="${ev.time}"/></b>, <c:out value="${ui:d(ev.start)}"/></dd>
                <dt>Địa điểm</dt><dd><c:out value="${ev.place}" default="Chưa có địa điểm"/></dd>
                <dt>Chủ trì</dt><dd><c:out value="${people[ev.host]}"/></dd>
            </dl>
            <c:if test="${not empty ev.conflictWith}"><p class="callout bad"><svg class="ic ic-sm"><use href="#i-alert"/></svg><span>Trùng giờ với: <c:forEach var="w" items="${ev.conflictWith}" varStatus="st"><c:out value="${w}"/><c:if test="${not st.last}">; </c:if></c:forEach></span></p></c:if>
            <c:if test="${not empty ev.desc}"><p class="prose"><c:out value="${ev.desc}"/></p></c:if>
            <div><span class="meta">Người tham dự (<c:out value="${fn:length(ev.att)}"/>)</span>
                <ul class="cl"><c:forEach var="aid" items="${ev.att}"><c:set var="r" value="${ev.resp[aid]}"/>
                    <li><t:av uid="${aid}" name="${true}"/><span class="cl-t"></span>
                        <span class="stp ${r eq 'accepted' ? 'st-done' : (r eq 'declined' ? 'st-bad' : (r eq 'tentative' or r eq 'maybe' ? 'st-review' : 'st-todo'))}"><c:out value="${rsvp[r]}" default="Chưa phản hồi"/></span></li>
                </c:forEach></ul></div>
            <c:if test="${ev.canRespond}">
            <form class="ev-resp" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
                <input type="hidden" name="action" value="respond"><input type="hidden" name="id" value="<c:out value='${ev.id}'/>"><input type="hidden" name="back" value="<c:out value='${cal.back}'/>">
                <button class="btn btn-sm ${ev.myResponse eq 'accepted' ? 'btn-p' : ''}" type="submit" name="response" value="accepted" aria-pressed="${ev.myResponse eq 'accepted'}">Tham dự</button>
                <button class="btn btn-sm" type="submit" name="response" value="tentative" aria-pressed="${ev.myResponse eq 'tentative' or ev.myResponse eq 'maybe'}">Chờ</button>
                <button class="btn btn-sm btn-do" type="submit" name="response" value="declined" aria-pressed="${ev.myResponse eq 'declined'}">Từ chối</button>
            </form></c:if>
            <c:url value="/lich/chi-tiet" var="evUrl"><c:param name="id" value="${ev.id}"/></c:url>
            <a class="btn btn-sm" href="<c:out value='${evUrl}'/>">${ev.organiser and ev.status ne 'cancelled' ? 'Sửa, đổi giờ hoặc hủy' : 'Mở trang chi tiết'}</a>
        </div>
    </section>
    </c:if>

    <c:if test="${not empty cal.pending}">
    <section class="card" aria-labelledby="pd-h">
        <div class="card-h"><h2 id="pd-h">Lời mời chờ phản hồi</h2><span class="stp st-review"><c:out value="${fn:length(cal.pending)}"/></span></div>
        <ul class="rows">
            <c:forEach var="p" items="${cal.pending}">
            <li class="row pd-row"><div class="row-t"><a href="<c:url value='${p.href}'/>"><c:out value="${p.title}"/></a>
                <span class="row-m"><svg class="ic ic-sm"><use href="#i-clock"/></svg><c:out value="${ui:dt(p.start)}"/><c:if test="${not empty p.place}">, <c:out value="${p.place}"/></c:if></span></div>
                <form class="row-a" method="post" action="<c:url value='/thao-tac'/>"><%@ include file="parts/command.jspf" %>
                    <input type="hidden" name="action" value="respond"><input type="hidden" name="id" value="<c:out value='${p.id}'/>"><input type="hidden" name="back" value="<c:out value='${cal.back}'/>">
                    <button class="btn btn-sm" type="submit" name="response" value="accepted">Tham dự</button>
                    <button class="btn btn-sm btn-g" type="submit" name="response" value="tentative">Chờ</button>
                    <button class="btn btn-sm btn-g" type="submit" name="response" value="declined">Từ chối</button></form></li>
            </c:forEach>
        </ul>
    </section>
    </c:if>

    <section class="card mini" aria-labelledby="mini-h">
        <div class="card-h"><h2 id="mini-h"><c:out value="${cal.mini.title}"/></h2>
            <span class="actions"><a class="btn btn-sm btn-g btn-ic" href="<c:url value='${cal.mini.prev}'/>" aria-label="Tháng trước"><svg class="ic ic-sm"><use href="#i-left"/></svg></a>
                <a class="btn btn-sm btn-g btn-ic" href="<c:url value='${cal.mini.next}'/>" aria-label="Tháng sau"><svg class="ic ic-sm"><use href="#i-right"/></svg></a></span></div>
        <div class="card-b"><div class="minical">
            <c:forEach var="w" items="${cal.mini.dows}"><span class="dow"><c:out value="${w}"/></span></c:forEach>
            <c:forEach var="m" items="${cal.mini.cells}">
                <a class="num ${m.out ? 'out' : ''} ${m.today ? 'is-today' : ''} ${m.sel ? 'sel' : ''} ${m.has ? 'has' : ''}" href="<c:url value='${m.href}'/>" aria-label="${fn:escapeXml(m.label)}" <c:if test="${m.sel}">aria-current="date"</c:if>><c:out value="${m.n}"/></a>
            </c:forEach>
        </div></div>
    </section>
</aside>
</div>

<section class="card" id="tao-lich">
    <div class="card-h"><h2>Tạo lịch công tác</h2></div>
    <form class="card-b form" method="post" action="<c:url value='/thao-tac'/>">
        <%@ include file="parts/command.jspf" %><input type="hidden" name="action" value="createEvent">
        <%@ include file="parts/event-fields.jspf" %>
        <p class="hint">Nếu lịch mới trùng giờ với lịch bạn đang chủ trì hoặc tham dự, trang chi tiết sẽ hiện cảnh báo ngay sau khi tạo.</p>
        <div class="form-foot"><button class="btn btn-p" type="submit">Tạo lịch</button></div>
    </form>
</section>
<%@ include file="parts/footer.jspf" %>
