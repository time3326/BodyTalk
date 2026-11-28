<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="생활 패턴"/></head>
<body>
<%-- S-04 목표 설정 2/2 (goal_setup_02) · DB: member_profile(coaching_scope, weekly_workout_count, daily_meal_count). coaching_scope 값: BOTH(식단+운동)/DIET(식단만)/EXERCISE(운동만).
     11/10 개편: 가볍게/보통/집중 프리셋 삭제, 세부 조정 접기 삭제(항상 펼침). 하루 끼니 1~4 (4 = 3끼+간식).
     11/28 코칭 범위에 따라 식단만 = 주당 운동 횟수 숨김, 운동만 = 하루 끼니 수 숨김, 식단+운동 = 둘 다 표시 --%>
<c:set var="edit" value="${param.mode == 'edit'}"/>
<div class="auth-bg">
  <%@ include file="/WEB-INF/views/common/auth-top.jspf" %>
  <main class="auth">
    <form class="auth-card w" action="${ctx}/onboarding/routine" method="post">
      <c:choose>
        <c:when test="${edit}">
          <div class="spread"><a class="back" style="margin-top:0" href="${ctx}/settings">‹ 내 정보</a></div>
        </c:when>
        <c:otherwise>
          <bt:joinSteps current="4"/>
          <div class="spread"><a class="back" style="margin-top:0" href="${ctx}/onboarding/goal">‹ 이전</a></div>
        </c:otherwise>
      </c:choose>
      <input type="hidden" name="mode" value="${edit ? 'edit' : ''}">
      <h1>어떻게 코칭해 드릴까요?</h1>

      <%-- 처음 화면의 선택값도 함께 보내도록 hidden을 미리 둔다 (app.js는 클릭할 때만 값을 넣음) --%>
      <c:set var="scope" value="${empty profile.coachingScope ? 'BOTH' : profile.coachingScope}"/>
      <c:set var="meal" value="${empty profile.dailyMealCount ? 3 : profile.dailyMealCount}"/>
      <c:set var="ex" value="${empty profile.weeklyWorkout ? 0 : profile.weeklyWorkout}"/>
      <input type="hidden" name="coachingScope" value="${fn:escapeXml(scope)}">
      <input type="hidden" name="dailyMealCount" value="${meal}">
      <input type="hidden" name="weeklyWorkout" value="${ex}">

      <div class="routine">
        <div>
          <p class="f-h">코칭 범위</p>
          <div class="grid3 scope" data-single="scope" data-name="coachingScope">
            <button type="button" class="pick ${scope == 'DIET' ? 'on' : ''}" data-v="DIET">
              <svg viewBox="0 0 24 24" fill="none" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4 11h16a8 8 0 0 1-16 0z"/><path d="M8 7c0-1 1-1 1-2M12 7c0-1 1-1 1-2M16 7c0-1 1-1 1-2"/></svg>
              <b>식단</b><span>먹는 것만 코칭</span></button>
            <button type="button" class="pick ${scope == 'EXERCISE' ? 'on' : ''}" data-v="EXERCISE">
              <svg viewBox="0 0 24 24" fill="none" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M6 8v8M18 8v8M3 10v4M21 10v4M6 12h12"/></svg>
              <b>운동</b><span>운동만 코칭</span></button>
            <button type="button" class="pick ${scope == 'BOTH' ? 'on' : ''}" data-v="BOTH">
              <svg viewBox="0 0 24 24" fill="none" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 5v14M5 12h14"/></svg>
              <b>식단 + 운동</b><span>둘 다 함께</span></button>
          </div>
        </div>
        <div class="row" id="rowMeal" style="${scope == 'EXERCISE' ? 'display:none' : ''}">
          <p class="f-h">하루 끼니 수</p>
          <div class="seg split" data-name="dailyMealCount">
            <c:forEach var="v" begin="1" end="4"><button type="button" data-v="${v}" class="${meal == v ? 'on' : ''}">${v == 4 ? '3끼+간식' : v += '끼'}</button></c:forEach>
          </div>
        </div>
        <div class="row" id="rowEx" style="${scope == 'DIET' ? 'display:none' : ''}">
          <p class="f-h">주당 운동 횟수</p>
          <div class="stepper" data-name="weeklyWorkout"><button type="button" data-d="-">−</button><span class="num">${ex}회</span><button type="button" data-d="+">+</button></div>
        </div>
      </div>

      <button class="btn dark full" type="submit" style="margin-top:18px">${edit ? '저장하기' : '가입 완료'}</button>
    </form>
  </main>
</div>
<script>
  // 코칭 범위를 누를 때마다 보이는 칸을 바꾼다 (식단만 = 운동 횟수 숨김 / 운동만 = 끼니 수 숨김 / 둘 다 = 모두 표시)
  (function () {
    var meal = document.getElementById('rowMeal'), ex = document.getElementById('rowEx');
    document.querySelectorAll('.scope .pick').forEach(function (b) {
      b.addEventListener('click', function () {
        var v = b.getAttribute('data-v');
        meal.style.display = v === 'EXERCISE' ? 'none' : '';
        ex.style.display = v === 'DIET' ? 'none' : '';
      });
    });
  })();
</script>
</body>
</html>
