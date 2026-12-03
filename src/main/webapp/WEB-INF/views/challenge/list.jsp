<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="챌린지"/></head>
<body>
<%-- 챌린지 목록 · 값: daily(데일리 기록 챌린지, 맨 앞 카드), joined(참여 중·신청함), open(둘러보기: 모집중 먼저, 진행중 / 모집 전은 안 보임), recruitCount·runningCount, done(완료한 챌린지) --%>
<bt:gnb active="challenge"/>
<main class="wrap page cl-page">
  <div class="phead"><div><h1>챌린지</h1></div></div>

  <%-- 11/24 축하 띠: 끝난 날부터 7일 동안, 가장 최근에 달성한 챌린지 1개. [닫기]는 이 브라우저에서만 숨김 --%>
  <c:if test="${not empty hero}">
  <style>
    .cl-hero{position:relative;display:flex;align-items:center;gap:22px;margin:0 0 28px;padding:18px 24px;border:1px solid #CFE7DC;border-radius:16px;background:linear-gradient(100deg,#EAF7F0,#F6FBF8 60%,#FFF8EC)}
    .cl-hero img{flex:none;width:112px;height:112px;object-fit:contain;background:#fff;border-radius:14px}
    .cl-hero .k{font-size:12px;font-weight:700;color:#0B7A5F;letter-spacing:.02em}
    .cl-hero h2{margin:2px 0 4px;font-size:20px;letter-spacing:-0.02em;word-break:keep-all}
    .cl-hero p{margin:0;font-size:13.5px;color:var(--ink-3)}
    .cl-hero .btns{display:flex;gap:8px;margin-top:12px}
    .cl-hero .x{position:absolute;right:16px;top:12px;font-size:12.5px;color:var(--ink-3);background:none;border:0;cursor:pointer}
    @media (max-width:560px){.cl-hero{flex-direction:column;align-items:flex-start;gap:10px;padding:16px}.cl-hero img{width:88px;height:88px}.cl-hero h2{font-size:18px;padding-right:56px}}
  </style>
  <section class="cl-hero" id="clHero" data-id="${hero.id}">
    <button class="x" type="button" id="clHeroX">닫기 ✕</button>
    <img src="${ctx}/img/gb-${hero.badge}.png" alt="챌린지 완료 뱃지">
    <div>
      <div class="k">CHALLENGE CLEAR</div>
      <h2>${fn:escapeXml(hero.title)}를 달성했어요!</h2>
      <p><bt:date value="${hero.startDate}" pattern="M월 d일"/> ~ <bt:date value="${hero.endDate}" pattern="M월 d일"/> · ${hero.totalDays}일 중 ${hero.verifiedDays}일 기록<c:if test="${hero.hasChange}"> · 체중 ${hero.weightText}</c:if></p>
      <div class="btns"><a class="btn dark sm" href="${ctx}/challenge/card?id=${hero.id}">달성 카드 보기</a></div>
    </div>
  </section>
  <script>
  (function () {
    var box = document.getElementById('clHero'), key = 'clHeroClosed-' + box.dataset.id;
    try { if (localStorage.getItem(key)) { box.remove(); return; } } catch (e) {}
    document.getElementById('clHeroX').addEventListener('click', function () {
      try { localStorage.setItem(key, '1'); } catch (e) {}
      box.remove();
    });
  })();
  </script>
  </c:if>

  <div class="sec-h"><h2>참여 중</h2></div>

  <%-- 12/2 데일리 도장판: 상시, 참여하기 없음 → 참여 중 맨 위에 항상. 카드를 누르면 도장판(시작 전이면 시작일 고르기) --%>
  <div class="daily dd" onclick="if(!event.target.closest('a'))location.href='${ctx}/challenge/daily'">
    <div>
      <span class="src">내가 고른 날부터 30일</span><span class="new-flag">NEW</span>
      <h3><a href="${ctx}/challenge/daily">데일리 도장판</a></h3>
      <p>시작일로부터 30일 동안 도장을 모아보세요.<br>하루 한 끼만 기록해도 도장을 찍어드려요.<br>10일, 20일, 30일마다 특별 배지를 드려요.</p>
    </div>
    <div class="dd-mid${stamp.pick ? ' empty' : ''}">
      <div class="dd-box">
        <c:choose>
          <c:when test="${stamp.pick}"></c:when>
          <c:when test="${stamp.waiting}"><div class="dd-n pre"><b class="num">${stamp.waitDays}일 뒤</b><span><bt:date value="${stamp.start}" pattern="M.d"/> 시작 · 30일</span></div></c:when>
          <c:otherwise>
            <div class="dd-n"><b class="num">${stamp.count}개</b><span>/ 30칸 · ${stamp.dayNo}일째</span></div>
            <div class="dd-wk num">
              <c:forEach var="w" items="${stamp.week}">
                <div><i class="${w.on ? 'on' : ''}${w.special > 0 ? ' sp' : ''}${w.today ? ' now' : ''}"<c:if test="${w.on}"> style="background-image:url('${ctx}/img/${w.special > 0 ? ('sp/s' += w.special) : ('mandu/m' += w.avatar)}.png')"</c:if>></i><c:choose><c:when test="${w.today}">오늘</c:when><c:otherwise><bt:date value="${w.date}" pattern="E"/></c:otherwise></c:choose></div>
              </c:forEach>
            </div>
          </c:otherwise>
        </c:choose>
      </div>
      <c:if test="${stamp.running}">
        <div class="dd-bar"><i style="width:${stamp.pct}%"></i><em class="${stamp.b10 ? 'got' : ''}" style="left:33.3%"></em><em class="${stamp.b20 ? 'got' : ''}" style="left:66.6%"></em><em class="${stamp.b30 ? 'got' : ''}" style="left:100%"></em></div>
      </c:if>
    </div>
    <div class="act${stamp.pick ? ' dd-pre' : ''}">
      <c:choose>
        <%-- 12/03 시작 전: 웹에서도 버튼 바로 위에, 버튼 아래 안내 글 삭제 --%><c:when test="${stamp.pick}"><div class="dd-n pre"><b class="num">시작 전</b><span><c:choose><c:when test="${stamp.lastStart != null}">지난 판 <bt:date value="${stamp.lastStart}" pattern="M.d"/> ~ <bt:date value="${stamp.lastEnd}" pattern="M.d"/> · 도장 ${stamp.lastCount}개</c:when><c:otherwise>날짜를 누르면 바로 30일 판 시작</c:otherwise></c:choose></span></div><a class="btn dark" href="${ctx}/challenge/daily">시작할 날 고르기</a></c:when>
        <c:when test="${stamp.waiting}"><a class="btn" href="${ctx}/challenge/daily">도장판 보기</a><small><bt:date value="${stamp.start}" pattern="M월 d일"/>부터 도장을 모아요</small></c:when>
        <c:when test="${stamp.todayStamp}"><a class="btn" href="${ctx}/challenge/daily">오늘 도장 ✓ · 도장판 보기</a><small>${stamp.todayMeals} 기록 · ${stamp.nextBadge}</small></c:when>
        <c:otherwise><a class="btn dark" href="${ctx}/record/meal">식단 기록하고 도장 받기</a><small>${stamp.nextBadge}</small></c:otherwise>
      </c:choose>
    </div>
  </div>

  <c:if test="${not empty joined}">
  <div class="stack">
  <c:forEach var="c" items="${joined}">
    <a class="joined t-${c.verifyType}" href="${ctx}/challenge/detail?id=${c.id}">
      <div>
        <span class="st ${c.badgeCss}">${c.badge}</span>
        <h3>${fn:escapeXml(c.title)}</h3>
        <div class="meta"><bt:date value="${c.startDate}" pattern="M월 d일"/> ~ <bt:date value="${c.endDate}" pattern="M월 d일"/> · ${c.verifyLabel} 기록으로 자동 인증</div>
      </div>
      <c:if test="${c.phase == 'RUNNING' && !c.todayDone}"><span class="btn dark">오늘 ${c.verifyLabel} 기록하기</span></c:if>
      <c:if test="${c.recruit}"><span class="st done" style="align-self:center">참여 신청 완료</span></c:if>
      <div class="prog">
        <div class="row-n">
          <span><b>${c.progressNow}</b> / ${c.progressMax}${c.progressUnit}</span>
          <span>달성 기준 ${c.ruleText} · <c:choose><c:when test="${c.todayDone}">오늘 인증 완료</c:when><c:when test="${c.recruit}"><bt:date value="${c.startDate}" pattern="M월 d일"/>에 시작해요</c:when><c:otherwise>오늘 아직 기록 없음</c:otherwise></c:choose></span>
        </div>
        <div class="bar"><i style="width:${c.progressPct}%"></i><span class="goal" style="left:${c.goalPct}%"></span></div>
      </div>
    </a>
  </c:forEach>
  </div>
  </c:if>

  <div class="sec-h" style="margin-top:44px"><h2>챌린지 둘러보기<span class="cl-cnt"><span class="rc"><i></i>모집중 <b>${recruitCount}</b></span><span class="rn"><i></i>진행중 <b>${runningCount}</b></span></span></h2></div>

  <c:choose>
  <c:when test="${not empty open}">
  <div class="ccards">
  <c:forEach var="c" items="${open}">
    <div class="ccard t-${c.verifyType}">
      <div class="ty-head"><span class="src ${c.srcCss}">${c.verifyLabel} 기록으로 인증</span><span class="ty-ic" aria-hidden="true"><c:choose><c:when test="${c.verifyType == 'EXERCISE'}"><svg viewBox="0 0 24 24"><path d="M6.5 6.5v11M3.5 9v6M17.5 6.5v11M20.5 9v6M6.5 12h11"/></svg></c:when><c:when test="${c.verifyType == 'BODY'}"><svg viewBox="0 0 24 24"><rect x="3" y="4" width="18" height="16" rx="4"/><path d="M8.5 10a4.5 4.5 0 0 1 7 0"/><path d="M12 10.5l1.5-2"/></svg></c:when><c:otherwise><svg viewBox="0 0 24 24"><path d="M7 3v8M5 3v5a2 2 0 0 0 4 0V3M7 11v10"/><path d="M17 21V3c-2 1-3 4-3 7 0 2 1 3 3 3"/></svg></c:otherwise></c:choose></span></div>
      <h3><a href="${ctx}/challenge/detail?id=${c.id}">${fn:escapeXml(c.title)}</a></h3>
      <p>${fn:escapeXml(c.description)}</p>
      <dl><dt>모집</dt><dd class="num"><bt:date value="${c.recruitStartDate}" pattern="M.d"/> ~ <bt:date value="${c.recruitEndDate}" pattern="M.d"/></dd><dt>진행</dt><dd class="num"><bt:date value="${c.startDate}" pattern="M.d"/> ~ <bt:date value="${c.endDate}" pattern="M.d"/> (${c.totalDays}일)</dd><dt>달성 기준</dt><dd>${c.ruleText}</dd></dl>
      <div class="end">
        <span><span class="st ${c.recruit ? 'recruit' : ''}">${c.phaseLabel}</span><c:choose><c:when test="${c.recruit}"> <c:choose><c:when test="${c.recruitDaysLeft == 0}">오늘 마감</c:when><c:otherwise>마감 D-${c.recruitDaysLeft}</c:otherwise></c:choose> · ${c.participants}명 신청</c:when><c:otherwise> 참여 ${c.participants}명</c:otherwise></c:choose></span>
        <c:choose>
          <c:when test="${c.mine}"><span class="st done">${c.recruit ? '참여 신청함' : '참여 중'}</span></c:when>
          <c:when test="${c.canJoin}"><form method="post" action="${ctx}/challenge/join"><input type="hidden" name="id" value="${c.id}"><button class="btn sm dark">참여하기</button></form></c:when>
          <c:otherwise><span class="btn sm off">모집 마감</span></c:otherwise>
        </c:choose>
      </div>
    </div>
  </c:forEach>
  </div>
  </c:when>
  <c:otherwise><p class="first-empty">지금 모집중이거나 진행중인 챌린지가 없어요.</p></c:otherwise>
  </c:choose>

  <c:if test="${not empty done}">
  <div class="sec-h" style="margin-top:44px"><h2>완료한 챌린지</h2></div>
  <ul class="list done-list">
  <c:forEach var="c" items="${done}">
    <li class="t-${c.verifyType}">
      <span class="medal ${c.myStatus == 'ACHIEVED' ? '' : 'x'}">${c.myStatus == 'ACHIEVED' ? '✓' : '–'}</span>
      <div class="grow">${fn:escapeXml(c.title)}<span class="sub"><bt:date value="${c.startDate}" pattern="M월 d일"/> ~ <bt:date value="${c.endDate}" pattern="M월 d일"/> · ${c.progressNow} / ${c.progressMax}${c.progressUnit} · ${c.myStatus == 'ACHIEVED' ? '달성' : (c.myStatus == 'CLOSED' ? '운영 종료' : '미달성')}</span></div>
      <c:if test="${c.myStatus == 'ACHIEVED'}"><a class="link" href="${ctx}/challenge/card?id=${c.id}">달성 카드 보기 ›</a></c:if>
    </li>
  </c:forEach>
  </ul>
  </c:if>
</main>
</body>
</html>
