<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="내 정보"/></head>
<body>
<%-- S-14 내 정보·설정 (mypage_settings_01) · 값: me (member), goal (member_goal), profile (member_profile), myInquiries --%>
<bt:gnb active="settings"/>
<c:set var="onMed" value="${me != null and me.onMedication()}"/>
<main class="wrap page">
  <div class="phead"><div><h1>내 정보</h1><c:if test="${me != null}"><p class="sub">${fn:escapeXml(me.memberId)} · 가입 <bt:date value="${me.joinDate}" pattern="yyyy.MM.dd"/></p></c:if></div></div>
  <div class="grid2">
    <div>
      <div class="box">
        <h2>목표와 생활 패턴</h2>
        <ul class="list">
          <li><span class="grow"><span class="sub">목표</span><span><c:choose><c:when test="${goal != null}">${fn:escapeXml(goal.goalType)} · ${goal.targetWeight}kg · ${goal.totalWeeks()}주</c:when><c:otherwise>정하지 않음</c:otherwise></c:choose></span></span><a class="btn sm" href="${ctx}/onboarding/goal?mode=edit">변경</a></li>
          <li><span class="grow"><span class="sub">생활 패턴</span><span><c:choose><c:when test="${profile != null}">${profile.coachingScope == 'DIET' ? '식단만' : (profile.coachingScope == 'EXERCISE' ? '운동만' : '식단+운동')}<c:if test="${profile.dailyMealCount != null}"> · 하루 ${profile.dailyMealCount == 4 ? '3끼+야식' : profile.dailyMealCount}<c:if test="${profile.dailyMealCount != 4}">끼</c:if></c:if> · <c:choose><c:when test="${empty profile.weeklyWorkout or profile.weeklyWorkout == 0}">운동 안 함</c:when><c:otherwise>주 ${profile.weeklyWorkout}회 운동</c:otherwise></c:choose></c:when><c:otherwise>정하지 않음</c:otherwise></c:choose></span></span><a class="btn sm" href="${ctx}/onboarding/routine?mode=edit">세부 조정</a></li>
        </ul>
      </div>
      <div class="box">
        <h2>코칭 제약</h2>
        <p class="label" style="margin-top:0">못 먹는 음식</p>
        <div class="chips">
          <c:forEach var="f" items="${profile.avoidFoods}"><button class="chip x" type="button" data-remove=".chip">${fn:escapeXml(f)}</button></c:forEach>
          <button class="chip" type="button" data-toast="음식 추가 창이 열려요">+ 추가</button></div>
        <p class="label">못 하는 운동</p>
        <div class="chips">
          <c:forEach var="x" items="${profile.avoidExercises}"><button class="chip x" type="button" data-remove=".chip">${fn:escapeXml(x)}</button></c:forEach>
          <button class="chip" type="button" data-toast="운동 추가 창이 열려요">+ 추가</button></div>
      </div>
    </div>
    <div>
      <div class="box">
        <div class="spread"><h2>건강 정보</h2><a class="btn sm" href="${ctx}/onboarding/health?mode=edit">변경</a></div>
        <ul class="list">
          <li><span class="grow"><span class="sub">복용 중인 약</span>
            <span><c:choose><c:when test="${!onMed}">없음</c:when><c:otherwise>${me.medicationType == 'DIET_DRUG' ? (me.medicationStatus == 'STOPPED' ? '다이어트약 중단' : '다이어트약 사용 중') : '질환 약 복용 중'}<c:if test="${me.medicationName != null}"> · ${fn:escapeXml(me.medicationName)}</c:if></c:otherwise></c:choose></span></span></li>
          <c:if test="${onMed}">
          <li><span class="grow"><span class="sub">민감정보 수집·이용</span>
            <span><c:choose><c:when test="${me.sensitiveConsent}">동의함<c:if test="${me.consentDate != null}"> · <bt:date value="${me.consentDate}" pattern="yyyy.MM.dd"/></c:if></c:when><c:otherwise>동의 안 함</c:otherwise></c:choose></span></span>
            <c:if test="${me.sensitiveConsent}"><button class="link gray" type="button" data-toast="철회하면 약 정보가 삭제되고 일반 코칭으로 바뀌어요">동의 철회</button></c:if></li>
          </c:if>
        </ul>
      </div>
      <div class="box">
        <div class="spread"><h2>최근 체성분</h2><a class="btn sm" href="${ctx}/record/body">기록하기</a></div>
        <c:choose>
          <c:when test="${lastBody != null}">
          <p class="sub num ${lastBody.expired() ? 'warn' : ''}">측정일 <bt:date value="${lastBody.inputDate}" pattern="yyyy.MM.dd"/> · ${lastBody.daysAgo()}일 전</p>
          <ul class="list num">
            <li><span class="grow"><span class="sub">체중</span><span>${lastBody.weight}kg</span></span></li>
            <li><span class="grow"><span class="sub">골격근량</span><span>${lastBody.skeletalMuscle}kg</span></span></li>
            <li><span class="grow"><span class="sub">체지방량</span><span>${lastBody.bodyFatMass}kg<c:if test="${lastBody.bodyFatRate != null}"> · 체지방률 ${lastBody.bodyFatRate}%</c:if></span></span></li>
            <c:if test="${lastBody.bmi != null}"><li><span class="grow"><span class="sub">BMI</span><span>${lastBody.bmi}</span></span></li></c:if>
            <li><span class="grow"><span class="sub">기초대사량</span><span><fmt:formatNumber value="${lastBody.bmr}" pattern="#,##0"/>kcal</span></span></li>
          </ul>
          <c:if test="${lastBody.expired()}"><p class="note mt8">측정한 지 7일이 지났어요. 새로 측정해 보세요.</p></c:if>
          </c:when>
          <c:otherwise><p class="first-empty">아직 측정 기록이 없어요.</p></c:otherwise>
        </c:choose>
      </div>
      <div class="box">
        <div class="spread" style="margin:0"><span><b>이용 플랜</b><br><span class="small muted"><c:choose><c:when test="${me != null and me.plan == 'PAID'}">유료</c:when><c:otherwise>무료<c:if test="${me != null and me.chatLimit != null}"> · AI 코치 하루 ${me.chatLimit}회</c:if></c:otherwise></c:choose></span></span><a class="btn sm" href="${ctx}/plan">플랜 보기</a></div>
      </div>
      <a class="link gray mt24" style="display:inline-block" href="${ctx}/logout">로그아웃</a>
    </div>
  </div>
</main>
</body>
</html>
