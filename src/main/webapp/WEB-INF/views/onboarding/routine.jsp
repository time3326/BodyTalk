<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="생활 패턴"/></head>
<body>
<%-- S-04 목표 설정 2/2 (goal_setup_02) · DB: member_profile(weekly_workout, daily_meal_count, activity_level, has_equipment). 코칭 범위 저장 칸은 아직 DB에 없음 --%>
<div class="auth-bg">
  <%@ include file="/WEB-INF/views/common/auth-top.jspf" %>
  <main class="auth">
    <form class="auth-card w" action="${ctx}/onboarding/routine" method="post">
      <div class="spread"><a class="back" style="margin-top:0" href="${ctx}/onboarding/goal">‹ 이전</a><span class="small muted num">2 / 2</span></div>
      <div class="steps"><i class="on"></i><i class="on"></i></div>
      <h1>평소 생활에 가까운 걸 골라 주세요</h1>
      <input type="hidden" name="activityLevel" id="al" value="${fn:escapeXml(profile.activityLevel)}">
      <div class="grid3" data-single="life" onclick="const b=event.target.closest('.pick');if(b)document.getElementById('al').value=b.dataset.v">
        <button type="button" class="pick ${profile.activityLevel == '가볍게' ? 'on' : ''}" data-v="가볍게"><b>가볍게</b><span>운동 주 2~3회<br>하루 2끼</span></button>
        <button type="button" class="pick ${profile.activityLevel == '보통' ? 'on' : ''}" data-v="보통"><b>보통</b><span>운동 주 3~4회<br>하루 3끼</span></button>
        <button type="button" class="pick ${profile.activityLevel == '집중' ? 'on' : ''}" data-v="집중"><b>집중</b><span>운동 주 5회 이상<br>하루 3끼 + 간식</span></button>
      </div>
      <details class="fold">
        <summary>세부 조정</summary>
        <div class="in">
          <div class="spread"><span class="small muted">코칭 범위</span><div class="seg" data-name="coachingScope"><c:forEach var="v" items="식단+운동,식단만,운동만"><button type="button" class="${profile.coachingScope == v ? 'on' : ''}">${v}</button></c:forEach></div></div>
          <div class="spread"><span class="small muted">하루 끼니 수</span><div class="seg" data-name="dailyMealCount"><c:forEach var="v" begin="2" end="4"><button type="button" data-v="${v}" class="${profile.dailyMealCount == v ? 'on' : ''}">${v == 4 ? '3끼+간식' : v += '끼'}</button></c:forEach></div></div>
          <div class="spread"><span class="small muted">주당 운동 횟수</span><div class="stepper" data-name="weeklyWorkout"><button type="button" data-d="-">−</button><span class="num">${profile.weeklyWorkout != null ? profile.weeklyWorkout : 0}회</span><button type="button" data-d="+">+</button></div></div>
        </div>
      </details>
      <button class="btn dark full" type="submit">다음: 첫 체성분 기록하기</button>
    </form>
  </main>
</div>
</body>
</html>
