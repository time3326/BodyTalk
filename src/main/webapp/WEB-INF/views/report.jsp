<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="목표 리포트"/></head>
<body>
<%-- S-13 목표 리포트 (report_goal_01) · 값: goal (member_goal), history (body_composition), bodyBars(11/24 체성분 변화 막대). 차트는 Chart.js --%>
<bt:gnb active="report"/>
<main class="wrap page">
  <div class="phead"><div><h1>목표 리포트</h1>
    <c:if test="${goal != null}"><p class="sub num">${fn:escapeXml(goal.goalType)} · <bt:date value="${goal.startDate}" pattern="M/d"/> ~ <c:choose><c:when test="${goal.targetDate != null}"><bt:date value="${goal.targetDate}" pattern="M/d"/> · ${goal.totalWeeks()}주 중 ${goal.currentWeek()}주차</c:when><c:otherwise>목표 체지방률 ${goal.targetText()}</c:otherwise></c:choose></p></c:if></div>
    <%-- 11/30 휴대폰만: [비만두 목표 가이드] → 아래에서 올라오는 안내 창 (PC는 아래 코치 비만두 상자 그대로) --%>
    <button class="btn sm rp-guide" type="button" id="guideOpen" aria-controls="guideSheet"><img src="${ctx}/img/char/coach-blue.png" alt="">비만두 목표 가이드</button>
    </div>

  <c:choose>
  <c:when test="${goal == null}">
  <div class="box"><p class="first-empty">아직 목표가 없어요. 목표를 정하면 진행 상황을 보여 드려요.</p><a class="btn dark" href="${ctx}/onboarding/goal?mode=edit&back=report">목표 정하기</a></div>
  </c:when>
  <c:otherwise>
  <div class="grid3" style="gap:32px">
    <c:choose>
    <c:when test="${goal.muscleGoal()}">
    <%-- 11/19 탄탄한 몸은 체지방률 기준 (체지방량 ÷ 체중) --%>
    <div class="stat"><span class="k">진행률</span><span class="v num">${goal.fatPercent() != null ? goal.fatPercent() += '%' : '—'}</span>
      <c:if test="${goal.currentFatRate != null and goal.startFatRate != null}"><span class="s num">체지방률 시작 ${goal.startText()} → 현재 ${goal.currentFatRate}%</span></c:if></div>
    <div class="stat"><span class="k">남은 체지방률</span><span class="v num">${goal.remainingText()}</span>
      <span class="s num"><c:choose><c:when test="${goal.targetFatRate != null}">목표 체지방률 ${goal.targetText()}</c:when><c:otherwise>첫 체성분을 기록하면 목표가 정해져요</c:otherwise></c:choose></span></div>
    </c:when>
    <c:otherwise>
    <div class="stat"><span class="k">진행률</span><span class="v num">${goal.progressPercent() != null ? goal.progressPercent() += '%' : '—'}</span>
      <c:if test="${goal.currentWeight != null}"><span class="s num">시작 ${goal.startWeight} → 현재 ${goal.currentWeight}kg</span></c:if></div>
    <div class="stat"><span class="k">남은 체중</span><span class="v num">${goal.remaining() != null ? goal.remaining() += 'kg' : '—'}</span>
      <span class="s num">목표 ${goal.targetWeight}kg</span></div>
    </c:otherwise>
    </c:choose>
    <%-- 11/18 예상 도달일 = 남은 양 ÷ 최근 주당 속도 (PageDataService.pace) --%>
    <c:set var="early" value="${goal.daysEarly()}"/>
    <div class="stat"><span class="k">예상 도달일</span><span class="v num"><c:choose><c:when test="${goal.expectedDate != null}"><bt:date value="${goal.expectedDate}" pattern="M/d"/></c:when><c:otherwise>—</c:otherwise></c:choose></span>
      <span class="s num ${goal.late() ? 'warn' : ''}"><c:choose><c:when test="${goal.targetDate != null}">목표일 <bt:date value="${goal.targetDate}" pattern="M/d"/></c:when><c:otherwise>지금 속도로 계산한 날짜</c:otherwise></c:choose><c:choose>
        <c:when test="${goal.stalled}"> · 최근 기록으로는 아직 목표 쪽으로 움직이지 않아요</c:when>
        <c:when test="${early != null and early > 0}">보다 <b class="early">${early}일 빨라요</b></c:when>
        <c:when test="${early != null and early < 0}">보다 ${-early}일 늦어요</c:when>
        <c:when test="${early != null}"> 그대로예요</c:when>
        <c:when test="${goal.expectedDate != null}"></c:when>
        <c:otherwise> · 체성분을 1주 이상 간격으로 두 번 기록하면 계산돼요</c:otherwise>
      </c:choose><c:if test="${not empty goal.paceText()}"> · ${goal.paceText()}</c:if></span></div>
  </div>

  <c:if test="${goal.late()}">
  <div class="notice mt32">
    <p><b>지금 속도로는 목표일까지 어려워요.</b> 기간을 늘리거나 코치와 계획을 다시 세워 보세요.</p>
    <a class="btn sm" href="${ctx}/onboarding/goal?mode=edit&back=report">기간 조정</a>
    <a class="btn dark sm" href="${ctx}/coach">코치와 상담</a>
  </div>
  </c:if>
  <%-- 11/16 비만두 변화: 지난 단계 흐리게, 지금 단계 테두리, 다음 단계 회색 --%>
  <div class="box mt32">
    <c:set var="cs" value="${goal.charStage()}"/>
    <div class="spread"><h2>비만두 변화 · ${goal.charTrackName()}</h2><span class="small muted">목표 진행률에 따라 바뀌어요</span></div>
    <div class="ch-road">
      <c:forEach var="n" begin="1" end="6">
      <figure class="${n < cs ? 'past' : (n == cs ? 'now' : 'next')}"><img src="${ctx}/img/char/${goal.charTrack()}-${n}.png" alt="${goal.charTrackName() += " " += n}단계 비만두"><figcaption><b>${goal.charTrackName() += " " += n}단계<c:if test="${n == cs}"> · 지금</c:if></b><c:choose><c:when test="${n == 1}">시작 · 0%</c:when><c:when test="${n == 6}">${goal.charName(6)} · 100%</c:when><c:otherwise>${goal.charAt(n)}%~</c:otherwise></c:choose></figcaption></figure>
      </c:forEach>
    </div>
  </div>
  </c:otherwise>
  </c:choose>

  <div class="box chart-box mt32">
    <div class="spread"><h2>체중 추이</h2><span class="small muted">측정할 때마다 추가돼요</span></div>
    <c:choose>
      <c:when test="${not empty history}"><div style="max-width:820px;height:280px"><canvas id="weightChart" aria-label="체중 추이 차트" role="img"></canvas></div><p class="small muted mt8" id="chartNote"></p></c:when>
      <c:otherwise><p class="first-empty">체성분 기록이 쌓이면 추이를 그려 드려요.</p></c:otherwise>
    </c:choose>
  </div>

  <%-- 11/24 아래 칸: 왼쪽 코치 비만두 안내 · 오른쪽 체성분 변화 (목표 체크 · 코치 대화 요약 · 유료 칸 삭제) --%>
  <style>
    .co-intro .co-head { display: flex; gap: 14px; align-items: center; }
    .co-intro .co-head img { width: 84px; height: 84px; object-fit: contain; flex: none; mix-blend-mode: multiply; }
    .co-intro .co-head h2 { margin: 0; }
    .co-intro .co-role { margin: 4px 0 0; font-size: 13px; color: var(--ink-3); }
    .co-intro .co-can { list-style: none; margin: 18px 0 0; padding: 0; display: grid; gap: 12px; }
    .co-intro .co-can li { display: grid; grid-template-columns: 96px 1fr; gap: 8px; font-size: 13.5px; line-height: 1.6; }
    .co-intro .co-can b { font-weight: 700; color: var(--ink); }
    .co-intro .co-can span { color: var(--ink-2); }
    .bc-sub { margin: 4px 0 0; font-size: 13px; color: var(--ink-3); }
    .pg-list { display: grid; gap: 26px; margin-top: 22px; }
    .pg-n { display: block; font-size: 14px; margin-bottom: 10px; }
    .pg-track { position: relative; height: 16px; border-radius: 8px; background: #EEF1EF; border: 1px solid #D9DED9; }
    .pg-track i { position: absolute; left: 0; top: 0; bottom: 0; background: #0B7A5F; border-radius: 8px 0 0 8px; }
    .pg-track em { position: absolute; top: -6px; bottom: -6px; width: 3px; margin-left: -1.5px; background: #0E1A16; border-radius: 2px; }
    .pg-track.keep i { border-radius: 0; }
    .pg-track.keep i.bad { background: #C2410C; }
    .pg-track s { position: absolute; top: -4px; bottom: -4px; width: 0; border-left: 2px dashed #9AA5A0; }
    .pg-lab { position: relative; height: 44px; margin-top: 8px; font-size: 12px; line-height: 1.45; color: var(--ink-3); }
    .pg-lab span { position: absolute; top: 0; }
    .pg-lab .l { left: 0; }
    .pg-lab .r { right: 0; text-align: right; }
    .pg-lab .m { transform: translateX(-50%); text-align: center; white-space: nowrap; }
    .pg-lab b { font-size: 13px; color: var(--ink); }
    .pg-lab b.g { color: #0B7A5F; }
    .pg-lab b.o { color: #C2410C; }
    .pg-plain { display: flex; justify-content: space-between; align-items: baseline; font-size: 13px; color: var(--ink-3); }
    .pg-plain b { font-size: 16px; color: var(--ink); }
    /* 11/30 휴대폰만: 코치 비만두 상자 대신 [비만두 목표 가이드] 버튼 + 아래 창 */
    .rp-guide { display: none; }
    @media (max-width: 720px) {
      .phead { position: relative; }
      .rp-guide { display: inline-flex; align-items: center; gap: 6px; position: absolute; right: 0; top: 20px; height: 40px; padding: 0 14px 0 6px; border-radius: 20px; font-size: 13px; font-weight: 600; }
      .rp-guide img { width: 30px; height: 30px; object-fit: contain; mix-blend-mode: multiply; }
      .co-intro { display: none; }
      .rp-sheet { top: 50%; bottom: auto; left: 16px; right: 16px; transform: translateY(-50%); border-radius: 16px; padding: 22px 20px 20px; max-height: 84dvh; }   /* 가운데 팝업 */
      .rp-sheet .grab { display: none; }
      .rp-sheet .co-head { display: flex; gap: 12px; align-items: center; }
      .rp-sheet .co-head img { width: 64px; height: 64px; object-fit: contain; mix-blend-mode: multiply; flex: none; }
      .rp-sheet .co-head h3 { margin: 0; }
      .rp-sheet .co-role { margin: 2px 0 0; font-size: 13px; color: var(--ink-3); }
    }
  </style>
  <div class="grid2 mt32">
    <div class="box co-intro">
      <div class="co-head">
        <img src="${ctx}/img/char/coach-blue.png" alt="">
        <div><h2>코치 비만두</h2><p class="co-role">목표 리포트 안내</p></div>
      </div>
      <ul class="co-can">
        <li><b>기록되는 것</b><span>[기록 › 체성분]에 저장할 때마다 그래프에 점이 하나 생기고, 진행률 · 예상 도달일 · 체성분 변화가 다시 계산돼요.</span></li>
        <li><b>목표 바꾸기</b><span>[내 정보]에서 목표 체중 · 기간을 바꾸면 그래프도 같이 바뀌어요.</span></li>
      </ul>
    </div>
    <div class="box">
      <h2>체성분 변화</h2>
      <c:choose>
        <c:when test="${empty bodyBars}"><p class="first-empty">목표를 시작한 뒤 체성분을 기록하면 시작 → 현재 → 목표로 보여 드려요.</p></c:when>
        <c:otherwise>
        <p class="bc-sub">목표 시작(<bt:date value="${goal.startDate}" pattern="M/d"/>) → 현재(<bt:date value="${history[0].inputDate}" pattern="M/d"/> 측정) → 목표</p>
        <div class="pg-list">
          <c:forEach var="b" items="${bodyBars}">
          <div class="pg">
            <b class="pg-n">${b.name}</b>
            <c:choose>
              <c:when test="${b.kind == 'goal'}">
              <div class="pg-track"><i style="width:${b.pct}%"></i><em style="left:${b.pct}%"></em></div>
              <div class="pg-lab"><span class="l">시작<br><b>${b.start}kg</b></span><span class="m" style="left:${b.labelPos}%"><b class="g">${b.pct}% 감량</b><br>현재 ${b.now}kg</span><span class="r">목표<br><b>${b.target}kg</b></span></div>
              </c:when>
              <c:when test="${b.kind == 'keep'}">
              <div class="pg-track keep"><i class="${b.ok ? '' : 'bad'}" style="left:${b.fillLeft}%;width:${b.fillWidth}%"></i><s style="left:${b.linePos}%"></s><em style="left:${b.nowPos}%"></em></div>
              <div class="pg-lab"><span class="m" style="left:${b.linePos}%">지킬 선<br><b>${b.start}kg</b></span><span class="r"><b class="${b.ok ? 'g' : 'o'}">${b.state += ' ' += b.change}</b><br>현재 ${b.now}kg</span></div>
              </c:when>
              <c:otherwise>
              <div class="pg-plain"><span>시작 ${b.start}kg → 현재 ${b.now}kg</span><b>${b.change}</b></div>
              </c:otherwise>
            </c:choose>
          </div>
          </c:forEach>
        </div>
        </c:otherwise>
      </c:choose>
    </div>
  </div>

  <c:if test="${not empty history}">
  <script src="${ctx}/js/lib/chart-4.4.1.umd.js"></script>
  <script>
    // [{d:'10/05', w:74.4}, ...] 오래된 순 (PageController.report의 chartRows)
    // 11/18 x축을 날짜(목표 시작일부터 며칠째)로 바꾸고 선 3개: 실제 체중 · 목표 가이드(시작 → 목표일) · 예상 추세(최근 → 예상 도달일)
    const day0 = new Date('${goal != null and goal.startDate != null ? goal.startDate : history[history.size() - 1].inputDate}T00:00');
    const dayOf = s => Math.round((new Date(s + 'T00:00') - day0) / 86400000);
    const md = n => { const t = new Date(day0.getTime() + n * 86400000); return (t.getMonth() + 1) + '/' + t.getDate(); };
    // 실제 체중: history는 최신순 → 뒤집어서 오래된 순
    const actual = [<c:forEach var="b" items="${history}" varStatus="s"><c:if test="${b.weight != null}">{ x: dayOf('${b.inputDate}'), y: ${b.weight} },</c:if></c:forEach>].reverse().filter(p => p.x > 0);   // 11/24 목표 시작 전 기록은 빼고
    const sw = ${goal != null and goal.startWeight != null ? goal.startWeight : 'null'};
    const tw = ${goal != null and goal.targetWeight != null ? goal.targetWeight : 'null'};
    const td = ${goal != null and goal.targetDate != null ? "dayOf('" += goal.targetDate += "')" : 'null'};
    const ed = ${goal != null and goal.expectedDate != null and !goal.muscleGoal() ? "dayOf('" += goal.expectedDate += "')" : 'null'};
    if (sw != null) actual.unshift({ x: 0, y: sw });   // 11/24 시작 체중을 첫 점(0일째)으로
    const guide = sw != null && tw != null && td != null ? [{ x: 0, y: sw }, { x: td, y: tw }] : [];
    const last = actual[actual.length - 1];
    // 11/24 예상 도달일이 목표일 뒤면 목표일에서 자르고, 그날 예상 체중을 주황 점으로
    const late = ed != null && td != null && ed > td;
    const trend = last && ed != null && tw != null ? [last, late ? { x: td, y: Math.round((last.y + (tw - last.y) * (td - last.x) / (ed - last.x)) * 10) / 10 } : { x: ed, y: tw }] : [];
    const xs = [...actual, ...guide, ...trend].map(p => p.x);
    const ys = [...actual, ...guide, ...trend].map(p => p.y);
    const note = document.getElementById('chartNote');
    if (note && td != null) note.textContent = late && trend.length
      ? '지금 속도면 목표일(' + md(td) + ')에 약 ' + trend[1].y + 'kg이에요.'
      : '목표 기간(' + md(0) + ' ~ ' + md(td) + ')만 보여요. 기간을 바꾸면 그래프도 같이 바뀌어요.';
    new Chart(document.getElementById('weightChart'), {
      type: 'line',
      data: {
        datasets: [
          { label: '실제 체중', data: actual, borderColor: '#0E1A16', backgroundColor: '#0E1A16', borderWidth: 2.5, pointRadius: 3.5, tension: 0 },
          ...(guide.length ? [{ label: '목표 가이드', data: guide, borderColor: '#9AA5A0', borderDash: [6, 5], borderWidth: 1.5, pointRadius: 0 }] : []),
          ...(trend.length ? [{ label: '예상 추세', data: trend, borderColor: late ? '#C2410C' : '#0B7A5F', backgroundColor: late ? '#C2410C' : '#0B7A5F', borderDash: [2, 4], borderWidth: 2.5, pointRadius: [0, 5] }] : [])
        ]
      },
      options: {
        clip: false,                                  // 11/23 끝 점이 그래프 칸 경계에서 잘리지 않게
        layout: { padding: { right: 18, top: 6 } },  // 오른쪽 끝 날짜 글자·점 여백
        maintainAspectRatio: false,
        plugins: {
          legend: { labels: { boxWidth: 16, boxHeight: 2, font: { family: 'Pretendard Variable', size: 12 } } },
          tooltip: { callbacks: { title: it => md(it[0].parsed.x), label: it => it.dataset.label + ' ' + it.parsed.y + 'kg' } }
        },
        scales: {
          y: { grid: { color: '#EEF1EF' }, suggestedMin: Math.floor(Math.min(...ys)) - 0.5, suggestedMax: Math.ceil(Math.max(...ys)) + 0.5, ticks: { callback: v => v + 'kg' } },
          x: { type: 'linear', min: 0, max: td != null ? td : Math.ceil(Math.max(...xs) / 7) * 7, grid: { display: false }, ticks: { stepSize: 7, callback: v => md(v) } }
        }
      }
    });
  </script>
  </c:if>
  <%-- 11/30 휴대폰 [비만두 목표 가이드] 창 (AI 코치 가이드 창과 같은 모양) --%>
  <div class="sheet-bg" id="guideBg" hidden></div>
  <div class="sheet rp-sheet" id="guideSheet" role="dialog" aria-modal="true" aria-labelledby="guideH" hidden>
    <div class="grab"></div>
    <div class="co-head"><img src="${ctx}/img/char/coach-blue.png" alt=""><div><h3 id="guideH">코치 비만두</h3><p class="co-role">목표 리포트 안내</p></div></div>
    <ul>
      <li><b>기록되는 것</b>[기록 › 체성분]에 저장할 때마다 그래프에 점이 하나 생기고, 진행률 · 예상 도달일 · 체성분 변화가 다시 계산돼요.</li>
      <li><b>목표 바꾸기</b>[내 정보]에서 목표 체중 · 기간을 바꾸면 그래프도 같이 바뀌어요.</li>
    </ul>
    <button class="btn dark" type="button" id="guideClose">닫기</button>
  </div>
  <script>
  (function () {
    var bg = document.getElementById('guideBg'), sh = document.getElementById('guideSheet'), op = document.getElementById('guideOpen');
    function show(v) { bg.hidden = sh.hidden = !v; if (v) document.getElementById('guideClose').focus(); else op.focus(); }
    op.addEventListener('click', function () { show(true); });
    bg.addEventListener('click', function () { show(false); });
    document.getElementById('guideClose').addEventListener('click', function () { show(false); });
    document.addEventListener('keydown', function (e) { if (e.key === 'Escape' && !sh.hidden) show(false); });
  })();
  </script>
</main>
</body>
</html>
