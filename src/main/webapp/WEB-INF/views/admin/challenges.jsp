<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="챌린지 관리"/>
<style>
/* 12/1 시작 전 · 진행 중 · 종료 탭 + 10개씩 쪽 (회원 관리와 같은 모양) */
.ac-tabs{display:flex;gap:24px;border-bottom:1px solid var(--line);margin:0 0 18px}
.ac-tabs a{padding:0 0 12px;font-size:15px;color:var(--ink-3);text-decoration:none;border-bottom:2px solid transparent;margin-bottom:-1px}
.ac-tabs a b{font-weight:600;margin-left:4px;color:var(--ink-4)}
.ac-tabs a.on{color:var(--ink);font-weight:600;border-bottom-color:var(--ink)}
.ac-tabs a.on b{color:var(--ink)}
.am-pages{display:flex;justify-content:center;align-items:center;gap:6px;margin:24px 0 8px}
.am-pages a,.am-pages span{display:inline-flex;align-items:center;justify-content:center;min-width:36px;height:36px;padding:0 10px;border-radius:999px;font-size:14px;text-decoration:none;color:var(--ink-2)}
.am-pages a:hover{background:var(--bg-2)}
.am-pages .cur{background:var(--ink);color:#fff;font-weight:700}
.am-pages .off{color:var(--line)}
.am-pages-n{text-align:center;font-size:13px;color:var(--ink-3)}
/* 12/1 진행 중·종료는 숨기기 (삭제 안 됨) */
.ac-hb{background:#fff;border:1px solid var(--line);color:var(--ink-2)}
.ac-hb:hover{background:var(--bg-2)}
.ac-hb.back{border-color:var(--ink);color:var(--ink);font-weight:600}
.ac-hid td{background:var(--bg-2)}
.ac-hid td b,.ac-hid .ac-desc,.ac-hid .num{color:var(--ink-4)}
.ac-hid .st{opacity:.5}
.ac-hid-tag{display:inline-block;margin-left:6px;font-size:12px;font-weight:600;color:var(--ink-3);border:1px solid var(--line);background:#fff;border-radius:6px;padding:1px 6px}
/* 12/1 만들기 = 가운데 창, 참여자 = 줄 아래 펼침 (회원 관리와 같은 모양) */
.ac-modal{position:fixed;inset:0;z-index:60;display:flex;align-items:center;justify-content:center;padding:24px 16px}
.ac-modal[hidden]{display:none}
.ac-dim{position:absolute;inset:0;background:rgba(14,26,22,.45)}
.ac-modal .ac-form{position:relative;width:100%;max-width:880px;display:flex;flex-direction:column;gap:16px;max-height:calc(100vh - 48px);overflow:auto;background:#fff;border-radius:16px;padding:24px 26px;box-shadow:0 20px 50px rgba(0,0,0,.18);border:0}
.ac-modal .ac-form > *{flex-shrink:0}
.ac-x{border:0;background:none;font-size:18px;line-height:1;color:var(--ink-3);cursor:pointer;width:36px;height:36px;border-radius:999px}
.ac-x:hover{background:var(--bg-2)}
.ac-cols{display:grid;grid-template-columns:minmax(0,1.15fr) minmax(0,1fr);gap:24px;align-items:start}
.ac-left{display:flex;flex-direction:column;gap:16px;min-width:0}
.ac-right{display:flex;flex-direction:column;gap:10px;min-width:0;position:sticky;top:0}
.ac-kinds{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:8px}
.ac-kind{font:inherit;text-align:left;padding:10px 12px;border-radius:12px;border:1px solid var(--line);background:#fff;cursor:pointer;display:flex;flex-direction:column;gap:2px;color:var(--ink-2)}
.ac-kind b{font-size:15px;color:var(--ink)} .ac-kind small{font-size:12px;color:var(--ink-3)}
.ac-kind.on.diet{border-color:#B4610A;background:#FDF1E4} .ac-kind.on.exercise{border-color:#2B59C3;background:#E8F0FC} .ac-kind.on.body{border-color:#5B45B0;background:#EEEAFB}
.ac-form .seg button:disabled{cursor:default}
.ac-start{display:flex;flex-wrap:wrap;align-items:center;gap:10px}
.ac-start .field{display:flex;align-items:center;gap:8px;max-width:230px}
.ac-slider{display:flex;align-items:center;gap:12px}
.ac-slider input{flex:1;accent-color:#1F7A55;min-width:0}
.ac-slider output{font-weight:800;font-size:17px;min-width:92px;text-align:right;font-variant-numeric:tabular-nums}
.ac-meter{display:flex;justify-content:space-between;align-items:center;font-size:12.5px;color:var(--ink-3)}
.ac-lv{font-size:12px;font-weight:700;padding:2px 9px;border-radius:999px}
.ac-lv.ok{background:#E6F4EC;color:#1F7A55} .ac-lv.warn{background:#FDF1E4;color:#B4610A} .ac-lv.bad{background:#FCEBE7;color:#C2412D}
.ac-card{border:1px solid var(--line);border-radius:14px;padding:16px;display:flex;flex-direction:column;gap:8px;font-size:13.5px;color:var(--ink-2)}
.ac-src{align-self:flex-start;font-size:12px;font-weight:700;padding:2px 10px;border-radius:999px}
.ac-src.diet{background:#FDF1E4;color:#B4610A} .ac-src.exercise{background:#E8F0FC;color:#2B59C3} .ac-src.body{background:#EEEAFB;color:#5B45B0}
.ac-ct{font-size:16px;color:var(--ink)}
.ac-kv{display:grid;grid-template-columns:auto 1fr;gap:4px 12px;margin:4px 0 0;font-size:13px}
.ac-kv dt{color:var(--ink-3)} .ac-kv dd{margin:0;color:var(--ink)}
@media (max-width:760px){.ac-cols{grid-template-columns:minmax(0,1fr)}.ac-right{position:static}}
.ac-tt{color:inherit;text-decoration:none}
.ac-tt:hover b{text-decoration:underline}
.ac-tbl .ac-desc{max-width:340px}
.ac-on > td{background:var(--bg-2)}
.am-btn{display:inline-flex;align-items:center;gap:4px;height:34px;padding:0 14px;border:1px solid var(--line);border-radius:999px;background:#fff;color:var(--ink);font-size:14px;text-decoration:none;white-space:nowrap}
.am-btn:hover{border-color:var(--ink-3)}
.am-btn.on{border-color:var(--green);color:var(--green)}
.am-open > td{padding:0 0 16px!important;background:var(--bg-2)}
.am-box{padding:16px 20px 4px}
.am-box-h{display:flex;justify-content:space-between;align-items:baseline;gap:12px;margin-bottom:10px}
.am-box-h b{font-size:15px}
.am-box-h span{font-size:13px;color:var(--ink-3)}
.am-sub{width:100%;border-collapse:collapse;font-size:14px;background:#fff;border:1px solid var(--line-2);border-radius:10px;overflow:hidden}
.am-sub th{text-align:left;font-size:12px;font-weight:600;color:var(--ink-3);padding:10px 12px;border-bottom:1px solid var(--line-2);background:#FBFCFB}
.am-sub td{padding:12px;border-bottom:1px solid var(--line-2);vertical-align:middle;color:var(--ink-2);white-space:nowrap}
.am-sub tr:last-child td{border-bottom:0}
.am-sub td.t a{font-weight:600;color:var(--ink);text-decoration:none}
.am-sub td.t a:hover{text-decoration:underline}
.am-pg{min-width:180px}
.am-pg div{font-size:13px;margin-bottom:5px}
.am-pg i{display:block;height:6px;border-radius:3px;background:var(--line-2);overflow:hidden}
.am-pg i b{display:block;height:100%;border-radius:3px;background:var(--green)}
.am-ok{color:var(--green);font-weight:600;font-size:13px}
.am-pill{display:inline-block;font-size:12px;font-weight:600;padding:2px 9px;border-radius:999px;background:#F3F4F3;color:#6B7772;white-space:nowrap}
.am-pill.run{background:#E6F4EC;color:#1F7A55}
.am-pill.done{background:#1F7A55;color:#fff}
.am-pill.before{background:#EEF2F7;color:#4A5B70}
.ac-tab-note{font-size:13px;color:var(--ink-3);margin:-8px 0 14px}
</style>
</head>
<body>
<%-- 11/17 관리자 챌린지 관리 · 값: challenges(ChallengeService.adminList), 저장 실패 시 errors·form(flash). role=ADMIN만 --%>
<bt:gnb active="adminChallenge"/>
<c:set var="vt" value="${empty form.verifyType ? 'DIET' : form.verifyType}"/>
<c:set var="rt" value="${empty form.ruleType ? 'TOTAL_DAYS' : form.ruleType}"/>
<c:set var="dm" value="${empty form.dailyMin ? '2' : form.dailyMin}"/>
<c:set var="wk" value="${empty form.weeks ? '2' : form.weeks}"/>
<main class="wrap page">
  <div class="phead"><div><h1>챌린지 관리</h1><p class="sub">관리자 전용 · 전체 ${total}개</p></div>
    <div class="end"><button type="button" class="btn dark ac-new" id="acNew">+ 새 챌린지 만들기</button></div></div>
  <div>
      <c:set var="tabName" value="${tab == 'wait' ? '시작 전' : (tab == 'end' ? '종료된' : '진행 중인')}"/>
      <nav class="ac-tabs" aria-label="챌린지 상태">
        <a href="${ctx}/admin/challenges?tab=wait" class="${tab == 'wait' ? 'on' : ''}">시작 전<b class="num">${cntWait}</b></a>
        <a href="${ctx}/admin/challenges?tab=run" class="${tab == 'run' ? 'on' : ''}">진행 중<b class="num">${cntRun}</b></a>
        <a href="${ctx}/admin/challenges?tab=end" class="${tab == 'end' ? 'on' : ''}">종료<b class="num">${cntEnd}</b></a>
      </nav>
      <c:choose>
      <c:when test="${not empty challenges}">
      <div class="tbl-wrap"><table class="tbl ac-tbl">
        <thead><tr><th>번호</th><th>제목 · 기준</th><th>기간</th><th>상태</th><th>참여</th><th></th></tr></thead>
        <tbody>
        <c:forEach var="c" items="${challenges}">
          <c:set var="isOpen" value="${open == c.id}"/>
          <c:url var="toggle" value="/admin/challenges"><c:param name="tab" value="${tab}"/><c:param name="page" value="${page}"/><c:if test="${!isOpen}"><c:param name="open" value="${c.id}"/></c:if></c:url>
          <tr class="${c.hidden ? 'ac-hid' : ''} ${isOpen ? 'ac-on' : ''}" id="c-${c.id}">
            <td class="num muted">${c.id}</td>
            <td><a class="ac-tt" href="${toggle}#c-${c.id}"><b>${fn:escapeXml(c.title)}</b></a>
              <span class="small muted ac-desc">${c.verifyLabel} · ${c.ruleText} · ${fn:escapeXml(c.description)}</span></td>
            <td class="small num"><bt:date value="${c.startDate}" pattern="M/d"/> ~ <bt:date value="${c.endDate}" pattern="M/d"/>
              <span class="muted ac-desc">모집 <c:choose><c:when test="${c.recruitStartDate != null}"><bt:date value="${c.recruitStartDate}" pattern="M/d"/>부터</c:when><c:otherwise>바로</c:otherwise></c:choose></span></td>
            <td><span class="st ${c.badgeCss}">${c.badge}</span><c:if test="${c.hidden}"><span class="ac-hid-tag">숨김</span></c:if></td>
            <td><a class="am-btn ${isOpen ? 'on' : ''}" href="${toggle}#c-${c.id}" aria-expanded="${isOpen}">${c.participants}명 ${isOpen ? '▴' : '▾'}</a></td>
            <td><c:choose>
              <c:when test="${tab == 'wait'}"><form action="${ctx}/admin/challenges/delete" method="post" class="ac-del"
                      data-title="${fn:escapeXml(c.title)}" data-people="${c.participants}" data-phase="${c.phaseLabel}">
                <input type="hidden" name="id" value="${c.id}"><input type="hidden" name="tab" value="${tab}"><input type="hidden" name="page" value="${page}"><button class="btn sm ghost-red" type="submit">삭제</button></form></c:when>
              <c:otherwise><form action="${ctx}/admin/challenges/hide" method="post" class="ac-hide"
                      data-title="${fn:escapeXml(c.title)}" data-people="${c.participants}" data-run="${tab == 'run'}" data-undo="${c.hidden}">
                <input type="hidden" name="id" value="${c.id}"><input type="hidden" name="tab" value="${tab}"><input type="hidden" name="page" value="${page}">
                <c:if test="${c.hidden}"><input type="hidden" name="undo" value="1"></c:if>
                <button class="btn sm ac-hb ${c.hidden ? 'back' : ''}" type="submit">${c.hidden ? '되살리기' : '숨기기'}</button></form></c:otherwise>
            </c:choose></td>
          </tr>
          <c:if test="${isOpen}">
          <tr class="am-open"><td colspan="6">
            <div class="am-box">
              <div class="am-box-h"><b>${fn:escapeXml(c.title)} 참여자</b><span>참여 중 먼저 · 그만둔 회원도 함께 보여요</span></div>
              <c:choose>
              <c:when test="${not empty people}">
              <table class="am-sub">
                <thead><tr><th>닉네임</th><th>아이디</th><th>진행</th><th>오늘</th><th>상태</th></tr></thead>
                <tbody>
                <c:forEach var="p" items="${people}">
                  <tr>
                    <td class="t"><a href="${ctx}/admin/members/detail?id=${fn:escapeXml(p.memberId)}">${fn:escapeXml(p.nickname)}</a></td>
                    <td>${fn:escapeXml(p.memberId)}</td>
                    <td class="am-pg"><div>${p.progressText}</div><i><b style="width:${p.pct}%"></b></i></td>
                    <td>${p.todayDone ? '<span class="am-ok">인증 ✓</span>' : '<span class="muted">–</span>'}</td>
                    <td><span class="am-pill ${p.statusCss}">${p.status}</span></td>
                  </tr>
                </c:forEach>
                </tbody>
              </table>
              </c:when>
              <c:otherwise><p class="note">아직 참여한 회원이 없어요.</p></c:otherwise>
              </c:choose>
            </div>
          </td></tr>
          </c:if>
        </c:forEach>
        </tbody>
      </table></div>
      <c:if test="${pages > 1}">
      <nav class="am-pages" aria-label="챌린지 목록 쪽">
        <c:choose><c:when test="${page > 1}"><a href="${ctx}/admin/challenges?tab=${tab}&page=${page - 1}" aria-label="이전 쪽">‹</a></c:when><c:otherwise><span class="off">‹</span></c:otherwise></c:choose>
        <c:forEach var="i" begin="1" end="${pages}">
          <c:choose><c:when test="${i == page}"><span class="cur" aria-current="page">${i}</span></c:when><c:otherwise><a href="${ctx}/admin/challenges?tab=${tab}&page=${i}">${i}</a></c:otherwise></c:choose>
        </c:forEach>
        <c:choose><c:when test="${page < pages}"><a href="${ctx}/admin/challenges?tab=${tab}&page=${page + 1}" aria-label="다음 쪽">›</a></c:when><c:otherwise><span class="off">›</span></c:otherwise></c:choose>
      </nav>
      <p class="am-pages-n">${(page - 1) * 10 + 1}–${(page - 1) * 10 + challenges.size()}번째 챌린지 / ${tabName} 챌린지 ${tabTotal}개</p>
      </c:if>
      </c:when>
      <c:when test="${total > 0}"><p class="first-empty">${tabName} 챌린지가 없어요.</p></c:when>
      <c:otherwise><p class="first-empty">아직 만든 챌린지가 없어요. 오른쪽 위 [새 챌린지 만들기]로 첫 챌린지를 만들어 보세요.</p></c:otherwise>
      </c:choose>
  </div>

  <%-- 12/1 새 챌린지 만들기는 오른쪽 위 버튼 → 가운데 창. 저장 실패면 열린 채로 다시 보여 줌 --%>
  <div class="ac-modal" id="acModal" ${empty errors ? 'hidden' : ''}>
    <div class="ac-dim" data-close></div>
    <form class="box ac-form" action="${ctx}/admin/challenges" method="post" role="dialog" aria-modal="true" aria-labelledby="acModalT">
      <div class="spread"><h2 style="margin:0" id="acModalT">새 챌린지 만들기</h2><button type="button" class="ac-x" data-close aria-label="닫기">✕</button></div>
      <c:if test="${not empty errors}"><div class="hint amber"><c:forEach var="e" items="${errors}">${fn:escapeXml(e)}<br></c:forEach></div></c:if>
      <%-- 12/1 새 방식: 무엇을 → 하루 인증 조건 → 기간(주 단위) → 달성 기준(쉴 수 있는 날) → 제목. 오른쪽은 회원에게 보일 카드 --%>
      <input type="hidden" name="verifyType" id="acVt" value="${vt}">
      <input type="hidden" name="dailyMin" id="acMin" value="${fn:escapeXml(dm)}">
      <input type="hidden" name="weeks" id="acWk" value="${fn:escapeXml(wk)}">
      <input type="hidden" name="ruleType" id="acRt" value="${rt}">
      <div class="ac-cols">
        <div class="ac-left">
          <div class="f"><span class="label">무엇을 기록하나요</span>
            <div class="ac-kinds" id="acKinds">
              <button type="button" class="ac-kind diet" data-k="DIET"><b>식단</b><small>끼니를 기록해요</small></button>
              <button type="button" class="ac-kind exercise" data-k="EXERCISE"><b>운동</b><small>운동을 기록해요</small></button>
              <button type="button" class="ac-kind body" data-k="BODY"><b>체성분</b><small>체성분을 재요</small></button>
            </div></div>
          <div class="f"><span class="label">하루 인증 조건</span>
            <div class="seg" id="acMins"></div>
            <span class="small muted" id="acMinHint"></span></div>
          <div class="f"><span class="label">기간</span>
            <div class="seg" id="acWeeks"><button type="button" data-w="1">1주</button><button type="button" data-w="2">2주</button><button type="button" data-w="4">4주</button></div>
            <div class="ac-start"><div class="field"><span class="small muted">시작일</span><input id="acStart" name="startDate" type="date" required value="${fn:escapeXml(form.startDate)}"></div>
              <span class="small muted" id="acEndText"></span></div></div>
          <div class="f"><span class="label">달성 기준</span>
            <div class="seg" id="acRule"><button type="button" data-r="TOTAL_DAYS">기간 중 N일</button><button type="button" data-r="WEEKLY">매주 N회</button></div>
            <div class="ac-slider"><input type="range" id="acCnt" name="requiredCount" min="1" max="14" value="${empty form.requiredCount ? '12' : fn:escapeXml(form.requiredCount)}" aria-label="달성 기준 숫자"><output id="acCntOut"></output></div>
            <div class="ac-meter"><span id="acRest"></span><span id="acLevel"></span></div></div>
          <div class="f"><label class="label" for="acTitle">제목</label>
            <div class="field"><input id="acTitle" name="title" maxlength="100" required value="${fn:escapeXml(form.title)}"></div>
            <span class="small muted">위에서 고르면 자동으로 채워져요. 직접 고쳐도 돼요.</span></div>
          <input type="hidden" name="description" id="acDesc" value="">
        </div>
        <div class="ac-right">
          <span class="small muted" style="font-weight:600">회원 챌린지 목록에서 보이는 카드</span>
          <div class="ac-card" id="acCard"></div>
          <p class="ac-preview" id="acPreview"></p>
          <p class="note" style="margin:0">모집은 시작 7일 전부터 자동으로 열려요. 설명은 위 문장으로 저장돼요.</p>
        </div>
      </div>
      <button class="btn dark full" type="submit">챌린지 만들기</button>
    </form>
  </div>
</main>
<script>
(function () {
  const $ = id => document.getElementById(id);
  // 12/1 새 챌린지 만들기: 고른 값 → 숨은 칸, 오른쪽 카드·문장 바로 바꾸기
  const KN = { DIET: '식단', EXERCISE: '운동', BODY: '체성분' };
  const MINS = { DIET: [[1, '1끼 이상'], [2, '2끼 이상'], [3, '3끼 모두']], EXERCISE: [[0, '아무 운동 1개'], [20, '20분 이상'], [30, '30분 이상']], BODY: [] };
  const DEF = { DIET: { min: 2, rule: 'TOTAL_DAYS' }, EXERCISE: { min: 20, rule: 'WEEKLY' }, BODY: { min: '', rule: 'WEEKLY' } };
  let autoTitle = !$('acTitle').value;
  const md = d => (d.getMonth() + 1) + '/' + d.getDate();
  const add = (s, n) => { const d = new Date(s + 'T00:00'); d.setDate(d.getDate() + n); return d; };
  const esc = s => s.replace(/[&<>"]/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }[c]));
  function dailyText() {
    const k = $('acVt').value, m = +$('acMin').value;
    if (k === 'DIET') return m >= 3 ? '아침·점심·저녁 3끼 모두' : '식단 ' + (m || 1) + '끼 이상';
    if (k === 'EXERCISE') return m > 0 ? '운동 ' + m + '분 이상' : '운동 1개 이상';
    return '체성분 측정 1번';
  }
  function draw() {
    const k = $('acVt').value, w = +$('acWk').value, days = w * 7, weekly = $('acRt').value === 'WEEKLY';
    document.querySelectorAll('#acKinds .ac-kind').forEach(b => b.classList.toggle('on', b.dataset.k === k));
    $('acMins').innerHTML = MINS[k].length ? MINS[k].map(([v, t]) => '<button type="button" data-m="' + v + '" class="' + (String(v) === $('acMin').value ? 'on' : '') + '">' + t + '</button>').join('')
      : '<button type="button" class="on" disabled>측정 1번</button>';
    $('acMinHint').textContent = k === 'DIET' ? '그날 아침·점심·저녁 중 기록한 끼니 수로 판정해요. 간식은 끼니로 안 세요.' : k === 'EXERCISE' ? '그날 운동 시간을 모두 더해서 판정해요.' : '체성분은 하루 1번이면 충분해서 조건이 하나예요.';
    document.querySelectorAll('#acWeeks button').forEach(b => b.classList.toggle('on', +b.dataset.w === w));
    document.querySelectorAll('#acRule button').forEach(b => b.classList.toggle('on', b.dataset.r === $('acRt').value));
    const cnt = $('acCnt'), max = weekly ? 7 : days; cnt.max = max; if (+cnt.value > max) cnt.value = max;
    const n = +cnt.value;
    $('acCntOut').textContent = weekly ? '주 ' + n + '회' : n + '일 / ' + days + '일';
    const rest = weekly ? '매주 ' + (7 - n) + '일까지 쉬어도 돼요' : (days - n) + '일까지 쉬어도 돼요';
    $('acRest').textContent = rest;
    // 난이도: 기간 중 N일은 쉴 수 있는 비율로, 매주 N회는 주 횟수로
    const r = n / days;
    const lv = weekly ? (n >= 7 ? ['bad', '하루도 쉬면 실패 · 너무 어려워요'] : n >= 6 ? ['warn', '빡빡해요'] : ['ok', '적당해요'])
      : r >= 1 ? ['bad', '하루도 쉬면 실패 · 너무 어려워요'] : r > .9 ? ['warn', '빡빡해요'] : r < .5 ? ['warn', '쉬워요'] : ['ok', '적당해요'];
    $('acLevel').innerHTML = '<span class="ac-lv ' + lv[0] + '">' + lv[1] + '</span>';
    const p = w === 1 ? '1주' : w === 2 ? '2주' : '4주';
    if (autoTitle) $('acTitle').value = weekly ? p + ' 주 ' + n + '회 ' + KN[k] + ' 챌린지'
      : p + ' ' + KN[k] + ' ' + (k === 'DIET' && +$('acMin').value > 1 ? $('acMin').value + '끼 ' : '') + '기록 챌린지';
    const ruleS = weekly ? w + '주 동안 매주 ' + n + '회' : days + '일 중 ' + n + '일';
    const sentence = '하루 ' + dailyText() + ' 기록하면 그날 인증돼요. ' + ruleS + ' 인증하면 달성이에요.';
    $('acDesc').value = sentence;
    const s = $('acStart').value;
    if (!s) { $('acEndText').textContent = '시작일을 고르면 종료일·모집일이 정해져요'; $('acPreview').textContent = sentence; }
    else {
      const end = add(s, days - 1), rec = add(s, -7);
      $('acEndText').textContent = '~ ' + md(end) + ' 종료 (' + days + '일) · 모집 ' + md(rec) + '부터';
      $('acPreview').innerHTML = '<b>' + md(add(s, 0)) + ' ~ ' + md(end) + '</b> · ' + esc(sentence);
    }
    const s2 = s ? add(s, 0) : null;
    $('acCard').innerHTML = '<span class="ac-src ' + k.toLowerCase() + '">' + KN[k] + ' 기록으로 인증</span><b class="ac-ct">' + esc($('acTitle').value || '제목') + '</b>'
      + '<span>하루 <b>' + dailyText() + '</b> 기록하면 그날 인증돼요.</span>'
      + (s2 ? '<dl class="ac-kv"><dt>모집</dt><dd>' + md(add(s, -7)) + ' ~ ' + md(add(s, -1)) + '</dd><dt>진행</dt><dd>' + md(s2) + ' ~ ' + md(add(s, days - 1)) + ' (' + days + '일)</dd>' : '<dl class="ac-kv">')
      + '<dt>달성</dt><dd>' + ruleS + ' · <b>' + rest + '</b></dd></dl>';
  }
  document.querySelector('.ac-form').addEventListener('click', e => {
    const b = e.target.closest('button'); if (!b) return;
    if (b.dataset.k) { $('acVt').value = b.dataset.k; $('acMin').value = DEF[b.dataset.k].min; $('acRt').value = DEF[b.dataset.k].rule;
      $('acCnt').value = DEF[b.dataset.k].rule === 'TOTAL_DAYS' ? Math.round(+$('acWk').value * 7 * .85) : (b.dataset.k === 'BODY' ? 1 : 3); }
    else if (b.dataset.m !== undefined) $('acMin').value = b.dataset.m;
    else if (b.dataset.w) { const old = +$('acWk').value * 7; $('acWk').value = b.dataset.w;
      if ($('acRt').value === 'TOTAL_DAYS') $('acCnt').value = Math.max(1, Math.round(+b.dataset.w * 7 * $('acCnt').value / old)); }
    else if (b.dataset.r) { $('acRt').value = b.dataset.r; $('acCnt').value = b.dataset.r === 'TOTAL_DAYS' ? Math.round(+$('acWk').value * 7 * .85) : ($('acVt').value === 'BODY' ? 1 : 3); }
    else return;
    draw();
  });
  $('acTitle').addEventListener('input', () => { autoTitle = false; draw(); });
  ['acStart', 'acCnt'].forEach(id => $(id).addEventListener('input', draw));
  if ($('acVt').value === 'BODY') $('acMin').value = '';
  // 삭제 전 확인: 참여자가 있으면 몇 명의 참여 기록이 같이 지워지는지 알려 줌
  document.querySelectorAll('.ac-del').forEach(f => f.addEventListener('submit', e => {
    const n = +f.dataset.people;
    const msg = '\'' + f.dataset.title + '\' 챌린지를 삭제할까요?\n'
      + (n > 0 ? '참여 중인 ' + n + '명의 참여 기록과 한마디도 함께 지워지고 되돌릴 수 없어요.\n(회원의 식단·운동·체성분 기록은 남아요)' : '되돌릴 수 없어요.');
    if (!confirm(msg)) e.preventDefault();
  }));
  // 12/1 숨기기·되살리기 확인
  document.querySelectorAll('.ac-hide').forEach(f => f.addEventListener('submit', e => {
    const n = +f.dataset.people, t = '\'' + f.dataset.title + '\'';
    const msg = f.dataset.undo === 'true'
      ? t + ' 챌린지를 다시 보이게 할까요?\n' + (f.dataset.run === 'true' ? '운영 종료로 바뀐 회원은 다시 참여 중이 돼요. 그동안 남긴 기록도 인증으로 세요.' : '회원이 상세 화면을 다시 열 수 있어요.')
      : t + ' 챌린지를 숨길까요?\n회원 목록·상세에서 빠지고 새로 참여할 수 없어요.\n'
        + (f.dataset.run === 'true' && n > 0 ? '참여 중인 ' + n + '명은 \'운영 종료\'로 바뀌고 뱃지는 받지 않아요.\n' : '')
        + '이미 받은 뱃지·달성 카드·참여 기록은 남아요. 되살리기로 되돌릴 수 있어요.';
    if (!confirm(msg)) e.preventDefault();
  }));
  // 12/1 새 챌린지 만들기 창 열기·닫기
  const modal = $('acModal');
  const openM = () => { modal.hidden = false; document.body.style.overflow = 'hidden'; $('acTitle').focus(); };
  const closeM = () => { modal.hidden = true; document.body.style.overflow = ''; };
  $('acNew').addEventListener('click', openM);
  modal.querySelectorAll('[data-close]').forEach(x => x.addEventListener('click', closeM));
  document.addEventListener('keydown', e => { if (e.key === 'Escape' && !modal.hidden) closeM(); });
  if (!modal.hidden) document.body.style.overflow = 'hidden';
  draw();
})();
</script>
</body>
</html>
