<%@ tag pageEncoding="UTF-8" body-content="empty" %>
<%-- Hình tròn trạng thái: st = draft | todo | doing | review | done; late = true thì viền đỏ. --%>
<%@ attribute name="st" required="true" %>
<%@ attribute name="late" type="java.lang.Boolean" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="hinh" value="${st eq 'doing' or st eq 'review' or st eq 'done' ? st : 'todo'}"/>
<svg class="gl gl-${late and hinh ne 'done' ? 'late' : hinh}" aria-hidden="true"><use href="#g-${hinh}"/></svg>
