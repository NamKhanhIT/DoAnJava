<%@ tag pageEncoding="UTF-8" body-content="empty" %>
<%@ attribute name="uid" required="true" %>
<%@ attribute name="name" type="java.lang.Boolean" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="ui" uri="urn:doan:ui" %>
<c:set var="person" value="${requestScope.people[uid]}"/>
<c:choose>
<c:when test="${empty person}"><span class="who muted"><span class="av av-c7" aria-hidden="true">?</span><c:if test="${name}"><span>Chưa phân công</span></c:if></span></c:when>
<c:otherwise><span class="who" title="<c:out value='${person}'/>"><span class="av av-c${requestScope.colors[uid]}" aria-hidden="true"><c:out value="${ui:initials(person)}"/></span><span class="${name ? '' : 'sr-only'}"><c:out value="${person}"/></span></span></c:otherwise>
</c:choose>
