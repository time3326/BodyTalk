<%@ tag pageEncoding="UTF-8" body-content="empty" trimDirectiveWhitespaces="true" %>
<%-- 대화 말풍선 목록(ChatDto). 사용: <bt:chat chats="${chats}"/> --%>
<%@ attribute name="chats" required="true" type="java.util.List" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="bt" tagdir="/WEB-INF/tags" %>
<c:forEach var="m" items="${chats}">
  <c:if test="${m.bot()}"><span class="who-bot"><i></i>바디톡 코치 · <bt:date value="${m.createdAt}" pattern="HH:mm"/></span></c:if>
  <div class="bub ${m.bot() ? 'bot' : 'me'}">
    <span style="white-space:pre-line">${fn:escapeXml(m.content)}</span>
    <c:if test="${not empty m.warning}"><span class="warn">${fn:escapeXml(m.warning)}</span></c:if>
    <c:if test="${not empty m.source}"><span class="src">근거: ${fn:escapeXml(m.source)}</span></c:if>
  </div>
</c:forEach>
<c:if test="${empty chats}"><p class="sys">오늘 나눈 대화가 없어요. 궁금한 걸 물어보세요.</p></c:if>
