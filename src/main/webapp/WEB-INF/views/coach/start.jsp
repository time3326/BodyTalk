<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="코칭 시작"/></head>
<body>
<%-- S-16 코칭 시작 (coach_start_01) · 처음 체성분 저장 후 한 번 묻는 화면. 값: 최근 체성분, 목표 --%>
<bt:gnb active="coach"/>
<main class="wrap page">
  <div class="phead"><div><h1>지금 하고 있는 식단이나 운동이 있나요?</h1>
    <c:if test="${last != null}"><p class="sub num">체성분 기준 <bt:date value="${last.inputDate}" pattern="M/d"/> 측정 · 골격근량 ${last.skeletalMuscle}kg · 체지방률 ${last.bodyFatRate}%<c:if test="${goal != null}"> · 목표 ${fn:escapeXml(goal.goalType)}</c:if></p></c:if></div></div>
  <div class="grid2" style="gap:16px">
    <a class="pick" style="padding:28px" href="${ctx}/coach/start/routine">
      <b style="font-size:19px">네, 하고 있어요</b>
      <span>평소 식단 사진과 운동을 알려주시면, 그걸 바탕으로 더할 것과 줄일 것을 알려드려요.</span>
      <span class="btn dark mt16" style="align-self:flex-start">지금 루틴 알려주기 ›</span>
    </a>
    <a class="pick" style="padding:28px" href="${ctx}/coach/start/basic">
      <b style="font-size:19px">아니요, 처음이에요</b>
      <span>목표와 체성분에 맞는 기본 식단과 운동부터 추천해 드려요.</span>
      <span class="btn mt16" style="align-self:flex-start">기본 추천 받기 ›</span>
    </a>
  </div>
  <p class="note mt24">처음 체성분을 저장했을 때 한 번 물어봐요. 나중에 내 정보에서 다시 고를 수 있어요.</p>
</main>
</body>
</html>
