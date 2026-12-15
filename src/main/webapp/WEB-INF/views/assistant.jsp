<%@ include file="parts/header.jspf" %>
<div class="phead">
    <div class="phead-t"><h1>Trợ lý hỏi nhanh</h1>
        <p class="psub">Trả lời từ chính dữ liệu bạn được xem trong hệ thống. Bản đồ án không gửi gì ra dịch vụ AI bên ngoài.</p></div>
</div>

<div class="asst">
    <section class="card asst-main" aria-labelledby="ask-h">
        <div class="card-b">
            <h2 id="ask-h" class="sr-only">Đặt câu hỏi</h2>
            <form class="asst-ask" method="get" action="<c:url value='/tro-ly'/>" role="search">
                <label class="sr-only" for="asst-q">Câu hỏi của bạn</label>
                <input id="asst-q" name="q" type="search" minlength="2" maxlength="200" value="<c:out value='${assistantQuery}'/>" placeholder="Hỏi về việc, văn bản hoặc lịch, ví dụ: tiếp dân">
                <button class="btn btn-p" type="submit"><svg class="ic"><use href="#i-search"/></svg>Hỏi</button>
            </form>
            <div class="asst-chips" aria-label="Câu hỏi gợi ý">
                <c:forEach var="qq" items="${questions}">
                    <c:url value="/tro-ly" var="qUrl"><c:param name="hoi" value="${qq.key}"/></c:url>
                    <a class="chip ${asked eq qq.key ? 'on' : ''}" href="<c:out value='${qUrl}'/>" <c:if test="${asked eq qq.key}">aria-current="true"</c:if>><c:out value="${qq.value}"/></a>
                </c:forEach>
            </div>
        </div>

        <c:choose>
            <c:when test="${empty answer}">
                <div class="asst-empty"><svg class="ic ic-lg"><use href="#i-spark"/></svg>
                    <p>Chọn một câu hỏi gợi ý hoặc gõ từ khóa. Trợ lý tìm trong việc, văn bản và lịch trong phạm vi quyền của bạn.</p></div>
            </c:when>
            <c:otherwise>
                <div class="asst-answer" role="status">
                    <p class="asst-q"><svg class="ic ic-sm"><use href="#i-user"/></svg><c:out value="${answer.question}"/></p>
                    <div class="asst-a"><svg class="ic ic-sm"><use href="#i-spark"/></svg>
                        <div><p><c:out value="${answer.summary}"/></p>
                            <ul class="asst-list"><c:forEach var="it" items="${answer.items}">
                                <li class="k-${it.kind}"><a href="<c:url value='${it.href}'/>"><c:out value="${it.label}"/></a><span class="meta"><c:out value="${it.meta}"/></span></li>
                            </c:forEach></ul></div></div>
                </div>
            </c:otherwise>
        </c:choose>
    </section>

    <aside class="card asst-side"><div class="card-h"><h2>Trợ lý làm được gì</h2></div>
        <div class="card-b"><ul class="guide-list">
            <li>Gom việc đến hạn, việc trễ và lịch trong ngày.</li>
            <li>Liệt kê kết quả chờ bạn duyệt, văn bản chưa đọc.</li>
            <li>Tìm theo từ khóa trong việc, văn bản, lịch.</li>
        </ul>
        <p class="callout info sec-gap"><svg class="ic"><use href="#i-alert"/></svg><span>Tóm tắt văn bản bằng AI, gợi ý giao việc và cảnh báo có thể trễ hạn sẽ bật khi đơn vị chốt nơi xử lý AI. Tài liệu mật không bao giờ được gửi AI.</span></p></div>
    </aside>
</div>
<%@ include file="parts/footer.jspf" %>
