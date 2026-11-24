<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="목표 리포트"/></head>
<body>
<%-- S-13 목표 리포트 (report_goal_01) · 값: goal (member_goal), bodyHistory (body_composition), goalChecks, chatSummary. 차트는 Chart.js --%>
<bt:gnb active="report"/>
<main class="wrap page">
  <div class="phead"><div><h1>목표 리포트</h1>
    <c:if test="${goal != null}"><p class="sub num">${fn:escapeXml(goal.goalType)} · <bt:date value="${goal.startDate}" pattern="M/d"/> ~ <c:choose><c:when test="${goal.targetDate != null}"><bt:date value="${goal.targetDate}" pattern="M/d"/> · ${goal.totalWeeks()}주 중 ${goal.currentWeek()}주차</c:when><c:otherwise>목표 체지방률 ${goal.targetText()}</c:otherwise></c:choose></p></c:if></div>
    <div class="end"><a class="btn sm" href="${ctx}/onboarding/goal?mode=edit&back=report">목표 변경</a></div></div>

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
    <p><b>${not empty goal.paceText() ? '지금 속도(' += goal.paceText() += ')로는 목표일까지 어려워요.' : '지금 속도로는 목표일까지 어려워요.'}</b> 기간을 늘리거나 코치와 계획을 다시 세워 보세요.</p>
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
      <c:when test="${not empty history}"><div style="max-width:820px;height:280px"><canvas id="weightChart" aria-label="체중 추이 차트" role="img"></canvas></div></c:when>
      <c:otherwise><p class="first-empty">체성분 기록이 쌓이면 추이를 그려 드려요.</p></c:otherwise>
    </c:choose>
  </div>

  <div class="grid2 mt32">
    <div>
      <div class="box">
        <h2>시작 대비 체성분 변화</h2>
        <c:choose>
          <c:when test="${history.size() >= 2}">
          <c:set var="first" value="${history[fn:length(history) - 1]}"/>
          <c:set var="last" value="${history[0]}"/>
          <c:set var="dw" value="${last.weight - first.weight}"/>
          <c:set var="dm" value="${last.skeletalMuscle - first.skeletalMuscle}"/>
          <div class="grid3 num" style="gap:20px">
            <div><span class="small muted">체중</span><div style="font-size:22px;font-weight:700">${dw >= 0 ? '+' : ''}<fmt:formatNumber value="${dw}" pattern="0.0"/>kg</div></div>
            <div><span class="small muted">골격근량</span><div style="font-size:22px;font-weight:700">${dm >= 0 ? '+' : ''}<fmt:formatNumber value="${dm}" pattern="0.0"/>kg</div></div>
            <div><span class="small muted">체지방량</span><div style="font-size:22px;font-weight:700"><c:choose><c:when test="${last.bodyFatMass != null and first.bodyFatMass != null}"><c:set var="df" value="${last.bodyFatMass - first.bodyFatMass}"/>${df >= 0 ? '+' : ''}<fmt:formatNumber value="${df}" pattern="0.0"/>kg</c:when><c:otherwise>—</c:otherwise></c:choose></div></div>
          </div>
          </c:when>
          <c:otherwise><p class="first-empty">두 번 이상 측정하면 시작과 비교해 드려요.</p></c:otherwise>
        </c:choose>
      </div>
      <div class="box"><h2>목표 체크</h2>
        <c:choose>
          <c:when test="${empty checks}"><div class="ch-empty"><img src="${ctx}/img/char/diet-6.png" alt=""><p>기록이 쌓이면 목표 체크가 채워져요.<br>비만두가 기다리고 있어요.</p></div></c:when>
          <c:otherwise><bt:list items="${checks}" emptyText="기록이 쌓이면 목표 체크가 채워져요."/></c:otherwise>
        </c:choose></div>
    </div>
    <div>
      <div class="box">
        <h2>목표 기간 코치 대화 요약</h2>
        <bt:list items="${summary}" emptyText="코치와 대화하면 요약이 생겨요."/>
        <a class="link mt8" style="display:inline-block" href="${ctx}/coach">대화 이어가기 ›</a>
      </div>
      <c:if test="${me == null or me.plan != 'PAID'}"><a class="lock mt24" href="${ctx}/plan"><span><b>상세 분석 · 기간별 비교</b><br>유료 플랜에서 볼 수 있어요</span><span>›</span></a></c:if>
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
    const actual = [<c:forEach var="b" items="${history}" varStatus="s"><c:if test="${b.weight != null}">{ x: dayOf('${b.inputDate}'), y: ${b.weight} },</c:if></c:forEach>].reverse();
    const sw = ${goal != null and goal.startWeight != null ? goal.startWeight : 'null'};
    const tw = ${goal != null and goal.targetWeight != null ? goal.targetWeight : 'null'};
    const td = ${goal != null and goal.targetDate != null ? "dayOf('" += goal.targetDate += "')" : 'null'};
    const ed = ${goal != null and goal.expectedDate != null and !goal.muscleGoal() ? "dayOf('" += goal.expectedDate += "')" : 'null'};
    const guide = sw != null && tw != null && td != null ? [{ x: 0, y: sw }, { x: td, y: tw }] : [];
    const last = actual[actual.length - 1];
    const trend = last && ed != null && tw != null ? [last, { x: ed, y: tw }] : [];
    const xs = [...actual, ...guide, ...trend].map(p => p.x);
    const ys = [...actual, ...guide, ...trend].map(p => p.y);
    new Chart(document.getElementById('weightChart'), {
      type: 'line',
      data: {
        datasets: [
          { label: '실제 체중', data: actual, borderColor: '#0E1A16', backgroundColor: '#0E1A16', borderWidth: 2.5, pointRadius: 3.5, tension: 0 },
          ...(guide.length ? [{ label: '목표 가이드', data: guide, borderColor: '#9AA5A0', borderDash: [6, 5], borderWidth: 1.5, pointRadius: 0 }] : []),
          ...(trend.length ? [{ label: '예상 추세', data: trend, borderColor: '#0B7A5F', backgroundColor: '#0B7A5F', borderDash: [2, 4], borderWidth: 2.5, pointRadius: [0, 5] }] : [])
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
          x: { type: 'linear', min: Math.min(0, ...xs), max: Math.ceil(Math.max(...xs) / 7) * 7, grid: { display: false }, ticks: { stepSize: 7, callback: v => md(v) } }
        }
      }
    });
  </script>
  </c:if>
</main>
</body>
</html>
