<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="기본 추천"/></head>
<body>
<%-- S-19 기본 추천 (coach_start_04) · 값: basicPlan (group=식단 tag=아침…, group=운동 tag=월…) --%>
<bt:gnb active="coach"/>
<main class="wrap page">
  <a class="back" href="${ctx}/coach/start">‹ 이전</a>
  <div class="phead tight"><div><h1>기본 식단과 운동부터 시작해요</h1>
    <c:if test="${last != null}"><p class="sub num">기준 <bt:date value="${last.inputDate}" pattern="M/d"/> 측정 체성분<c:if test="${goal != null}"> · 목표 ${fn:escapeXml(goal.goalType)}</c:if></p></c:if></div></div>
  <div class="grid2">
    <div class="box"><h2>하루 식단 예시</h2><bt:list items="${basicMeal}" emptyText="식단 추천을 만들고 있어요."/></div>
    <div class="box"><h2>운동 루틴</h2><bt:list items="${basicEx}" emptyText="운동 추천을 만들고 있어요."/></div>
  </div>
  <p class="hint mt24">기록이 7일 쌓이면 내 식단과 운동을 바탕으로 한 맞춤 추천으로 바뀌어요.</p>
  <c:url var="startUrl" value="/home"><c:param name="msg" value="코칭을 시작했어요"/></c:url>
  <div class="row mt24">
    <a class="btn dark" style="height:48px;padding:0 24px" href="${startUrl}">이대로 시작하기</a>
    <a class="btn" style="height:48px" href="${ctx}/coach">코치와 조정하기</a>
  </div>
</main>
</body>
</html>
