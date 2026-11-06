<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="평소 루틴 입력"/></head>
<body>
<%-- S-17 지금 하는 식단·운동 입력 (coach_start_02) · 값: routine (group=식단/운동), exerciseCatalog --%>
<bt:gnb active="coach"/>
<main class="wrap page">
  <a class="back" href="${ctx}/coach/start">‹ 이전</a>
  <div class="phead tight"><div><h1>평소 하루를 알려주세요</h1><p class="sub">오늘이 아니어도 괜찮아요. 평소에 먹는 식사와 하는 운동이면 돼요.</p></div></div>
  <form class="grid2" action="${ctx}/coach/start/routine" method="post" id="routineForm">
    <div class="box">
      <h2>평소 식단</h2>
      <ul class="list">
        <c:forEach var="mt" items="아침,점심,저녁,간식">
        <c:set var="it" value="${routineMeals[mt]}"/>
        <li>
          <span class="meal">${mt}</span>
          <c:choose>
            <c:when test="${it != null}">
            <span class="grow">${fn:escapeXml(it.content)}</span>
            <span class="st done">인식 완료</span>
            </c:when>
            <c:otherwise>
            <span class="grow muted">아직 없어요</span>
            <a class="btn sm" href="${ctx}/record/meal/upload?for=routine">+ 사진 올리기</a>
            </c:otherwise>
          </c:choose>
        </li>
        </c:forEach>
      </ul>
      <p class="note mt8">사진을 올리면 식단 기록과 같은 "분석 결과 확인" 화면에서 음식 이름을 고칠 수 있어요.</p>
    </div>
    <div class="box">
      <h2>평소 운동</h2>
      <c:choose>
        <c:when test="${not empty catalog}">
        <ul class="list check-list">
          <c:forEach var="e" items="${catalog}"><li><label class="check grow"><input type="checkbox" name="exerciseId" value="${e.id}" ${routineEx.contains(e.name) ? 'checked' : ''}><span>${fn:escapeXml(e.name)}</span></label></li></c:forEach>
        </ul>
        </c:when>
        <c:otherwise><p class="first-empty">운동 목록을 불러오지 못했어요.</p></c:otherwise>
      </c:choose>
      <button class="btn sm mt8" type="button" data-toast="운동 이름과 횟수·시간을 입력하는 칸이 열려요">+ 직접 추가</button>
    </div>
  </form>
  <button class="btn dark mt32" style="height:48px;padding:0 24px" type="submit" form="routineForm">이 내용으로 보완 추천 받기</button>
</main>
</body>
</html>
