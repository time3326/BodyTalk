<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="${c.title}"/></head>
<body>
<%-- 챌린지 상세 · 값: c(ChallengeDto: phase 모집중/진행중/종료, days 날짜 칸, recent 최근 자동 인증, comments 한마디, 참여자 현황)
     commentErrors·commentText: 한마디가 금지어에 걸렸을 때 (저장 안 됨) --%>
<bt:gnb active="challenge"/>
<main class="wrap page t-page t-${c.verifyType}">
  <a class="back" href="${ctx}/challenge">‹ 챌린지 목록</a>
  <%-- 11/18 자동 인증 안내 배너: 참여 중 · 진행 중이고 오늘 인증됐을 때 --%>
  <c:if test="${c.joined and c.phase == 'RUNNING' and c.todayDone}">
  <div class="ok-banner" role="status"><span class="ic" aria-hidden="true">✓</span><div><b>오늘 ${c.verifyLabel} 기록으로 자동 인증됐어요</b><span class="num"><c:choose>
    <c:when test="${c.weekly}">이번 주 ${c.thisWeekCount} / ${c.requiredCount}회 · ${c.weekNeed > 0 ? '이번 주 ' += c.weekNeed += '회 더 필요해요' : '이번 주 기준을 채웠어요'}</c:when>
    <c:when test="${c.remainDays == 0}">${c.verifiedDays} / ${c.requiredCount}일 · 달성 기준을 채웠어요! 끝나는 날 다음 날 달성 카드가 열려요</c:when>
    <c:otherwise>${c.verifiedDays} / ${c.requiredCount}일 · 달성까지 ${c.remainDays}일 · 남은 기간 ${c.daysLeft}일</c:otherwise>
  </c:choose></span></div></div>
  </c:if>
  <div class="phead tight"><div>
    <span class="st ${c.badgeCss}">${c.badge}</span>
    <h1 style="margin-top:8px">${fn:escapeXml(c.title)}</h1>
    <c:choose>
      <c:when test="${c.recruit}"><p class="sub">모집 <bt:date value="${c.recruitStartDate}" pattern="M월 d일"/> ~ <bt:date value="${c.recruitEndDate}" pattern="M월 d일"/> · 진행 <bt:date value="${c.startDate}" pattern="M월 d일 (E)"/> ~ <bt:date value="${c.endDate}" pattern="M월 d일 (E)"/> · ${c.participants}명 신청</p></c:when>
      <c:otherwise><p class="sub"><bt:date value="${c.startDate}" pattern="M월 d일 (E)"/> ~ <bt:date value="${c.endDate}" pattern="M월 d일 (E)"/> · 참여 ${c.participants}명</p></c:otherwise>
    </c:choose>
  </div>
  <c:choose>
    <c:when test="${c.canJoin}"><div class="end"><form method="post" action="${ctx}/challenge/join"><input type="hidden" name="id" value="${c.id}"><button class="btn dark">참여하기</button></form></div></c:when>
    <c:when test="${c.phase == 'RUNNING' && !c.mine}"><div class="end"><span class="btn off">모집 마감</span></div></c:when>
    <c:when test="${c.myStatus == 'ACHIEVED'}"><div class="end"><a class="btn dark" href="${ctx}/challenge/card?id=${c.id}">달성 카드 보기</a></div></c:when>
  </c:choose>
  </div>
  <c:if test="${not empty error}"><p class="hint amber">${fn:escapeXml(error)}</p></c:if>

  <div class="grid-main">
    <div>
      <section class="box">
        <div class="spread"><h2>${c.phase == 'ENDED' ? '결과' : (c.mine ? '내 진행 상황' : '기간')}</h2><span class="small muted">오늘 <bt:date value="${today}" pattern="M월 d일 (E)"/></span></div>
        <ol class="period">
          <li class="${c.recruitCss}"><b>모집</b><span class="num"><bt:date value="${c.recruitStartDate}" pattern="M.d"/> ~ <bt:date value="${c.recruitEndDate}" pattern="M.d"/></span></li>
          <li class="${c.runCss}"><b>진행</b><span class="num"><bt:date value="${c.startDate}" pattern="M.d"/> ~ <bt:date value="${c.endDate}" pattern="M.d"/></span></li>
          <li class="${c.endCss}"><b>종료</b><span class="num"></span></li>
        </ol>
        <c:choose>
        <c:when test="${c.recruit && !c.mine}">
          <p class="hint green mt16"><b>지금은 모집 기간이에요.</b> <bt:date value="${c.recruitEndDate}" pattern="M월 d일"/>까지 참여 신청할 수 있어요. 시작하면 ${c.verifyLabel} 기록이 자동으로 인증돼요.</p>
        </c:when>
        <c:when test="${c.phase == 'RUNNING' && !c.mine}">
          <p class="hint amber mt16"><b>모집이 끝난 챌린지예요.</b> 이미 시작해서 지금은 참여할 수 없어요. 모집중인 챌린지를 둘러보세요.</p>
          <a class="link mt8" style="display:inline-block" href="${ctx}/challenge">모집중인 챌린지 보기 ›</a>
        </c:when>
        <c:when test="${!c.mine}">
          <p class="note mt16">끝난 챌린지예요.</p>
        </c:when>
        <c:when test="${c.recruit}">
          <p class="hint green mt16"><b>참여 신청이 완료됐어요.</b> <bt:date value="${c.startDate}" pattern="M월 d일 (E)"/>부터 ${c.verifyLabel} 기록이 자동으로 인증돼요. 시작 전까지는 신청을 취소할 수 있어요.</p>
        </c:when>
        <c:otherwise>
        <div class="prog mt16">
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
        <c:if test="${c.mine}">
        <div class="days num">
          <c:forEach var="d" items="${c.days}">
            <div class="day ${d.css}"><b>${d.date.dayOfMonth}</b><c:choose><c:when test="${d.today}">오늘</c:when><c:otherwise><bt:date value="${d.date}" pattern="E"/></c:otherwise></c:choose></div>
          </c:forEach>
        </div>
        <div class="leg"><span><i class="y"></i>기록 있음 (자동 인증)</span><span><i class="miss"></i>기록 없음</span><span><i class="now"></i>오늘</span></div>
        </c:if>
        <c:if test="${c.joined && c.phase == 'RUNNING' && !c.todayDone}">
          <div class="notice info mt24" style="margin-bottom:0"><p><b>오늘 ${c.verifyLabel} 기록이 아직 없어요.</b> 한 건만 저장해도 오늘 칸이 채워져요.</p><a class="btn sm dark" href="${ctx}${c.recordPath}">${c.verifyLabel} 기록하기</a></div>
        </c:if>
      </section>

      <section class="box">
        <h2>인증 방법</h2>
        <dl class="rule">
          <dt>인증 기준</dt><dd>그날 ${c.verifyLabel} 기록이 <b>한 건 이상</b> 저장되어 있으면 자동 인증</dd>
          <dt>따로 할 일</dt><dd>없어요. 기록만 하면 돼요.</dd>
          <dt>지난 날짜</dt><dd>날짜가 지난 뒤에 넣은 기록은 인증에 들어가지 않아요.</dd>
          <dt>달성</dt><dd>${c.ruleText} · 끝나는 날 다음 날 달성 카드가 열려요.</dd>
        </dl>
        <p class="foot">기록 습관을 만드는 챌린지라, 칼로리나 운동 강도는 따지지 않고 <b>기록했는지</b>만 봐요.</p>
      </section>

      <section class="box">
        <div class="spread"><div class="bw-head"><h2>한마디</h2><button type="button" class="bw-btn" id="bwBtn" aria-expanded="false" aria-controls="bwList">사용 못하는 단어 보기</button></div><span class="small muted">${c.commentCount}개</span></div>
        <p class="note">40자 안에서 응원만 남겨요. 금지어가 들어가면 저장되지 않아요.</p>
        <%-- 실제 검사 목록은 service/BannedWords.java. 단어를 늘리면 여기 보이는 글자도 같이 고치기 --%>
        <div class="bw" id="bwList">
          <dl><dt>욕설</dt><dd>씨*, 개**, 병* 등 비속어·욕설</dd><dt>연락처</dt><dd>전화번호(010-…), 카카오톡·오픈채팅 아이디</dd><dt>링크</dt><dd>http, www, .com 같은 주소</dd><dt>약 이름</dt><dd>마운자로, 위고비, 삭센다, 오젬픽, 젭바운드, 큐시미아</dd></dl>
          <p>욕설은 가려서 보여 줘요. 띄어쓰기나 기호를 넣어도 걸러져요.</p>
        </div>
        <c:if test="${c.mine}">
        <form class="cmt-form mt8" method="post" action="${ctx}/challenge/comment">
          <input type="hidden" name="id" value="${c.id}">
          <div class="field"><input name="content" placeholder="오늘의 한마디 (40자)" maxlength="40" value="${fn:escapeXml(commentText)}" required></div>
          <button class="btn dark">남기기</button>
        </form>
        <c:if test="${not empty commentErrors}">
          <p class="hint amber mt8"><b>이런 표현은 쓸 수 없어요.</b><c:forEach var="e" items="${commentErrors}"><br>${fn:escapeXml(e)}</c:forEach></p>
        </c:if>
        </c:if>
        <ul class="cmts">
          <c:forEach var="m" items="${c.comments}">
            <li><div class="who"><i class="nick-av"><img src="${ctx}/img/mandu/m${m.avatar}.png" alt=""></i><b>${fn:escapeXml(m.nickname)}</b><span>${m.ago}</span><span class="st done">${m.dayCount}일째</span></div>${fn:escapeXml(m.content)}</li>
          </c:forEach>
          <c:if test="${empty c.comments}"><li class="held">아직 한마디가 없어요.</li></c:if>
        </ul>
      </section>
    </div>

    <aside>
      <c:if test="${c.mine && !c.recruit}">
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
        <c:choose>
          <c:when test="${c.recruit}"><dl class="mus"><dt>신청</dt><dd>${c.participants}명</dd></dl></c:when>
          <c:otherwise><dl class="mus"><dt>참여</dt><dd>${c.participants}명</dd><dt>오늘 인증한 사람</dt><dd>${c.todayVerifiedPeople}명</dd><dt>평균 인증</dt><dd>${c.avgVerifiedDays}일</dd></dl></c:otherwise>
        </c:choose>
        <p class="foot">다른 참여자의 기록 내용이나 체성분은 보이지 않아요. 숫자만 모아서 보여 줘요.</p>
      </section>
      <section class="box">
        <h2>달성하면</h2>
        <p class="note" style="color:var(--ink-2)">기간 동안의 변화량만 담긴 달성 카드를 이미지로 저장할 수 있어요.</p>
        <c:if test="${c.myStatus == 'ACHIEVED'}"><a class="link mt8" style="display:inline-block" href="${ctx}/challenge/card?id=${c.id}">달성 카드 보기 ›</a></c:if>
      </section>
      <c:if test="${c.joined}">
        <form class="mt24" method="post" action="${ctx}/challenge/quit" onsubmit="return confirm('${c.recruit ? '참여 신청을 취소할까요?' : '챌린지를 그만둘까요?'}')">
          <input type="hidden" name="id" value="${c.id}"><button class="link gray link-btn">${c.recruit ? '참여 신청 취소하기' : '챌린지 그만두기'}</button>
        </form>
      </c:if>
    </aside>
  </div>
</main>
<script>
  // 한마디 '사용 못하는 단어 보기' 펼치기/닫기
  (function () {
    var b = document.getElementById('bwBtn'), p = document.getElementById('bwList');
    if (!b || !p) return;
    b.addEventListener('click', function () {
      var on = p.classList.toggle('on');
      b.classList.toggle('on', on);
      b.setAttribute('aria-expanded', on);
      b.textContent = on ? '닫기' : '사용 못하는 단어 보기';
    });
  })();
</script>
</body>
</html>
