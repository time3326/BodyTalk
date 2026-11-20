<%@ tag pageEncoding="UTF-8" body-content="empty" trimDirectiveWhitespaces="true" %>
<%-- 대화 말풍선 목록(ChatDto). 사용: <bt:chat chats="${chats}"/> --%>
<%@ attribute name="chats" required="true" type="java.util.List" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="bt" tagdir="/WEB-INF/tags" %>
<c:forEach var="m" items="${chats}">
  <c:if test="${m.bot()}"><span class="who-bot"><img class="coach-av" src="${pageContext.request.contextPath}/img/char/coach-green-face.png" alt="">코치 비만두 · <bt:date value="${m.createdAt}" pattern="HH:mm"/></span></c:if>
  <div class="bub ${m.bot() ? 'bot' : 'me'}">
    <span style="white-space:pre-line">${fn:escapeXml(m.content)}</span>
    <c:if test="${not empty m.warning}"><span class="warn">${fn:escapeXml(m.warning)}</span></c:if>
    <c:if test="${not empty m.source}"><span class="src">근거: ${fn:escapeXml(m.source)}</span></c:if>
  </div>
</c:forEach>
<c:if test="${empty chats}"><div class="ch-bot"><img class="coach-av" src="${pageContext.request.contextPath}/img/char/coach-green-face.png" alt="코치 비만두"><div><span class="who">코치 비만두</span><div class="bub bot">안녕하세요! 오늘 아직 나눈 대화가 없어요. 식단이나 운동, 몸 상태 중 궁금한 걸 물어보세요.</div></div></div></c:if>
