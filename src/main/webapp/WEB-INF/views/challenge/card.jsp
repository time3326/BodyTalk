<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="달성 카드"/>
<script defer src="https://cdnjs.cloudflare.com/ajax/libs/html2canvas/1.4.1/html2canvas.min.js"></script></head>
<body>
<%-- 달성 카드 · 값: card(ChallengeCardDto). 실제 체중 같은 값은 넣지 않고 변화량만 --%>
<bt:gnb active="challenge"/>
<main class="wrap page">
  <a class="back" href="${ctx}/challenge">‹ 챌린지 목록</a>
  <div class="phead tight"><div><h1>챌린지를 달성했어요</h1><p class="sub">${fn:escapeXml(card.title)} · <bt:date value="${card.startDate}" pattern="M월 d일"/> ~ <bt:date value="${card.endDate}" pattern="M월 d일"/></p></div></div>

  <div class="card-wrap">
    <div>
      <div class="acard" id="acard">
        <div class="top"><span class="lg"><span><svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="#fff" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3 12h4l3-7 4 14 3-7h4"/></svg></span>바디톡</span><span class="num"><bt:date value="${card.startDate}" pattern="yyyy.MM.dd"/> – <bt:date value="${card.endDate}" pattern="MM.dd"/></span></div>
        <span class="badge">CHALLENGE CLEAR</span>
        <h2>${fn:escapeXml(card.title)}<br>달성</h2>
        <div class="per">${card.totalDays}일 중 ${card.verifiedDays}일 기록</div>
        <div class="streak" style="grid-template-columns:repeat(${card.streakCols},1fr)"><c:forEach var="s" items="${card.streak}"><i class="${s ? '' : 'x'}"></i></c:forEach></div>
        <div class="streak-l">하루하루 기록한 날</div>
        <c:choose>
        <c:when test="${card.hasChange}">
        <div class="chg num">
          <div><span>체중</span><b>${card.weightText}</b></div>
          <div><span>체지방량</span><b>${card.fatText}</b></div>
          <div><span>골격근량</span><b class="${card.muscleUp ? 'up' : ''}">${card.muscleText}</b></div>
        </div>
        </c:when>
        <c:otherwise>
        <div class="chg only num"><div><span>기록한 날</span><b>${card.verifiedDays}일</b></div></div>
        </c:otherwise>
        </c:choose>
        <div class="nick" id="nick">${fn:escapeXml(card.nickname)} 님의 기록</div>
      </div>
      <div class="row mt16"><button type="button" class="btn dark" id="saveImg" style="flex:1;height:46px">이미지로 저장</button></div>
      <label class="check mt16"><input type="checkbox" id="nickT" checked> 카드에 닉네임 넣기</label>
    </div>

    <div class="side-note">
      <section class="box">
        <h3>카드에 들어가는 것 / 안 들어가는 것</h3>
        <div class="inout mt8">
          <div><b>들어가요</b><ul><li>챌린지 이름, 기간</li><li>기록한 날 수</li><li>체중·체지방·골격근 <b>변화량</b></li><li>닉네임 (끌 수 있음)</li></ul></div>
          <div class="no"><b>안 들어가요</b><ul><li>지금 체중, 체지방률 같은 실제 값</li><li>키, 나이, 성별</li><li>식단 내용, 사진</li><li>아이디</li></ul></div>
        </div>
      </section>
      <section class="box">
        <h3>변화량은 이렇게 계산해요</h3>
        <p class="note" style="color:var(--ink-2)">챌린지 시작일(또는 그 전) 마지막 측정값과, 기간 안(종료 후 7일까지) 마지막 측정값의 차이예요. 둘 중 하나가 없으면 변화량 대신 "기록한 날 수"만 크게 보여 줘요.</p>
        <c:if test="${card.hasChange}"><div class="hint mt16"><bt:date value="${card.beforeDate}" pattern="M/d"/> 측정 → <bt:date value="${card.afterDate}" pattern="M/d"/> 측정 · 체성분 기록 2건으로 계산됨</div></c:if>
      </section>
    </div>
  </div>
</main>
<script>
document.getElementById('nickT').addEventListener('change', function (e) {
  document.getElementById('nick').style.visibility = e.target.checked ? 'visible' : 'hidden';
});
document.getElementById('saveImg').addEventListener('click', async function () {
  if (!window.html2canvas) { showToast('이미지 저장 기능을 불러오지 못했어요'); return; }
  const c = await html2canvas(document.getElementById('acard'), { scale: 2, backgroundColor: null });
  const a = document.createElement('a'); a.download = 'bodytalk-challenge.png'; a.href = c.toDataURL('image/png'); a.click();
  showToast('카드 이미지를 저장했어요');
});
</script>
</body>
</html>
