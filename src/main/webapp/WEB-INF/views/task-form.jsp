<%@ include file="parts/header.jspf" %>
<%-- Điền sẵn từ văn bản nguồn: tên việc, kết quả, phòng và hạn. --%>
<c:set var="goiY" value="${sourceDoc.suggestion}"/>
<c:set var="tenSan" value="${goiY.title}"/>
<c:if test="${empty tenSan and not empty sourceDoc}">
    <c:set var="tenSan" value="${fn:startsWith(sourceDoc.title, 'V/v ') ? fn:substringAfter(sourceDoc.title, 'V/v ') : sourceDoc.title}"/>
    <c:set var="tenSan" value="${fn:toUpperCase(fn:substring(tenSan, 0, 1))}${fn:substring(tenSan, 1, -1)}"/>
</c:if>
<c:set var="hanSan" value="${goiY.due}"/>
<c:set var="nghi" value="${false}"/>
<c:forEach var="moc" items="${dueChoices}">
    <c:if test="${empty hanSan and fn:startsWith(moc.label, 'Theo văn bản')}"><c:set var="hanSan" value="${moc.value}"/></c:if>
    <c:if test="${moc.value eq hanSan and moc.off}"><c:set var="nghi" value="${true}"/></c:if>
</c:forEach>
<c:set var="phongSan" value="${empty sourceDoc.dept ? account.dept : sourceDoc.dept}"/>

<a class="ve" href="<c:url value='/cong-viec?pham-vi=assigned'/>"><svg class="ic ic-sm" aria-hidden="true"><use href="#i-left"/></svg>Việc tôi giao</a>
<h1>Giao việc mới</h1>

<form class="giao" id="giao-viec" method="post" action="<c:url value='/thao-tac'/>" enctype="multipart/form-data">
    <%@ include file="parts/command.jspf" %>
    <input type="hidden" name="action" value="createTask">
    <c:if test="${not empty sourceDoc}"><input type="hidden" name="doc" value="<c:out value='${sourceDoc.id}'/>"></c:if>

    <c:if test="${not empty sourceDoc}">
    <div class="nguon" id="nguon">
        <svg class="ic ic-lg" aria-hidden="true"><use href="#i-doc"/></svg>
        <p>Giao từ văn bản <b><c:out value="${sourceDoc.no}"/></b>, <c:out value="${sourceDoc.title}"/>
            <c:if test="${not empty goiY.evidence}"><span class="meta">Căn cứ: <c:out value="${goiY.evidence}"/></span></c:if></p>
        <c:url value="/van-ban/chi-tiet" var="docUrl"><c:param name="id" value="${sourceDoc.id}"/></c:url>
        <a class="btn" href="<c:out value='${docUrl}'/>" data-xem-vb="<c:out value='${sourceDoc.id}'/>">Xem văn bản</a>
        <a class="btn btn-g btn-ic" id="bo-nguon" href="<c:url value='/cong-viec/giao'/>" title="Bỏ gắn văn bản" aria-label="Bỏ gắn văn bản"><svg class="ic" aria-hidden="true"><use href="#i-close"/></svg></a>
    </div>
    </c:if>

    <div class="col">
        <section class="card o-giao">
            <h2>Việc cần làm</h2>
            <div class="fld"><label for="title">Tên công việc</label>
                <input class="ten-viec" id="title" name="title" value="<c:out value='${tenSan}'/>" maxlength="300" required></div>
            <div class="fld"><label for="description">Kết quả cần nộp</label>
                <textarea id="description" name="description" rows="3" maxlength="4000"><c:out value="${goiY.result}"/></textarea></div>
            <%-- Tắt JavaScript: gõ mỗi dòng một đầu việc --%>
            <div class="fld" id="dau-viec"><label for="checklist">Đầu việc <span class="hint">Mỗi dòng một đầu việc, làm đủ mới nộp được kết quả</span></label>
                <textarea id="checklist" name="checklist" rows="4" maxlength="2000"></textarea></div>
        </section>

        <section class="card o-giao">
            <h2>Văn bản và tệp</h2>
            <t:chonTep label="${empty sourceDoc ? 'Chọn văn bản nguồn và tệp để người làm tham khảo' : 'Thêm tệp để người làm tham khảo'}" kho="${empty sourceDoc}" mot="${true}"/>
        </section>

        <section class="card o-giao">
            <h2>Hạn và mức ưu tiên</h2>
            <div class="cac-moc" id="moc-han" role="group" aria-label="Hạn gợi ý" hidden>
                <c:forEach var="moc" items="${dueChoices}">
                    <button class="chip" type="button" data-han="<c:out value='${moc.value}'/>" aria-pressed="${moc.value eq hanSan}"><c:out value="${moc.label}"/></button>
                </c:forEach>
            </div>
            <div class="han-uu-tien">
                <div class="fld"><label for="due">Hạn xử lý</label>
                    <input id="due" name="due" type="datetime-local" value="<c:out value='${hanSan}'/>" min="<c:out value='${now}'/>" required></div>
                <fieldset><legend>Ưu tiên</legend><div class="cac-moc">
                    <c:forEach var="p" items="${['low', 'med', 'high', 'urgent']}">
                        <label class="chip chon chon-${p}"><input class="sr-only" type="radio" name="priority" value="${p}" <c:if test="${p eq 'med'}">checked</c:if>><c:out value="${priorities[p]}"/></label>
                    </c:forEach>
                </div></fieldset>
            </div>
            <c:if test="${goiY.needsReview}"><p class="luu-y"><svg class="ic" aria-hidden="true"><use href="#i-alert"/></svg>Văn bản chưa ghi rõ hạn. Bạn xác nhận hạn trước khi giao, hoặc lưu nháp.</p></c:if>
            <p class="luu-y" id="ngay-nghi" role="status" data-nghi="<c:forEach var='d' items='${offDays}'>${d} </c:forEach>" <c:if test="${not nghi}">hidden</c:if>><svg class="ic" aria-hidden="true"><use href="#i-alert"/></svg><span>Hạn rơi vào ngày nghỉ, bạn kiểm tra lại giúp.</span></p>
        </section>
    </div>

    <section class="card o-nguoi" aria-labelledby="nguoi-h">
        <h2 id="nguoi-h">Người làm</h2>
        <%-- Để trống thì phòng lấy theo người phụ trách. --%>
        <div class="fld"><label for="dept">Phòng</label>
            <select id="dept" name="dept" data-san="<c:out value='${phongSan}'/>">
                <option value="">Theo người phụ trách</option>
                <c:forEach var="p" items="${staffLoad}"><option value="<c:out value='${p.id}'/>"><c:out value="${p.name}"/></option></c:forEach>
            </select></div>
        <div class="hang hang-dau" aria-hidden="true"><span>Cán bộ và số việc đang giữ</span><span>Phụ trách</span><span>Phối hợp</span></div>
        <c:set var="phongGiao" value=" "/>
        <div id="phong-chon">
        <c:forEach var="p" items="${staffLoad}">
            <c:set var="phongGiao" value="${phongGiao}${p.id} "/>
            <div class="nhom" data-phong="<c:out value='${p.id}'/>" role="group" aria-label="<c:out value='${p.name}'/>">
                <h3><c:out value="${p.name}"/></h3>
                <c:if test="${empty p.members}"><p class="muted hang">Phòng chưa có cán bộ đang làm việc.</p></c:if>
                <c:forEach var="m" items="${p.members}">
                    <div class="hang"><span><b><c:out value="${m.name}"/></b> <span class="so-viec">${m.open} việc<c:if test="${m.late gt 0}">, <span class="do">${m.late} trễ</span></c:if></span>
                            <span class="meta" title="<c:out value='${m.title}'/>"><c:out value="${m.title}"/></span></span>
                        <label class="o-chon phu-trach"><input type="radio" name="owner" value="<c:out value='${m.id}'/>" required aria-label="<c:out value='${m.name}'/> phụ trách"></label>
                        <label class="o-chon"><input type="checkbox" name="collab" value="<c:out value='${m.id}'/>" aria-label="<c:out value='${m.name}'/> phối hợp"></label></div>
                </c:forEach>
            </div>
        </c:forEach>
        </div>
        <details id="phong-khac"><summary>Thêm người phối hợp ở phòng khác<svg class="ic" aria-hidden="true"><use href="#i-chev-down"/></svg></summary>
        <c:forEach var="p" items="${workspace.depts}">
            <c:set var="ma" value=" ${p.id} "/>
            <c:if test="${not p.closed and not fn:contains(phongGiao, ma)}">
            <div class="nhom" data-phong="<c:out value='${p.id}'/>" role="group" aria-label="<c:out value='${p.name}'/>">
                <h3><c:out value="${p.name}"/></h3>
                <c:forEach var="m" items="${workspace.users}"><c:if test="${m.dept eq p.id and m.status eq 'active'}">
                    <div class="hang"><span><b><c:out value="${m.name}"/></b><span class="meta"><c:out value="${m.title}"/></span></span><span></span>
                        <label class="o-chon"><input type="checkbox" name="collab" value="<c:out value='${m.id}'/>" aria-label="<c:out value='${m.name}'/> phối hợp"></label></div>
                </c:if></c:forEach>
            </div>
            </c:if>
        </c:forEach>
        </details>
    </section>

    <div class="chan-giao">
        <p id="tom-tat" role="status">Kết quả sẽ được nộp về cho bạn duyệt.</p>
        <button class="btn" type="submit" name="save" value="draft" formnovalidate title="Bản nháp chỉ mình bạn thấy">Lưu nháp</button>
        <button class="btn btn-p" type="submit" name="save" value="publish">Giao việc</button>
    </div>
</form>
<script src="<c:url value='/assets/chon-tep.js?v=${v}'/>" defer></script>
<script src="<c:url value='/assets/giao-viec.js?v=${v}'/>" defer></script>
<%@ include file="parts/footer.jspf" %>
