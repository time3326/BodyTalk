<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="보완 추천"/></head>
<body>
<%-- S-18 보완 추천 결과 (coach_start_03) · 값: suggestions (FastAPI 코칭 결과, tag=유지/줄이기/추가) --%>
<bt:gnb active="coach"/>
<main class="wrap page">
  <a class="back" href="${ctx}/coach/start/routine">‹ 루틴 수정</a>
  <div class="phead tight"><div><h1>지금 루틴에서 이렇게 바꿔 보세요</h1>
    <c:if test="${last != null}"><p class="sub num">기준 <bt:date value="${last.inputDate}" pattern="M/d"/> 측정 체성분<c:if test="${goal != null}"> · 목표 ${fn:escapeXml(goal.goalType)}</c:if></p></c:if></div></div>
  <div class="grid2">
    <div class="box"><h2>식단</h2><bt:list items="${suggestMeal}" emptyText="식단 추천을 만들고 있어요."/></div>
    <div class="box"><h2>운동</h2><bt:list items="${suggestEx}" emptyText="운동 추천을 만들고 있어요."/></div>
  </div>
  <c:url var="startUrl" value="/home"><c:param name="msg" value="코칭을 시작했어요"/></c:url>
  <div class="row mt32">
    <a class="btn dark" style="height:48px;padding:0 24px" href="${startUrl}">이대로 시작하기</a>
    <a class="btn" style="height:48px" href="${ctx}/coach">코치와 조정하기</a>
  </div>
</main>
</body>
</html>
