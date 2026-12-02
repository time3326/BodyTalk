<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="데일리 도장판"/>
<style>
/* 12/2 앱(720px 이하): 태그·제목·기간·잠금 안내를 숨기고, 챌린지 목록 줄 오른쪽 흰 [규칙 보기] 버튼 → 아래에서 올라오는 창(.sheet, app.css). 오른쪽 규칙 칸도 숨김 */
.ds-mbar{display:none}
.ds-lock-m{margin:12px 0 4px;padding:10px 12px;border-radius:10px;background:var(--bg-2);color:var(--ink-3);font-size:13px;line-height:1.5}
@media (max-width:720px){
  .ds-head.on-board,.ds-lock,.dz-rule-aside,.back.ds-back{display:none}
  .ds-mbar{display:flex;align-items:center;justify-content:space-between;gap:12px;margin:0 0 16px}
  .ds-mbar .back{margin:0}
  .ds-mbar .btn{background:#fff;height:40px}
  #ruleSheet .rule{grid-template-columns:80px 1fr;margin-top:6px}
}
</style></head>
<body>
<%-- 12/2 데일리 도장판 · 값: s(StampDto). 규칙은 StampService 맨 위 설명 참고
     내가 고른 시작일부터 30일이 한 판, 식단 1끼라도 기록한 날 = 출석 도장(그날 내 만두), 끊김 없음, 도장 10·20·30개 → 10D·20D·30D 배지
     칼로리 범위(DailyService.range)는 식단 탭·홈에서 그대로 쓴다 --%>
<bt:gnb active="challenge"/>
<main class="wrap page">
  <a class="back${s.pick ? '' : ' ds-back'}" href="${ctx}/challenge">‹ 챌린지 목록</a>
  <div class="phead tight ds-head${s.pick ? '' : ' on-board'}"><div>
    <span class="st done">내가 고른 날부터 30일 · 식단 1끼 = 출석 도장</span>
    <h1 style="margin-top:8px">데일리 도장판</h1>
    <p class="sub">
      <c:choose>
        <c:when test="${s.pick && s.state == 'DONE'}">지난 판이 끝났어요 · 새 도장판을 시작해 보세요</c:when>
        <c:when test="${s.pick}">아직 시작 전이에요 · 시작할 날을 고르면 그날부터 30일이에요</c:when>
        <c:when test="${s.waiting}"><bt:date value="${s.start}" pattern="M월 d일 (E)"/> ~ <bt:date value="${s.end}" pattern="M월 d일 (E)"/> · ${s.waitDays}일 뒤 시작</c:when>
        <c:otherwise><bt:date value="${s.start}" pattern="M월 d일 (E)"/> ~ <bt:date value="${s.end}" pattern="M월 d일 (E)"/> · ${s.dayNo}일째 · ${s.left}일 남음</c:otherwise>
      </c:choose>
    </p>
  </div></div>
  <c:if test="${not empty error}"><p class="hint amber">${fn:escapeXml(error)}</p></c:if>

  <c:choose>
  <%-- ===== 시작일 고르기 (처음 · 지난 판 끝) ===== --%>
  <c:when test="${s.pick}">
    <section class="dx-top">
      <c:if test="${s.lastStart != null}">
        <p class="ds-wait">지난 판 <bt:date value="${s.lastStart}" pattern="M.d"/> ~ <bt:date value="${s.lastEnd}" pattern="M.d"/> · 도장 ${s.lastCount}개로 마쳤어요</p>
      </c:if>
      <form class="sd-card" method="post" action="${ctx}/challenge/daily/start" id="sdForm">
        <div>
          <h2>언제부터 도장판을 시작할까요?</h2>
          <p class="d">시작한 날부터 30일 동안, 식단을 1끼라도 기록한 날마다 내 만두 도장이 찍혀요.<br>빠진 날이 있어도 끊기지 않아요. 도장 10개·20개·30개마다 배지를 받아요.</p>
          <input type="hidden" name="date" id="sdVal" value="${s.today}">
          <div class="sd-chips" id="sdChips">
            <button type="button" data-d="${s.today}">오늘 <bt:date value="${s.today}" pattern="M.d"/></button>
            <button type="button" data-d="${s.tomorrow}">내일 <bt:date value="${s.tomorrow}" pattern="M.d"/></button>
            <button type="button" data-d="${s.nextMonday}">다음 주 월요일 <bt:date value="${s.nextMonday}" pattern="M.d"/></button>
            <label id="sdOwn">직접 <input type="date" id="sdDate" min="${s.minStart}" max="${s.maxStart}" aria-label="시작일 직접 고르기"></label>
          </div>
          <div class="sd-prev" id="sdPrev"></div>
          <button class="btn dark sd-go" type="submit">이 날부터 시작하기</button>
        </div>
        <div class="sd-art" aria-hidden="true">
          <c:forEach var="i" begin="0" end="14">
            <c:set var="art" value="${i == 0 || i == 1 ? 5 : i == 3 || i == 4 ? 1 : i == 6 || i == 8 ? 16 : i == 9 ? 9 : i == 12 ? 4 : 0}"/>
            <span class="${art > 0 ? 'on' : ''}"<c:if test="${art > 0}"> style="background-image:url('${ctx}/img/mandu/m${art}.png')"</c:if>></span>
          </c:forEach>
        </div>
      </form>
    </section>
    <script>
    (function () {
      var W = ['일','월','화','수','목','금','토'], today = '${s.today}';
      var val = document.getElementById('sdVal'), own = document.getElementById('sdOwn'), inp = document.getElementById('sdDate');
      function d(s) { var p = s.split('-'); return new Date(+p[0], +p[1] - 1, +p[2]); }
      function fl(x) { return (x.getMonth() + 1) + '월 ' + x.getDate() + '일 (' + W[x.getDay()] + ')'; }
      function draw() {
        var a = d(val.value), e = new Date(a); e.setDate(e.getDate() + 29);
        var gap = Math.round((a - d(today)) / 864e5);
        document.getElementById('sdPrev').innerHTML = '<b>' + fl(a) + ' ~ ' + fl(e) + '</b> · 30일' + (gap > 0 ? ' · ' + gap + '일 뒤 시작' : ' · 오늘 기록부터 도장');
        document.querySelectorAll('#sdChips button').forEach(function (b) { b.classList.toggle('on', !own.classList.contains('on') && b.dataset.d === val.value); });
      }
      document.querySelectorAll('#sdChips button').forEach(function (b) {
        b.addEventListener('click', function () { own.classList.remove('on'); inp.value = ''; val.value = b.dataset.d; draw(); });
      });
      inp.addEventListener('change', function () {
        if (!inp.value || inp.value < inp.min || inp.value > inp.max) return;
        own.classList.add('on'); val.value = inp.value; draw();
      });
      draw();
    })();
    </script>
  </c:when>

  <%-- ===== 도장판 (시작 전 · 진행 중) ===== --%>
  <c:otherwise>
    <c:set var="rules">
            <dl class="rule">
              <dt>시작</dt><dd>시작할 날을 내가 골라요(오늘부터 2주 안). 그날부터 30일이 한 판이에요. 진행 중에는 바꿀 수 없어요</dd>
              <dt>출석 도장</dt><dd>그날 식단을 <b>1끼라도</b> 기록하면 도장 1개. 칼로리는 따지지 않아요. 날이 지난 뒤 넣은 기록은 안 세요</dd>
              <dt>만두</dt><dd>그날 내가 고른 만두가 도장으로 찍혀요. 만두를 바꿔도 지난 도장은 그대로예요</dd>
              <dt>빈 칸</dt><dd>기록 안 한 날은 빈 칸. 연속이 끊기는 건 없어요</dd>
              <dt>배지</dt><dd>한 판에 도장 10개 → 10D, 20개 → 20D, 30칸 모두 → 30D 배지</dd>
              <dt>다음 판</dt><dd>30일이 끝나면 다시 시작할 날을 골라요</dd>
            </dl>
    </c:set>
    <div class="ds-mbar"><a class="back" href="${ctx}/challenge">‹ 챌린지 목록</a><button class="btn sm" type="button" id="ruleOpen" aria-controls="ruleSheet">규칙 보기</button></div>
    <div class="sheet-bg" id="ruleBg" hidden></div>
    <div class="sheet" id="ruleSheet" role="dialog" aria-modal="true" aria-labelledby="ruleH" hidden>
      <div class="grab"></div>
      <h3 id="ruleH">데일리 도장 규칙</h3>
      <c:if test="${s.running}"><p class="ds-lock-m">진행 중에는 시작일을 바꿀 수 없어요 · <bt:date value="${s.end}" pattern="M월 d일 (E)"/>에 이번 판이 끝나면 새로 고를 수 있어요</p></c:if>
${rules}
      <button class="btn dark" type="button" id="ruleClose">닫기</button>
    </div>
    <section class="dx-top">
      <c:choose>
        <c:when test="${s.waiting}"><p class="ds-wait"><bt:date value="${s.start}" pattern="M월 d일 (E)"/>부터 시작해요. 그날 식단을 기록하면 첫 도장이 찍혀요.</p></c:when>
        <c:otherwise><p class="ds-lock">진행 중에는 시작일을 바꿀 수 없어요 · <bt:date value="${s.end}" pattern="M월 d일 (E)"/>에 이번 판이 끝나면 새로 고를 수 있어요</p></c:otherwise>
      </c:choose>
      <div class="dx-h">
        <p>이번 판 출석 도장<b class="big num">${s.count}개<span>/ 30칸<c:if test="${s.running}"> · 남은 ${s.left}일 동안 최대 ${s.maxCount}개</c:if></span></b></p>
        <div class="ms-row">
          <div class="b ${s.b10 ? 'on' : 'off'}"><img src="${ctx}/img/badge-10d.png" alt="10D 배지"><span><b>도장 10개</b>${s.b10Text}</span></div>
          <div class="b ${s.b20 ? 'on' : 'off'}"><img src="${ctx}/img/badge-20d.png" alt="20D 배지"><span><b>도장 20개</b>${s.b20Text}</span></div>
          <div class="b ${s.b30 ? 'on' : 'off'}"><img src="${ctx}/img/badge-30d.png" alt="30D 배지"><span><b>도장 30개</b>${s.b30Text}</span></div>
        </div>
      </div>
      <div class="st-board">
        <div class="ttl"><span>BODYTALK DAILY · <bt:date value="${s.start}" pattern="M.d"/> ~ <bt:date value="${s.end}" pattern="M.d"/></span><span>도장 ${s.count}<c:if test="${s.running}"> · 남은 날 ${s.left}</c:if></span></div>
        <div class="st-grid num">
          <c:forEach var="c" items="${s.cells}">
            <div class="stp${c.on ? ' on' : ''}${c.today ? ' now' : ''}" title="${c.no}일째 · ${c.date.monthValue}.${c.date.dayOfMonth}">
              <c:choose>
                <c:when test="${c.on}"><img class="m" src="${ctx}/img/mandu/m${c.avatar}.png" alt="${c.avatar}번 만두 도장"><span class="no${c.milestone ? ' ms' : ''}">${c.order}</span></c:when>
                <c:otherwise><span class="dn">${c.no}</span></c:otherwise>
              </c:choose>
              <span class="lb"><c:choose><c:when test="${c.today}">오늘</c:when><c:otherwise>${c.date.monthValue}.${c.date.dayOfMonth}</c:otherwise></c:choose></span>
            </div>
          </c:forEach>
        </div>
        <div class="st-leg"><span><i class="on"></i>도장 = 식단을 1끼 이상 기록한 날 (그날 고른 내 만두)</span><span><i class="e"></i>빈 칸 = 식단 기록 없는 날 (끊기지 않아요)</span><span>오른쪽 위 숫자 = 몇 번째 도장</span></div>
      </div>
    </section>

    <div class="grid-main">
      <div>
        <div class="spread" style="margin-bottom:10px"><h2 style="margin:0">오늘</h2><span class="small muted"><bt:date value="${s.today}" pattern="M월 d일 (E)"/></span></div>
        <div class="dz-today ${s.todayStamp ? 'on' : 'e'}">
          <span class="me"><img src="${ctx}/img/mandu/m${s.avatar}.png" alt="내 만두"></span>
          <div class="t">
            <c:choose>
              <c:when test="${s.waiting}"><b>아직 시작 전이에요</b><span>${s.waitDays}일 뒤부터 도장을 모아요</span></c:when>
              <c:when test="${s.todayStamp}"><b>오늘 출석 도장 찍혔어요 · ${s.count}번째</b><span>${s.todayMeals} 기록 · 하루 한 번만 찍혀요</span></c:when>
              <c:otherwise><b>아직 오늘 도장이 없어요</b><span>식단을 1끼만 기록해도 출석 도장이 찍혀요</span></c:otherwise>
            </c:choose>
          </div>
          <div class="a">
            <button class="btn" type="button" id="pkOpen">찍을 만두 바꾸기</button>
            <a class="btn${s.todayStamp ? '' : ' dark'}" href="${ctx}/record/meal">식단 기록하기</a>
          </div>
        </div>
        <p class="note mt8">${s.nextBadge}</p>
      </div>
      <aside>
        <section class="box">
          <details class="dz-rule dz-rule-aside"><summary>규칙 보기</summary>
${rules}
          </details>
        </section>
      </aside>
    </div>

    <%-- 오늘 찍을 만두 고르기 = 내 만두 바꾸기 (휴대폰은 아래에서 올라오는 창) --%>
    <div class="pk-dim" id="pkDim" hidden>
      <form class="pk" role="dialog" aria-label="오늘 찍을 만두" method="post" action="${ctx}/challenge/daily/avatar">
        <h3>오늘 찍을 만두</h3>
        <p>내 만두를 바꾸면 오늘 칸부터 그 만두로 찍혀요. 지난 칸은 그대로예요.</p>
        <div class="pk-g">
          <c:forEach var="k" begin="1" end="20">
            <label class="${k == s.avatar ? 'on' : ''}"><input type="radio" name="avatarNo" value="${k}" ${k == s.avatar ? 'checked' : ''}><img src="${ctx}/img/mandu/m${k}.png" alt="${k}번 만두"></label>
          </c:forEach>
        </div>
        <button class="btn dark" type="submit">이 만두로 할게요</button>
      </form>
    </div>
    <script>
    (function () {
      var bg = document.getElementById('ruleBg'), sh = document.getElementById('ruleSheet'), op = document.getElementById('ruleOpen');
      function show(v) { bg.hidden = sh.hidden = !v; if (v) document.getElementById('ruleClose').focus(); else op.focus(); }
      op.addEventListener('click', function () { show(true); });
      bg.addEventListener('click', function () { show(false); });
      document.getElementById('ruleClose').addEventListener('click', function () { show(false); });
    })();
    (function () {
      var dim = document.getElementById('pkDim');
      document.getElementById('pkOpen').addEventListener('click', function () { dim.hidden = false; });
      dim.addEventListener('click', function (e) { if (e.target === dim) dim.hidden = true; });
      document.addEventListener('keydown', function (e) { if (e.key === 'Escape') dim.hidden = true; });
      dim.querySelectorAll('.pk-g input').forEach(function (r) {
        r.addEventListener('change', function () { dim.querySelectorAll('.pk-g label').forEach(function (l) { l.classList.toggle('on', l.contains(r)); }); });
      });
    })();
    </script>
  </c:otherwise>
  </c:choose>
</main>
</body>
</html>
