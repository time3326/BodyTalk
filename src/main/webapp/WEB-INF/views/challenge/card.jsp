<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="달성 카드"/>
<script defer src="https://cdnjs.cloudflare.com/ajax/libs/html2canvas/1.4.1/html2canvas.min.js"></script>
<style>
  /* 11/24 달성 카드: 챌린지 종류별 완료 뱃지 그림(gb-diet·exercise·body) + 아래 변화량 3칸. 오른쪽 설명 칸은 뺌 */
  .gc-wrap{max-width:440px;margin:0 auto}
  .gcard{background:#fff;border:1px solid var(--line);border-radius:18px;padding:22px 24px 20px;text-align:center}
  .gcard .top{display:flex;align-items:center;justify-content:space-between;font-size:12.5px;color:var(--ink-3)}
  .gcard .top .lg{display:flex;align-items:center;gap:6px;color:var(--ink);font-weight:700;font-size:14px}
  .gcard .top .lg span{width:20px;height:20px;border-radius:6px;background:#0B7A5F;display:flex;align-items:center;justify-content:center}
  .gcard .gc-img{display:block;width:68%;max-width:280px;aspect-ratio:1;object-fit:contain;margin:10px auto 4px}
  .gcard h2{margin:4px 0 2px;font-size:21px;line-height:1.35;letter-spacing:-0.02em;word-break:keep-all}
  .gcard .per{font-size:13px;color:var(--ink-3)}
  .gcard .gc-chg{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:8px;margin-top:18px}
  .gcard .gc-chg div{background:var(--bg-2);border-radius:12px;padding:12px 6px 10px}
  .gcard .gc-chg span{display:block;font-size:12px;color:var(--ink-3)}
  .gcard .gc-chg b{display:block;font-size:22px;letter-spacing:-0.02em;margin-top:2px;font-variant-numeric:tabular-nums}
  .gcard .gc-chg small{display:block;font-size:11.5px;color:var(--ink-3);margin-top:1px}
  .gcard .gc-chg b.dn{color:#0B7A5F}.gcard .gc-chg b.up{color:#C2410C}.gcard .gc-chg b.mup{color:#0B7A5F}
  .gcard .gc-chg.only{grid-template-columns:1fr}
  .gcard .nick{margin-top:16px;padding-top:12px;border-top:1px dashed var(--line);font-size:12.5px;color:var(--ink-3)}
  @media (max-width:420px){.gcard{padding:18px 16px}.gcard .gc-chg b{font-size:19px}}
</style></head>
<body>
<%-- 달성 카드 · 값: card(ChallengeCardDto). 실제 체중 같은 값은 넣지 않고 변화량만.
     11/24 그림: card.badge (DIET→gb-diet, EXERCISE→gb-exercise, BODY→gb-body) --%>
<bt:gnb active="challenge"/>
<main class="wrap page">
  <a class="back" href="${ctx}/challenge">‹ 챌린지 목록</a>
  <div class="phead tight"><div><h1>챌린지를 달성했어요</h1><p class="sub">${fn:escapeXml(card.title)} · <bt:date value="${card.startDate}" pattern="M월 d일"/> ~ <bt:date value="${card.endDate}" pattern="M월 d일"/></p></div></div>

  <div class="gc-wrap">
    <div class="gcard" id="acard">
      <div class="top"><span class="lg"><span><svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="#fff" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3 12h4l3-7 4 14 3-7h4"/></svg></span>바디톡</span><span class="num"><bt:date value="${card.startDate}" pattern="yyyy.MM.dd"/> – <bt:date value="${card.endDate}" pattern="MM.dd"/></span></div>
      <img class="gc-img" src="${ctx}/img/gb-${card.badge}.png" alt="챌린지 완료 뱃지">
      <h2>${fn:escapeXml(card.title)}</h2>
      <div class="per">${card.totalDays}일 중 ${card.verifiedDays}일 기록</div>
      <c:choose>
      <c:when test="${card.hasChange}">
      <div class="gc-chg num">
        <div><span>체중</span><b class="${card.weightChange.signum() < 0 ? 'dn' : (card.weightChange.signum() > 0 ? 'up' : '')}">${card.weightText}</b><small>${card.weightChange.signum() < 0 ? '뺐어요' : (card.weightChange.signum() > 0 ? '늘었어요' : '그대로예요')}</small></div>
        <div><span>체지방량</span><b class="${card.fatChange.signum() < 0 ? 'dn' : (card.fatChange.signum() > 0 ? 'up' : '')}">${card.fatText}</b><small>${card.fatChange.signum() < 0 ? '빠졌어요' : (card.fatChange.signum() > 0 ? '늘었어요' : '그대로예요')}</small></div>
        <div><span>골격근량</span><b class="${card.muscleUp ? 'mup' : (card.muscleChange.signum() < 0 ? 'up' : '')}">${card.muscleText}</b><small>${card.muscleUp ? '늘었어요' : (card.muscleChange.signum() < 0 ? '빠졌어요' : '그대로예요')}</small></div>
      </div>
      </c:when>
      <c:otherwise>
      <div class="gc-chg only num"><div><span>기록한 날</span><b>${card.verifiedDays}일</b><small>기간 안 체성분 기록이 없어 변화량 대신 보여 줘요</small></div></div>
      </c:otherwise>
      </c:choose>
      <div class="nick" id="nick">${fn:escapeXml(card.nickname)} 님의 기록</div>
    </div>
    <div class="row mt16"><button type="button" class="btn dark" id="saveImg" style="flex:1;height:46px">이미지로 저장</button></div>
    <a class="btn mt8" href="${ctx}/settings" style="display:flex;justify-content:center;align-items:center;height:42px">내 정보에서 뱃지 모아 보기 ›</a>
    <label class="check mt16"><input type="checkbox" id="nickT" checked> 카드에 닉네임 넣기</label>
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
