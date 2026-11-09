<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="내 정보"/></head>
<body>
<%-- S-14 내 정보·설정 (mypage_settings_01) · 값: me (member), goal (member_goal), profile (member_profile), myInquiries --%>
<bt:gnb active="settings"/>
<c:set var="onMed" value="${me != null and me.onMedication()}"/>
<c:set var="doneCnt" value="0"/>
<c:forEach var="q" items="${inquiries}"><c:if test="${q.done()}"><c:set var="doneCnt" value="${doneCnt + 1}"/></c:if></c:forEach>
<main class="wrap page">
  <div class="phead"><div><h1>내 정보</h1><c:if test="${me != null}"><p class="sub">${fn:escapeXml(me.memberId)} · 가입 <bt:date value="${me.joinDate}" pattern="yyyy.MM.dd"/></p></c:if></div></div>
  <div class="grid2">
    <div>
      <div class="box">
        <h2>목표와 생활 패턴</h2>
        <ul class="list">
          <li><span class="grow"><span class="sub">목표</span><span><c:choose><c:when test="${goal != null}">${fn:escapeXml(goal.goalType)} · ${goal.targetWeight}kg · ${goal.totalWeeks()}주</c:when><c:otherwise>정하지 않음</c:otherwise></c:choose></span></span><a class="btn sm" href="${ctx}/onboarding/goal">변경</a></li>
          <li><span class="grow"><span class="sub">생활 패턴</span><span><c:choose><c:when test="${profile != null}">${fn:escapeXml(profile.activityLevel)}<c:if test="${profile.coachingScope != null}"> · ${fn:escapeXml(profile.coachingScope)}</c:if><c:if test="${profile.dailyMealCount != null}"> · 하루 ${profile.dailyMealCount}끼</c:if></c:when><c:otherwise>정하지 않음</c:otherwise></c:choose></span></span><a class="btn sm" href="${ctx}/onboarding/routine">세부 조정</a></li>
        </ul>
      </div>
      <div class="box">
        <h2>코칭 제약</h2>
        <p class="label" style="margin-top:0">못 먹는 음식</p>
        <div class="chips">
          <c:forEach var="f" items="${profile.avoidFoods}"><button class="chip x" type="button" data-remove=".chip">${fn:escapeXml(f)}</button></c:forEach>
          <button class="chip" type="button" data-toast="음식 추가 창이 열려요">+ 추가</button></div>
        <p class="label">운동 환경</p>
        <div class="seg"><c:forEach var="env" items="집,헬스장,야외"><button type="button" class="${profile.environment == env ? 'on' : ''}">${env}</button></c:forEach></div>
        <div class="spread mt16"><span><span class="small muted">지금 하는 식단·운동 루틴</span><br><span>${profile == null or profile.hasRoutine == null ? '정하지 않음' : (profile.hasRoutine ? '있음 · 보완 추천 받는 중' : '없음 · 기본 추천 받는 중')}</span></span><a class="btn sm" href="${ctx}/coach/start">다시 고르기</a></div>
      </div>
      <div class="box">
        <div class="spread" style="margin:0"><span><b>고객센터</b><br><span class="small muted">내 문의 ${inquiries.size()}건 · 답변 완료 ${doneCnt} · 대기 ${inquiries.size() - doneCnt}</span></span><a class="btn sm" href="${ctx}/support">고객센터</a></div>
      </div>
    </div>
    <div>
      <div class="box">
        <div class="spread"><h2>건강 정보</h2><a class="btn sm" href="${ctx}/onboarding/health">변경</a></div>
        <ul class="list">
          <li><span class="grow"><span class="sub">복용 중인 약</span>
            <span><c:choose><c:when test="${!onMed}">없음</c:when><c:otherwise>${me.medicationType == 'DIET_DRUG' ? '다이어트약 사용·중단' : '질환 약 복용 중'}<c:if test="${me.medicationName != null}"> · ${fn:escapeXml(me.medicationName)}</c:if></c:otherwise></c:choose></span></span></li>
          <c:if test="${onMed}">
          <li><span class="grow"><span class="sub">민감정보 수집·이용</span>
            <span><c:choose><c:when test="${me.sensitiveConsent}">동의함<c:if test="${me.consentDate != null}"> · <bt:date value="${me.consentDate}" pattern="yyyy.MM.dd"/></c:if></c:when><c:otherwise>동의 안 함</c:otherwise></c:choose></span></span>
            <c:if test="${me.sensitiveConsent}"><button class="link gray" type="button" data-toast="철회하면 약 정보가 삭제되고 일반 코칭으로 바뀌어요">동의 철회</button></c:if></li>
          </c:if>
        </ul>
        <c:if test="${onMed}"><a class="btn mt8" href="${ctx}/coach/medication">약 복용 중 AI 코칭 받기</a></c:if>
      </div>
      <div class="box">
        <h2>알림</h2>
        <p class="note">체성분 측정 후 7일이 지나면 홈 배너로 알려드려요. 푸시 알림은 앱 개발 때 추가할 기능이에요.</p>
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
