<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="홈"/>
<style>
  /* 오늘의 코칭: 끼니/운동 한 줄 = [이름 · 음식] ........ [칼로리 또는 영상 버튼] */
  .coach .rec-row{display:flex;align-items:center;gap:12px}
  .coach .rec-k{flex:none;min-width:2.6em}
  .coach .rec-v{flex:1;min-width:0;overflow-wrap:anywhere}
  .coach .rec-e{flex:none;margin-left:auto;white-space:nowrap;text-align:right}
  .coach .rec-vid{display:inline-block;padding:3px 12px;border:1px solid currentColor;border-radius:999px;font-size:12px;line-height:1.5;color:inherit;text-decoration:none;opacity:.9}
  .coach .rec-vid:hover{opacity:1;background:rgba(255,255,255,.14)}
  /* 오늘 기록: 식단·운동 목록 */
  .today-list{list-style:none;margin:14px 0 0;padding:0;border-top:1px solid rgba(0,0,0,.08)}
  .today-list li{display:flex;align-items:baseline;gap:10px;padding:9px 2px;border-bottom:1px solid rgba(0,0,0,.06)}
  .today-list .tl-k{flex:none;min-width:2.6em;font-weight:600}
  .today-list .tl-v{flex:1;min-width:0;overflow-wrap:anywhere}
  .today-list .tl-e{flex:none;margin-left:auto;white-space:nowrap;text-align:right}
</style>
</head>
<body>
<%-- S-05 홈 (main_home_01) · 값: PageDataService.home()
     마지막 측정일 body_composition.input_date, 오늘 기록 meal_log·exercise_log,
     최근 대화 chatbot_log, 근손실 체크 body_composition.skeletal_muscle 최근 2건 비교
     오늘의 코칭 카드: rec (AiRecommendDto, HomeCoachingAdvice가 넣음. 없으면 null) --%>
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
  <c:if test="${h.remeasureDue()}">
  <div class="notice">
    <p><b>체성분을 새로 측정해서 업데이트해 주세요.</b>
      마지막 직접 측정이 <span class="num"><bt:date value="${h.lastReal.inputDate}" pattern="M/d"/> (${h.lastReal.daysAgo()}일 전)</span>이에요. 식단·운동 기록은 그대로 할 수 있어요.</p>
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
          <c:when test="${rec != null and h.bodyToday()}">
            <blockquote>${fn:escapeXml(rec.summary)}</blockquote>
            <p class="why num">하루 총 권장 섭취량 <fmt:formatNumber value="${rec.totalKcal}" pattern="#,##0"/> kcal · 하루 운동 ${rec.exerciseMinutes}분 (${rec.exercises.size()}가지)</p>
            <ul class="list">
              <c:forEach var="m" items="${rec.meals}">
                <li class="rec-row">
                  <b class="rec-k">${fn:escapeXml(m.type)}</b>
                  <span class="rec-v"><c:forEach var="fname" items="${m.foodNames}" varStatus="s">${fn:escapeXml(fname)}${s.last ? '' : ', '}</c:forEach></span>
                  <span class="rec-e num"><c:if test="${m.kcal != null}">${m.kcal} kcal</c:if></span>
                </li>
              </c:forEach>
              <c:forEach var="e" items="${rec.exercises}">
                <li class="rec-row">
                  <span class="rec-v"><b>${fn:escapeXml(e.exerciseName)}</b> <span class="num">${e.minutes}분</span></span>
                  <span class="rec-e"><c:if test="${not empty e.videoUrl and fn:startsWith(e.videoUrl, 'http')}"><a class="rec-vid" href="${fn:escapeXml(e.videoUrl)}" target="_blank" rel="noopener">▶ 영상</a></c:if></span>
                </li>
              </c:forEach>
            </ul>
          </c:when>
          <c:otherwise>
            <blockquote style="font-size:18px;color:#CFE3DB">${h.bodyToday() ? '오늘의 식단·운동 추천을 받아보세요.' : '오늘 체성분을 입력하면 추천을 만들어 드려요.'}</blockquote>
          </c:otherwise>
        </c:choose>
        <div class="acts">
          <%-- 오늘 체성분 없음 → 입력 / 있고 추천 없음 → 바로 추천 / 있고 추천 있음 → AI 코치에서 조건 정하고 다시 추천 --%>
          <c:if test="${!h.bodyToday()}"><a class="btn on-green" href="${ctx}/record/body">체성분 입력하기</a></c:if>
          <c:if test="${h.bodyToday() and rec == null}">
          <form action="${ctx}/coaching/recommend" method="post" style="display:inline"
                onsubmit="var b=this.querySelector('button');b.disabled=true;b.textContent='추천을 만들고 있어요…';">
            <button class="btn on-green" type="submit">추천 받기</button>
          </form>
          </c:if>
          <c:if test="${h.bodyToday() and rec != null}"><a class="btn on-green" href="${ctx}/coach">다시 추천 받기</a></c:if>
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
            <c:if test="${n == null and h.mealKcalToday > 0}"><span class="s num"><fmt:formatNumber value="${h.mealKcalToday}" pattern="#,##0"/> kcal</span></c:if>
            <c:if test="${n == null and h.mealKcalToday == 0}"><span class="s">기록 없음</span></c:if>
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
        <c:if test="${not empty h.mealList or not empty h.exerciseList}">
        <ul class="today-list">
          <c:forEach var="m" items="${h.mealList}">
            <li><span class="tl-k">${fn:escapeXml(m.mealType)}</span><span class="tl-v">${fn:escapeXml(m.foods)}</span><span class="tl-e num"><c:if test="${m.kcal != null}"><fmt:formatNumber value="${m.kcal}" pattern="#,##0"/> kcal</c:if></span></li>
          </c:forEach>
          <c:forEach var="e" items="${h.exerciseList}">
            <li><span class="tl-k">운동</span><span class="tl-v">${fn:escapeXml(e.name)}</span><span class="tl-e num">${fn:escapeXml(e.amount)}<c:if test="${e.kcal != null}"> · ${e.kcal} kcal</c:if></span></li>
          </c:forEach>
        </ul>
        </c:if>
      </div>
    </section>

    <aside class="side">
      <section class="block" aria-labelledby="goal-h">
        <div class="sec-h"><h2 id="goal-h">목표 진행</h2><a href="${ctx}/report">목표 리포트 ›</a></div>
        <%-- 11/16 내 비만두 (단계 계산은 GoalDto.charStage) --%>
        <c:if test="${g != null}">
        <c:set var="cs" value="${g.charStage()}"/>
        <div class="ch-me"><img src="${ctx}/img/char/${g.charTrack()}-${cs}.png" alt="${g.charTrackName() += ' ' += cs}단계 비만두">
          <div><span class="t">내 비만두 · ${g.charTrackName() += ' ' += cs}단계</span><b>${g.charSay(cs)}</b>
            <p><c:choose><c:when test="${cs < 6}">목표의 ${g.charPercent() != null ? g.charPercent() : 0}%까지 왔어요. ${g.charAt(cs + 1)}%가 되면 ${g.charTrackName() += ' ' += (cs + 1)}단계로 올라가요.</c:when><c:otherwise>${g.fixedStage() ? '지금 몸을 건강하게 지켜요.' : '목표 비만두가 됐어요!'}</c:otherwise></c:choose></p></div></div>
        </c:if>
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
        <c:set var="total" value="${h.muscleChangeSinceStart()}"/>
        <c:choose>
          <c:when test="${diff != null and total != null}">
          <dl class="mus num">
            <dt>골격근량 <bt:date value="${h.firstBody.inputDate}" pattern="M/d"/> → <bt:date value="${h.lastBody.inputDate}" pattern="M/d"/></dt>
            <dd>${h.firstBody.skeletalMuscle} → ${h.lastBody.skeletalMuscle}kg</dd>
            <dt>시작 대비 변화량</dt>
            <dd><b>${total > 0 ? '+' : ''}${total}kg</b></dd>
            <dt>직전 측정 대비</dt>
            <dd>
              <c:if test="${!h.muscleWarn()}"><span class="ok">${diff >= 0 ? '+' : ''}${diff}kg 정상</span></c:if>
              <c:if test="${h.muscleWarn()}"><span class="bad">${diff}kg 주의</span></c:if>
            </dd>
          </dl>
          <c:if test="${onMed}"><p class="foot">약 복용 중이라 경고 기준을 <span class="num">${h.warnLimit()}kg</span>로 낮췄어요. (기본 -0.5kg)</p></c:if>
          </c:when>
          <c:otherwise><p class="first-empty">체성분을 두 번 이상 측정하면 시작과 비교해 드려요.</p></c:otherwise>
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
<%-- 11/16 체성분 저장 후 비만두 단계가 올랐을 때만 (RecordController.stageUp, flash) --%>
<c:if test="${not empty stageUp}">
<div class="ch-pop" id="chPop" role="dialog" aria-modal="true" aria-labelledby="chPopH"><div class="card">
  <span class="lv">${stageUp.trackName += ' ' += stageUp.from}단계 → ${stageUp.to}단계</span>
  <div class="from"><img class="a" src="${ctx}/img/char/${stageUp.track}-${stageUp.from}.png" alt=""><span>→</span><img class="b" src="${ctx}/img/char/${stageUp.track}-${stageUp.to}.png" alt="${stageUp.trackName += ' ' += stageUp.to}단계 비만두"></div>
  <h2 id="chPopH">비만두가 ${stageUp.trackName += ' ' += stageUp.to}단계가 됐어요!</h2>
  <p>${stageUp.say} 체성분을 저장해서 목표의 ${stageUp.percent}%까지 왔어요.</p>
  <button class="btn dark full" type="button" onclick="document.getElementById('chPop').remove()">좋아요</button>
</div></div>
</c:if>
</body>
</html>