<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="홈"/></head>
<body>
<%-- S-05 홈 (main_home_01) · 값: PageDataService.home()
     마지막 측정일 body_composition.input_date, 오늘 기록 meal_log·exercise_log,
     최근 대화 chatbot_log, 근손실 체크 body_composition.skeletal_muscle 최근 2건 비교 --%>
<bt:gnb active="home"/>
<c:set var="g" value="${h.goal}"/>
<c:set var="b" value="${h.lastBody}"/>
<c:set var="n" value="${h.nutrition}"/>
<c:set var="onMed" value="${h.member != null and h.member.onMedication()}"/>
<main class="wrap">

  <div class="phead">
    <div>
      <h1><bt:date value="${today}" pattern="M월 d일 EEEE"/></h1>
      <c:if test="${g != null and g.totalWeeks() > 0}">
      <div class="week">
        <span>${fn:escapeXml(g.goalType)} ${g.currentWeek()}주차</span>
        <span class="weeks" aria-hidden="true">
          <c:forEach var="w" begin="1" end="${g.totalWeeks()}"><i class="${w < g.currentWeek() ? 'done' : (w == g.currentWeek() ? 'now' : '')}"></i></c:forEach>
        </span>
        <span class="num">${g.currentWeek()} / ${g.totalWeeks()}주</span>
      </div>
      </c:if>
      <c:if test="${g == null}"><div class="week"><a class="link" href="${ctx}/onboarding/goal">목표를 먼저 정해 주세요 ›</a></div></c:if>
    </div>
    <c:if test="${onMed}">
    <a class="tag" href="${ctx}/coach/medication"><span class="pip"></span>약 복용 중 코칭 기준 적용</a>
    </c:if>
  </div>

  <%-- 측정 7일 경과 --%>
  <c:if test="${b != null and b.expired()}">
  <div class="notice">
    <p><b>체성분을 새로 측정할 때가 됐어요.</b>
      마지막 측정이 <span class="num"><bt:date value="${b.inputDate}" pattern="M/d"/> (${b.daysAgo()}일 전)</span>이라 지금은 그 값으로 코칭하고 있어요. 식단·운동 기록은 그대로 할 수 있어요.</p>
    <a class="btn dark sm" href="${ctx}/record/body">인바디 올리기</a>
    <button class="btn sm" type="button" onclick="this.closest('.notice').remove()">나중에</button>
  </div>
  </c:if>

  <%-- 첫 이용 --%>
  <c:if test="${h.firstUse()}">
  <div class="notice info">
    <p><b>오늘 첫 기록을 남겨 보세요.</b> 체성분이나 식단을 한 번 기록하면 코치가 그 기록을 보고 계획을 짜요.</p>
    <a class="btn dark sm" href="${ctx}/record/body">체성분 기록하기</a>
    <a class="btn sm" href="${ctx}/record/meal/upload">식단 기록하기</a>
  </div>
  </c:if>

  <div class="home">
    <section aria-labelledby="coach-h">
      <div class="coach">
        <div class="who" id="coach-h"><i></i>오늘의 코칭</div>
        <c:choose>
          <%-- AI 추천(coaching 테이블, HomeCoachingAdvice가 rec로 넣음) --%>
          <c:when test="${rec != null}">
            <blockquote>${fn:escapeXml(rec.summary)}</blockquote>
            <p class="why num">하루 합계 <fmt:formatNumber value="${rec.totalKcal}" pattern="#,##0"/> kcal</p>
            <ul style="list-style:none;margin:16px 0 0;padding:0;font-size:14px;line-height:1.7;color:#CFE3DB">
              <c:forEach var="m" items="${rec.meals}">
                <li><b>${fn:escapeXml(m.type)}</b> <span class="num">${m.kcal} kcal</span> ·
                  <c:forEach var="fname" items="${m.foodNames}" varStatus="st">${fn:escapeXml(fname)}<c:if test="${!st.last}">, </c:if></c:forEach></li>
              </c:forEach>
              <c:forEach var="e" items="${rec.exercises}">
                <li><b>운동</b> ${fn:escapeXml(e.exerciseName)} <span class="num">${e.minutes}분</span>
                  <c:if test="${not empty e.videoUrl}"> · <a href="${fn:escapeXml(e.videoUrl)}" target="_blank" rel="noopener" style="color:inherit;text-decoration:underline">영상</a></c:if></li>
              </c:forEach>
            </ul>
            <c:if test="${onMed}"><p class="why">복용 중인 약과 관련된 결정은 꼭 의사와 상의해 주세요.</p></c:if>
          </c:when>
          <c:when test="${h.todayCoaching != null}">
            <blockquote>${fn:escapeXml(h.todayCoaching.content)}</blockquote>
            <c:if test="${not empty h.todayCoaching.note}"><p class="why">${fn:escapeXml(h.todayCoaching.note)}</p></c:if>
          </c:when>
          <c:otherwise><blockquote style="font-size:18px;color:#CFE3DB">${b != null ? '아래 버튼을 누르면 내 체성분과 목표로 오늘의 식단·운동을 추천해 드려요.' : '기록이 쌓이면 오늘 할 일을 여기에 알려드려요.'}</blockquote></c:otherwise>
        </c:choose>
        <div class="acts">
          <c:if test="${b != null}">
          <form action="${ctx}/coaching/recommend" method="post" style="display:inline"
                onsubmit="var x=this.querySelector('button');x.disabled=true;x.textContent='추천을 만들고 있어요…';">
            <button class="btn on-green" type="submit">${rec == null ? '오늘의 추천 받기' : '다시 추천 받기'}</button>
          </form>
          </c:if>
          <a class="btn on-green" href="${ctx}/coach">코치와 이야기하기</a>
        </div>
      </div>

      <div class="today">
        <div class="sec-h"><h2>오늘 기록</h2><a href="${ctx}/record/body">전체 기록 ›</a></div>
        <div class="rec">
          <a href="${ctx}/record/body" class="${b == null ? 'empty' : ''}">
            <span class="k">체성분<span class="go">›</span></span>
            <c:choose>
              <c:when test="${b == null}">
                <span class="v">—</span>
                <span class="s">아직 측정 기록이 없어요</span>
              </c:when>
              <c:otherwise>
                <c:if test="${!b.expired()}"><span class="v num"><span>${b.weight}</span><small>kg</small></span></c:if>
                <c:if test="${b.expired()}"><span class="v num"><span>${b.daysAgo()}</span><small>일 경과</small></span></c:if>
                <span class="s num ${b.expired() ? 'warn' : ''}"><bt:date value="${b.inputDate}" pattern="M/d"/> 측정 · ${b.daysAgo()}일 전</span>
              </c:otherwise>
            </c:choose>
          </a>
          <a href="${ctx}/record/meal" class="${h.mealsToday == 0 ? 'empty' : ''}">
            <span class="k">식단<span class="go">›</span></span>
            <span class="v num"><span>${h.mealsToday}</span><small>끼</small></span>
            <c:if test="${n != null}"><span class="s num"><fmt:formatNumber value="${n.kcal}" pattern="#,##0"/> / <fmt:formatNumber value="${n.kcalGoal}" pattern="#,##0"/> kcal</span></c:if>
            <c:if test="${n == null}"><span class="s">기록 없음</span></c:if>
            <span class="meter"><i style="width:${n != null ? n.kcalPct() : 0}%"></i></span>
          </a>
          <c:set var="exGoal" value="${h.exerciseGoalMin}"/>
          <c:set var="exPct" value="${exGoal != null and exGoal > 0 ? (h.exerciseMinToday * 100 / exGoal > 100 ? 100 : h.exerciseMinToday * 100 / exGoal) : 0}"/>
          <a href="${ctx}/record/exercise" class="${h.exerciseMinToday == 0 ? 'empty' : ''}">
            <span class="k">운동<span class="go">›</span></span>
            <span class="v num"><span>${h.exerciseMinToday}</span><small>분</small></span>
            <span class="s">${exGoal != null ? '목표 ' += exGoal += '분' : '기록 없음'}</span>
            <span class="meter"><i style="width:<fmt:formatNumber value="${exPct}" maxFractionDigits="0"/>%"></i></span>
          </a>
        </div>
      </div>
    </section>

    <aside class="side">
      <section class="block" aria-labelledby="goal-h">
        <div class="sec-h"><h2 id="goal-h">목표 진행</h2><a href="${ctx}/report">목표 리포트 ›</a></div>
        <c:choose>
          <c:when test="${g != null and g.currentWeight != null}">
          <div class="goal-nums num">
            <b>${g.currentWeight}kg</b>
            <span>목표 ${g.targetWeight}kg까지 ${g.remaining()}kg</span>
          </div>
          <div class="track" role="img" aria-label="목표 진행 ${g.progressPercent()}퍼센트"><i style="width:${g.progressPercent()}%"></i></div>
          <div class="track-l num">
            <span>시작 ${g.startWeight}kg</span>
            <span>${g.progressPercent()}%</span>
            <span>목표 ${g.targetWeight}kg</span>
          </div>
          <c:if test="${g.expectedDate != null}"><p class="eta">지금 속도면 <b><bt:date value="${g.expectedDate}" pattern="M월 d일"/></b>에 도착해요.</p></c:if>
          </c:when>
          <c:otherwise><p class="first-empty">목표와 첫 체성분을 기록하면 진행 상황이 보여요.</p></c:otherwise>
        </c:choose>
      </section>

      <section class="block" aria-labelledby="mus-h">
        <div class="sec-h"><h2 id="mus-h">근손실 체크</h2><c:if test="${onMed}"><a href="${ctx}/coach/medication">자세히 ›</a></c:if></div>
        <c:set var="diff" value="${h.muscleDiff()}"/>
        <c:choose>
          <c:when test="${diff != null}">
          <dl class="mus num">
            <dt>골격근량 <bt:date value="${h.prevBody.inputDate}" pattern="M/d"/> → <bt:date value="${h.lastBody.inputDate}" pattern="M/d"/></dt>
            <dd>${h.prevBody.skeletalMuscle} → ${h.lastBody.skeletalMuscle}kg</dd>
            <dt>직전 측정 대비</dt>
            <dd>
              <c:if test="${!h.muscleWarn()}"><span class="ok">${diff >= 0 ? '+' : ''}${diff}kg 정상</span></c:if>
              <c:if test="${h.muscleWarn()}"><span class="bad">${diff}kg 주의</span></c:if>
            </dd>
          </dl>
          <c:if test="${onMed}"><p class="foot">약 복용 중이라 경고 기준을 <span class="num">${h.warnLimit()}kg</span>로 낮췄어요. (기본 -0.5kg)</p></c:if>
          </c:when>
          <c:otherwise><p class="first-empty">체성분을 두 번 이상 측정하면 직전과 비교해 드려요.</p></c:otherwise>
        </c:choose>
      </section>

      <section class="block" aria-labelledby="chat-h">
        <div class="sec-h"><h2 id="chat-h">최근 코치 대화</h2><a href="${ctx}/coach">이어서 대화 ›</a></div>
        <c:choose>
          <c:when test="${h.lastChat != null}"><p class="chat-last"><time><bt:date value="${h.lastChat.createdAt}" pattern="M/d HH:mm"/></time><span>${fn:escapeXml(h.lastChat.content)}</span></p></c:when>
          <c:otherwise><p class="first-empty">아직 나눈 대화가 없어요.</p></c:otherwise>
        </c:choose>
      </section>
    </aside>
  </div>

  <footer class="disclaimer">바디톡은 생활습관 코칭 서비스이며, 의료적 진단·처방을 대신하지 않아요.</footer>
</main>
</body>
</html>
