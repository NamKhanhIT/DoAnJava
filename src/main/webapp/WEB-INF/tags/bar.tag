<%@ tag pageEncoding="UTF-8" body-content="empty" %>
<%@ attribute name="pct" required="true" %>
<%@ attribute name="tone" %>
<%@ attribute name="label" type="java.lang.Boolean" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="ui" uri="urn:doan:ui" %>
<c:set var="p" value="${ui:pct(pct)}"/>
<span class="pbar"><svg class="bar ${tone}" viewBox="0 0 100 6" preserveAspectRatio="none" role="img" aria-label="Tiến độ ${p}%"><rect class="tr" width="100" height="6" rx="3"/><rect class="fl" width="${p}" height="6" rx="3"/></svg><c:if test="${label}"><span>${p}%</span></c:if></span>
