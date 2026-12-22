<%@ tag pageEncoding="UTF-8" body-content="empty" %>
<%-- Chọn văn bản trong kho và tệp trên máy, kèm xem trước. Cần chon-tep.js --%>
<%@ attribute name="label" required="true" %>
<%@ attribute name="kho" type="java.lang.Boolean" %>
<%@ attribute name="mot" type="java.lang.Boolean" %>
<%@ attribute name="chosen" type="java.util.Collection" %>
<%@ attribute name="doc" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="ui" uri="urn:doan:ui" %>
<c:set var="docs" value="${requestScope.workspace.docs}"/>
<fieldset class="fld chon-tep" data-chon-tep><legend><c:out value="${label}"/></legend>
    <c:if test="${kho and not mot}"><%-- Ô doc trống gửi kèm để bỏ hết văn bản vẫn lưu được --%><input type="hidden" name="doc" value="">
        <c:set var="maVanBan" value="${docs.stream().map(x -> x.id).toList()}"/>
        <c:forEach var="x" items="${chosen}"><c:if test="${not maVanBan.contains(x)}"><label class="check"><input type="checkbox" name="doc" value="<c:out value='${x}'/>" checked><span>Văn bản đã gắn, bạn không có quyền xem. Nếu không lưu được, hãy bỏ chọn dòng này.</span></label></c:if></c:forEach></c:if>
    <ul class="da-chon" data-da-chon hidden></ul>
    <div class="khu-tha" data-tha>
        <svg class="ic" aria-hidden="true"><use href="#i-clip"/></svg>
        <c:if test="${kho}"><button class="btn" type="button" data-mo-kho>Chọn trong kho văn bản</button></c:if>
        <label class="btn">Chọn từ máy<input class="sr-only" type="file" name="files" multiple accept=".pdf,.doc,.docx,.xls,.xlsx,.ppt,.pptx,.txt,.csv,image/png,image/jpeg,image/gif,image/webp"></label>
        <span class="hint">hoặc thả tệp vào đây, mỗi tệp tối đa 5 MB</span>
    </div>
    <c:if test="${kho}">
    <dialog class="kho-tep" data-kho aria-label="Chọn trong kho văn bản">
        <div class="kho-dau"><h2>Kho văn bản</h2>
            <input type="search" placeholder="Tìm theo số hiệu, tên hoặc cơ quan" aria-label="Tìm văn bản" data-tim>
            <button class="btn btn-g btn-ic" type="button" data-dong aria-label="Đóng"><svg class="ic" aria-hidden="true"><use href="#i-close"/></svg></button></div>
        <div class="kho-luoi">
        <c:forEach var="x" items="${docs}">
            <c:set var="gan" value="${x.id eq doc or (not empty chosen and chosen.contains(x.id))}"/>
            <div class="o-tep"><label><input class="sr-only" type="${mot ? 'radio' : 'checkbox'}" name="doc" value="<c:out value='${x.id}'/>" <c:if test="${gan}">checked</c:if>>
                <span class="hinh-tep" aria-hidden="true">${empty x.files ? 'VB' : x.files[0].kind eq 'pdf' ? 'PDF' : x.files[0].kind eq 'image' ? 'ẢNH' : x.files[0].kind eq 'xls' ? 'XLS' : 'DOC'}</span>
                <b><c:out value="${x.no}"/></b><span class="ten"><c:out value="${x.title}"/></span>
                <span class="phu"><c:out value="${x.dir eq 'in' ? x.issuer : 'Văn bản đi'}"/>, <c:out value="${ui:d(x.date)}"/></span></label>
                <button class="link" type="button" data-xem-vb="<c:out value='${x.id}'/>">Xem trước</button></div>
        </c:forEach>
        </div>
        <p class="muted kho-rong" data-rong ${empty docs ? '' : 'hidden'}>Không có văn bản nào khớp.</p>
        <div class="kho-chan"><span data-dem role="status"></span><button class="btn btn-p" type="button" data-dong>Xong</button></div>
    </dialog>
    </c:if>
</fieldset>
