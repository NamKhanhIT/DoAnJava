<%@ tag pageEncoding="UTF-8" body-content="empty" %>
<%-- Công tắc bật tắt, bấm là lưu ngay --%>
<%@ attribute name="group" required="true" %>
<%@ attribute name="key" required="true" %>
<%@ attribute name="label" required="true" %>
<%@ attribute name="on" required="true" type="java.lang.Boolean" %>
<%@ attribute name="back" required="true" %>
<%@ attribute name="off" type="java.lang.Boolean" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="ui" uri="urn:doan:ui" %>
<form class="ct" method="post" action="<c:url value='/thao-tac'/>" data-cong-tac><%@ include file="/WEB-INF/views/parts/command.jspf" %>
    <input type="hidden" name="action" value="${group eq 'org' ? 'setOrgSwitch' : 'setPref'}">
    <input type="hidden" name="group" value="<c:out value='${group}'/>"><input type="hidden" name="key" value="<c:out value='${key}'/>">
    <input type="hidden" name="kind" value="${group eq 'types' ? 'channel' : 'bool'}"><input type="hidden" name="channel" value="app">
    <input type="hidden" name="value" value="${not on}"><input type="hidden" name="back" value="<c:out value='${back}'/>">
    <button class="tgl" type="submit" role="switch" aria-checked="${on}" id="ct-<c:out value='${group}-${key}'/>" aria-label="<c:out value='${label}'/>" ${off ? 'disabled' : ''}><i></i></button>
</form>
