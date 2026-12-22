<%@ tag pageEncoding="UTF-8" body-content="empty" %>
<%-- Tờ giấy A4 đúng thể thức Nghị định 30. Cần giay.css --%>
<%@ attribute name="g" required="true" type="vn.ubnd.doan.model.TheThuc.Giay" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<article class="a4" aria-label="Văn bản trên khổ giấy A4">
<div data-phan="dau">
    <div class="a4-dau">
        <div class="a4-cq"><c:forEach var="dong" items="${g.coQuan()}" varStatus="s"><b class="${s.last ? 'ke-ngan' : ''}"><c:out value="${dong}"/></b></c:forEach>
            <span class="a4-so">Số: <c:out value="${g.so()}"/></span>
            <c:if test="${g.congVan()}"><span class="a4-vv"><c:out value="${g.trichYeu()}"/></span></c:if>
            <c:if test="${not empty g.khan()}"><b class="a4-khan"><c:out value="${g.khan()}"/></b></c:if></div>
        <div class="a4-qh"><b>CỘNG HÒA XÃ HỘI CHỦ NGHĨA VIỆT NAM</b><b class="ke-dai">Độc lập - Tự do - Hạnh phúc</b>
            <c:if test="${not empty g.ngay()}"><i class="a4-ngay"><c:out value="${g.ngay()}"/></i></c:if></div>
    </div>
    <c:if test="${not g.congVan()}">
        <div class="a4-ten"><b><c:out value="${g.tenLoai()}"/></b><b class="ke-ngan"><c:out value="${empty g.trichYeu() ? '(trích yếu nội dung)' : g.trichYeu()}"/></b></div>
        <c:if test="${not empty g.thamQuyenBanHanh()}"><b class="a4-tq"><c:out value="${g.thamQuyenBanHanh()}"/></b></c:if>
    </c:if>
    <c:choose><c:when test="${fn:length(g.kinhGui()) eq 1}"><p class="a4-kg">Kính gửi: <c:out value="${g.kinhGui()[0]}"/>.</p></c:when>
        <c:when test="${not empty g.kinhGui()}"><div class="a4-kg nhieu"><span>Kính gửi:</span><ul><c:forEach var="k" items="${g.kinhGui()}" varStatus="s"><li>- <c:out value="${k}"/>${s.last ? '.' : ';'}</li></c:forEach></ul></div></c:when></c:choose>
</div>
<div class="a4-than" data-phan="than"><c:forEach var="d" items="${g.noiDung()}"><c:choose>
    <c:when test="${d.kieu() eq 'bang'}"><table><c:forEach var="h" items="${d.hang()}" varStatus="hs">${hs.first ? '<thead>' : (hs.index eq 1 ? '<tbody>' : '')}<tr><c:forEach var="o" items="${h}"><c:choose><c:when test="${hs.first}"><th><c:out value="${o}"/></th></c:when><c:otherwise><td class="${o.matches('[0-9.,%]+') ? 'so' : ''}"><c:out value="${o}"/></td></c:otherwise></c:choose></c:forEach></tr>${hs.first ? '</thead>' : ''}</c:forEach></table></c:when>
    <c:otherwise><p class="d-${d.kieu()}"><c:forEach var="m" items="${d.chu()}"><c:choose><c:when test="${m.dam()}"><b><c:out value="${m.chu()}"/></b></c:when><c:when test="${m.nghieng()}"><i><c:out value="${m.chu()}"/></i></c:when><c:otherwise><c:out value="${m.chu()}"/></c:otherwise></c:choose></c:forEach></p></c:otherwise></c:choose></c:forEach></div>
<div data-phan="cuoi">
    <c:set var="noiNhan"><div class="a4-nn"><b><i>Nơi nhận:</i></b><ul><c:forEach var="n" items="${g.noiNhan()}" varStatus="s"><li>- <c:out value="${n}"/>${s.last ? '.' : ';'}</li></c:forEach></ul></div></c:set>
    <div class="a4-cuoi">
        <c:choose><c:when test="${g.bienBan()}"><div class="a4-ky"><b>THƯ KÝ</b><span class="cho-ky"></span><b><c:out value="${g.thuKy()}"/></b></div></c:when><c:otherwise>${noiNhan}</c:otherwise></c:choose>
        <div class="a4-ky"><c:forEach var="dong" items="${g.chucVu()}"><b><c:out value="${dong}"/></b></c:forEach><span class="cho-ky">${g.daKy() ? '(Đã ký)' : ''}</span><b><c:out value="${g.nguoiKy()}"/></b></div>
    </div>
    <c:if test="${g.bienBan()}">${noiNhan}</c:if>
</div>
</article>
