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
  /* 11/19 자동 추천: 만드는 중 막대 · 지난 추천 표시 */
  .coach .cz-sk{display:flex;flex-direction:column;gap:8px;max-width:520px}
  .coach .cz-sk i{display:block;height:12px;border-radius:6px;background:linear-gradient(90deg,rgba(255,255,255,.08),rgba(255,255,255,.2),rgba(255,255,255,.08));background-size:200% 100%;animation:czsk 1.3s linear infinite}
  .coach .cz-sk i:nth-child(2){width:80%}.coach .cz-sk i:nth-child(3){width:60%}
  @keyframes czsk{from{background-position:200% 0}to{background-position:0 0}}
  @media (prefers-reduced-motion:reduce){.coach .cz-sk i{animation:none}}
  .coach .cz-old{align-self:flex-start;display:inline-block;font-size:12px;border-radius:999px;padding:2px 10px;background:rgba(244,213,138,.18);color:#F4D58A}
  /* 11/20 식단·운동 글씨 키우기 + 긴 이름은 2줄까지 (11/24 크기 조정) */
  .coach .cz-box h3{font-size:16px}
  .coach .cz-box h3 b{font-size:16px}
  .coach .cz-r{align-items:center;gap:12px;padding:10px 0}
  .coach .cz-r .k{flex:none;min-width:2.8em;font-size:15px;font-weight:700}
  .coach .cz-r .v{flex:1;min-width:0;font-size:15px;line-height:1.45;word-break:keep-all;overflow-wrap:break-word;display:-webkit-box;-webkit-box-orient:vertical;-webkit-line-clamp:2;line-clamp:2;overflow:hidden}
  .coach .cz-r .v.w{font-size:16px;font-weight:700;line-height:1.4;-webkit-line-clamp:3;line-clamp:3}
  .coach .cz-r .e{flex:none;margin-left:auto;min-width:3.4em;text-align:right;font-size:15px;white-space:nowrap}
  .coach .cz-r .pv{flex:none;padding:2px 12px;font-size:13px;line-height:1.5}
  /* 11/20 운동 카드: 스트레칭 표시 (운동 시간에는 포함 안 함) */
  .coach .cz-stn{font-size:12px;font-weight:400;opacity:.8}
  /* 기록 기반 세트·횟수: 운동 이름 아래 한 줄 ("4세트 × 15회 · 내 기록 반영") */
  .coach .cz-sub{display:inline;font-size:13px;font-weight:400;opacity:.85;margin-left:8px;white-space:nowrap}
  .coach .cz-log{color:#9EE6B8;font-weight:500}
  .coach .cz-tag{display:inline-block;font-size:12px;font-weight:600;padding:1px 8px;margin-right:6px;border-radius:999px;background:rgba(255,255,255,.16);vertical-align:2px}
  /* 11/23 오늘 기록을 오른쪽 칸으로: 가로 3칸 → 세로 3줄 (이름 · 값 · 보조 글씨), 홈 오른쪽 칸 안에서만 적용 */
  .home .side .today .rec{display:block}
  .home .side .today .rec>a{display:grid;grid-template-columns:4.6em auto 1fr;column-gap:10px;align-items:baseline;padding:12px 0;border:0;border-top:1px solid rgba(0,0,0,.08);border-radius:0}
  .home .side .today .rec>a:first-child{border-top:0}
  .home .side .today .rec>a .k{grid-column:1}
  .home .side .today .rec>a .v{grid-column:2}
  .home .side .today .rec>a .s{grid-column:3;text-align:right;min-width:0}
  .home .side .today .rec>a .meter{grid-column:1/-1;margin-top:8px}
  /* 11/24 오른쪽 오늘 기록 세 줄 간격 맞추기: 막대 없는 체성분 줄도 같은 높이(아래 11px 칸), 줄 위아래 여백 같게, 마우스 올림 회색 배경 없앰 */
  .home .side .today .rec>a{grid-template-rows:auto 7px;padding:13px 0 10px}
  .home .side .today .rec>a .meter{grid-row:2;align-self:end;margin-top:0}
  .home .side .today .rec>a:hover{background:none}
  .home .side .today .rec>a:hover .k{color:var(--ink)}
  /* 11/24 오른쪽 칸 카드 사이 간격 같게: 오늘 기록 위쪽 여백(.home .today margin-top 16px) 빼서 위·아래 모두 16px */
  .home .side .today{margin-top:0}
  /* 11/24 코칭 카드 위쪽 세 줄 1px 크게 (app.css 16·24·13px) */
  .coach .who#coach-h{font-size:15px;font-weight:600;color:#DDEBE5;gap:10px}
  .coach .cz-h{font-size:25px}
  .coach .cz-say{font-size:14px}
  /* 11/24 오늘 기록 왼쪽 3칸: 숫자 28px → 22px */
  .home .today .rec .k{font-size:15px}
  .home .today .rec .v{font-size:22px;line-height:1.35}
  .home .today .rec .v small{font-size:14px}
  .home .today .rec .s{font-size:14px}
  /* 11/25 오늘의 코칭 [식단][운동] 탭 + 연한 초록 카드 (11/26 웹도 같이: 휴대폰과 통일) */
  .coach .acts .btn{min-width:200px;height:48px;justify-content:center}
  @media (max-width:720px){.coach .acts .btn{width:100%}}
  .home > section > .today{margin-top:16px}   /* 11/26 오늘 기록: 웹은 코칭 카드 아래 가로 3칸, 휴대폰은 예전 자리 */
  .home .today.today-m{display:none}
  @media (max-width:720px){.home .today.today-pc{display:none}.home .today.today-m{display:block}}
    .coach{background:#EEF6F1;color:var(--ink)}
    .coach .who#coach-h{color:var(--ink-2)}
    .coach blockquote{color:var(--ink-2)!important}
    .coach .cz-sk i{background:linear-gradient(90deg,rgba(31,122,85,.08),rgba(31,122,85,.18),rgba(31,122,85,.08));background-size:200% 100%}
    .coach .cz-old{background:#FFF3D6;color:#8A6410}
    .coach .cz-h{color:var(--ink)}
    .coach .cz-h em{color:#1F7A55}
    .coach .cz-say{color:#4F6B60}
    .coach .cz-say .more{color:#1F7A55}
    .coach .cz-tabs{display:grid;grid-template-columns:1fr 1fr;gap:4px;padding:4px;border-radius:12px;background:#DCEBE2;margin:0 0 12px}
    .coach .cz-tabs button{height:48px;border:0;border-radius:9px;background:none;color:#4F6B60;font:inherit;font-size:15px;font-weight:600;cursor:pointer;display:flex;align-items:center;justify-content:center;gap:6px}
    .coach .cz-tabs button b{font-size:14px;font-weight:700}
    .coach .cz-tabs button[aria-selected=true]{background:#fff;color:var(--ink)}
    .coach .cz-tabs button[aria-selected=true] b{color:#1F7A55}
    .coach .cz-tabs button:focus-visible{outline:2px solid #1F7A55;outline-offset:2px}
    .coach .cz-grid{gap:0;margin-bottom:16px}
    .coach .cz-grid.cz-one{grid-template-columns:1fr}   /* 식단만/운동만: 칸이 하나면 전체 폭 */
    .coach .cz-grid[data-on=meal] .cz-box.ex,.coach .cz-grid[data-on=ex] .cz-box.meal{display:none}
    .coach .cz-box{background:#fff;border-radius:12px;padding:4px 14px}
    .coach .cz-box h3{display:none}
    .coach .cz-box .cz-r{color:var(--ink);border-top-color:#E6EEEA;padding:12px 0;align-items:center;min-height:61px;box-sizing:border-box;gap:10px}   /* 11/26 식단·운동 탭 줄 높이 61px로 통일 */
    .coach .cz-box .cz-r .k{min-width:2.6em;font-size:16px;font-weight:700}   /* 11/26 아침·점심도 운동 이름처럼 16px */
    .coach .cz-box .cz-r .v{color:var(--ink-2);display:block;-webkit-line-clamp:unset;line-clamp:none;overflow:visible;white-space:normal}
    .coach .cz-box .cz-r .v.w{color:var(--ink)}
    .coach .cz-box .cz-r .e{color:var(--ink-3);font-size:13px;min-width:2.6em}
    .coach .cz-tag{display:none}
    .coach .cz-warm{display:inline;font-size:12px;font-weight:500;color:#1F7A55;margin-left:8px}
    .coach .cz-sub{display:inline;margin:0 0 0 8px;color:var(--ink-3);opacity:1}   /* 11/26 세트×횟수: 운동 이름 옆 (웹·휴대폰 둘 다) */
    .coach .cz-log{color:#1F7A55}
    .coach .cz-box .cz-r .pv{width:36px;height:36px;padding:0;border-radius:50%;display:flex;align-items:center;justify-content:center;border:1px solid #CFE0D6}
    .coach .pv svg{display:block;width:12px;height:12px;margin-left:2px;fill:#1F7A55}
    .coach .pv .pv-t{display:none}
    .coach .btn.on-green{background:var(--green-ink);border-color:var(--green-ink);color:#fff}
    /* 12/10 식단 영양 카드: 탄단지 막대(칼로리 비율) · 이름(색 점)+그램 · 단백질 목표 달성률. 색은 이 카드 막대·점에만 쓰고, 끼니별 탄단지(.cz-mac)는 회색 글씨 */
    .coach .cz-box.cz-nut{padding:16px;margin-bottom:12px}
    .coach .cz-nut .nt-h{display:flex;justify-content:space-between;align-items:baseline;gap:8px;margin-bottom:12px}
    .coach .cz-nut .nt-h b{font-size:15px;color:var(--ink)}
    .coach .cz-nut .nt-h span{font-size:12px;color:var(--ink-3)}
    .coach .cz-nut .nt-bar{display:flex;gap:2px;height:14px;border-radius:7px;overflow:hidden}
    .coach .cz-nut .nt-bar i{display:block;min-width:0}
    .coach .cz-nut .nt-c{background:#D99A2B}
    .coach .cz-nut .nt-p{background:#1F7A55}
    .coach .cz-nut .nt-f{background:#8EA6D8}
    .coach .cz-nut .nt-row{display:flex;justify-content:space-between;gap:8px;margin-top:12px}
    .coach .cz-nut .nt-row div{display:flex;flex-direction:column;gap:2px}
    .coach .cz-nut .nt-row .p{align-items:center}
    .coach .cz-nut .nt-row .f{align-items:flex-end}
    .coach .cz-nut .nt-row span{display:flex;align-items:center;gap:5px;font-size:12px;color:var(--ink-3)}
    .coach .cz-nut .nt-row span::before{content:"";flex:none;width:8px;height:8px;border-radius:50%}
    .coach .cz-nut .nt-row .c span::before{background:#D99A2B}
    .coach .cz-nut .nt-row .p span::before{background:#1F7A55}
    .coach .cz-nut .nt-row .f span::before{background:#8EA6D8}
    .coach .cz-nut .nt-row b{font-size:18px;color:var(--ink)}
    .coach .cz-nut .nt-row .p b{color:#1F7A55}
    .coach .cz-nut .nt-goal{margin-top:14px;padding-top:14px;border-top:1px solid #E6EEEA}
    .coach .cz-nut .g-t{display:flex;justify-content:space-between;gap:8px;font-size:13px;color:var(--ink-2)}
    .coach .cz-nut .g-t b{color:#1F7A55}
    .coach .cz-nut .g-bar{height:8px;border-radius:4px;background:#E6EEEA;margin-top:6px}
    .coach .cz-nut .g-bar i{display:block;height:8px;border-radius:4px;background:#1F7A55}
    .coach .cz-r .cz-mac{display:block;margin-top:4px;font-size:12px;line-height:1.4;color:var(--ink-3)}
    .coach .cz-box .cz-r.has-mac{align-items:flex-start}   /* 탄단지 줄이 붙은 끼니는 이름·칼로리를 위쪽에 맞춤 */
  .phead .h-week,.nt-m,.nt-arr{display:none}
  @media (max-width:720px){
    .phead{padding:24px 0 16px}
    .phead .h-date{display:none}
    .phead .h-week{display:block;font-size:18px;letter-spacing:-0.02em;line-height:1.3}
    .phead .week{margin-top:8px}
    .phead .week .wk-l{display:none}
  }
  @media (max-width:720px){
    .notice-rm{flex-direction:column;align-items:flex-start;gap:14px}
    .notice-rm p{flex:none;min-width:0;width:100%}
    .notice-rm .nt-pc{display:none}
    .notice-rm .nt-m{display:inline}
    .notice-rm .nt-arr{display:inline-flex;align-items:center;justify-content:center;width:28px;height:28px;margin:-4px 0 -4px 2px;vertical-align:middle;color:var(--ink-3);cursor:pointer;outline:0;-webkit-tap-highlight-color:transparent}
    .notice-rm .nt-arr:focus-visible{outline:2px solid var(--ink-3);border-radius:6px}
    .notice-rm .nt-arr svg{width:18px;height:18px;transition:transform .15s}
    .notice-rm.open .nt-arr svg{transform:rotate(180deg)}
    .notice-rm .nt-d{display:none;margin-top:14px}
    .notice-rm.open .nt-d{display:block}
  }
</style>
</head>
<body>
<%-- S-05 홈 (main_home_01) · 값: PageDataService.home()
     마지막 측정일 body_composition.input_date, 오늘 기록 meal_log·exercise_log,
     근육 경고 body_composition.skeletal_muscle 최근 2건 비교(줄었을 때만), 오늘의 챌린지 daily·myChallenges(11/18)
     오늘의 코칭 카드: rec (AiRecommendDto, HomeCoachingAdvice가 넣음. 없으면 null) --%>
<bt:gnb active="home"/>
<c:set var="g" value="${h.goal}"/>
<c:set var="b" value="${h.lastBody}"/>
<c:set var="n" value="${h.nutrition}"/>
<c:set var="onMed" value="${h.member != null and h.member.onMedication()}"/>
<main class="wrap">

  <div class="phead">
    <div>
      <h1 class="h-date"><bt:date value="${today}" pattern="M월 d일 EEEE"/></h1>
      <h1 class="h-week">${fn:escapeXml(g.goalType)} ${g.currentWeek()}주차</h1>
      <c:if test="${g != null and g.totalWeeks() > 0}">
      <div class="week">
        <span class="wk-l">${fn:escapeXml(g.goalType += ' ' += g.currentWeek())}주차</span>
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
  <div class="notice notice-rm">
    <p><b class="nt-pc">체성분을 새로 측정해서 업데이트해 주세요.</b><b class="nt-m">체성분을 새로 업데이트해 주세요.</b><span class="nt-arr" role="button" tabindex="0" aria-label="자세히 보기" aria-expanded="false"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M6 9l6 6 6-6"/></svg></span>
      <span class="nt-d">마지막 직접 측정이 <span class="num"><bt:date value="${h.lastReal.inputDate}" pattern="M/d"/> (${h.lastReal.daysAgo()}일 전)</span>이에요. 식단·운동 기록은 그대로 할 수 있어요.</span></p>
    <a class="btn dark sm" href="${ctx}/record/body">체성분 업데이트</a>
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
      <%-- 11/19 버튼 없이 자동 추천: 최근 7일 체성분 없음 → 입력 안내 / 오늘 추천 있음 → 바로 표시
           / 없음 → '만들고 있어요' 자리만 그리고 아래 스크립트가 POST /coaching/card 로 받아 채움 (실패하면 지난 추천) --%>
      <div class="coach" id="coachCard" aria-live="polite">
        <div class="who" id="coach-h"><i></i>오늘의 코칭</div>
        <c:choose>
          <c:when test="${!h.bodyRecent()}">
            <blockquote style="font-size:18px;color:#CFE3DB">체성분을 입력하면 추천을 만들어 드려요.</blockquote>
            <div class="acts"><a class="btn on-green" href="${ctx}/record/body">체성분 입력하기</a></div>
          </c:when>
          <c:when test="${rec != null}">
<%@ include file="/WEB-INF/views/coaching/card-body.jspf" %>
          </c:when>
          <c:otherwise>
            <div class="cz-wait"><blockquote style="font-size:18px;color:#CFE3DB">오늘의 추천을 만들고 있어요…</blockquote><div class="cz-sk"><i></i><i></i><i></i></div></div>
          </c:otherwise>
        </c:choose>
      </div>

      <%-- 11/26 오늘 기록: 웹은 코칭 카드 아래 가로 3칸(.today-pc), 휴대폰은 예전 자리 오른쪽 칸 목표 진행 아래(.today-m, 세로 3줄).
           같은 내용을 c:set으로 한 번 만들어 두 곳에 찍음. 운동은 분 + 소비 kcal(exercise_log.calories_burned 합) --%>
      <c:set var="todayRec">
        <div class="sec-h"><h2>오늘 기록</h2><a href="${ctx}/record/meal">전체 기록 ›</a></div>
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
            <c:set var="exKcal" value="0"/>
            <c:forEach var="ex" items="${h.exerciseList}"><c:set var="exKcal" value="${exKcal + (ex.kcal == null ? 0 : ex.kcal)}"/></c:forEach>
            <c:choose>
              <c:when test="${h.exerciseMinToday > 0}"><span class="s num"><fmt:formatNumber value="${exKcal}" pattern="#,##0"/> kcal 소비</span></c:when>
              <c:otherwise><span class="s">기록 없음</span></c:otherwise>
            </c:choose>
            <span class="meter"><i style="width:<fmt:formatNumber value="${exPct}" maxFractionDigits="0"/>%"></i></span>
          </a>
        </div>
      </c:set>
      <div class="today today-pc">
${todayRec}      </div>

    </section>

    <aside class="side">
      <section class="block" aria-labelledby="goal-h">
        <div class="sec-h"><h2 id="goal-h">목표 진행</h2><a href="${ctx}/report">목표 리포트 ›</a></div>
        <%-- 11/20 목표 진행 새 배치: 왼쪽 비만두 + 단계 이름표 / 오른쪽 "목표 이름 목표로 한마디" + 현재 → 목표 막대(남은 양·%)
             아래: 내가 선택한 목표 기간(member_goal.target_date) / 비만두가 봤을 때 도달할 기간(GoalDto.expectedDate, 지금 속도)
             체중 감량 = kg, 탄탄한 몸 = 체지방률 %. 단계 계산은 GoalDto.charStage
             11/20 막대 양 끝 = 시작 → 목표(고정), 지금 값은 막대 위 말풍선 + 동그라미(진행 %에 따라 움직임) --%>
        <c:choose>
          <c:when test="${g != null and g.hasCurrent()}">
          <c:set var="cs" value="${g.charStage()}"/>
          <c:set var="gp" value="${g.percent() != null ? g.percent() : 0}"/>
          <div class="gp-top">
            <div class="gp-who"><img src="${ctx}/img/char/${g.charTrack()}-${cs}.png" alt="${g.charLabel() += ' ' += cs}단계 비만두"><span class="st">비만두 ${g.charLabel() += ' ' += cs}단계</span></div>
            <div class="gp-main">
              <p class="gp-head"><b>${fn:escapeXml(g.goalType)}</b> 목표로 ${g.charSay(cs)}</p>
              <div class="gp-road num">
                <div class="end start"><span class="v">${g.startValue()}</span><span class="k">${g.startLabel()}</span></div>
                <div class="mid">
                  <div class="gp-now"><span class="${gp < 25 ? 'l' : (gp > 75 ? 'r' : '')}" style="${gp < 25 ? '' : (gp > 75 ? '' : 'left:' += gp += '%')}">지금 ${g.currentValue()}</span></div>
                  <div class="gp-track ${gp >= 100 ? 'full' : ''}" role="img" aria-label="${g.currentLabel() += ' ' += g.currentValue()}, 목표 진행 ${gp}퍼센트"><i style="width:${gp}%"></i><b style="left:${gp}%"></b></div>
                  <span class="gap">${g.remainingText()} 남음 (<b>${gp}%</b>)</span></div>
                <div class="end goal"><span class="v">${g.targetText()}</span><span class="k">${g.targetLabel()}</span></div>
              </div>
            </div>
          </div>
          <div class="gp-when num">
            <%-- 12/10 목표 기간을 고른 목표(체중 감량)만 보여 줌. 탄탄한 몸은 기간을 정하지 않으므로 줄을 숨김 --%>
            <c:if test="${g.pickedPeriod() != null}"><div><span>내가 선택한 목표 기간</span><b>${g.pickedPeriod()}</b></div></c:if>
            <div><span>비만두가 봤을 때 도달할 기간</span><c:choose>
              <c:when test="${g.expectedDate != null and g.estimated}"><b class="gp-ok">보통 속도라면 <bt:date value="${g.expectedDate}" pattern="M월 d일"/>쯤</b></c:when>
              <c:when test="${g.expectedDate != null}"><b class="${g.late() ? 'gp-late' : 'gp-ok'}"><bt:date value="${g.expectedDate}" pattern="M월 d일"/>쯤</b></c:when>
              <c:when test="${g.stalled}"><b class="gp-late">지금은 목표 쪽으로 가고 있지 않아요</b></c:when>
              <c:otherwise><b class="gp-none">체성분을 한 번 더 기록하면 알려 줄게요</b></c:otherwise>
            </c:choose></div>
            <c:if test="${g.periodCompare() != null}"><p class="${g.late() ? 'gp-late' : ''}">${g.periodCompare()}</p></c:if>
            <%-- 12/10 탄탄한 몸 첫 체성분: 보통 속도 추정이라는 안내 --%>
            <c:if test="${g.estimated}"><p>일주일 뒤 체성분을 한 번 더 기록하면 내 속도로 다시 계산해요</p></c:if>
          </div>
          </c:when>
          <c:otherwise><p class="first-empty">목표와 첫 체성분을 기록하면 진행 상황이 보여요.</p></c:otherwise>
        </c:choose>
      </section>

      <%-- 11/18 근육 경고: 직전 측정보다 기준 이상 줄었을 때만 (HomeDto.muscleWarn: 기본 -0.5kg, 약 복용 중 -0.3kg) --%>
      <c:if test="${h.muscleWarn()}">
      <div class="mw" role="status"><span class="ic" aria-hidden="true">!</span><div>
        <b>근육이 직전보다 <span class="num">${-h.muscleDiff()}kg</span> 줄었어요</b>
        <p class="num"><bt:date value="${h.prevBody.inputDate}" pattern="M/d"/>${' ' += h.prevBody.skeletalMuscle}kg → <bt:date value="${h.lastBody.inputDate}" pattern="M/d"/>${' ' += h.lastBody.skeletalMuscle}kg · ${onMed ? '약 복용 중 ' : ''}기준(${h.warnLimit()}kg)보다 많이 줄었어요. 단백질을 한 끼 더 챙기고 근력 운동을 넣어 보세요.</p>
        <a href="${ctx}${onMed ? '/coach/medication' : '/report'}">${onMed ? '약 코칭에서 보기 ›' : '목표 리포트에서 보기 ›'}</a>
      </div></div>
      </c:if>


      <%-- 11/26 휴대폰(720px 이하)에서만 보이는 오늘 기록 (예전 자리) --%>
      <div class="today side-today today-m">
${todayRec}      </div>

      <%-- 11/18 오늘의 챌린지: 데일리(DailyService.view) + 참여 중·진행 중 챌린지(ChallengeService.list joined) --%>
      <c:set var="dy" value="${daily}"/>
      <section class="block sc" aria-labelledby="ch-h">
        <div class="sec-h"><h2 id="ch-h">오늘의 챌린지</h2><a href="${ctx}/challenge">챌린지 ›</a></div>
        <div class="sc-row">
          <div class="sc-t"><a class="nm" href="${ctx}/challenge/daily">데일리 도장판<c:if test="${stamp.running}"> · 도장 ${stamp.count}개</c:if></a><a href="${ctx}/record/meal">식단 기록 ›</a></div>
          <c:choose>
            <c:when test="${dy.kcalTarget != null and !dy.exerciseOnly}">
              <c:set var="st" value="${dy.todayMeals == 0 ? 'none' : (dy.todayKcal < dy.kcalLow ? 'low' : (dy.todayKcal > dy.kcalHigh ? 'over' : 'ok'))}"/>
              <div class="sc-m num"><c:choose>
                <c:when test="${st == 'none'}">오늘 식단 기록이 <em>아직 없어요</em></c:when>
                <c:when test="${st == 'low'}">목표 <fmt:formatNumber value="${dy.kcalTarget}" pattern="#,##0"/>kcal 중 <em><fmt:formatNumber value="${dy.kcalTarget - dy.todayKcal}" pattern="#,##0"/>kcal 부족</em></c:when>
                <c:when test="${st == 'over'}">목표 범위보다 <em class="r"><fmt:formatNumber value="${dy.todayKcal - dy.kcalHigh}" pattern="#,##0"/>kcal 넘었어요</em></c:when>
                <c:otherwise>목표 칼로리 안이에요 · <em class="g">초록</em></c:otherwise>
              </c:choose></div>
              <div class="sc-bar"><span class="band" style="left:${dy.gaugeLowPct}%;width:${dy.gaugeWidthPct}%"></span><i class="${st == 'ok' ? 'g' : (st == 'over' ? 'r' : '')}" style="width:${dy.gaugePinPct}%"></i></div>
              <div class="sc-s num"><c:choose>
                <c:when test="${st == 'none'}">한 끼라도 기록하면 오늘 출석 도장이 찍혀요 · 목표 <fmt:formatNumber value="${dy.kcalTarget}" pattern="#,##0"/>kcal</c:when>
                <c:when test="${st == 'low'}">지금 <fmt:formatNumber value="${dy.todayKcal}" pattern="#,##0"/>kcal · <fmt:formatNumber value="${dy.kcalLow - dy.todayKcal}" pattern="#,##0"/>kcal 더 먹으면 목표 범위예요</c:when>
                <c:when test="${st == 'over'}">지금 <fmt:formatNumber value="${dy.todayKcal}" pattern="#,##0"/>kcal · 오늘은 목표 범위를 넘었어요</c:when>
                <c:otherwise>지금 <fmt:formatNumber value="${dy.todayKcal}" pattern="#,##0"/>kcal · <fmt:formatNumber value="${dy.kcalHigh - dy.todayKcal}" pattern="#,##0"/>kcal 더 먹어도 목표 범위예요</c:otherwise>
              </c:choose></div>
            </c:when>
            <c:otherwise>
              <div class="sc-m">${dy.todayTone == '' ? '오늘 기록이 <em>아직 없어요</em>' : '오늘 기록이 있어요'}</div>
              <div class="sc-s">${dy.exerciseOnly ? '식단 1끼를 기록하면 오늘 출석 도장이 찍혀요' : '체성분을 기록하면 목표 칼로리를 알려 드려요'}</div>
            </c:otherwise>
          </c:choose>
        </div>
        <c:forEach var="ch" items="${myChallenges}">
        <div class="sc-row">
          <div class="sc-t"><a class="nm" href="${ctx}/challenge/detail?id=${ch.id}">${fn:escapeXml(ch.title)}</a><a href="${ctx}${ch.recordPath}">${ch.verifyLabel} 기록 ›</a></div>
          <c:choose>
            <c:when test="${ch.weekly}">
              <div class="sc-m num"><c:choose><c:when test="${ch.weekNeed > 0}">이번 주 <em>${ch.weekNeed}회 더</em> 필요해요</c:when><c:otherwise>이번 주 기준을 <em class="g">채웠어요</em></c:otherwise></c:choose></div>
              <div class="sc-dots"><c:forEach var="i" begin="1" end="${ch.requiredCount}"><b class="${i <= ch.thisWeekCount ? 'on' : ''}"></b></c:forEach></div>
              <div class="sc-s num">이번 주 ${ch.thisWeekCount} / ${ch.requiredCount}회<c:if test="${ch.weekNeed > 0}"> · ${ch.weekDaysLeft}일 남았어요</c:if></div>
            </c:when>
            <c:otherwise>
              <div class="sc-m num"><c:choose><c:when test="${ch.todayDone}">오늘 <em class="g">인증됐어요</em></c:when><c:otherwise>오늘 ${ch.verifyLabel} 기록이 <em>아직 없어요</em></c:otherwise></c:choose></div>
              <div class="sc-s num">${ch.verifiedDays} / ${ch.requiredCount}일 인증 · <c:choose><c:when test="${ch.remainDays > 0}">달성까지 ${ch.remainDays}일</c:when><c:otherwise>달성 기준을 채웠어요</c:otherwise></c:choose></div>
            </c:otherwise>
          </c:choose>
        </div>
        </c:forEach>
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
<script>
/* 11/18 코치 한마디: 한 줄을 넘으면 더보기 / 접기 */
function btSayMore(){var b=document.getElementById('czSay');if(!b)return;var t=b.querySelector('.t'),m=b.querySelector('.more');
  if(t.scrollWidth>t.clientWidth+1)m.hidden=false;
  m.addEventListener('click',function(){var o=b.classList.toggle('open');m.textContent=o?'접기':'더보기';m.setAttribute('aria-expanded',o);});}
btSayMore();
/* 11/19 오늘의 코칭 자동 추천: 카드 안쪽만 POST /coaching/card 로 받아 끼워 넣기 (실패하면 지난 추천 / 다시 시도) */
(function(){var card=document.getElementById('coachCard');if(!card)return;
  var who=card.querySelector('.who').outerHTML;
  var WAIT='<div class="cz-wait"><blockquote style="font-size:18px;color:#CFE3DB">오늘의 추천을 만들고 있어요…</blockquote><div class="cz-sk"><i></i><i></i><i></i></div></div>';
  var FAIL='<blockquote style="font-size:18px;color:#CFE3DB">추천을 불러오지 못했어요. 잠시 후 다시 시도해 주세요.</blockquote><div class="acts"><button class="btn on-green" type="button" data-retry>다시 시도</button></div>';
  /* 11/27 식단/운동 탭 전환 + 버튼 이름·주소 (?tab=ex 로 들어오면 운동 탭부터) */
  var START='${param.tab eq 'ex' ? 'ex' : 'meal'}';
  function czTab(name){var tb=card.querySelector('.cz-tabs button[data-cz="'+name+'"]');if(!tb)return;
    card.querySelectorAll('.cz-tabs button').forEach(function(x){x.setAttribute('aria-selected',x===tb);});
    var gd=card.querySelector('.cz-grid');if(gd)gd.setAttribute('data-on',name);
    var a=card.querySelector('#czAsk');if(a){a.textContent=(name==='ex'?'운동':'식단')+' 다시 추천 받기';a.href=a.getAttribute('data-base')+'?topic='+name;}}
  function load(){card.innerHTML=who+WAIT;
    fetch('${ctx}/coaching/card',{method:'POST',credentials:'same-origin'})
      .then(function(r){if(r.redirected){location.reload();return null;}if(!r.ok)throw new Error(r.status);return r.text();})
      .then(function(t){if(t==null)return;card.innerHTML=who+t;btSayMore();czTab(START);})
      .catch(function(){card.innerHTML=who+FAIL;});}
  card.addEventListener('click',function(e){if(e.target.closest('[data-retry]'))load();
    /* 11/25 휴대폰 [식단][운동] 탭 */
    var tb=e.target.closest('.cz-tabs button');if(tb)czTab(tb.getAttribute('data-cz'));});
  if(card.querySelector('.cz-wait'))load();else czTab(START);})();
(function(){var a=document.querySelector('.nt-arr');if(!a)return;var box=a.closest('.notice');
  function tg(){var o=box.classList.toggle('open');a.setAttribute('aria-expanded',o);}
  a.addEventListener('click',tg);
  a.addEventListener('keydown',function(e){if(e.key==='Enter'||e.key===' '){e.preventDefault();tg();}});})();
</script>
</body>
</html>
