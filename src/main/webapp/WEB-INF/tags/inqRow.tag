<%@ tag pageEncoding="UTF-8" body-content="empty" trimDirectiveWhitespaces="true" %>
<%-- 문의 목록 한 줄(InquiryDto). 사용: <bt:inqRow q="${q}" href="${ctx}/support/detail?id=${q.id}"/>
     관리자 화면은 showMember="true", 선택된 줄은 selected="true" --%>
<%@ attribute name="q" required="true" type="java.lang.Object" %>
<%@ attribute name="href" required="true" %>
<%@ attribute name="showMember" type="java.lang.Boolean" %>
<%@ attribute name="selected" type="java.lang.Boolean" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="bt" tagdir="/WEB-INF/tags" %>
<tr class="click${selected ? ' sel' : ''}" data-href="${href}"><td class="num">${q.id}</td><td><bt:categoryLabel value="${q.category}"/></td><td>${fn:escapeXml(q.title)}</td><c:if test="${showMember}"><td>${fn:escapeXml(q.memberId)}</td></c:if><td class="num"><bt:date value="${q.createdAt}" pattern="M/d"/></td><td><span class="st${q.done() ? ' done' : ''}">${q.done() ? '답변 완료' : '답변 대기중'}</span></td></tr>
