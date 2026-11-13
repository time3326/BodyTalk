<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="회원가입 완료"/></head>
<body>
<%-- 회원가입 완료 (11/11 추가) · 온보딩 2/2(생활 패턴) 다음 화면. 값: me(member), goal(member_goal), profile(member_profile) --%>
<c:set var="onMed" value="${me != null and me.onMedication()}"/>
<div class="auth-bg">
  <%@ include file="/WEB-INF/views/common/auth-top.jspf" %>
  <main class="auth">
    <div class="auth-card done-card">
      <bt:joinSteps current="5"/>
      <div class="done-ic"><svg width="28" height="28" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"><path d="M5 12.5l4.5 4.5L19 7.5"/></svg></div>
      <h1>회원가입이 완료되었어요</h1>
      <p class="lead"><c:if test="${me != null}">${fn:escapeXml(me.nickname)}님, </c:if>이제 바디톡과 함께 시작해요.</p>
      <ul class="sum">
        <li><span>목표</span><span><c:choose><c:when test="${goal != null}">${fn:escapeXml(goal.goalType)} · ${goal.targetWeight}kg · ${goal.totalWeeks()}주</c:when><c:otherwise>정하지 않음</c:otherwise></c:choose></span></li>
        <li><span>생활 패턴</span><span><c:choose><c:when test="${profile != null}">${profile.coachingScope == 'DIET' ? '식단만' : (profile.coachingScope == 'EXERCISE' ? '운동만' : '식단+운동')}<c:if test="${profile.dailyMealCount != null}"> · 하루 ${profile.dailyMealCount == 4 ? '3끼+야식' : profile.dailyMealCount}<c:if test="${profile.dailyMealCount != 4}">끼</c:if></c:if> · <c:choose><c:when test="${empty profile.weeklyWorkout or profile.weeklyWorkout == 0}">운동 안 함</c:when><c:otherwise>주 ${profile.weeklyWorkout}회 운동</c:otherwise></c:choose></c:when><c:otherwise>정하지 않음</c:otherwise></c:choose></span></li>
        <li><span>복용 중인 약</span><span><c:choose><c:when test="${!onMed}">없음</c:when><c:otherwise>${me.medicationType == 'DIET_DRUG' ? (me.medicationStatus == 'STOPPED' ? '다이어트약 중단' : '다이어트약 사용 중') : '질환 약 복용 중'}</c:otherwise></c:choose></span></li>
      </ul>
      <a class="btn dark full" href="${ctx}/home">홈으로 가기</a>
      <a class="sub-link" href="${ctx}/record/body">첫 체성분부터 기록하기</a>
    </div>
  </main>
</div>
</body>
</html>
