<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="오늘의 AI 추천"/></head>
<body>
<%-- 오늘의 AI 식단·운동 추천 · 값: rec (AiRecommendDto, 없으면 null) · 저장: coaching 테이블 --%>
<bt:gnb active="coach"/>
<main class="wrap page">
  <a class="back" href="${ctx}/coach">‹ AI 코치</a>
  <div class="phead tight"><div><h1>오늘의 AI 추천</h1>
    <p class="sub num"><bt:date value="${today}" pattern="M/d"/> 기준</p></div>
    <div class="end">
      <form action="${ctx}/coaching/recommend" method="post" onsubmit="var b=this.querySelector('button');b.disabled=true;b.textContent='추천을 만들고 있어요…';">
        <button class="btn dark" type="submit">${rec == null ? '추천 받기' : '다시 추천 받기'}</button>
      </form>
    </div></div>

  <c:if test="${not empty error}"><p class="note mt8">${fn:escapeXml(error)}</p></c:if>

  <c:choose>
    <c:when test="${rec == null}">
      <div class="box"><p class="note">오늘 받은 추천이 아직 없어요. 위의 "추천 받기"를 눌러 주세요. (10초 정도 걸려요)</p></div>
    </c:when>
    <c:otherwise>
      <div class="box">
        <h2>오늘 한 줄 요약</h2>
        <p>${fn:escapeXml(rec.summary)}</p>
        <p class="note mt8 num">하루 합계 ${rec.totalKcal} kcal</p>
      </div>

      <div class="grid2 mt24">
        <div class="box"><h2>하루 식단</h2>
          <ul class="list">
            <c:forEach var="m" items="${rec.meals}">
              <li>
                <b>${fn:escapeXml(m.type)}</b> <span class="num">${m.kcal} kcal</span><br>
                ${fn:escapeXml(fn:join(m.foodNames, ', '))}
                <p class="note mt8">${fn:escapeXml(m.reason)}</p>
              </li>
            </c:forEach>
          </ul>
        </div>
        <div class="box"><h2>운동</h2>
          <ul class="list">
            <c:forEach var="e" items="${rec.exercises}">
              <li>
                <b>${fn:escapeXml(e.exerciseName)}</b> <span class="num">${e.minutes}분</span>
                <c:if test="${not empty e.videoUrl}"> · <a class="link" href="${fn:escapeXml(e.videoUrl)}" target="_blank" rel="noopener">영상 보기</a></c:if>
                <p class="note mt8">${fn:escapeXml(e.reason)}</p>
              </li>
            </c:forEach>
          </ul>
        </div>
      </div>

      <c:if test="${me != null and me.onMedication()}">
        <p class="hint mt24">복용 중인 약과 관련된 결정은 꼭 의사와 상의해 주세요.</p>
      </c:if>
    </c:otherwise>
  </c:choose>
</main>
</body>
</html>
