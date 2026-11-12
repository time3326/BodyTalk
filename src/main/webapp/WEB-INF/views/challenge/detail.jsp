<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="${c.title}"/></head>
<body>
<%-- 챌린지 상세 · 값: c(ChallengeDto: days 날짜 칸, recent 최근 자동 인증, comments 한마디, 참여자 현황) --%>
<bt:gnb active="challenge"/>
<main class="wrap page">
  <a class="back" href="${ctx}/challenge">‹ 챌린지 목록</a>
  <div class="phead tight"><div>
    <span class="st done">${c.badge}</span>
    <h1 style="margin-top:8px">${fn:escapeXml(c.title)}</h1>
    <p class="sub"><bt:date value="${c.startDate}" pattern="M월 d일 (E)"/> ~ <bt:date value="${c.endDate}" pattern="M월 d일 (E)"/> · 참여 ${c.participants}명</p>
  </div>
  <c:if test="${(c.myStatus == null || c.myStatus == 'QUIT') && c.phase != 'ENDED'}">
    <div class="end"><form method="post" action="${ctx}/challenge/join"><input type="hidden" name="id" value="${c.id}"><button class="btn dark">참여하기</button></form></div>
  </c:if>
  </div>
  <c:if test="${not empty error}"><p class="hint amber">${fn:escapeXml(error)}</p></c:if>

  <div class="grid-main">
    <div>
      <section class="box">
        <div class="spread"><h2>내 진행 상황</h2><span class="small muted">오늘 <bt:date value="${today}" pattern="M월 d일 (E)"/></span></div>
        <c:choose>
        <c:when test="${c.myStatus == null || c.myStatus == 'QUIT'}">
          <p class="note">참여하면 이 기간의 ${c.verifyLabel} 기록이 자동으로 인증돼요.</p>
        </c:when>
        <c:otherwise>
        <div class="prog">
          <div class="row-n">
            <span><b>${c.progressNow}</b> / ${c.progressMax}${c.progressUnit}</span>
            <c:choose>
              <c:when test="${c.weekly}"><span>이번 주 <b style="font-size:15px">${c.thisWeekCount} / ${c.requiredCount}회</b></span></c:when>
              <c:when test="${c.remainDays > 0}"><span>달성까지 <b style="font-size:15px">${c.remainDays}일</b> 더</span></c:when>
              <c:otherwise><span>달성 기준을 채웠어요</span></c:otherwise>
            </c:choose>
          </div>
          <div class="bar"><i style="width:${c.progressPct}%"></i><span class="goal" style="left:${c.goalPct}%"></span></div>
        </div>
        </c:otherwise>
        </c:choose>
        <div class="days num">
          <c:forEach var="d" items="${c.days}">
            <div class="day ${d.css}"><b>${d.date.dayOfMonth}</b><c:choose><c:when test="${d.today}">오늘</c:when><c:otherwise><bt:date value="${d.date}" pattern="E"/></c:otherwise></c:choose></div>
          </c:forEach>
        </div>
        <div class="leg"><span><i class="y"></i>기록 있음 (자동 인증)</span><span><i class="miss"></i>기록 없음</span><span><i class="now"></i>오늘</span></div>
        <c:if test="${c.joined && c.phase == 'RUNNING' && !c.todayDone}">
          <div class="notice info mt24" style="margin-bottom:0"><p><b>오늘 ${c.verifyLabel} 기록이 아직 없어요.</b> 한 건만 저장해도 오늘 칸이 채워져요.</p><a class="btn sm dark" href="${ctx}${c.recordPath}">${c.verifyLabel} 기록하기</a></div>
        </c:if>
      </section>

      <section class="box">
        <h2>인증 방법</h2>
        <dl class="rule">
          <dt>인증 기준</dt><dd>그날 ${c.verifyLabel} 기록이 <b>한 건 이상</b> 저장되어 있으면 자동 인증</dd>
          <dt>따로 할 일</dt><dd>없어요. 인증 사진이나 버튼을 누를 필요가 없어요.</dd>
          <dt>지난 날짜</dt><dd>날짜가 지난 뒤에 넣은 기록은 인증에 들어가지 않아요.</dd>
          <dt>달성</dt><dd>${c.ruleText} · 끝나는 날 다음 날 달성 카드가 열려요.</dd>
        </dl>
      </section>

      <section class="box">
        <div class="spread"><h2>한마디</h2><span class="small muted">${c.commentCount}개</span></div>
        <p class="note">40자 안에서 응원만 남겨요.</p>
        <c:if test="${c.myStatus != null && c.myStatus != 'QUIT'}">
        <form class="cmt-form mt8" method="post" action="${ctx}/challenge/comment">
          <input type="hidden" name="id" value="${c.id}">
          <div class="field"><input name="content" placeholder="오늘의 한마디 (40자)" maxlength="40" required></div>
          <button class="btn dark">남기기</button>
        </form>
        </c:if>
        <ul class="cmts">
          <c:forEach var="m" items="${c.comments}">
            <c:choose>
              <c:when test="${m.hidden}"><li class="held">AI 검토로 숨겨진 한마디예요.</li></c:when>
              <c:otherwise><li><div class="who"><b>${fn:escapeXml(m.nickname)}</b><span>${m.ago}</span><span class="st done">${m.dayCount}일째</span></div>${fn:escapeXml(m.content)}</li></c:otherwise>
            </c:choose>
          </c:forEach>
          <c:if test="${empty c.comments}"><li class="held">아직 한마디가 없어요.</li></c:if>
        </ul>
      </section>
    </div>

    <aside>
      <c:if test="${c.myStatus != null && c.myStatus != 'QUIT'}">
      <section class="box">
        <h2>최근 자동 인증</h2>
        <ul class="autolog num">
          <c:forEach var="d" items="${c.recent}">
            <li><time><bt:date value="${d.date}" pattern="M/d E"/></time>
              <c:choose>
                <c:when test="${d.verified}"><span class="grow">${c.verifyLabel} 저장 · <span class="tick">인증됨</span></span></c:when>
                <c:when test="${d.today}"><span class="grow muted">아직 기록 없음</span></c:when>
                <c:otherwise><span class="grow muted">기록 없음</span></c:otherwise>
              </c:choose></li>
          </c:forEach>
          <c:if test="${empty c.recent}"><li><span class="grow muted">시작 전이에요</span></li></c:if>
        </ul>
      </section>
      </c:if>
      <section class="box">
        <h2>참여자 현황</h2>
        <dl class="mus"><dt>참여</dt><dd>${c.participants}명</dd><dt>오늘 인증한 사람</dt><dd>${c.todayVerifiedPeople}명</dd><dt>평균 인증</dt><dd>${c.avgVerifiedDays}일</dd></dl>
        <p class="foot">다른 참여자의 기록 내용이나 체성분은 보이지 않아요. 숫자만 모아서 보여 줘요.</p>
      </section>
      <section class="box">
        <h2>달성하면</h2>
        <p class="note" style="color:var(--ink-2)">기간 동안의 변화량만 담긴 달성 카드를 이미지로 저장할 수 있어요.</p>
        <c:if test="${c.myStatus == 'ACHIEVED'}"><a class="link mt8" style="display:inline-block" href="${ctx}/challenge/card?id=${c.id}">달성 카드 보기 ›</a></c:if>
      </section>
      <c:if test="${c.joined}">
        <form class="mt24" method="post" action="${ctx}/challenge/quit" onsubmit="return confirm('챌린지를 그만둘까요?')">
          <input type="hidden" name="id" value="${c.id}"><button class="link gray link-btn">챌린지 그만두기</button>
        </form>
      </c:if>
    </aside>
  </div>
</main>
</body>
</html>
