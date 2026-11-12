<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="챌린지"/></head>
<body>
<%-- 챌린지 목록 · 값: daily(데일리 기록 챌린지, 맨 앞 카드), joined(참여 중), open(참여할 수 있는 챌린지), done(완료한 챌린지) --%>
<bt:gnb active="challenge"/>
<main class="wrap page">
  <div class="phead"><div><h1>챌린지</h1><p class="sub">데일리는 하루 한 번 직접 인증하고, 운영자 챌린지는 평소처럼 기록만 하면 자동으로 인증돼요.</p></div></div>

  <div class="sec-h"><h2>참여 중</h2></div>

  <%-- 데일리 기록 챌린지: 상시, 참여하기 없음 → 참여 중 맨 위에 항상 --%>
  <div class="daily">
    <div>
      <span class="src">매일 · 기간 없음</span><span class="new-flag">NEW</span>
      <h3><a href="${ctx}/challenge/daily">데일리 기록 챌린지</a></h3>
      <p>식단·운동·체성분 중 하나만 기록해도 돼요. 하루 한 번 인증하면 오늘의 인증 카드를 받아요.</p>
    </div>
    <div class="streak-box">
      <div class="streak-n"><b class="num">${daily.streak}일</b><span>연속 인증 중</span></div>
      <div class="wk num">
        <c:forEach var="w" items="${daily.week}">
          <div><i class="${w.checked ? (w.today ? 'y now' : 'y') : (w.today ? 'now' : '')}"><c:choose><c:when test="${w.checked}">✓</c:when><c:when test="${w.today}">${w.date.dayOfMonth}</c:when><c:otherwise>&nbsp;</c:otherwise></c:choose></i><c:choose><c:when test="${w.today}">오늘</c:when><c:otherwise><bt:date value="${w.date}" pattern="E"/></c:otherwise></c:choose></div>
        </c:forEach>
      </div>
    </div>
    <div class="act">
      <c:choose>
        <c:when test="${daily.checkedToday}"><a class="btn" href="${ctx}/challenge/daily">오늘 인증 완료 ✓</a></c:when>
        <c:when test="${daily.canCheck}"><form method="post" action="${ctx}/challenge/daily/check"><button class="btn dark">오늘 인증하기</button></form></c:when>
        <c:otherwise><a class="btn" href="${ctx}/challenge/daily">오늘 기록하러 가기</a></c:otherwise>
      </c:choose>
      <small>${daily.todaySummary}</small>
    </div>
  </div>

  <c:if test="${not empty joined}">
  <div class="stack">
  <c:forEach var="c" items="${joined}">
    <a class="joined" href="${ctx}/challenge/detail?id=${c.id}">
      <div>
        <span class="st done">${c.badge}</span>
        <h3>${fn:escapeXml(c.title)}</h3>
        <div class="meta"><bt:date value="${c.startDate}" pattern="M월 d일"/> ~ <bt:date value="${c.endDate}" pattern="M월 d일"/> · ${c.verifyLabel} 기록으로 자동 인증</div>
      </div>
      <c:if test="${c.phase == 'RUNNING' && !c.todayDone}"><span class="btn dark">오늘 ${c.verifyLabel} 기록하기</span></c:if>
      <div class="prog">
        <div class="row-n">
          <span><b>${c.progressNow}</b> / ${c.progressMax}${c.progressUnit}</span>
          <span>달성 기준 ${c.ruleText} · <c:choose><c:when test="${c.todayDone}">오늘 인증 완료</c:when><c:when test="${c.phase == 'READY'}">아직 시작 전</c:when><c:otherwise>오늘 아직 기록 없음</c:otherwise></c:choose></span>
        </div>
        <div class="bar"><i style="width:${c.progressPct}%"></i><span class="goal" style="left:${c.goalPct}%"></span></div>
      </div>
    </a>
  </c:forEach>
  </div>
  </c:if>

  <div class="sec-h" style="margin-top:44px"><h2>참여할 수 있는 챌린지 <span class="muted" style="font-weight:400">· 운영자 개설 ${open.size()}개</span></h2></div>

  <c:choose>
  <c:when test="${not empty open}">
  <div class="ccards">
  <c:forEach var="c" items="${open}">
    <div class="ccard">
      <span class="src ${c.srcCss}">${c.verifyLabel} 기록으로 인증</span>
      <h3><a href="${ctx}/challenge/detail?id=${c.id}">${fn:escapeXml(c.title)}</a></h3>
      <p>${fn:escapeXml(c.description)}</p>
      <dl><dt>기간</dt><dd class="num"><bt:date value="${c.startDate}" pattern="M.d"/> ~ <bt:date value="${c.endDate}" pattern="M.d"/> (${c.totalDays}일)</dd><dt>달성 기준</dt><dd>${c.ruleText}</dd></dl>
      <div class="end">
        <span><c:if test="${c.phase == 'READY'}"><bt:date value="${c.startDate}" pattern="M월 d일"/> 시작 · ${c.participants}명 신청</c:if><c:if test="${c.phase != 'READY'}">참여 ${c.participants}명</c:if></span>
        <c:choose>
          <c:when test="${c.joined}"><span class="st done">참여 중</span></c:when>
          <c:otherwise><form method="post" action="${ctx}/challenge/join"><input type="hidden" name="id" value="${c.id}"><button class="btn sm dark">참여하기</button></form></c:otherwise>
        </c:choose>
      </div>
    </div>
  </c:forEach>
  </div>
  </c:when>
  <c:otherwise><p class="first-empty">지금 열린 챌린지가 없어요.</p></c:otherwise>
  </c:choose>

  <c:if test="${not empty done}">
  <div class="sec-h" style="margin-top:44px"><h2>완료한 챌린지</h2></div>
  <ul class="list done-list">
  <c:forEach var="c" items="${done}">
    <li>
      <span class="medal ${c.myStatus == 'ACHIEVED' ? '' : 'x'}">${c.myStatus == 'ACHIEVED' ? '✓' : '–'}</span>
      <div class="grow">${fn:escapeXml(c.title)}<span class="sub"><bt:date value="${c.startDate}" pattern="M월 d일"/> ~ <bt:date value="${c.endDate}" pattern="M월 d일"/> · ${c.progressNow} / ${c.progressMax}${c.progressUnit} · ${c.myStatus == 'ACHIEVED' ? '달성' : '미달성'}</span></div>
      <c:if test="${c.myStatus == 'ACHIEVED'}"><a class="link" href="${ctx}/challenge/card?id=${c.id}">달성 카드 보기 ›</a></c:if>
    </li>
  </c:forEach>
  </ul>
  </c:if>
</main>
</body>
</html>
