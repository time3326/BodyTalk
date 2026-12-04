<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="데일리 도장판"/>
<style>
/* 12/2 앱(720px 이하): 태그·제목·기간·잠금 안내를 숨기고, 챌린지 목록 줄 오른쪽 흰 [규칙 보기] 버튼 → 아래에서 올라오는 창(.sheet, app.css). 오른쪽 규칙 칸도 숨김 */
.ds-mbar{display:none}
/* 12/03 웹 오른쪽 규칙: 왼쪽 '오늘' 카드(.dz-today.on)와 같은 크림 카드 + 골드 만두가 설명, 펼치면 흰 말풍선 (앱은 이 칸 숨김) */
/* 12/03 웹만: '오늘' 제목·날짜, 아래 스페셜 안내 글 숨김 (앱은 그대로) */
@media (min-width:721px){.dz-pc-hide{display:none}}
.rl-g{border:1px solid #EFE0B8;border-radius:14px;background:#FFFBF0;transition:border-color .15s}
.rl-g:hover,.rl-g[open]{border-color:#E2C784}
.rl-g summary{cursor:pointer;list-style:none;display:grid;grid-template-columns:auto minmax(0,1fr) auto;align-items:center;gap:18px;padding:16px 18px}
.rl-g summary::-webkit-details-marker{display:none}
.rl-g .me{width:56px;height:56px;border-radius:50%;background:#fff;border:1px solid #EFD592;padding:4px;box-sizing:border-box}
.rl-g .me img{width:100%;height:100%;object-fit:contain}
.rl-g .t b{display:block;font-size:16px}
.rl-g .t span{font-size:13px;color:var(--ink-3);word-break:keep-all}
.rl-g .ch{width:32px;height:32px;border-radius:50%;background:#fff;border:1px solid #EFD592;color:#A15C07;display:grid;place-items:center;transition:transform .2s}
.rl-g .ch svg{width:16px;height:16px;fill:none;stroke:currentColor;stroke-width:2.2;stroke-linecap:round;stroke-linejoin:round}
.rl-g[open] .ch{transform:rotate(180deg)}
.rl-g .say{margin:0 18px 18px;padding:14px 16px;background:#fff;border:1px solid #F1E4C2;border-radius:12px;position:relative}
.rl-g .say::before{content:'';position:absolute;left:30px;top:-7px;width:12px;height:12px;background:#fff;border-left:1px solid #F1E4C2;border-top:1px solid #F1E4C2;transform:rotate(45deg)}
.rl-g .rule{grid-template-columns:84px 1fr;gap:10px 12px;font-size:14px}
.rl-g .rule dt{color:#8A6A35;font-weight:600}
.rl-g .rule dd{word-break:keep-all}
@media (max-width:720px){.rl-br{display:none}}   /* 12/03 규칙 줄바꿈은 웹만, 앱 [규칙 보기] 창은 그대로 */
.rl-g .rl-lock{margin:0 0 14px;font-size:13px;line-height:1.5;word-break:keep-all}   /* 12/03 시작일 잠금 안내를 규칙 칸 안으로 */
/* 12/03 웹만: 위쪽 초록 태그·날짜 줄 숨김, 도장 수 칸을 '현재 진행 중인 도장판 / 날짜 / n개 / 30칸'으로 */
.dx-web{display:none}
@media (min-width:721px){
  .ds-head .st{display:none}
  .ds-head.on-board .sub{display:none}
  .ds-head h1{margin-top:0!important}
  .dx-app{display:none}
  .dx-h p.dx-web{display:block}
  .dx-web .now-k{display:block;font-size:15px;font-weight:700;color:var(--ink)}
  .dx-web .now-d{display:block;font-size:14px;color:var(--ink-3);margin:1px 0 6px}
  .dx-web b.big em{font-style:normal;color:#E8A33D}
}
/* 12/03 스페셜 붙인 날: 설명 옆 작은 [바꾸기 ›] (붙인 그날만) */
.sp-sw{display:inline-flex;align-items:center;margin-left:6px;padding:1px 8px;border:1px solid #E7B740;border-radius:99px;background:#fff;color:#8A6A35;font:inherit;font-size:12px;font-weight:700;line-height:1.5;cursor:pointer;vertical-align:1px}
.sp-sw:hover{background:#FFF2CC}
@media (min-width:721px){.dz-today .t b{white-space:nowrap}}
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
     내가 고른 시작일부터 30일이 한 판, 식단 1끼라도 기록한 날 = 출석 도장(그날 도장 만두), 끊김 없음, 도장 10·20·30개 → 10D·20D·30D 배지
     12/2 날짜를 누르면 바로 시작(끝 제한 없음) · 도장 만두는 이 판만(프로필 만두 그대로) · 10·20·30번째 도장 = 스페셜 만두(img/sp/s1~10) 골라 붙이기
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
        <c:when test="${s.pick}">아직 시작 전이에요 · 시작할 날을 누르면 그날부터 30일이에요</c:when>
        <c:when test="${s.waiting}"><bt:date value="${s.start}" pattern="M월 d일 (E)"/> ~ <bt:date value="${s.end}" pattern="M월 d일 (E)"/> · ${s.waitDays}일 뒤 시작</c:when>
        <c:otherwise><bt:date value="${s.start}" pattern="M월 d일 (E)"/> ~ <bt:date value="${s.end}" pattern="M월 d일 (E)"/> · ${s.dayNo}일째 · ${s.left}일 남음</c:otherwise>
      </c:choose>
    </p>
  </div></div>
  <c:if test="${not empty error}"><p class="hint amber">${fn:escapeXml(error)}</p></c:if>
  <c:if test="${not empty info}"><p class="hint green">${fn:escapeXml(info)}</p></c:if>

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
          <p class="d">날짜를 누르면 그날부터 <b>30일 판이 바로 시작</b>돼요. 기간은 따로 정하지 않아요.<br>식단을 1끼라도 기록한 날마다 도장, 10·20·30번째 도장은 스페셜 만두예요.</p>
          <div class="sd-chips" id="sdChips">
            <button type="submit" name="date" value="${s.today}">오늘 <bt:date value="${s.today}" pattern="M.d"/></button>
            <button type="submit" name="date" value="${s.tomorrow}">내일 <bt:date value="${s.tomorrow}" pattern="M.d"/></button>
            <button type="submit" name="date" value="${s.nextMonday}">다음 주 월요일 <bt:date value="${s.nextMonday}" pattern="M.d"/></button>
            <label id="sdOwn">직접 <input type="date" id="sdDate" min="${s.minStart}" aria-label="시작일 직접 고르기"></label>
          </div>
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
    /* 12/2 날짜를 누르면 바로 시작 (미리보기·[이 날부터 시작하기] 버튼 없음). 직접 고르기는 오늘 이후 아무 날 */
    (function () {
      var f = document.getElementById('sdForm'), inp = document.getElementById('sdDate'), sent = false;
      f.addEventListener('submit', function (e) { if (sent) { e.preventDefault(); return; } sent = true; });
      inp.addEventListener('change', function () {
        if (!inp.value || inp.value < inp.min || sent) return;
        var h = document.createElement('input'); h.type = 'hidden'; h.name = 'date'; h.value = inp.value;
        f.appendChild(h); sent = true; f.submit();
      });
    })();
    </script>
  </c:when>

  <%-- ===== 도장판 (시작 전 · 진행 중) ===== --%>
  <c:otherwise>
    <c:set var="rules">
            <dl class="rule">
              <dt>시작</dt><dd>시작할 날을 누르면 그날부터 바로 30일이 한 판이에요.</dd>
              <dt>출석 도장</dt><dd>그날 식단을 <b>1끼라도</b> 기록하면 도장 1개. <br class="rl-br">칼로리는 따지지 않아요. <br class="rl-br">날이 지난 뒤 넣은 기록은 안 세요</dd>
              <dt>만두</dt><dd>[찍을 만두 바꾸기]는 도장 만두만 바꿔요. <br class="rl-br">위 메뉴의 내 만두(프로필)와 지난 도장은 그대로예요</dd>
              <dt>스페셜 만두</dt><dd><b>10·20·30번째 도장</b>은 반짝이 스페셜 만두 <br class="rl-br">10종 중 하나를 골라 붙여요. <br class="rl-br">한 판에 같은 만두는 한 번만, 판이 끝나기 전까지 <br class="rl-br">나중에 골라도 돼요</dd>
              <dt>빈 칸</dt><dd>기록 안 한 날은 빈 칸. 연속이 끊기는 건 없어요</dd>
              <dt>배지</dt><dd>한 판에 도장 10개 → 10D, 20개 → 20D, <br class="rl-br">30칸 모두 → 30D 배지</dd>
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
      <c:if test="${s.full}">
        <div class="sp-full" role="status"><div class="tx"><span class="k">30D COMPLETE</span><b>도장판 30칸을 모두 채웠어요!</b><span><bt:date value="${s.start}" pattern="M.d"/> ~ <bt:date value="${s.end}" pattern="M.d"/> · 30일 동안 하루도 빠짐없이 식단을 기록했어요</span>
          <div class="row3">
            <figure><img src="${ctx}/img/sp/s${s.sp10}.png" alt=""><figcaption>10번째 · ${s.sp10Name}</figcaption></figure>
            <figure><img src="${ctx}/img/sp/s${s.sp20}.png" alt=""><figcaption>20번째 · ${s.sp20Name}</figcaption></figure>
            <figure><img src="${ctx}/img/sp/s${s.sp30}.png" alt=""><figcaption>30번째 · ${s.sp30Name}</figcaption></figure>
          </div></div>
          <img class="bd" src="${ctx}/img/badge-30d.png" alt="30D 배지"></div>
      </c:if>
      <c:if test="${not empty spJust && !s.full}">
        <c:set var="spJn" value="${spJust == 10 ? s.sp10 : spJust == 20 ? s.sp20 : s.sp30}"/>
        <c:if test="${spJn > 0}">
          <div class="sp-done" role="status"><img src="${ctx}/img/sp/s${spJn}.png" alt=""><div><b>${spJust}번째 도장에 ${spJust == 10 ? s.sp10Name : spJust == 20 ? s.sp20Name : s.sp30Name} 만두를 붙였어요!</b><span>${spJust}D 배지도 받았어요 · 내 정보 뱃지에서 다시 볼 수 있어요</span></div></div>
        </c:if>
      </c:if>
      <c:choose>
        <c:when test="${s.waiting}"><p class="ds-wait"><bt:date value="${s.start}" pattern="M월 d일 (E)"/>부터 시작해요. 그날 식단을 기록하면 첫 도장이 찍혀요.</p></c:when>
      </c:choose>
      <div class="dx-h">
        <p class="dx-app">이번 판 출석 도장<b class="big num">${s.count}개<span>/ 30칸<c:if test="${s.running}"> · 남은 ${s.left}일 동안 최대 ${s.maxCount}개</c:if></span></b></p>
        <%-- 12/03 웹만: 현재 진행 중인 도장판 / 날짜 / n개 / 30칸 (숫자 주황). 앱은 위 dx-app 그대로 --%>
        <p class="dx-web"><span class="now-k">${s.waiting ? '시작 전인 도장판' : '현재 진행 중인 도장판'}</span><span class="now-d"><bt:date value="${s.start}" pattern="M월 d일 (E)"/> ~ <bt:date value="${s.end}" pattern="M월 d일 (E)"/></span><b class="big num"><em>${s.count}</em>개<span>/ 30칸</span></b></p>
        <div class="ms-row">
          <div class="b ${s.b10 ? 'on' : 'off'}"><span class="pic"><img src="${ctx}/img/badge-10d.png" alt="10D 배지"><c:if test="${s.sp10 > 0}"><img class="spm" src="${ctx}/img/sp/s${s.sp10}.png" alt=""></c:if></span><span><b>도장 10개</b>${s.b10Text}</span></div>
          <div class="b ${s.b20 ? 'on' : 'off'}"><span class="pic"><img src="${ctx}/img/badge-20d.png" alt="20D 배지"><c:if test="${s.sp20 > 0}"><img class="spm" src="${ctx}/img/sp/s${s.sp20}.png" alt=""></c:if></span><span><b>도장 20개</b>${s.b20Text}</span></div>
          <div class="b ${s.b30 ? 'on' : 'off'}"><span class="pic"><img src="${ctx}/img/badge-30d.png" alt="30D 배지"><c:if test="${s.sp30 > 0}"><img class="spm" src="${ctx}/img/sp/s${s.sp30}.png" alt=""></c:if></span><span><b>도장 30개</b>${s.b30Text}</span></div>
        </div>
      </div>
      <div class="st-board">
        <div class="ttl"><span>BODYTALK DAILY · <bt:date value="${s.start}" pattern="M.d"/> ~ <bt:date value="${s.end}" pattern="M.d"/></span><span>도장 ${s.count}<c:if test="${s.running}"> · 남은 날 ${s.left}</c:if></span></div>
        <div class="st-grid num">
          <c:forEach var="c" items="${s.cells}">
            <c:set var="lb"><span class="lb"><c:choose><c:when test="${c.today}">오늘</c:when><c:otherwise>${c.date.monthValue}.${c.date.dayOfMonth}</c:otherwise></c:choose></span></c:set>
            <c:choose>
              <c:when test="${c.spWait && s.running}">
                <button type="button" class="stp sp-wait${c.today ? ' now' : ''}" data-pick="${c.order}" aria-label="${c.order}번째 도장에 스페셜 만두 고르기" title="${c.no}일째 · ${c.date.monthValue}.${c.date.dayOfMonth}"><span class="q">?<br>고르기</span><span class="no ms">${c.order}</span>${lb}</button>
              </c:when>
              <c:otherwise>
            <div class="stp${c.on ? ' on' : ''}${c.special > 0 ? ' sp' : ''}${c.today ? ' now' : ''}" title="${c.no}일째 · ${c.date.monthValue}.${c.date.dayOfMonth}">
              <c:choose>
                <c:when test="${c.special > 0}"><img class="m" src="${ctx}/img/sp/s${c.special}.png" alt="${c.spName} 스페셜 만두"><span class="no ms">${c.order}</span></c:when>
                <c:when test="${c.on}"><img class="m" src="${ctx}/img/mandu/m${c.avatar}.png" alt="${c.avatar}번 만두 도장"><span class="no${c.milestone ? ' ms' : ''}">${c.order}</span></c:when>
                <c:otherwise><span class="dn">${c.no}</span></c:otherwise>
              </c:choose>
              ${lb}
            </div>
              </c:otherwise>
            </c:choose>
          </c:forEach>
        </div>
        <div class="st-leg"><span><i class="on"></i>도장 = 식단을 1끼 이상 기록한 날 (그날 고른 도장 만두)</span><span><i class="sp"></i>10·20·30번째 도장 = 내가 고른 스페셜 만두</span><span><i class="e"></i>빈 칸 = 식단 기록 없는 날 (끊기지 않아요)</span><span>오른쪽 위 숫자 = 몇 번째 도장</span></div>
      </div>
    </section>

    <div class="grid-main">
      <div>
        <div class="spread dz-pc-hide" style="margin-bottom:10px"><h2 style="margin:0">오늘</h2><span class="small muted"><bt:date value="${s.today}" pattern="M월 d일 (E)"/></span></div>
        <c:choose>
          <c:when test="${s.spWait > 0}">
        <div class="dz-today sp-turn">
          <span class="me sp"><img src="${ctx}/img/sp/s1.png" alt=""></span>
          <div class="t"><b>${s.spWait}번째 도장! 스페셜 만두를 골라 붙여요</b><span>반짝이 만두 10종 중 하나를 골라 이번 칸에 붙여요 · 나중에 골라도 돼요</span></div>
          <div class="a">
            <button class="btn gold" type="button" data-pick="${s.spWait}">스페셜 만두 고르기</button>
            <a class="btn" href="${ctx}/record/meal">식단 기록하기</a>
          </div>
        </div>
          </c:when>
          <c:otherwise>
        <div class="dz-today ${s.todayStamp ? 'on' : 'e'}">
          <span class="me${s.todaySp > 0 ? ' sp' : ''}"><img src="${ctx}/img/${s.todaySp > 0 ? ('sp/s' += s.todaySp) : ('mandu/m' += s.avatar)}.png" alt="도장 만두"></span>
          <div class="t">
            <c:choose>
              <c:when test="${s.waiting}"><b><bt:date value="${s.start}" pattern="M월 d일"/>부터 30일 판이에요</b><span>${s.waitDays}일 뒤 그날 식단을 기록하면 첫 도장이 찍혀요</span></c:when>
              <c:when test="${s.todayStamp}"><b>오늘 출석 도장 찍혔어요 · ${s.count}번째</b><span><c:choose><c:when test="${s.todaySp > 0}">${s.todaySpName} 스페셜 만두를 붙였어요<button class="sp-sw" type="button" data-pick="${s.count}">바꾸기 ›</button></c:when><c:otherwise>${s.todayMeals} 기록 · 하루 한 번만 찍혀요</c:otherwise></c:choose></span></c:when>
              <c:otherwise><b>아직 오늘 도장이 없어요</b><span>오늘 기록하면 ${s.count + 1}번째 도장<c:if test="${(s.count + 1) % 10 == 0}"> · 스페셜 만두를 고를 수 있어요!</c:if></span></c:otherwise>
            </c:choose>
          </div>
          <div class="a">
            <button class="btn" type="button" id="pkOpen">찍을 만두 바꾸기</button>
            <c:if test="${!s.waiting}"><a class="btn${s.todayStamp ? '' : ' dark'}" href="${ctx}/record/meal">식단 기록하기</a></c:if>
          </div>
        </div>
          </c:otherwise>
        </c:choose>
        <p class="note mt8 dz-pc-hide"><c:choose><c:when test="${s.count >= 30}">30칸을 모두 채웠어요!</c:when><c:otherwise>다음 스페셜 만두까지 도장 ${10 - s.count % 10}개 · ${s.count - s.count % 10 + 10}번째 도장에 직접 골라 붙여요</c:otherwise></c:choose></p>
      </div>
      <aside>
        <section class="dz-rule-aside">
          <details class="rl-g"><summary><span class="me"><img src="${ctx}/img/char/gold-mandu.png" alt="골드 만두"></span><span class="t"><b>데일리 도장 규칙</b><span>1끼 = 도장 1개 · 10·20·30번째는 스페셜</span></span><span class="ch"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M6 9l6 6 6-6"/></svg></span></summary>
            <div class="say">
              <c:if test="${s.running}"><p class="ds-lock rl-lock">진행 중에는 시작일을 바꿀 수 없어요.<br><bt:date value="${s.end}" pattern="M월 d일 (E)"/>에 이번 판이 끝나면 새로 고를 수 있어요</p></c:if>
${rules}
            </div>
          </details>
        </section>
      </aside>
    </div>

    <%-- 찍을 만두 바꾸기 = 이 판의 도장 만두만 (프로필 만두는 그대로). 휴대폰은 아래에서 올라오는 창 --%>
    <div class="pk-dim" id="pkDim" hidden>
      <form class="pk" role="dialog" aria-label="찍을 만두 바꾸기" method="post" action="${ctx}/challenge/daily/avatar">
        <h3>찍을 만두 바꾸기</h3>
        <p>오늘 칸부터 이 만두로 찍혀요. 지난 칸은 그대로예요.<br><b>위 메뉴의 내 만두(프로필)는 바뀌지 않아요</b> · 프로필 만두는 내 정보에서 바꿔요</p>
        <div class="pk-g">
          <c:forEach var="k" begin="1" end="20">
            <label class="${k == s.avatar ? 'on' : ''}"><input type="radio" name="avatarNo" value="${k}" ${k == s.avatar ? 'checked' : ''}><img src="${ctx}/img/mandu/m${k}.png" alt="${k}번 만두"></label>
          </c:forEach>
        </div>
        <button class="btn dark" type="submit">이 만두로 찍을게요</button>
      </form>
    </div>
    <%-- 12/2 스페셜 만두 고르기 (10·20·30번째 도장). 이번 판에 붙인 만두는 흐리게 --%>
    <div class="pk-dim" id="spDim" hidden>
      <form class="pk spk" role="dialog" aria-modal="true" aria-labelledby="spH" method="post" action="${ctx}/challenge/daily/special" id="spForm">
        <input type="hidden" name="order" id="spOrder" value="${s.spWait}">
        <h3 id="spH"><span class="tag" id="spTag">${s.spWait}번째 도장</span>스페셜 만두 고르기</h3>
        <p>반짝이 만두 중 하나를 골라 이번 칸에 붙여요. 붙인 날 안에는 다시 바꿀 수 있고, 다음 날부터는 그대로예요.</p>
        <div class="pk-g" id="spG">
          <c:forEach var="k" begin="1" end="10">
            <c:set var="used" value="${k == s.sp10 || k == s.sp20 || k == s.sp30}"/>
            <label class="${used ? 'used' : ''}" data-nm="${k == 1 ? '딸기' : k == 2 ? '오렌지' : k == 3 ? '레몬' : k == 4 ? '멜론' : k == 5 ? '소다' : k == 6 ? '포도' : k == 7 ? '체리' : k == 8 ? '진주' : k == 9 ? '민트' : '라벤더'}"><input type="radio" name="sp" value="${k}" ${used ? 'disabled' : ''}><img src="${ctx}/img/sp/s${k}.png" alt="${k}번 스페셜 만두"></label>
          </c:forEach>
        </div>
        <div class="nm" id="spNm">만두를 골라 주세요</div>
        <div class="row"><button class="btn later" type="button" id="spLater">나중에 고를게요</button><button class="btn gold" type="submit" id="spGo" disabled>이 만두 붙이기</button></div>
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
      var po = document.getElementById('pkOpen');   // 스페셜 고를 차례 카드에는 이 버튼이 없음
      if (po) po.addEventListener('click', function () { dim.hidden = false; });
      dim.addEventListener('click', function (e) { if (e.target === dim) dim.hidden = true; });
      document.addEventListener('keydown', function (e) { if (e.key === 'Escape') dim.hidden = true; });
      dim.querySelectorAll('.pk-g input').forEach(function (r) {
        r.addEventListener('change', function () { dim.querySelectorAll('.pk-g label').forEach(function (l) { l.classList.toggle('on', l.contains(r)); }); });
      });
    })();
    (function () {   // 12/2 스페셜 만두 고르기 창 (금빛 ? 칸 · [스페셜 만두 고르기])
      var dim = document.getElementById('spDim'), go = document.getElementById('spGo'), nm = document.getElementById('spNm');
      document.addEventListener('click', function (e) {
        var p = e.target.closest('[data-pick]'); if (!p) return;
        document.getElementById('spOrder').value = p.dataset.pick;
        document.getElementById('spTag').textContent = p.dataset.pick + '번째 도장';
        dim.querySelectorAll('.pk-g input').forEach(function (r) { r.checked = false; });
        dim.querySelectorAll('.pk-g label').forEach(function (l) { l.classList.remove('on'); });
        nm.textContent = '만두를 골라 주세요'; go.disabled = true; dim.hidden = false;
      });
      dim.querySelectorAll('.pk-g input').forEach(function (r) {
        r.addEventListener('change', function () {
          dim.querySelectorAll('.pk-g label').forEach(function (l) { l.classList.toggle('on', l.contains(r)); });
          nm.innerHTML = '<b>' + r.closest('label').dataset.nm + '</b> 스페셜 만두'; go.disabled = false;
        });
      });
      document.getElementById('spLater').addEventListener('click', function () { dim.hidden = true; });
      dim.addEventListener('click', function (e) { if (e.target === dim) dim.hidden = true; });
      document.addEventListener('keydown', function (e) { if (e.key === 'Escape') dim.hidden = true; });
    })();
    </script>
  </c:otherwise>
  </c:choose>
</main>
</body>
</html>
