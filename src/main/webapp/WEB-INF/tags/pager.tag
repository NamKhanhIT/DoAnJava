<%@ tag pageEncoding="UTF-8" body-content="empty" %>
<%@ attribute name="model" required="true" type="vn.ubnd.doan.controller.ListPage" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:if test="${model.total() gt 0}">
    <nav class="list-pages" aria-label="Phân trang">
        <span>${model.first()}–${model.last()} trong ${model.total()} kết quả</span>
        <c:if test="${model.pages() gt 1}">
            <c:forEach begin="${model.number() gt 1 ? model.number()-1 : 1}" end="${model.number() lt model.pages() ? model.number()+1 : model.pages()}" var="n">
                <c:url var="dest" value="${model.url(model.filter(), n)}"/>
                <a href="<c:out value='${dest}'/>" aria-current="${n eq model.number() ? 'page' : 'false'}" aria-label="Trang ${n}">${n}</a>
            </c:forEach>
            <small>/ ${model.pages()}</small>
        </c:if>
    </nav>
</c:if>
