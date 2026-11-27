<%@ tag pageEncoding="UTF-8" body-content="empty" trimDirectiveWhitespaces="true" %>
<%-- 대화 말풍선 목록(ChatDto). 사용: <bt:chat chats="${chats}"/>  (약 복용 화면은 mode="medication": 버튼을 누른 뒤 그 화면으로 돌아옴)
     봇 말풍선 아래에는 AI 코치가 만든 [예]/[아니요] 확인 항목(m.actions)을 그린다. 버튼 상태는 서버(chatbot_log.actions)가 들고 있어서
     새로고침해도 눌린 버튼은 다시 안 뜨고 결과 문장이 보인다. 버튼은 POST /coach/action 으로 간다.
     11/27 hideEmpty="true": 홈 [식단/운동 다시 추천 받기]로 들어와 chat.jsp가 첫 질문을 따로 보여 줄 때, 아래 "대화가 없어요" 인사를 숨긴다 --%>
<%@ attribute name="chats" required="true" type="java.util.List" %>
<%@ attribute name="mode" required="false" %>
<%@ attribute name="hideEmpty" required="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="bt" tagdir="/WEB-INF/tags" %>
<c:forEach var="m" items="${chats}">
  <c:if test="${m.bot()}"><span class="who-bot"><img class="coach-av" src="${pageContext.request.contextPath}/img/char/coach-ai-face.png" alt="">코치 비만두 · <bt:date value="${m.createdAt}" pattern="HH:mm"/></span></c:if>
  <div class="bub ${m.bot() ? 'bot' : 'me'}">
    <span style="white-space:pre-line">${fn:escapeXml(m.content)}</span>
    <c:if test="${not empty m.warning}"><span class="warn">${fn:escapeXml(m.warning)}</span></c:if>
    <c:if test="${not empty m.source}"><span class="src">근거: ${fn:escapeXml(m.source)}</span></c:if>
  </div>
  <c:if test="${m.bot()}">
    <c:forEach var="a" items="${m.actions}">
      <div class="bub bot" style="margin-top:6px">
        <span style="white-space:pre-line;display:block">${fn:escapeXml(a.message)}</span>
        <c:choose>
          <c:when test="${a.pending}">
            <%-- 누르면 저장 + 다시 추천(10~30초)이라 버튼을 잠그고 기다리는 문구를 보여 줌. 잠그는 건 전송이 시작된 뒤(setTimeout)라 누른 값은 그대로 간다 --%>
            <form action="${pageContext.request.contextPath}/coach/action" method="post"
                  style="display:flex;gap:8px;align-items:center;flex-wrap:wrap;margin-top:10px"
                  onsubmit="var f=this,y=!!(event.submitter&&event.submitter.value==='YES');setTimeout(function(){var b=f.querySelectorAll('button');for(var i=0;i<b.length;i++)b[i].disabled=true;var w=f.querySelector('.act-wait');if(w&&y)w.hidden=false;},0)">
              <input type="hidden" name="chatId" value="${m.chatId}">
              <input type="hidden" name="idx" value="${a.idx}">
              <c:if test="${not empty mode}"><input type="hidden" name="mode" value="${fn:escapeXml(mode)}"></c:if>
              <button class="btn sm dark" type="submit" name="decision" value="YES">예</button>
              <button class="btn sm" type="submit" name="decision" value="NO">아니요</button>
              <span class="act-wait" hidden style="font-size:13px;opacity:.75">처리하고 있어요… 추천을 다시 만들면 10~30초 걸려요</span>
            </form>
          </c:when>
          <c:otherwise>
            <span style="display:block;margin-top:8px;font-size:13px;opacity:.8">${a.yes and not fn:contains(a.result, '처리하지 못했어요') ? '✔ ' : ''}${fn:escapeXml(a.result)}</span>
            <%-- 11/27 추천을 다시 만들었으면 바뀐 쪽 탭이 열린 홈으로 가는 링크 (결과 문장에 식단을/운동을이 들어 있음) --%>
            <c:if test="${a.yes and fn:contains(a.result, '다시 만들었어요')}">
              <a class="btn sm" style="margin-top:8px" href="${pageContext.request.contextPath}/home?tab=${fn:contains(a.result, '운동을') ? 'ex' : 'meal'}">홈에서 보기</a>
            </c:if>
          </c:otherwise>
        </c:choose>
      </div>
    </c:forEach>
  </c:if>
</c:forEach>
<c:if test="${empty chats and hideEmpty ne 'true'}"><div class="ch-bot"><img class="coach-av" src="${pageContext.request.contextPath}/img/char/coach-ai-face.png" alt="코치 비만두"><div><span class="who">코치 비만두</span><div class="bub bot">안녕하세요! 오늘 아직 나눈 대화가 없어요. 식단이나 운동, 몸 상태 중 궁금한 걸 물어보세요.</div></div></div></c:if>
