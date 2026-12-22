<%@ tag pageEncoding="UTF-8" body-content="empty" %>
<%-- Hộp chọn nhiều cán bộ, xếp theo phòng. field = tên ô gửi đi; chosen = danh sách mã người đang chọn.
     Trang gọi cần staffByDept (ConclusionPage.prepare), CSS bang-nhap.css và script chon-nguoi.js. --%>
<%@ attribute name="field" required="true" %>
<%@ attribute name="label" required="true" %>
<%@ attribute name="chosen" type="java.util.List" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<div class="cn"><span class="cn-ten"><c:out value="${label}"/></span>
<details data-chon-nguoi>
    <summary><span class="sr-only"><c:out value="${label}"/>: </span><span data-da-chon><c:choose><c:when test="${empty chosen}">Chọn người</c:when><c:otherwise><c:forEach var="uid" items="${chosen}" varStatus="vs"><c:out value="${requestScope.people[uid]}"/>${vs.last ? '' : ', '}</c:forEach></c:otherwise></c:choose></span><svg class="ic" aria-hidden="true"><use href="#i-chev-down"/></svg></summary>
    <div class="cn-ds">
    <c:forEach var="phong" items="${requestScope.departments}"><c:if test="${not empty requestScope.staffByDept[phong.key]}">
        <fieldset><legend><c:out value="${phong.value}"/></legend>
        <c:forEach var="nguoi" items="${requestScope.staffByDept[phong.key]}">
            <label class="check"><input type="checkbox" name="${field}" value="<c:out value='${nguoi.id}'/>" ${not empty chosen and chosen.contains(nguoi.id) ? 'checked' : ''}><span><c:out value="${nguoi.name}"/></span></label>
        </c:forEach></fieldset>
    </c:if></c:forEach>
    </div>
</details></div>
