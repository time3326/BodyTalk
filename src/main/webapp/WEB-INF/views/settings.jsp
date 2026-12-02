<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="내 정보"/></head>
<body>
<%-- S-14 내 정보 (11/23 새 배치, 목업 DeqWkDnbsLTUXj8G7EixAx v8)
     왼쪽: 개인정보 수정 · 비만두 + 맞춤 코칭 정보(목표·생활 패턴·건강 정보·코칭 제약) · 지난 기록 캘린더(기록한 모든 날짜)
     오른쪽: 챌린지 기록(진행 중 / 끝난 챌린지) · 데일리 챌린지 카드 모음집 · 챌린지 뱃지(받은 것만)
     값: me, goal, profile, calJson, daily(DailyDto), chOn, chDone, chAchieved, chFailed --%>
<bt:gnb active="settings"/>
<c:set var="onMed" value="${me != null and me.onMedication()}"/>
<c:set var="cs" value="${goal != null ? goal.charStage() : 1}"/>
<c:set var="track" value="${goal != null ? goal.charTrack() : 'diet'}"/>
<c:set var="trackLabel" value="${goal != null ? goal.charLabel() : '다이어트'}"/>
<main class="wrap page">
  <div class="phead"><div>
    <h1>내 정보</h1>
    <div class="my-top"><a class="btn sm" href="${ctx}/settings/profile">개인정보 수정</a><button class="btn sm" type="button" id="avOpen">만두 바꾸기</button></div>
    <%-- 12/2 내 만두 고르기 창 (광택 만두 20색). 고르면 상단 닉네임 앞·휴대폰 내 정보 아이콘이 바뀜 --%>
    <div class="av-dim" id="avDim" hidden>
      <form class="av-sheet" action="${ctx}/settings/avatar" method="post" role="dialog" aria-modal="true" aria-labelledby="avTitle">
        <h3 id="avTitle">내 만두 고르기</h3>
        <p>고른 만두가 위쪽 닉네임 앞과 휴대폰 내 정보 아이콘에 보여요.</p>
        <div class="av-pick">
          <c:forEach begin="1" end="20" var="n">
            <label><input type="radio" name="avatarNo" value="${n}" ${me.avatar == n ? 'checked' : ''}><img src="${ctx}/img/mandu/m${n}.png" alt="${n}번 만두"></label>
          </c:forEach>
        </div>
        <button class="btn dark full" type="submit">이 만두로 할게요</button>
        <button class="btn full" type="button" id="avClose">닫기</button>
      </form>
    </div>
    <script>
    (function () {
      var dim = document.getElementById('avDim');
      document.getElementById('avOpen').onclick = function () { dim.hidden = false; };
      document.getElementById('avClose').onclick = function () { dim.hidden = true; };
      dim.addEventListener('click', function (e) { if (e.target === dim) dim.hidden = true; });
      document.addEventListener('keydown', function (e) { if (e.key === 'Escape') dim.hidden = true; });
    })();
    </script>
  </div></div>

  <div class="grid2">
    <%-- ===== 왼쪽 ===== --%>
    <div>
      <section class="box">
        <div class="my-card">
          <div class="my-char">
            <img src="${ctx}/img/char/${track}-${cs}.png" alt="비만두 ${trackLabel += ' ' += cs}단계">
            <span class="my-nm">비만두 ${trackLabel += ' ' += cs}단계</span>
            <div class="my-stp"><c:forEach begin="1" end="6" var="n"><i class="${n <= cs ? 'on' : ''}"></i></c:forEach></div>
            <c:if test="${goal != null}"><small>${goal.charName(cs)}</small></c:if>
          </div>
          <div class="my-info">
            <h2>${fn:escapeXml(me.nickname)}님의 맞춤 코칭 정보</h2>
            <ul class="list">
              <li><span class="grow"><span class="sub">목표</span><span><c:choose><c:when test="${goal != null}">${fn:escapeXml(goal.summary())}</c:when><c:otherwise>정하지 않음</c:otherwise></c:choose></span></span><a class="btn sm" href="${ctx}/onboarding/goal?mode=edit">변경</a></li>
              <li><span class="grow"><span class="sub">생활 패턴</span><span><c:choose><c:when test="${profile != null}">${profile.coachingScope == 'DIET' ? '식단만' : (profile.coachingScope == 'EXERCISE' ? '운동만' : '식단+운동')}<c:if test="${profile.dailyMealCount != null}"> · 하루 ${profile.dailyMealCount == 4 ? '3끼+야식' : profile.dailyMealCount}<c:if test="${profile.dailyMealCount != 4}">끼</c:if></c:if> · <c:choose><c:when test="${empty profile.weeklyWorkout or profile.weeklyWorkout == 0}">운동 안 함</c:when><c:otherwise>주 ${profile.weeklyWorkout}회 운동</c:otherwise></c:choose></c:when><c:otherwise>정하지 않음</c:otherwise></c:choose></span></span><a class="btn sm" href="${ctx}/onboarding/routine?mode=edit">변경</a></li>
              <li><span class="grow"><span class="sub">건강 정보</span>
                <span><c:choose><c:when test="${!onMed}">복용 중인 약 없음</c:when><c:otherwise>${me.medicationType == 'DIET_DRUG' ? (me.medicationStatus == 'STOPPED' ? '다이어트약 중단' : '다이어트약 사용 중') : '질환 약 복용 중'}<c:if test="${me.medicationName != null}"> · ${fn:escapeXml(me.medicationName)}</c:if><c:if test="${me.sensitiveConsent}"> · 민감정보 동의함</c:if></c:otherwise></c:choose></span></span>
                <a class="btn sm" href="${ctx}/onboarding/health?mode=edit">변경</a></li>
              <%-- 코칭 제약: AI 코치 화면과 같은 저장(member_preference). [변경]을 누르면 이 자리에서 바로 추가·삭제 --%>
              <li class="my-cx"><span class="grow"><span class="sub">코칭 제약 <em class="my-hint">AI 추천에서 빼 줄 것</em></span>
                <span class="my-cx-view" ${param.edit == 'cx' ? 'hidden' : ''}>못 먹는 음식: <c:choose><c:when test="${empty profile.avoidFoods}">없음</c:when><c:otherwise>${fn:escapeXml(fn:join(profile.avoidFoods.toArray(), ', '))}</c:otherwise></c:choose><br>못 하는 운동: <c:choose><c:when test="${empty profile.avoidExercises}">없음</c:when><c:otherwise>${fn:escapeXml(fn:join(profile.avoidExercises.toArray(), ', '))}</c:otherwise></c:choose></span>
                <div class="my-cx-edit" ${param.edit == 'cx' ? '' : 'hidden'}>
                  <p class="my-lb">못 먹는 음식</p>
                  <div class="chips">
                    <c:forEach var="f" items="${profile.avoidFoods}">
                    <form action="${ctx}/settings/preference/remove" method="post" style="display:inline"><input type="hidden" name="type" value="AVOID_FOOD"><input type="hidden" name="item" value="${fn:escapeXml(f)}"><button class="chip x" type="submit" aria-label="${fn:escapeXml(f)} 삭제">${fn:escapeXml(f)}</button></form>
                    </c:forEach>
                    <c:if test="${empty profile.avoidFoods}"><span class="small muted">아직 없어요</span></c:if>
                  </div>
                  <form class="row mt8" action="${ctx}/settings/preference/add" method="post"><input type="hidden" name="type" value="AVOID_FOOD"><div class="field" style="flex:1"><input name="item" placeholder="예: 우유, 새우" maxlength="100" required></div><button class="btn sm" type="submit">추가</button></form>
                  <p class="my-lb">못 하는 운동</p>
                  <div class="chips">
                    <c:forEach var="x" items="${profile.avoidExercises}">
                    <form action="${ctx}/settings/preference/remove" method="post" style="display:inline"><input type="hidden" name="type" value="AVOID_EXERCISE"><input type="hidden" name="item" value="${fn:escapeXml(x)}"><button class="chip x" type="submit" aria-label="${fn:escapeXml(x)} 삭제">${fn:escapeXml(x)}</button></form>
                    </c:forEach>
                    <c:if test="${empty profile.avoidExercises}"><span class="small muted">아직 없어요</span></c:if>
                  </div>
                  <form class="row mt8" action="${ctx}/settings/preference/add" method="post"><input type="hidden" name="type" value="AVOID_EXERCISE"><div class="field" style="flex:1"><input name="item" placeholder="예: 점프, 런지" maxlength="100" required></div><button class="btn sm" type="submit">추가</button></form>
                  <p class="small muted mt8">쉼표(,)로 여러 개를 한 번에 넣을 수 있어요. 다음 추천부터 반영돼요.</p>
                </div></span>
                <button class="btn sm my-cx-btn ${param.edit == 'cx' ? 'on' : ''}" type="button" id="cxBtn">${param.edit == 'cx' ? '완료' : '변경'}</button></li>
            </ul>
          </div>
        </div>
      </section>

      <section class="box">
        <div class="my-cal-head">
          <h2 style="margin:0">지난 기록 캘린더</h2>
          <div class="my-cal-mo"><span class="num" id="calMo"></span>
            <button type="button" id="calPrev" aria-label="이전 달">‹</button><button type="button" id="calNext" aria-label="다음 달">›</button></div>
        </div>
        <div class="my-legend"><span><i class="lg-in"></i>먹은 칼로리</span><span><i class="lg-out"></i>운동으로 뺀 칼로리</span><span><i class="lg-bd"></i>체성분 잰 날</span></div>
        <div class="my-cal" id="cal"></div>
        <p class="my-cal-foot">기록한 모든 날짜를 볼 수 있어요. ‹ › 로 달을 넘기고, 날짜를 누르면 그날 기록이 아래에 나와요.</p>
        <div class="my-day" id="calDay"></div>
      </section>
    </div>

    <%-- ===== 오른쪽: 챌린지 ===== --%>
    <div>
      <section class="box">
        <div class="spread"><h2 style="margin:0">챌린지 기록</h2><a class="my-go" href="${ctx}/challenge">챌린지 보러 가기 ›</a></div>
        <c:set var="onCnt" value="${fn:length(chOn) + (stamp.running or stamp.waiting ? 1 : 0)}"/>
        <p class="my-cnt">참여한 챌린지 <b>${onCnt + fn:length(chDone)}개</b> · 진행 중 ${onCnt} · 달성 ${fn:length(chAchieved)} · 실패 ${chFailed}</p>
        <div class="my-tabs"><button type="button" class="on" data-tab="chOnList">진행 중<em>${onCnt}</em></button><button type="button" data-tab="chEndList">끝난 챌린지<em>${fn:length(chDone)}</em></button></div>
        <ul class="my-chl" id="chOnList">
          <%-- 12/2 데일리 도장판 (stamp: StampDto) --%>
          <c:if test="${stamp.running or stamp.waiting}">
          <li><a href="${ctx}/challenge/daily"><span class="my-ic DAILY">데일리</span><span class="my-g"><b>데일리 도장판</b><small><c:choose><c:when test="${stamp.waiting}"><bt:date value="${stamp.start}" pattern="M.d"/> ~ <bt:date value="${stamp.end}" pattern="M.d"/> · ${stamp.waitDays}일 뒤 시작</c:when><c:otherwise>도장 ${stamp.count}개 · <bt:date value="${stamp.start}" pattern="M.d"/> ~ <bt:date value="${stamp.end}" pattern="M.d"/> (${stamp.dayNo}/30일)</c:otherwise></c:choose></small><span class="pb dly"><i style="width:${stamp.pct}%"></i></span></span><span class="my-st s-on">${stamp.waiting ? '시작 전' : '진행 중'}</span></a></li>
          </c:if>
          <c:forEach var="c" items="${chOn}">
          <li><a href="${ctx}/challenge/detail?id=${c.id}"><span class="my-ic ${c.verifyType}">${c.verifyLabel}</span><span class="my-g"><b>${fn:escapeXml(c.title)}</b><small><bt:date value="${c.startDate}" pattern="M.d"/> ~ <bt:date value="${c.endDate}" pattern="M.d"/> · ${c.progressNow}/${c.progressGoal} ${c.progressUnit}</small><span class="pb t-${c.verifyType}"><i style="width:${c.progressPct}%"></i></span></span><span class="my-st s-on">진행 중</span></a></li>
          </c:forEach>
          <c:if test="${onCnt == 0}"><li class="my-empty">진행 중인 챌린지가 없어요. <a href="${ctx}/challenge">챌린지 보러 가기</a></li></c:if>
        </ul>
        <ul class="my-chl" id="chEndList" hidden>
          <c:forEach var="c" items="${chDone}">
          <c:set var="ok" value="${c.myStatus == 'ACHIEVED'}"/>
          <li><a href="${ctx}/challenge/detail?id=${c.id}"><span class="my-ic ${c.verifyType}">${c.verifyLabel}</span><span class="my-g"><b>${fn:escapeXml(c.title)}</b><small><bt:date value="${c.startDate}" pattern="M.d"/> ~ <bt:date value="${c.endDate}" pattern="M.d"/> · ${c.progressNow}/${c.progressGoal} ${c.progressUnit}</small><span class="pb t-${c.verifyType}"><i class="${ok ? 'ok' : 'fail'}" style="width:${ok ? 100 : c.progressPct}%"></i></span></span><c:set var="closed" value="${c.myStatus == 'CLOSED'}"/><span class="my-st ${ok ? 's-ok' : (closed ? 's-on' : 's-fail')}">${ok ? '달성' : (closed ? '운영 종료' : '실패')}</span></a></li>
          </c:forEach>
          <c:if test="${empty chDone}"><li class="my-empty">아직 끝난 챌린지가 없어요.</li></c:if>
        </ul>
      </section>

      <section class="box">
        <h2>챌린지 카드 모음집</h2>
        <p class="my-sub">데일리 챌린지 카드</p>
        <c:choose>
          <c:when test="${empty daily.cardsGot}"><p class="note">데일리 기록 챌린지에서 7일 · 14일 · 30일을 채우면 카드가 한 장씩 모여요.</p></c:when>
          <c:otherwise>
          <p class="my-cnt">모은 카드 <b>${fn:length(daily.cardsGot)}장</b> · 최근에 모은 순서예요.</p>
          <div class="my-cards" id="myCards">
            <c:forEach var="k" items="${daily.cardsGot}" varStatus="st">
            <figure ${st.index > 1 ? 'hidden' : ''}>
              <div class="pcard"><img class="pc-img" src="${ctx}/img/card-${k.css}.png?v=1124" alt="${k.days}일 연속 기록 카드"><span class="pc-n">${k.days}</span><div class="pc-bar"><i style="width:100%"></i></div></div>
              <figcaption><span>${k.days}일 카드</span><span><bt:date value="${k.from}" pattern="M.d"/> ~ <bt:date value="${k.to}" pattern="M.d"/></span></figcaption>
            </figure>
            </c:forEach>
          </div>
          <c:if test="${fn:length(daily.cardsGot) > 2}"><button type="button" class="btn sm my-more" id="moreCards" data-more="더보기 (${fn:length(daily.cardsGot) - 2}장 더)">더보기 (${fn:length(daily.cardsGot) - 2}장 더)</button></c:if>
          </c:otherwise>
        </c:choose>
      </section>

      <section class="box">
        <h2>챌린지 뱃지</h2>
        <c:set var="dailyKinds" value="${(stamp.total10 > 0 ? 1 : 0) + (stamp.total20 > 0 ? 1 : 0) + (stamp.total30 > 0 ? 1 : 0)}"/>
        <c:choose>
          <c:when test="${dailyKinds == 0 and empty chAchieved}"><p class="note">아직 받은 뱃지가 없어요. 챌린지를 달성하면 여기에 모여요.</p></c:when>
          <c:otherwise>
          <p class="my-cnt">받은 뱃지 <b>${stamp.totalBadges + fn:length(chAchieved)}개</b> · 달성한 뱃지만 보여요.</p>
          <c:if test="${dailyKinds > 0}">
          <p class="my-sub">데일리 도장판</p>
          <div class="my-bdg">
            <c:if test="${stamp.total10 > 0}"><div class="bd"><span class="bd-i"><img class="bd-img" src="${ctx}/img/badge-10d.png" alt="10D 배지"><c:if test="${stamp.total10 > 1}"><em class="cnt">×${stamp.total10}</em></c:if></span><small>도장 10개 · 10D</small></div></c:if>
            <c:if test="${stamp.total20 > 0}"><div class="bd"><span class="bd-i"><img class="bd-img" src="${ctx}/img/badge-20d.png" alt="20D 배지"><c:if test="${stamp.total20 > 1}"><em class="cnt">×${stamp.total20}</em></c:if></span><small>도장 20개 · 20D</small></div></c:if>
            <c:if test="${stamp.total30 > 0}"><div class="bd"><span class="bd-i"><img class="bd-img" src="${ctx}/img/badge-30d.png" alt="30D 배지"><c:if test="${stamp.total30 > 1}"><em class="cnt">×${stamp.total30}</em></c:if></span><small>도장 30개 · 30D</small></div></c:if>
          </div>
          </c:if>
          <c:if test="${not empty chAchieved}">
          <p class="my-sub">목표 챌린지 달성 뱃지</p>
          <div class="my-bdg">
            <c:forEach var="c" items="${chAchieved}">
            <c:set var="gb" value="${c.verifyType == 'BODY' ? 'body' : (c.verifyType == 'EXERCISE' ? 'exercise' : 'diet')}"/>
            <div class="bd"><span class="bd-i"><img class="bd-img gb" src="${ctx}/img/gb-${gb}.png" alt="${c.verifyLabel} 챌린지 완료 뱃지"></span><small>${fn:escapeXml(c.title)}<br><bt:date value="${c.endDate}" pattern="M.d"/> 달성</small></div>
            </c:forEach>
          </div>
          </c:if>
          </c:otherwise>
        </c:choose>
      </section>
    </div>
  </div>
  <%-- 11/25 휴대폰은 위 메뉴가 없어서 여기로 --%>
  <ul class="my-m-links">
    <c:if test="${!isAdmin}"><li><a href="${ctx}/support">고객센터</a></li></c:if>
    <li><a href="${ctx}/logout">로그아웃</a></li>
  </ul>
</main>

<style>
  /* 11/24 캘린더 날짜 상세 정리 */
  .my-day .dsum{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:8px;margin:0 0 14px}
  .my-day .dsum div{background:var(--bg-2);border-radius:10px;padding:10px 12px}
  .my-day .dsum small{display:block;font-size:12px;color:var(--ink-3)}
  .my-day .dsum b{font-size:20px;font-variant-numeric:tabular-nums}
  .my-day .dsum b em{font-style:normal;font-size:13px;font-weight:500;margin-left:2px;color:var(--ink-3)}
  .my-day .dsum b.din{color:#B5620C}.my-day .dsum b.dout{color:var(--green-d)}
  .my-day .ds:first-of-type{border-top:1px solid var(--line-2);padding-top:10px}
  .my-day .dt{font-size:14px;font-weight:700;color:var(--ink);margin-bottom:4px}
  .my-day .dt span{font-size:12px;font-weight:400;color:var(--ink-3)}
  .my-day .dmeal summary{display:flex;align-items:baseline;gap:10px;padding:7px 0;cursor:pointer;list-style:none;font-size:14px}
  .my-day .dmeal summary::-webkit-details-marker{display:none}
  .my-day .dmeal summary b{flex:none;width:2.6em}
  .my-day .dmeal .dn{flex:1;min-width:0;color:var(--ink-2);white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
  .my-day .dmeal .dk{flex:none;font-variant-numeric:tabular-nums;color:var(--ink)}
  .my-day .dmeal .dk::after{content:'⌄';margin-left:6px;color:var(--ink-4)}
  .my-day .dmeal[open] .dk::after{content:'⌃'}
  .my-day .dmeal[open] .dn{white-space:normal}
  .my-day .dmeal ul{margin:0 0 6px 3.6em;padding:6px 10px;background:var(--bg-2);border-radius:8px}
  .my-day .dex li{padding:5px 0;font-size:14px}
  .my-day .dex b{font-weight:600;color:var(--ink)}
  .my-day .dex small{margin-left:8px;color:var(--ink-3);font-size:12px}
  @media (max-width:560px){.my-day .dsum b{font-size:17px}.my-day .dmeal ul{margin-left:0}}
</style>
<script type="application/json" id="calData">${calJson}</script>
<script>
(function () {
  // 코칭 제약 [변경] ↔ [완료]
  var cxBtn = document.getElementById('cxBtn'), cxView = document.querySelector('.my-cx-view'), cxEdit = document.querySelector('.my-cx-edit');
  cxBtn.addEventListener('click', function () {
    var open = cxEdit.hidden;
    cxEdit.hidden = !open; cxView.hidden = open;
    cxBtn.textContent = open ? '완료' : '변경'; cxBtn.classList.toggle('on', open);
    if (!open && location.search.indexOf('edit=cx') >= 0) history.replaceState(null, '', location.pathname);
  });

  // 챌린지 기록 탭
  var tabs = document.querySelectorAll('.my-tabs button');
  tabs.forEach(function (b) {
    b.addEventListener('click', function () {
      tabs.forEach(function (x) { x.classList.toggle('on', x === b); document.getElementById(x.dataset.tab).hidden = x !== b; });
    });
  });

  // 카드 더보기
  var more = document.getElementById('moreCards');
  if (more) {
    var opened = false;
    more.addEventListener('click', function () {
      opened = !opened;
      document.querySelectorAll('#myCards figure').forEach(function (f, i) { if (i > 1) f.hidden = !opened; });
      more.textContent = opened ? '접기' : more.dataset.more;
    });
  }

  // 지난 기록 캘린더: 기록한 모든 날짜 (가입일 ~ 오늘)
  var DATA = {};
  try { DATA = JSON.parse(document.getElementById('calData').textContent || '{}'); } catch (e) {}
  var pad = function (n) { return (n < 10 ? '0' : '') + n; };
  var key = function (d) { return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate()); };
  var parse = function (k) { var p = k.split('-'); return new Date(+p[0], +p[1] - 1, +p[2]); };
  var fmt = function (n) { return Math.round(n).toLocaleString('ko-KR'); };
  var esc = function (s) { return String(s).replace(/[&<>"]/g, function (c) { return {'&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;'}[c]; }); };
  var TODAY = parse('${today}');
  var keys = Object.keys(DATA).sort();
  var join = '${me.joinDate}';
  var OLDEST = join ? parse(join) : (keys.length ? parse(keys[0]) : TODAY);
  if (keys.length && parse(keys[0]) < OLDEST) OLDEST = parse(keys[0]);   // 가입일 전 기록이 있으면 그날부터
  var bodyKeys = keys.filter(function (k) { return DATA[k].b; });
  var view = new Date(TODAY.getFullYear(), TODAY.getMonth(), 1), sel = key(TODAY);
  var cal = document.getElementById('cal'), mo = document.getElementById('calMo'), day = document.getElementById('calDay');
  var sum = function (list) { return list.reduce(function (a, x) { return a + (x[2] || 0); }, 0); };

  function draw() {
    mo.textContent = view.getFullYear() + '년 ' + (view.getMonth() + 1) + '월';
    var h = '';
    ['일', '월', '화', '수', '목', '금', '토'].forEach(function (w, i) { h += '<div class="dw' + (i === 0 ? ' sun' : i === 6 ? ' sat' : '') + '">' + w + '</div>'; });
    var y = view.getFullYear(), m = view.getMonth(), first = new Date(y, m, 1).getDay(), last = new Date(y, m + 1, 0).getDate();
    for (var i = 0; i < first; i++) h += '<div></div>';
    for (var n = 1; n <= last; n++) {
      var d = new Date(y, m, n), k = key(d), x = DATA[k];
      if (d > TODAY || d < OLDEST) { h += '<div class="mc mc-off"><span class="mc-d">' + n + '</span></div>'; continue; }
      var cls = 'mc' + (k === key(TODAY) ? ' mc-today' : '') + (k === sel ? ' mc-sel' : '');
      h += '<button type="button" class="' + cls + '" data-k="' + k + '"><span class="mc-d">' + n + '</span>';
      if (x) {
        var kin = sum(x.m), kout = sum(x.e);
        if (x.m.length) h += '<span class="mc-in">' + fmt(kin) + '</span>';
        if (x.e.length) h += '<span class="mc-out">-' + fmt(kout) + '</span>';
        if (x.b) h += '<i class="bd-dot"></i>';
      }
      h += '</button>';
    }
    cal.innerHTML = h;
    document.getElementById('calPrev').disabled = view <= new Date(OLDEST.getFullYear(), OLDEST.getMonth(), 1);
    document.getElementById('calNext').disabled = view >= new Date(TODAY.getFullYear(), TODAY.getMonth(), 1);
    drawDay();
  }

  function drawDay() {
    // 11/24 날짜 상세 정리: 맨 위 요약 2칸(먹은 · 운동으로 뺀) → 식단(끼니별 한 줄, 누르면 음식별 kcal) → 운동 → 체성분
    var d = parse(sel), x = DATA[sel];
    var h = '<h3>' + (d.getMonth() + 1) + '월 ' + d.getDate() + '일 (' + '일월화수목금토'[d.getDay()] + ')</h3>';
    if (!x) { day.innerHTML = h + '<p class="dnone">이날은 기록이 없어요.</p>'; return; }
    var bk = x.b ? sel : null;   // 체성분: 그날 잰 값, 없으면 그 전 가장 최근 값
    if (!bk) for (var i = bodyKeys.length - 1; i >= 0; i--) if (bodyKeys[i] < sel) { bk = bodyKeys[i]; break; }
    var bdate = bk ? (+bk.slice(5, 7)) + '월 ' + (+bk.slice(8)) + '일' : '';
    var kin = sum(x.m), kout = sum(x.e), b = bk ? DATA[bk].b : null;

    h += '<div class="dsum">'
      + '<div><small>먹은 칼로리</small><b class="din">' + fmt(kin) + '<em>kcal</em></b></div>'
      + '<div><small>운동으로 뺀 칼로리</small><b class="dout">' + fmt(kout) + '<em>kcal</em></b></div>'
      + '</div>';

    // 식단: 끼니별로 묶기 (아침 → 점심 → 저녁 → 간식, 서버가 이미 이 순서로 줌)
    h += '<div class="ds"><div class="dt">식단<span>' + (x.m.length ? x.m.length + '가지' : '') + '</span></div>';
    if (x.m.length) {
      var groups = [], by = {};
      x.m.forEach(function (q) { if (!by[q[0]]) { by[q[0]] = []; groups.push(q[0]); } by[q[0]].push(q); });
      h += groups.map(function (g) {
        var list = by[g];
        return '<details class="dmeal"><summary><b>' + esc(g) + '</b><span class="dn">' + list.map(function (q) { return esc(q[1]); }).join(', ') + '</span>'
          + '<span class="dk">' + fmt(sum(list)) + ' kcal</span></summary><ul>'
          + list.map(function (q) { return '<li><span>' + esc(q[1]) + '</span><span>' + fmt(q[2]) + ' kcal</span></li>'; }).join('') + '</ul></details>';
      }).join('');
    } else h += '<p class="dnone">식단 기록이 없어요.</p>';
    h += '</div>';

    h += '<div class="ds"><div class="dt">운동<span>' + (x.e.length ? x.e.length + '가지' : '') + '</span></div>';
    h += x.e.length ? '<ul class="dex">' + x.e.map(function (q) { return '<li><span><b>' + esc(q[0]) + '</b>' + (q[1] ? '<small>' + esc(q[1]) + '</small>' : '') + '</span><span>' + fmt(q[2]) + ' kcal</span></li>'; }).join('') + '</ul>'
                    : '<p class="dnone">운동 기록이 없어요.</p>';
    h += '</div>';

    h += '<div class="ds"><div class="dt">체성분<span>' + (x.b ? '이날 측정' : bk ? bdate + ' 측정' : '측정 기록 없음') + '</span></div>';
    if (b) {
      var cell = function (t, v, u) { return '<div><small>' + t + '</small><b>' + (v == null ? '-' : v + u) + '</b></div>'; };
      h += '<div class="dbg">' + cell('체중', b[0], 'kg') + cell('골격근량', b[1], 'kg') + cell('체지방량', b[2], 'kg') + cell('체지방률', b[3], '%') + '</div>';
    }
    day.innerHTML = h + '</div>';
  }

  cal.addEventListener('click', function (e) { var c = e.target.closest('[data-k]'); if (!c) return; sel = c.dataset.k; draw(); });
  document.getElementById('calPrev').addEventListener('click', function () { view = new Date(view.getFullYear(), view.getMonth() - 1, 1); draw(); });
  document.getElementById('calNext').addEventListener('click', function () { view = new Date(view.getFullYear(), view.getMonth() + 1, 1); draw(); });
  draw();
})();
</script>
</body>
</html>
