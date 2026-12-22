<%@ page pageEncoding="UTF-8" contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%-- Trang chỉ có tờ giấy, dùng để in hoặc lưu PDF --%>
<!doctype html>
<html lang="vi">
<head>
    <meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
    <title><c:out value="${tenTep}"/></title>
    <c:set var="v" value="${applicationScope.phienBanTep}"/>
    <link rel="stylesheet" href="<c:url value='/assets/css/giay.css?v=${v}'/>">
    <script src="<c:url value='/assets/in-giay.js?v=${v}'/>" defer></script>
</head>
<body class="in-giay">
<nav class="in-thanh"><a href="<c:out value='${pageContext.request.contextPath}${veTrang}'/>">Quay lại</a>
    <span>Khổ A4, chừa lề và số trang theo Nghị định 30/2020/NĐ-CP. Trong hộp in hãy chọn khổ A4, tỷ lệ 100%.</span>
    <c:if test="${not empty wordUrl}"><a href="<c:out value='${pageContext.request.contextPath}${wordUrl}'/>">Tải Word</a></c:if><button type="button" data-in>In hoặc lưu PDF</button></nav>
<t:giay g="${giay}"/>
</body>
</html>
