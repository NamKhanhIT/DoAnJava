<%@ include file="parts/header.jspf" %>
<%-- Trợ lý hỏi nhanh, ba cột: lịch sử hỏi đáp | hỏi đáp dạng trò chuyện | đã tra cứu.
     Trang chỉ dựng khung và thẻ gợi ý (số liệu thật từ Assistant.counts); assets/tro-ly.js gọi /tro-ly/hoi
     để lấy câu trả lời, ghi giờ hỏi theo đồng hồ máy người dùng và lưu lịch sử trên máy này (localStorage).
     Không có style hay script nội tuyến (CSP). --%>
<div class="tl is-blank" id="tl"
     data-uid="<c:out value='${account.id}'/>"
     data-name="<c:out value='${account.name}'/>"
     data-api="<c:url value='/tro-ly/hoi'/>"
     data-base="<c:url value='/'/>"
     data-asked="<c:out value='${asked}'/>"
     data-group="<c:out value='${group}'/>"
     data-q="<c:out value='${astQuery}'/>">

    <%-- Cột trái: lịch sử hỏi đáp --%>
    <aside class="tl-hist" id="tlHist" aria-label="Lịch sử hỏi đáp">
        <div class="h-head"><h2>Lịch sử hỏi đáp</h2>
            <button class="tl-ib" type="button" id="histClose" aria-label="Ẩn lịch sử" title="Ẩn lịch sử"><svg class="ic" aria-hidden="true"><use href="#i-panel"/></svg></button></div>
        <button class="tl-btn tl-btn-lam h-new" type="button" id="newChat"><svg class="ic" aria-hidden="true"><use href="#i-plus"/></svg>Hỏi mới</button>
        <label class="h-search"><svg class="ic" aria-hidden="true"><use href="#i-search"/></svg><span class="sr-only">Tìm trong lịch sử</span>
            <input type="search" id="histSearch" placeholder="Tìm trong lịch sử" autocomplete="off"></label>
        <div class="h-list" id="histList"></div>
        <p class="h-foot">Lịch sử lưu 90 ngày trên máy này và chỉ bạn xem được.</p>
    </aside>

    <%-- Cột giữa: hỏi đáp --%>
    <section class="tl-center" id="tlCenter" aria-label="Hỏi trợ lý">
        <div class="c-head">
            <button class="tl-ib" type="button" id="histToggle" aria-controls="tlHist" aria-expanded="false" aria-label="Lịch sử hỏi đáp" title="Lịch sử hỏi đáp"><svg class="ic" aria-hidden="true"><use href="#i-panel"/></svg></button>
            <div class="c-title"><h2 id="convTitle">Cuộc hỏi mới</h2><p id="convMeta"></p></div>
            <span class="chip-private"><svg class="ic" aria-hidden="true"><use href="#i-lock"/></svg>Dữ liệu nội bộ UBND xã</span>
            <button class="tl-btn" type="button" id="panelToggle" aria-controls="tlPanel" aria-expanded="false"><svg class="ic" aria-hidden="true"><use href="#i-panel-r"/></svg><span class="lbl">Đã tra cứu</span><span class="count" id="panelBtnCount">0</span></button>
        </div>

        <section class="hero" id="hero" aria-label="Bắt đầu hỏi">
            <div class="hero-in">
                <div class="hero-top">
                    <%-- Lời chào khi bắt đầu một cuộc hỏi mới: tên lấy từ tài khoản, câu chúc theo giờ trên máy (tro-ly.js). --%>
                    <div class="greet">
                        <div class="g-body">
                            <h1>Xin chào, <c:out value="${account.name}"/>!</h1>
                            <p><span id="greetLine">Chúc bạn làm việc hiệu quả.</span> Tôi có thể giúp tra cứu văn bản, công việc, lịch công tác và cán bộ trong phạm vi bạn được xem.</p>
                            <ul class="g-today" aria-label="Hôm nay cần chú ý">
                                <c:forEach var="k" items="tre-han,cho-duyet,tuan-nay">
                                    <c:url value="/tro-ly" var="kUrl"><c:param name="hoi" value="${k}"/></c:url>
                                    <li class="g-${k}"><a href="<c:out value='${kUrl}'/>" data-ask="<c:out value='${k}'/>"><b><c:out value="${counts[k]}"/></b><span><c:choose><c:when test="${k eq 'tre-han'}">Công việc</c:when><c:when test="${k eq 'cho-duyet'}">Phê duyệt</c:when><c:otherwise>Lịch tuần này</c:otherwise></c:choose></span></a></li>
                                </c:forEach>
                            </ul>
                        </div>
                    </div>
                    <div id="heroSlot">
                        <%-- Thanh hỏi: nút + (tệp, thư mục), ô câu hỏi, chọn phạm vi tra cứu, nút gửi. --%>
                        <div class="composer" id="composer">
                            <form class="c-bar" id="askForm" method="get" action="<c:url value='/tro-ly'/>" autocomplete="off">
                                <div class="c-files" id="cFiles" hidden></div>
                                <div class="c-row">
                                    <button type="button" class="c-ib c-plus" id="plusBtn" aria-haspopup="menu" aria-expanded="false" aria-controls="plusMenu" aria-label="Đính kèm tệp hoặc thư mục" title="Đính kèm tệp hoặc thư mục"><svg class="ic" aria-hidden="true"><use href="#i-plus"/></svg></button>
                                    <label for="q" class="sr-only">Câu hỏi cho trợ lý</label>
                                    <textarea id="q" name="q" rows="1" maxlength="200" title="Enter để hỏi, Shift + Enter để xuống dòng"
                                              placeholder="Hỏi về văn bản, công việc, lịch trình, cán bộ… ví dụ: tiếp dân"></textarea>
                                    <button type="button" class="c-scope" id="scopeBtn" aria-haspopup="menu" aria-expanded="false" aria-controls="scopeMenu" title="Phạm vi tra cứu"><svg class="ic" aria-hidden="true"><use href="#i-search"/></svg><span class="lbl">Tra trong</span> <b id="scopeName">Tất cả</b><svg class="ic" aria-hidden="true"><use href="#i-chev-down"/></svg></button>
                                    <select id="scopeSel" name="nhom" hidden>
                                        <option value="">Tất cả</option>
                                        <c:forEach var="g" items="${groups}"><option value="<c:out value='${g.key}'/>" <c:if test="${group eq g.key}">selected</c:if>><c:out value="${g.value}"/></option></c:forEach>
                                    </select>
                                    <button class="c-send" id="askBtn" type="submit" aria-label="Gửi câu hỏi" title="Gửi (Enter)"><svg class="ic" aria-hidden="true"><use href="#i-arrow"/></svg></button>
                                </div>
                                <div class="c-menu left" id="plusMenu" role="menu" aria-label="Đính kèm" hidden>
                                    <button type="button" role="menuitem" id="attachBtn"><svg class="ic" aria-hidden="true"><use href="#i-clip"/></svg><span>Tệp từ máy<small>Ảnh, PDF, Word, Excel… tối đa 25 MB</small></span></button>
                                    <button type="button" role="menuitem" id="folderBtn"><svg class="ic" aria-hidden="true"><use href="#i-folder"/></svg><span>Cả thư mục<small>Gửi một bộ hồ sơ</small></span></button>
                                </div>
                                <div class="c-menu right" id="scopeMenu" role="menu" aria-label="Tra trong" hidden>
                                    <h3>Tra trong</h3>
                                    <button type="button" role="menuitemradio" aria-checked="${empty group}" data-pick-scope="">Tất cả<small>Công việc, văn bản, lịch, cán bộ</small></button>
                                    <c:forEach var="g" items="${groups}"><button type="button" role="menuitemradio" aria-checked="${group eq g.key}" data-pick-scope="<c:out value='${g.key}'/>"><c:out value="${g.value}"/></button></c:forEach>
                                </div>
                                <input type="file" id="fileIn" multiple hidden>
                                <input type="file" id="dirIn" webkitdirectory multiple hidden>
                            </form>
                            <p class="c-note">Enter để hỏi, Shift + Enter để xuống dòng. Kéo thả tệp hoặc thư mục vào đây. Không nhập số CCCD, mật khẩu hay mã xác nhận. Trợ lý chỉ đọc dữ liệu trong hệ thống, không gửi ra dịch vụ AI bên ngoài.</p>
                        </div>
                    </div>
                </div>

                <div class="chips" id="chips" role="radiogroup" aria-label="Lọc gợi ý và phạm vi tra cứu">
                    <button type="button" role="radio" aria-checked="${empty group}" data-scope="">Tất cả</button>
                    <c:forEach var="g" items="${groups}">
                        <button type="button" role="radio" aria-checked="${group eq g.key}" data-scope="<c:out value='${g.key}'/>"><c:out value="${g.value}"/></button>
                    </c:forEach>
                </div>
                <div class="suggest" id="suggest">
                    <c:forEach var="card" items="${cards}">
                        <section class="sg tone-${card.group}" data-group="${card.group}">
                            <h3><span class="sg-ic" aria-hidden="true"><svg class="ic"><use href="#${card.icon}"/></svg></span><c:out value="${card.title}"/></h3>
                            <ul>
                                <c:forEach var="qq" items="${card.questions}">
                                    <c:url value="/tro-ly" var="qUrl"><c:param name="hoi" value="${qq.key}"/></c:url>
                                    <li><a href="<c:out value='${qUrl}'/>" data-ask="<c:out value='${qq.key}'/>" data-scope="${card.group}">
                                        <span class="sg-t"><c:out value="${qq.label}"/></span><span class="sg-c"><c:out value="${counts[qq.key]}"/></span></a></li>
                                </c:forEach>
                            </ul>
                        </section>
                    </c:forEach>
                </div>
                <noscript><p class="tl-noscript">Trang hỏi trợ lý cần bật JavaScript trong trình duyệt.</p></noscript>
            </div>
        </section>

        <%-- Hỏi đáp dạng trò chuyện: câu hỏi bên phải, trợ lý trả lời bên trái, mỗi câu ghi giờ thật. --%>
        <section class="ledger" id="ledger" aria-label="Hỏi đáp với trợ lý">
            <ol class="entries" id="entries"></ol>
            <div class="chat-foot" id="chatFoot"></div>
        </section>

        <div class="dropzone" id="dropzone" aria-hidden="true"><div><svg class="ic" aria-hidden="true"><use href="#i-folder"/></svg><b>Thả để đính kèm</b><span>Tệp hoặc cả thư mục, tối đa 25 MB mỗi tệp</span></div></div>
        <div class="toast" id="toast" role="status" hidden></div>
    </section>

    <%-- Cột phải: đã tra cứu --%>
    <aside class="tl-panel" id="tlPanel" aria-label="Đã tra cứu">
        <div class="p-head"><h2 id="panelTitle" tabindex="-1">Đã tra cứu</h2><span class="count" id="panelCount">0</span>
            <button class="tl-ib" type="button" id="panelClose" aria-label="Đóng khung đã tra cứu" title="Đóng"><svg class="ic" aria-hidden="true"><use href="#i-close"/></svg></button></div>
        <div class="p-body" id="pBody"></div>
    </aside>
    <div class="tl-scrim" id="tlScrim"></div>
</div>
<div class="tl-pop" id="histMenu" role="menu" hidden></div>
<div id="tlLive" class="sr-only" aria-live="polite"></div>

<%-- Đôn đốc: gửi thành ý kiến trong phiếu việc (thao tác addComment), quay lại sổ hỏi đáp. tro-ly.js điền id và nội dung. --%>
<form id="remindForm" method="post" action="<c:url value='/thao-tac'/>" hidden><%@ include file="parts/command.jspf" %>
    <input type="hidden" name="action" value="addComment"><input type="hidden" name="id" value="">
    <input type="hidden" name="comment" value=""><input type="hidden" name="back" value="/tro-ly">
</form>

<%-- Bộ lọc mực cho dấu đối chiếu (thuộc tính SVG, không phải style). --%>
<svg class="sr-only" width="0" height="0" aria-hidden="true" focusable="false">
    <filter id="ink" x="-8%" y="-15%" width="116%" height="130%">
        <feTurbulence type="fractalNoise" baseFrequency="0.85" numOctaves="2" seed="4" result="n1"/>
        <feDisplacementMap in="SourceGraphic" in2="n1" scale="1.8" xChannelSelector="R" yChannelSelector="G" result="rough"/>
        <feTurbulence type="fractalNoise" baseFrequency="0.42" numOctaves="3" seed="11" result="n2"/>
        <feColorMatrix in="n2" type="matrix" values="0 0 0 0 0  0 0 0 0 0  0 0 0 0 0  -3.2 0 0 0 2.45" result="mask"/>
        <feComposite in="rough" in2="mask" operator="in"/>
    </filter>
</svg>
<script src="<c:url value='/assets/tro-ly.js?v=2026121703'/>" defer></script>
<%@ include file="parts/footer.jspf" %>
