<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="데일리 기록 챌린지"/></head>
<body>
<%-- 데일리 기록 챌린지 상세 (11/13 새 규칙) · 값: d(DailyDto: 오늘 판정, 내 칼로리 범위, 이번 판 30칸, 지금 연속 구간, 배지)
     규칙은 DailyService 맨 위 설명 참고. 문구는 DailyDto의 getJudgeTitle / getJudgeDesc / getJudgeFoot --%>
<bt:gnb active="challenge"/>
<main class="wrap page">
  <a class="back" href="${ctx}/challenge">‹ 챌린지 목록</a>
  <div class="phead tight"><div>
    <span class="st done">매일 · 30일 한 판</span>
    <h1 style="margin-top:8px">데일리 기록 챌린지</h1>
    <p class="sub">
      <c:choose>
        <c:when test="${d.started}">이번 판 <bt:date value="${d.roundStart}" pattern="M월 d일"/> ~ <bt:date value="${d.roundEnd}" pattern="M월 d일"/> · ${d.roundDay}일째 · 지금 연속 초록 ${d.streak}일</c:when>
        <c:otherwise>오늘 처음 인증하면 오늘부터 30일이 한 판이에요.</c:otherwise>
      </c:choose>
    </p>
  </div></div>
  <c:if test="${not empty error}"><p class="hint amber">${fn:escapeXml(error)}</p></c:if>

  <div class="grid-main">
    <div>
      <%-- 오늘 판정 --%>
      <section class="box jg ${d.todayTone}">
        <div class="spread"><h2>오늘 판정</h2><span class="small muted"><bt:date value="${d.today}" pattern="M월 d일 (E)"/><c:if test="${d.started}"> · ${d.roundDay}일째</c:if></span></div>
        <p class="jg-t"><span class="jdot ${d.todayTone}"></span><b>${d.judgeTitle}</b></p>
        <p class="jg-d">${d.judgeDesc}</p>

        <c:if test="${d.kcalTarget != null && !d.exerciseOnly && d.todayMeals > 0}">
          <div class="kg">
            <div class="kg-bar"><span class="kg-ok" style="left:${d.gaugeLowPct}%;width:${d.gaugeWidthPct}%"></span><i class="kg-pin ${d.todayTone}" style="left:${d.gaugePinPct}%"></i></div>
            <div class="kg-l num"><span>0</span><span style="left:${d.gaugeLowPct}%"><fmt:formatNumber value="${d.kcalLow}"/></span><span style="left:${d.gaugeHighPct}%"><fmt:formatNumber value="${d.kcalHigh}"/></span></div>
          </div>
        </c:if>

        <dl class="jg-r num">
          <dt>${d.exerciseOnly ? '식단' : '끼니'}</dt>
          <dd class="${d.todayMeals > 0 ? 'ok' : 'wait'}">
            <c:choose>
              <c:when test="${d.todayMeals == 0}">기록 없음</c:when>
              <c:when test="${d.mealPlan > 0 && !d.exerciseOnly}">${d.todayMeals}끼 (평소 ${d.mealPlanText}) · ${d.todayMealText}</c:when>
              <c:otherwise>${d.todayMeals}끼 · ${d.todayMealText}</c:otherwise>
            </c:choose>
          </dd>
          <c:choose>
            <c:when test="${d.exerciseOnly}">
              <dt>운동</dt><dd class="${d.todayExerciseCount > 0 ? 'ok' : 'wait'}">${d.todayExerciseCount > 0 ? d.todayExerciseMin : 0}분 · ${d.todayExerciseCount}건</dd>
              <dt>칼로리</dt><dd>보지 않음</dd>
            </c:when>
            <c:otherwise>
              <dt>칼로리</dt>
              <dd class="${d.todayMeals == 0 ? 'wait' : (d.todayTone == 'g' ? 'ok' : 'over')}"><fmt:formatNumber value="${d.todayKcal}"/> kcal</dd>
              <dt>내 범위</dt>
              <dd><c:choose><c:when test="${d.kcalTarget != null}"><fmt:formatNumber value="${d.kcalLow}"/> ~ <fmt:formatNumber value="${d.kcalHigh}"/> kcal</c:when><c:otherwise>체성분을 기록하면 생겨요</c:otherwise></c:choose></dd>
              <c:if test="${not empty d.kcalGap && d.todayMeals > 0}"><dt>${d.todayReason == 'OVER' ? '넘은 양' : '모자란 양'}</dt><dd class="over">${d.kcalGap}</dd></c:if>
              <dt>운동</dt><dd>${d.todayExerciseCount > 0 ? d.todayExerciseMin : 0}분 (표시만)</dd>
            </c:otherwise>
          </c:choose>
          <dt>구간 주황</dt><dd>${d.runOrange} / 2번 <span class="muted">(3번째면 끊김)</span></dd>
        </dl>

        <div class="jg-a">
          <c:choose>
            <c:when test="${d.checkedToday}"><span class="btn off">${d.todayTone == 'g' ? '오늘 초록 인증 완료' : '오늘 주황으로 기록함'}</span></c:when>
            <c:when test="${d.canCheck && d.todayTone == 'g'}">
              <form method="post" action="${ctx}/challenge/daily/check"><button class="btn dark">오늘 먹은 건 다 기록했어요</button></form>
              <c:if test="${d.shortMeals}"><a class="btn" href="${ctx}/record/meal">식단 더 기록하기</a></c:if>
            </c:when>
            <c:when test="${d.canCheck}">
              <form method="post" action="${ctx}/challenge/daily/check"><button class="btn amber-btn">주황으로 기록 남기기</button></form>
              <a class="btn" href="${ctx}/record/meal">식단 기록하기</a>
            </c:when>
            <c:otherwise><a class="btn dark" href="${ctx}/record/meal">식단 기록하러 가기</a></c:otherwise>
          </c:choose>
          <c:if test="${not empty d.judgeFoot}"><small>${d.judgeFoot}</small></c:if>
        </div>
      </section>

      <%-- 이번 판 30일 --%>
      <section class="box">
        <div class="spread"><h2><c:if test="${d.roundNo > 1}">${d.roundNo}번째 판 · </c:if>이번 판 30일</h2><span class="small muted">초록 ${d.green}일 · 주황 ${d.orange}일 · 빈 날 ${d.white}일</span></div>
        <div class="dcal num">
          <c:forEach var="x" items="${d.cells}">
            <div class="cd ${x.css}"><span class="n">${x.no}일</span><b>${x.date.monthValue}.${x.date.dayOfMonth}</b><i>${x.mark}</i>
              <small><c:choose><c:when test="${x.broke}">3번째 · 끊김</c:when><c:when test="${x.date == d.today}">오늘</c:when><c:otherwise><bt:date value="${x.date}" pattern="E"/></c:otherwise></c:choose></small></div>
          </c:forEach>
        </div>
        <div class="leg2"><span><i class="g"></i>인증 (내 범위 안)</span><span><i class="o"></i>기록함 · 경고 (초과·너무 적음)</span><span><i class="w"></i>기록 없음 (연속 끊김)</span></div>

        <h3 class="rbar-h">지금 연속 구간 <span class="muted">빈 날이 오면 0부터 · 주황은 끊지 않고 일수에도 안 더해요 · 주황 3번째면 끊겨요</span></h3>
        <div class="rbar"><i style="width:${d.barPct}%"></i>
          <span class="rmk ${d.barDays >= 7 ? 'got' : ''}" style="left:50%"><em>7일</em></span>
          <span class="rmk ${d.barDays >= 14 ? 'got' : ''}" style="left:100%"><em>14일</em></span>
        </div>
        <p class="note mt8">지금 연속 초록 <b>${d.streak}일</b><c:if test="${d.streak > 0}"> (<bt:date value="${d.runStart}" pattern="M.d"/>부터)</c:if> · ${d.cardNext} · 이번 구간 주황 ${d.runOrange}번</p>
      </section>
    </div>

    <aside>
      <section class="box">
        <h2>받은 인증 카드</h2>
        <c:choose>
          <c:when test="${d.streak > 0}">
            <div class="mc-wrap"><div class="rng"><bt:date value="${d.runStart}" pattern="M.d"/> ~ <bt:date value="${d.today}" pattern="M.d"/> (이번 연속 구간)</div>
              <div class="mint ${d.cardCss}">
                <span class="mint-logo"><i><svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="#fff" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round"><path d="M3 12h4l3-7 4 14 3-7h4"/></svg></i>바디톡</span>
                <span class="mint-tag">DAILY RECORD</span>
                <span class="mint-n num">${d.streak}일</span>
                <span class="mint-sub">연속 초록 ${d.streak}일 · 이번 판 초록 ${d.green}일</span>
                <div class="mint-bar"><i style="width:${d.barPct}%"></i></div>
                <span class="mint-next">${d.cardNext}</span>
                <img class="mint-char" src="${ctx}/img/bimandu.png" alt="">
              </div>
            </div>
          </c:when>
          <c:otherwise><p class="note">초록 하루부터 카드가 생겨요. 7일째 초록 카드, 14일째 파랑 카드로 바뀌어요.</p></c:otherwise>
        </c:choose>
      </section>
      <section class="box">
        <h2>내 배지</h2>
        <div class="bdg">
          <div class="bd t7 ${d.badge7 > 0 ? '' : 'off'}"><span class="bd-c"><b>7</b><c:if test="${d.badge7 > 1}"><em class="cnt">×${d.badge7}</em></c:if></span><small>7일 초록<br>${d.badge7Text}</small></div>
          <div class="bd t21 ${d.badge14 > 0 ? '' : 'off'}"><span class="bd-c"><b>14</b><c:if test="${d.badge14 > 1}"><em class="cnt">×${d.badge14}</em></c:if></span><small>14일 파랑<br>${d.badge14Text}</small></div>
          <div class="bd t30 ${d.special > 0 ? '' : 'off'}"><span class="bd-c"><b>30</b><c:if test="${d.special > 1}"><em class="cnt">×${d.special}</em></c:if></span><small>30일 스페셜 만두<br>${d.specialText}</small></div>
        </div>
      </section>
      <section class="box">
        <h2>인증 방법</h2>
        <dl class="rule">
          <dt>초록</dt><dd>식단 1끼 이상 + 칼로리가 <b>내 범위</b> 안. 감량은 목표의 70~100%, 유지·근육은 70~110%</dd>
          <dt>주황</dt><dd>기록은 했지만 범위를 넘거나 70%보다 적은 날. 연속은 이어지지만 일수엔 안 더해요. <b>한 구간에 3번째 주황이면 끊겨요</b></dd>
          <dt>하양</dt><dd>기록이 하나도 없는 날. 연속이 0부터 다시 시작해요</dd>
          <dt>버튼</dt><dd>오늘은 버튼을 눌러 인증해요. 안 누른 날도 기록이 있으면 다음 날 자동으로 판정돼요</dd>
          <dt>배지</dt><dd>한 구간에서 초록 7일째 7일 배지, 14일째 14일 배지(7일 배지가 바뀜). 한 판 30일이 모두 초록이면 스페셜 만두</dd>
        </dl>
      </section>
    </aside>
  </div>
</main>
</body>
</html>
