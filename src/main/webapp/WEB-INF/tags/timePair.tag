<%@ tag pageEncoding="UTF-8" body-content="empty" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ attribute name="field" required="true" %>
<%@ attribute name="label" required="true" %>
<%@ attribute name="value" required="true" %>
<fieldset class="time-pair">
    <legend><c:out value="${label}"/></legend>
    <div class="time-columns">
        <c:forEach var="part" items="${[['Hour','Giờ',23,0],['Minute','Phút',59,3]]}">
            <c:set var="current" value="${fn:substring(value, part[3], part[3]+2)}"/>
            <label>${part[1]}
                <select name="${field}${part[0]}" required>
                    <c:if test="${empty current}"><option value="">--</option></c:if>
                    <c:forEach var="i" begin="0" end="${part[2]}">
                        <c:set var="digits" value="${i lt 10 ? '0' : ''}${i}"/>
                        <option value="${digits}"<c:if test="${digits eq current}"> selected</c:if>>${digits}</option>
                    </c:forEach>
                </select>
            </label>
        </c:forEach>
    </div>
</fieldset>
