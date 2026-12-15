<%@ include file="parts/header.jspf" %>
<c:set var="b" value="${board}"/>
<section class="today" aria-labelledby="today-h">
    <div class="today-l">
        <p class="eyebrow"><c:out value="${ui:d(today)}"/> · Giờ Việt Nam</p>
        <h1 id="today-h"><c:out value="${b.greeting}"/>, <c:out value="${ui:given(account.name)}"/></h1>
        <p class="today-sum"><c:out value="${b.summary}"/></p>
        <div class="quick">
            <c:url value="/cong-viec" var="qMine"><c:param name="pham-vi" value="mine"/></c:url>
            <c:url value="/cong-viec" var="qLate"><c:param name="pham-vi" value="late"/></c:url>
            <c:url value="/cong-viec" var="qReview"><c:param name="pham-vi" value="review"/></c:url>
            <c:url value="/van-ban" var="qDocs"><c:param name="chua-doc" value="1"/></c:url>
            <a class="chip" href="<c:out value='${qMine}'/>">Việc của tôi <b><c:out value="${b.myOpenCount}"/></b></a>
            <a class="chip ${navCounts.late gt 0 ? 'bad' : ''}" href="<c:out value='${qLate}'/>">Quá hạn trong phạm vi <b><c:out value="${navCounts.late}"/></b></a>
            <a class="chip" href="<c:out value='${qReview}'/>">Chờ tôi duyệt <b><c:out value="${fn:length(b.review)}"/></b></a>
            <a class="chip" href="<c:out value='${qDocs}'/>">Văn bản chưa đọc <b><c:out value="${b.unreadDocsCount}"/></b></a>
        </div>
        <c:choose>
            <c:when test="${not empty b.focus}">
                <c:url value="/cong-viec/chi-tiet" var="focusUrl"><c:param name="id" value="${b.focus.id}"/></c:url>
                <div class="focus">
                    <span class="focus-k">Nên làm trước</span>
                    <a class="focus-t" href="<c:out value='${focusUrl}'/>"><c:out value="${b.focus.title}"/></a>
                    <div class="focus-row">
                        <span class="row-m"><t:due row="${b.focus}"/><span>Checklist <c:out value="${b.focus.clDone}"/>/<c:out value="${b.focus.clTotal}"/></span></span>
                        <a class="btn btn-p btn-sm" href="<c:out value='${focusUrl}'/>">Mở việc<svg class="ic"><use href="#i-arrow"/></svg></a>
                    </div>
                    <t:bar pct="${b.focus.pct}" tone="${b.focus.dueState eq 'late' ? 'bad' : ''}" label="${true}"/>
                </div>
            </c:when>
            <c:when test="${canAssign}">
                <div class="focus"><span class="focus-k">Bắt đầu</span>
                    <p>Không có việc nào đang chờ bạn. Có thể giao việc mới từ văn bản đến.</p>
                    <div><a class="btn btn-p btn-sm" href="<c:url value='/cong-viec/giao'/>"><svg class="ic"><use href="#i-plus"/></svg>Giao việc</a></div></div>
            </c:when>
        </c:choose>
    </div>
    <div class="today-r">
        <h2>Nhịp công việc trong phạm vi của bạn</h2>
        <div class="stats">
            <c:url value="/cong-viec" var="sAll"><c:param name="pham-vi" value="all"/></c:url>
            <a class="stat" href="<c:out value='${sAll}'/>"><span class="stat-v"><c:out value="${navCounts.all}"/></span><span class="stat-l">việc trong phạm vi</span></a>
            <a class="stat bad" href="<c:out value='${qLate}'/>"><span class="stat-v"><c:out value="${navCounts.late}"/></span><span class="stat-l">việc trễ hạn</span></a>
            <a class="stat warn" href="<c:out value='${qReview}'/>"><span class="stat-v"><c:out value="${navCounts.review}"/></span><span class="stat-l">kết quả chờ duyệt</span></a>
            <a class="stat ok" href="<c:url value='/lich'/>"><span class="stat-v"><c:out value="${fn:length(b.today)}"/></span><span class="stat-l">lịch hôm nay</span></a>
        </div>
        <h2>Lịch hôm nay</h2>
        <c:choose>
            <c:when test="${empty b.today}"><p class="muted">Hôm nay chưa có lịch công tác.</p></c:when>
            <c:otherwise><ul class="agenda">
                <c:forEach var="ev" items="${b.today}">
                    <c:url value="/lich/chi-tiet" var="evUrl"><c:param name="id" value="${ev.id}"/></c:url>
                    <li><span class="when"><c:out value="${ev.time}"/></span>
                        <span><a href="<c:out value='${evUrl}'/>"><c:out value="${ev.title}"/></a>
                        <small class="meta"><c:if test="${not empty ev.place}"> · <c:out value="${ev.place}"/></c:if><c:if test="${ev.status eq 'cancelled'}"> · Đã hủy</c:if></small></span></li>
                </c:forEach>
            </ul></c:otherwise>
        </c:choose>
    </div>
</section>

<div class="grid-2">
    <div class="col">
        <section class="card" aria-labelledby="mine-h">
            <div class="card-h"><h2 id="mine-h">Việc của tôi</h2><a href="<c:out value='${qMine}'/>">Xem tất cả <c:out value="${b.myOpenCount}"/> việc</a></div>
            <c:if test="${empty b.myOpen}"><p class="empty"><svg class="ic"><use href="#i-check"/></svg>Bạn không còn việc đang mở.</p></c:if>
            <ul class="rows">
                <c:forEach var="row" items="${b.myOpen}">
                    <c:url value="/cong-viec/chi-tiet" var="detail"><c:param name="id" value="${row.id}"/></c:url>
                    <li class="row">
                        <div class="row-t"><a href="<c:out value='${detail}'/>"><c:out value="${row.title}"/></a>
                            <span class="row-m"><span class="code"><c:out value="${row.code}"/></span><t:pri pr="${row.pr}"/><t:status st="${row.st}"/>
                                <c:if test="${not empty row.returned}"><span class="stp st-bad">Bị trả bổ sung</span></c:if></span></div>
                        <div class="row-a"><t:due row="${row}"/></div>
                    </li>
                </c:forEach>
            </ul>
        </section>
        <c:if test="${not empty b.submitted or not empty b.returned}">
        <section class="card" aria-labelledby="sub-h">
            <div class="card-h"><h2 id="sub-h">Kết quả đã nộp của tôi</h2></div>
            <ul class="rows">
                <c:forEach var="row" items="${b.returned}">
                    <c:url value="/cong-viec/chi-tiet" var="detail"><c:param name="id" value="${row.id}"/></c:url>
                    <li class="row"><div class="row-t"><a href="<c:out value='${detail}'/>"><c:out value="${row.title}"/></a>
                        <span class="row-m">Lý do trả: <c:out value="${row.returned.reason}"/></span></div>
                        <span class="stp st-bad">Cần bổ sung</span></li>
                </c:forEach>
                <c:forEach var="row" items="${b.submitted}">
                    <c:url value="/cong-viec/chi-tiet" var="detail"><c:param name="id" value="${row.id}"/></c:url>
                    <li class="row"><div class="row-t"><a href="<c:out value='${detail}'/>"><c:out value="${row.title}"/></a>
                        <span class="row-m">Nộp lần <c:out value="${row.subCount}"/> · chờ <c:out value="${people[row.assigner]}"/> duyệt</span></div>
                        <t:status st="${row.st}"/></li>
                </c:forEach>
            </ul>
        </section>
        </c:if>
    </div>
    <div class="col">
        <section class="card" aria-labelledby="rv-h">
            <div class="card-h"><h2 id="rv-h">Chờ bạn duyệt</h2><a href="<c:out value='${qReview}'/>">Danh sách</a></div>
            <c:if test="${empty b.review}"><p class="empty"><svg class="ic"><use href="#i-check"/></svg>Không có kết quả nào chờ bạn duyệt.</p></c:if>
            <ul class="rows">
                <c:forEach var="row" items="${b.review}">
                    <c:url value="/cong-viec/chi-tiet" var="detail"><c:param name="id" value="${row.id}"/></c:url>
                    <li class="row"><div class="row-t"><a href="<c:out value='${detail}'/>"><c:out value="${row.title}"/></a>
                        <span class="row-m"><t:av uid="${row.owner}" name="${true}"/> · nộp lần <c:out value="${row.subCount}"/></span></div>
                        <a class="btn btn-sm" href="<c:out value='${detail}'/>#duyet">Xem và duyệt</a></li>
                </c:forEach>
            </ul>
        </section>
        <section class="card" aria-labelledby="doc-h">
            <div class="card-h"><h2 id="doc-h">Văn bản đến chưa đọc</h2><a href="<c:out value='${qDocs}'/>">Sổ văn bản</a></div>
            <c:if test="${empty b.unreadDocs}"><p class="empty"><svg class="ic"><use href="#i-check"/></svg>Bạn đã đọc hết văn bản đến.</p></c:if>
            <ul class="rows">
                <c:forEach var="doc" items="${b.unreadDocs}">
                    <c:url value="/van-ban/chi-tiet" var="docUrl"><c:param name="id" value="${doc.id}"/></c:url>
                    <li class="row"><div class="row-t"><a href="<c:out value='${docUrl}'/>"><c:out value="${doc.title}"/></a>
                        <span class="row-m"><span class="code"><c:out value="${doc.no}"/></span><span><c:out value="${doc.issuer}"/></span></span></div>
                        <c:if test="${not empty doc.due}"><span class="due">Hạn <c:out value="${ui:d(doc.due)}"/></span></c:if></li>
                </c:forEach>
            </ul>
        </section>
    </div>
</div>
<%@ include file="parts/footer.jspf" %>
