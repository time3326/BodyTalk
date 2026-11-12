<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="데일리 기록 챌린지"/></head>
<body>
<%-- 데일리 기록 챌린지 상세 · 값: d(DailyDto: 오늘 기록, 연속/최장/누적, month 달력, badges, 가장 최근 연속 기간) --%>
<bt:gnb active="challenge"/>
<main class="wrap page">
  <a class="back" href="${ctx}/challenge">‹ 챌린지 목록</a>
  <div class="phead tight"><div>
    <span class="st done">매일 · 기간 없음</span>
    <h1 style="margin-top:8px">데일리 기록 챌린지</h1>
    <p class="sub">하루 한 번, 기록한 날에 인증하고 오늘의 인증 카드를 받아요.</p>
  </div></div>
  <c:if test="${not empty error}"><p class="hint amber">${fn:escapeXml(error)}</p></c:if>

  <div class="grid-main">
    <div>
      <section class="box">
        <div class="spread"><h2>오늘 기록</h2><span class="small muted"><bt:date value="${d.today}" pattern="M월 d일 (E)"/></span></div>
        <div class="today3">
          <a href="${ctx}/record/meal" class="${d.todayMeals > 0 ? 'done-t' : ''}">
            <span class="k">식단 <c:choose><c:when test="${d.todayMeals > 0}"><b>✓</b></c:when><c:otherwise><span>›</span></c:otherwise></c:choose></span>
            <span class="v num ${d.todayMeals > 0 ? '' : 'off'}">${d.todayMeals}<small>끼</small></span>
            <span class="s">${d.todayMeals > 0 ? d.todayMealText : (d.checkedToday ? '기록 없음' : '기록하러 가기')}</span></a>
          <a href="${ctx}/record/exercise" class="${d.todayExerciseCount > 0 ? 'done-t' : ''}">
            <span class="k">운동 <c:choose><c:when test="${d.todayExerciseCount > 0}"><b>✓</b></c:when><c:otherwise><span>›</span></c:otherwise></c:choose></span>
            <span class="v num ${d.todayExerciseCount > 0 ? '' : 'off'}">${d.todayExerciseMin}<small>분</small></span>
            <span class="s">${d.todayExerciseCount > 0 ? d.todayExerciseCount += '건 기록' : (d.checkedToday ? '기록 없음' : '기록하러 가기')}</span></a>
          <a href="${ctx}/record/body" class="${d.todayBody ? 'done-t' : ''}">
            <span class="k">체성분 <c:choose><c:when test="${d.todayBody}"><b>✓</b></c:when><c:otherwise><span>›</span></c:otherwise></c:choose></span>
            <span class="v num ${d.todayBody ? '' : 'off'}">${d.todayBody ? '측정' : '–'}</span>
            <span class="s">${d.todayBody ? '오늘 측정함' : (d.checkedToday ? '기록 없음' : '기록하러 가기')}</span></a>
        </div>
        <div class="big-act">
          <c:choose>
            <c:when test="${d.checkedToday}">
              <p><b>오늘 인증했어요.</b> 지금 ${d.streak}일 연속이에요. 내일도 하나만 기록하면 이어져요.</p>
              <span class="btn off">인증 완료</span>
            </c:when>
            <c:when test="${d.canCheck}">
              <p><b>오늘 인증할 수 있어요.</b> 하루 한 번만 누를 수 있어요.</p>
              <form method="post" action="${ctx}/challenge/daily/check"><button class="btn dark">오늘 인증하기</button></form>
            </c:when>
            <c:otherwise>
              <p><b>오늘 기록이 아직 없어요.</b> 식단·운동·체성분 중 하나만 기록해도 인증할 수 있어요.<c:if test="${d.streak > 0}"> 지금 ${d.streak}일 연속이에요.</c:if></p>
              <span class="btn off">오늘 인증하기</span>
            </c:otherwise>
          </c:choose>
        </div>
      </section>

      <section class="box">
        <div class="spread"><h2><bt:date value="${d.today}" pattern="M월"/> 인증</h2><span class="small muted">이번 달 ${d.monthCount}일 인증</span></div>
        <div class="month num">
          <span class="h">일</span><span class="h">월</span><span class="h">화</span><span class="h">수</span><span class="h">목</span><span class="h">금</span><span class="h">토</span>
          <c:forEach var="m" items="${d.month}"><span class="d ${m.css}">${m.date == null ? '' : m.date.dayOfMonth}</span></c:forEach>
        </div>
        <div class="leg"><span><i class="y"></i>인증한 날</span><span><i class="now"></i>오늘</span></div>
      </section>

      <section class="box">
        <h2>인증 방법</h2>
        <dl class="rule">
          <dt>인증 조건</dt><dd>그날 식단·운동·체성분 중 <b>하나라도 1건 이상</b> 기록이 있으면 인증 버튼이 열려요</dd>
          <dt>인증</dt><dd><b>오늘 인증하기</b>를 누르면 인증돼요. 하루 한 번만 돼요.</dd>
          <dt>지난 날짜</dt><dd>지난 날짜는 인증할 수 없어요. 그날 밤 12시 전까지만 돼요.</dd>
          <dt>연속 인증</dt><dd>하루라도 빠지면 연속 일수는 0부터 다시 시작해요. 누적 일수는 그대로예요.</dd>
        </dl>
      </section>
    </div>

    <aside>
      <section class="box">
        <h2>내 기록</h2>
        <dl class="mus"><dt>연속 인증</dt><dd>${d.streak}일</dd><dt>최장 연속</dt><dd>${d.longest}일</dd><dt>누적 인증</dt><dd>${d.total}일</dd></dl>
      </section>
      <section class="box">
        <h2>연속 인증 배지</h2>
        <div class="badges num">
          <c:forEach var="b" items="${d.badges}">
            <div class="${b.got ? 'got' : (d.nextBadge != null && d.nextBadge.days == b.days ? 'next' : '')}"><b>${b.days}일</b><c:choose><c:when test="${b.got}">달성</c:when><c:when test="${d.nextBadge.days == b.days}">${b.remain}일 남음</c:when><c:otherwise>&nbsp;</c:otherwise></c:choose></div>
          </c:forEach>
        </div>
      </section>
      <section class="box">
        <h2>받은 인증 카드</h2>
        <c:choose>
          <c:when test="${d.runStart != null}">
            <div class="streak-card num">
              <div class="rng"><bt:date value="${d.runStart}" pattern="M.d"/> ~ <bt:date value="${d.runEnd}" pattern="M.d"/><c:if test="${!d.runActive}"> · 끝난 기록</c:if></div>
              <div class="sc"><div class="t"><span>바디톡</span><span>DAILY RECORD</span></div><b>${d.runDays}일째</b><small>연속 기록</small>
                <div class="bar"><c:forEach begin="1" end="${d.runDays > 7 ? 7 : d.runDays}"><i></i></c:forEach></div></div>
              <p class="cap">연속이 이어지는 동안 카드 한 장이 매일 바뀌어요. 끊기면 그 기간 카드로 남아요.</p>
            </div>
          </c:when>
          <c:otherwise><p class="note">아직 받은 카드가 없어요. 오늘 인증하면 첫 카드를 받아요.</p></c:otherwise>
        </c:choose>
      </section>
    </aside>
  </div>
</main>
</body>
</html>
