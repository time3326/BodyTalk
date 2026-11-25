<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="식단 기록"/>
<style>
/* 음식 사진 올리기 박스: 체성분 화면과 같은 가로형 + 같은 글씨 크기 (사진을 고른 뒤(.has)에는 기존 미리보기 그대로) */
.mu-col label.drop.mu-drop:not(.has){display:flex!important;align-items:center;justify-content:center;height:auto!important;min-height:0!important;aspect-ratio:auto!important;padding:16px 18px;text-align:center;cursor:pointer}
.mu-col label.drop.mu-drop:not(.has) .mu-pick{display:grid!important;grid-template-columns:40px auto;column-gap:14px;row-gap:2px;align-items:center;justify-items:center;text-align:center;width:auto;margin:0 auto}
.mu-col label.drop.mu-drop:not(.has) .mu-pick .plus{grid-row:1/3;margin:0;width:40px;height:40px;font-size:22px}
.mu-col label.drop.mu-drop:not(.has) .mu-pick b{font-size:17px;line-height:1.3}
.mu-col label.drop.mu-drop:not(.has) .mu-pick .small{font-size:14px!important;line-height:1.25}
/* 11/24 오늘 합계 아래 하루 권장 칼로리 + 남은 칼로리 (상태 클래스는 전역 .ok와 겹치지 않게 s-ok/s-low/s-over) */
.kc-box{margin-top:14px;padding:16px 18px;border:1px solid var(--line);border-radius:12px;background:#fafbfa}
.kc-row{display:flex;justify-content:space-between;align-items:baseline;gap:12px;font-size:14px;color:var(--ink-3)}
.kc-row b{font-size:15px;color:var(--ink);font-weight:700}
.kc-left{margin-top:6px}.kc-left small{font-size:12px}.kc-left b{font-size:22px}.kc-left b small{font-size:14px;font-weight:600;margin-left:2px}
.kc-left.s-ok b{color:#1f7a4d}.kc-left.s-low b{color:#c77700}.kc-left.s-over b{color:#c2410c}
.kc-bar{position:relative;height:10px;margin:14px 0 6px;border-radius:999px;background:#eceeec}
.kc-bar .zone{position:absolute;top:0;bottom:0;background:#cdebd9;border-radius:2px}
.kc-bar .fill{position:absolute;left:0;top:0;bottom:0;max-width:100%;border-radius:999px;background:#1f7a4d}
.kc-bar.s-low .fill{background:#e8a33d}.kc-bar.s-over .fill{background:#d9622b}
.kc-ticks{position:relative;height:16px;font-size:11px;color:var(--ink-4)}
.kc-ticks span{position:absolute;transform:translateX(-50%)}.kc-ticks span:first-child{transform:none}
.kc-say{margin:8px 0 0;font-size:13px;color:var(--ink-3);line-height:1.55}
/* 11/25 사진 음식 인식 칸 (전역 .tag·.ok와 겹치지 않게 fa- 이름만 씀) */
.fa-box{margin-top:14px}
.fa-h{display:flex;align-items:center;flex-wrap:wrap;gap:8px;font-size:15px;font-weight:700;margin:0}
.fa-tag{font-size:11px;font-weight:600;padding:2px 8px;border-radius:999px;background:#EEF4FC;color:#2B5CA8}
.fa-p{margin:6px 0 0;font-size:13px;color:var(--ink-3);line-height:1.55}
.fa-spin{width:18px;height:18px;border:3px solid #d9e6df;border-top-color:#1f7a4d;border-radius:50%;display:inline-block;animation:fa-rot .8s linear infinite}
@keyframes fa-rot{to{transform:rotate(360deg)}}
@media (prefers-reduced-motion:reduce){.fa-spin{animation-duration:3s}}
.fa-chips{display:flex;flex-wrap:wrap;gap:8px;margin-top:12px}
.fa-chip{display:inline-flex;align-items:center;gap:6px;padding:7px 12px;border:1px solid var(--line);border-radius:999px;background:#fff;font:inherit;font-size:14px;color:var(--ink);cursor:pointer}
.fa-chip small{font-size:11px;color:var(--ink-4)}
.fa-chip.db small{color:#1f7a4d}.fa-chip.gov{border-color:#BFD3F2}.fa-chip.gov small{color:#2B5CA8}
.fa-chip.done{background:#E9F6EF;border-color:#9fd3b6;color:#1f7a4d;cursor:default}.fa-chip.done small{color:#1f7a4d}
.fa-chip.open{border-color:#2B5CA8;box-shadow:0 0 0 2px #dbe7f8}
.fa-chip:focus-visible{outline:2px solid #2B5CA8;outline-offset:2px}
.fa-acts{display:flex;flex-wrap:wrap;gap:8px;margin-top:12px}
.fa-gov{margin-top:12px;border:1px solid #BFD3F2;border-radius:10px;padding:12px 14px;background:#F6F9FE}
.fa-gov h4{margin:0 0 6px;font-size:13px;color:#2B5CA8}
.fa-gov label{display:flex;justify-content:space-between;flex-wrap:wrap;gap:4px 10px;padding:7px 0;border-top:1px solid #dfe8f6;font-size:13px;cursor:pointer}
.fa-gov label:first-of-type{border-top:0}.fa-gov label b{font-weight:600}.fa-gov label small{color:var(--ink-4)}
.fa-gov .row2{display:flex;flex-wrap:wrap;align-items:center;gap:8px;margin-top:8px;font-size:13px}
.fa-gov input[type=number]{width:76px;padding:5px 8px;border:1px solid var(--line);border-radius:6px;font:inherit}
.mu-gram{font-size:13px;color:#2B5CA8;padding:4px 0}
</style>
</head>
<body>
<%-- S-10 식단 기록 (11/19 식단 사진 올리기 화면을 식단 탭으로 합침. 예전 남은 칼로리·탄단지 카드, '사진으로 기록' 버튼 삭제)
     왼쪽: 사진 → 이번 식사 영양(도넛·탄단지) → 오늘 기록한 식사(mealsToday) / 오른쪽: 음식 검색 + [음식 추가] → 먹은 음식(0.5~2인분) → 끼니 → [저장하기]
     검색: GET /record/meal/foods?q= (food_db, 1인분 기준) · 저장: POST /record/meal/save (foodId_n, servings_n, 직접 고친 kcal_n·carb_n·protein_n·fat_n, mealType, inputMethod)
     11/25 사진 음식 인식: 사진을 고르면 POST /record/meal/recognize (OpenAI, 키 OPENAI_API_KEY) → 주황 칸에 칩.
       초록 칩 = food_db에 있음 → 누르면 1인분으로 목록에. 파란 칩 = 없음 → GET /record/meal/gov?q= (식약처, 키 FOOD_API_KEY) 후보 + 먹은 g → foodName_n·foodKcal_n·foodCarb_n·foodProtein_n·foodFat_n
       키가 없으면(aiReady=false) 예전처럼 미리보기 + '준비 중' 문구. AI 결과는 자동 저장하지 않음 --%>
<bt:gnb active="record"/>
<main class="wrap page">
  <c:set var="recordTab" value="meal"/>
  <%@ include file="/WEB-INF/views/common/record-tabs.jspf" %>
  <%-- 11/20 비만두 안내 카드 --%>
  <%-- 11/25 안내 카드는 접어 두고 [비만두 식단 가이드 보기]를 누르면 펼침 --%>
  <div class="rc-guide rc-pc"><img src="${ctx}/img/char/rec-meal.png" alt="" width="180" height="140"><div class="rc-say"><b>먹은 음식을 사진이나 이름으로 추가해요</b><p>인분을 고르고, 칼로리·탄단지가 다르면 [수정]으로 바꿀 수 있어요. 끼니를 고르고 [저장하기]를 눌러 주세요.</p></div></div>
  <details class="rc-fold"><summary><img src="${ctx}/img/char/rec-meal.png" alt="">비만두 식단 가이드 보기</summary>
  <div class="rc-guide"><img src="${ctx}/img/char/rec-meal.png" alt="" width="180" height="140"><div class="rc-say"><b>먹은 음식을 사진이나 이름으로 추가해요</b><p>인분을 고르고, 칼로리·탄단지가 다르면 [수정]으로 바꿀 수 있어요. 끼니를 고르고 [저장하기]를 눌러 주세요.</p></div></div>
  </details>
  <form class="mu-cols" id="muForm" action="${ctx}/record/meal/save" method="post">
    <input type="hidden" name="inputMethod" id="muMethod" value="SEARCH">
    <input type="hidden" name="mealType" id="muMeal" value="">

    <div class="mu-col">
      <label class="drop mu-drop" id="muDrop">
        <input type="file" id="muFile" accept="image/*" hidden>
        <span class="mu-pick">
          <span class="plus">+</span>
          <b>음식 사진을 눌러서 고르세요</b>
          <span class="small muted">위에서 내려다본 사진이 가장 잘 인식돼요</span>
        </span>
        <img id="muImg" alt="고른 음식 사진" hidden>
        <span class="mu-chg" hidden>사진 바꾸기</span>
      </label>
      <p class="mu-ai small" id="muAi" hidden>사진 속 음식 자동 인식은 아직 준비 중이에요. 오른쪽에서 음식 이름을 찾아 추가해 주세요.</p>
      <div class="fa-box" id="faBox" aria-live="polite" hidden></div>

      <section class="mu-sec" aria-labelledby="mu-nut-h">
        <h2 id="mu-nut-h">이번 식사 영양</h2>
        <div id="muNut"><p class="mu-empty">음식을 고르면 칼로리와 탄단지가 여기 그래프로 나와요.</p></div>
      </section>

      <section class="mu-sec" aria-labelledby="mu-today-h">
        <h2 id="mu-today-h">오늘 기록한 식사</h2>
        <c:choose>
          <c:when test="${not empty meals}">
          <c:set var="todaySum" value="0"/>
          <ul class="mu-today">
            <c:forEach var="m" items="${meals}">
            <c:set var="todaySum" value="${todaySum + (m.kcal == null ? 0 : m.kcal)}"/>
            <li><span class="grow"><b>${fn:escapeXml(m.mealType)}</b>${fn:escapeXml(m.foods)}</span><span class="num">${m.kcal} kcal</span></li>
            </c:forEach>
          </ul>
          <p class="mu-sum"><span>오늘 합계</span><b class="num"><fmt:formatNumber value="${todaySum}"/> kcal</b></p>
          </c:when>
          <c:otherwise><p class="mu-empty">오늘 기록한 식사가 없어요.</p></c:otherwise>
        </c:choose>
        <%-- 11/24 하루 권장 칼로리 = 데일리 '내 범위'(kcalLow ~ kcalHigh). 남은 칼로리는 최대까지, 부족하면 최소까지, 넘으면 넘은 양 --%>
        <c:set var="sumK" value="${empty todaySum ? 0 : todaySum}"/>
        <c:choose>
          <c:when test="${kr != null and kr.kcalTarget != null and !kr.exerciseOnly}">
          <c:set var="lo" value="${kr.kcalLow}"/><c:set var="hi" value="${kr.kcalHigh}"/>
          <c:set var="mx" value="${(hi > sumK ? hi : sumK) * 1.25}"/>
          <c:set var="kst" value="${sumK lt lo ? 'low' : (sumK gt hi ? 'over' : 'ok')}"/>
          <div class="kc-box">
            <div class="kc-row"><span>하루 권장 칼로리</span><b class="num"><fmt:formatNumber value="${lo}" pattern="#,##0"/> ~ <fmt:formatNumber value="${hi}" pattern="#,##0"/> kcal</b></div>
            <div class="kc-bar s-${kst}"><span class="zone" style="left:${lo * 100 / mx}%;width:${(hi - lo) * 100 / mx}%"></span><span class="fill" style="width:${sumK * 100 / mx}%"></span></div>
            <div class="kc-ticks"><span style="left:0">0</span><span style="left:${lo * 100 / mx}%"><fmt:formatNumber value="${lo}" pattern="#,##0"/></span><span style="left:${hi * 100 / mx}%;margin-left:14px"><fmt:formatNumber value="${hi}" pattern="#,##0"/></span></div>
            <c:choose>
              <c:when test="${kst == 'low'}">
              <div class="kc-row kc-left s-low"><span>더 먹어야 할 칼로리 <small>(최소까지)</small></span><b class="num"><fmt:formatNumber value="${lo - sumK}" pattern="#,##0"/><small>kcal</small></b></div>
              <p class="kc-say">아직 권장 최소보다 적어요. <fmt:formatNumber value="${lo - sumK}" pattern="#,##0"/>kcal 이상 더 먹으면 오늘 데일리 칸이 초록이 돼요.</p>
              </c:when>
              <c:when test="${kst == 'over'}">
              <div class="kc-row kc-left s-over"><span>권장 최대보다</span><b class="num"><fmt:formatNumber value="${sumK - hi}" pattern="#,##0"/><small>kcal 넘음</small></b></div>
              <p class="kc-say">권장 최대보다 <fmt:formatNumber value="${sumK - hi}" pattern="#,##0"/>kcal 많이 먹었어요. 오늘 데일리 칸은 주황이에요.</p>
              </c:when>
              <c:otherwise>
              <div class="kc-row kc-left s-ok"><span>남은 칼로리 <small>(최대까지)</small></span><b class="num"><fmt:formatNumber value="${hi - sumK}" pattern="#,##0"/><small>kcal</small></b></div>
              <p class="kc-say">지금 권장 범위 안이에요. <fmt:formatNumber value="${hi - sumK}" pattern="#,##0"/>kcal까지는 더 먹어도 오늘 데일리 칸이 초록이에요.</p>
              </c:otherwise>
            </c:choose>
          </div>
          </c:when>
          <c:when test="${kr != null and kr.kcalTarget == null}"><p class="kc-say">체성분을 기록하면 하루 권장 칼로리와 남은 칼로리가 여기 나와요.</p></c:when>
        </c:choose>
      </section>
    </div>

    <div class="mu-col">
      <section class="mu-sec" aria-labelledby="mu-eat-h">
        <h2 id="mu-eat-h">먹은 음식</h2>
        <div class="mu-srow">
          <label class="mu-sbox" for="muQ">
            <svg viewBox="0 0 20 20" aria-hidden="true"><circle cx="8.5" cy="8.5" r="6" fill="none" stroke="currentColor" stroke-width="2"/><path d="M13 13l5 5" stroke="currentColor" stroke-width="2" stroke-linecap="round"/></svg>
            <input id="muQ" type="search" placeholder="음식 이름 검색 (예: 닭가슴살)" autocomplete="off" role="combobox" aria-expanded="false" aria-controls="muSug" aria-label="음식 이름 검색">
          </label>
          <button type="button" class="btn dark" id="muAdd">음식 추가</button>
          <div class="mu-sug" id="muSug" role="listbox" hidden></div>
        </div>
        <div id="muHidden" hidden></div>
        <div id="muList"><p class="mu-empty">음식 이름을 검색해서 추가하세요.</p></div>
        <div class="mu-row"><span class="muted">끼니</span>
          <div class="seg" id="muSeg"><button type="button">아침</button><button type="button">점심</button><button type="button">저녁</button><button type="button">간식</button></div>
        </div>
        <button class="btn dark full mu-save" type="submit" id="muSave" disabled>저장하기</button>
      </section>
    </div>
  </form>
</main>
<script>
(function () {
  const $ = id => document.getElementById(id);
  const ctx = '${ctx}', QTY = [0.5, 1, 1.5, 2];
  const AI = ${aiReady == true}, GOV = ${govReady == true};   // 11/25 키가 설정돼 있는지
  const q = $('muQ'), sug = $('muSug');
  let foods = [], hits = [], hi = 0, swap = -1, timer, seq = 0;
  const esc = s => String(s).replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
  const r1 = x => Math.round(x * 10) / 10;
  const num = v => v == null ? 0 : Number(v);

  // 끼니: 지금 시각으로 먼저 골라 둠 (4~10시 아침, 10~15시 점심, 15~21시 저녁, 그 밖 간식)
  const h = new Date().getHours();
  const def = h >= 4 && h < 10 ? 0 : h < 15 && h >= 10 ? 1 : h < 21 && h >= 15 ? 2 : 3;
  $('muSeg').children[def].classList.add('on');

  // 사진: 미리보기 + (키가 있으면) 음식 인식
  $('muFile').addEventListener('change', e => {
    const f = e.target.files[0]; if (!f) return;
    const img = $('muImg'); img.src = URL.createObjectURL(f); img.hidden = false;
    $('muDrop').classList.add('has'); document.querySelector('.mu-chg').hidden = false;
    $('muMethod').value = 'PHOTO';
    if (AI) recognize(f); else $('muAi').hidden = false;
  });

  // 11/20 탄단지 직접 수정: x.own = 고친 1인분 값 {kcal, carb, protein, fat} (없으면 food_db 값). 이번 기록에만 쓰고 food_db는 그대로
  const per = (x, k) => x.own ? x.own[k] : num(x[k]);
  const val = (x, k) => per(x, k) * x.qty;
  function totals() {
    let K = 0, C = 0, P = 0, F = 0;
    foods.forEach(x => { K += val(x, 'kcal'); C += val(x, 'carb'); P += val(x, 'protein'); F += val(x, 'fat'); });
    return {K, C, P, F};
  }
  function drawNut() {
    if (!foods.length) { $('muNut').innerHTML = '<p class="mu-empty">음식을 고르면 칼로리와 탄단지가 여기 그래프로 나와요.</p>'; return; }
    const {K, C, P, F} = totals(), kc = C * 4 + P * 4 + F * 9 || 1, pc = C * 4 / kc * 100, pp = P * 4 / kc * 100;
    const rows = [['탄수화물', C, C * 4, 'carb'], ['단백질', P, P * 4, 'prot'], ['지방', F, F * 9, 'fat']]
      .map(([n, g, k, c]) => '<div class="r ' + c + '"><span>' + n + '</span><span class="t"><i style="width:' + (k / kc * 100) + '%"></i></span><span class="g">' + r1(g) + 'g</span></div>').join('');
    $('muNut').innerHTML = '<div class="mu-nutb"><div class="mu-donut" role="img" aria-label="총 ' + Math.round(K) + 'kcal" style="background:conic-gradient(var(--mu-carb) 0 ' + pc + '%,var(--mu-prot) ' + pc + '% ' + (pc + pp) + '%,var(--mu-fat) ' + (pc + pp) + '% 100%)"><span><span><b class="num">' + Math.round(K).toLocaleString() + '</b><small>kcal</small></span></span></div>'
      + '<div class="mu-mac">' + rows + '<p class="small muted">비율 탄 ' + Math.round(pc) + ' : 단 ' + Math.round(pp) + ' : 지 ' + (100 - Math.round(pc) - Math.round(pp)) + '</p></div></div>';
  }
  function drawList() {
    $('muSave').disabled = !foods.length;
    drawHidden();
    if (!foods.length) { $('muList').innerHTML = '<p class="mu-empty">음식 이름을 검색해서 추가하세요.</p>'; return; }
    $('muList').innerHTML = '<div class="mu-foods">' + foods.map((x, i) =>
      '<div class="mu-food' + (x.own ? ' edited' : '') + '"><div class="n">' + nameHtml(x) + '</div><div class="kc num">' + Math.round(val(x, 'kcal')) + ' kcal</div>'
      + '<div class="m num"><span class="mac">' + macHtml(x) + '</span>'
      + '<button type="button" class="mu-edit-btn" data-edit="' + i + '" aria-expanded="' + !!x.open + '">수정</button>'
      + (x.gov ? '<span class="mu-gram">' + x.grams + 'g · 식약처 DB</span>'
        : '<span class="mu-qty" role="group" aria-label="' + esc(x.name) + ' 양">' + QTY.map(v => '<button type="button" data-i="' + i + '" data-v="' + v + '" aria-pressed="' + (x.qty === v) + '">' + v + '인분</button>').join('') + '</span>')
      + '<span class="mu-acts"><button type="button" class="mu-link" data-swap="' + i + '">바꾸기</button><button type="button" class="mu-link" data-del="' + i + '">빼기</button></span></div>' + (x.open ? edHtml(x, i) : '') + '</div>').join('') + '</div>';
  }
  const nameHtml = x => esc(x.name) + (x.own ? '<span class="mu-tag">직접 수정</span>' : '');
  const macHtml = x => '<span>탄 ' + r1(val(x, 'carb')) + 'g</span><span>단 ' + r1(val(x, 'protein')) + 'g</span><span>지 ' + r1(val(x, 'fat')) + 'g</span>';
  function edHtml(x, i) {
    const f = (k, lab, u) => '<label>' + lab + '<span class="in"><input type="number" inputmode="decimal" min="0" max="9999" step="' + (k === 'kcal' ? 1 : 0.1) + '" data-f="' + k + '" data-i="' + i + '" value="' + (k === 'kcal' ? Math.round(val(x, k)) : r1(val(x, k))) + '"><span class="u">' + u + '</span></span></label>';
    return '<div class="mu-ed"><div class="fs">' + f('kcal', '칼로리', 'kcal') + f('carb', '탄수화물', 'g') + f('protein', '단백질', 'g') + f('fat', '지방', 'g') + '</div>'
      + '<p class="h">지금 고른 <b>' + (x.gov ? x.grams + 'g' : x.qty + '인분') + '</b> 기준이에요. 탄단지를 바꾸면 칼로리도 같이 바뀌어요 (탄·단 1g = 4kcal, 지 1g = 9kcal). 이번 기록에만 적용되고 음식 목록 값은 그대로예요.</p>'
      + '<div class="act">' + (x.own ? '<button type="button" class="btn" data-reset="' + i + '">원래대로</button>' : '') + '<button type="button" class="btn dark" data-done="' + i + '">완료</button></div></div>';
  }
  // 입력 중에는 칸을 다시 그리지 않고(커서 유지) 글자·그래프·보낼 값만 바꾼다
  function syncRow(i) {
    const x = foods[i], row = $('muList').querySelectorAll('.mu-food')[i];
    row.classList.toggle('edited', !!x.own);
    row.querySelector('.n').innerHTML = nameHtml(x);
    row.querySelector('.kc').textContent = Math.round(val(x, 'kcal')) + ' kcal';
    row.querySelector('.mac').innerHTML = macHtml(x);
    drawNut(); drawHidden();
  }
  // 저장할 값: foodId_n, servings_n (+ 직접 고쳤으면 kcal_n·carb_n·protein_n·fat_n = 인분 곱한 값)
  // 11/25 식약처 음식(food_db에 없음): foodName_n + foodKcal_n·foodCarb_n·foodProtein_n·foodFat_n (먹은 g 기준 값)
  const GOVF = [['kcal', 'foodKcal_'], ['carb', 'foodCarb_'], ['protein', 'foodProtein_'], ['fat', 'foodFat_']];
  function drawHidden() {
    $('muHidden').innerHTML = foods.map((x, i) => x.gov
      ? '<input type="hidden" name="foodName_' + (i + 1) + '" value="' + esc(x.name) + '">' + GOVF.map(([k, p]) => '<input type="hidden" name="' + p + (i + 1) + '" value="' + r1(val(x, k)) + '">').join('')
      : '<input type="hidden" name="foodId_' + (i + 1) + '" value="' + x.id + '"><input type="hidden" name="servings_' + (i + 1) + '" value="' + x.qty + '">'
      + (x.own ? ['kcal', 'carb', 'protein', 'fat'].map(k => '<input type="hidden" name="' + k + '_' + (i + 1) + '" value="' + r1(val(x, k)) + '">').join('') : '')).join('');
  }
  function draw() { drawNut(); drawList(); }

  // 검색 (food_db)
  function drawSug() {
    const v = q.value.trim();
    if (!v) { sug.hidden = true; q.setAttribute('aria-expanded', 'false'); return; }
    sug.hidden = false; q.setAttribute('aria-expanded', 'true');
    hi = Math.min(hi, Math.max(hits.length - 1, 0));
    sug.innerHTML = hits.length ? hits.map((d, i) =>
      '<button type="button" role="option" class="' + (i === hi ? 'on' : '') + '" data-a="' + i + '"><span class="nm">' + esc(d.name) + '</span><span class="kc num">' + Math.round(num(d.kcal)) + ' kcal</span></button>').join('')
      : '<div class="none">"' + esc(v) + '"은(는) 음식 목록에 없어요. 다른 이름으로 찾아보세요.</div>';
  }
  function search() {
    const v = q.value.trim(), my = ++seq;
    if (!v) { hits = []; drawSug(); return; }
    fetch(ctx + '/record/meal/foods?q=' + encodeURIComponent(v), {credentials: 'same-origin'})
      .then(r => r.ok && !r.redirected ? r.json() : [])
      .then(list => { if (my === seq) { hits = list; hi = 0; drawSug(); } })
      .catch(() => {});
  }
  function pick(i) {
    const d = hits[i]; if (!d) return;
    const f = Object.assign({}, d, {qty: 1});
    if (swap >= 0) { foods[swap] = f; swap = -1; } else foods.push(f);
    q.value = ''; q.placeholder = '음식 이름 검색 (예: 닭가슴살)'; hits = []; drawSug(); draw();
  }
  q.addEventListener('input', () => { clearTimeout(timer); timer = setTimeout(search, 200); });
  q.addEventListener('keydown', e => {
    if (e.key === 'ArrowDown') { e.preventDefault(); hi = Math.min(hi + 1, hits.length - 1); drawSug(); }
    else if (e.key === 'ArrowUp') { e.preventDefault(); hi = Math.max(hi - 1, 0); drawSug(); }
    else if (e.key === 'Enter') { e.preventDefault(); if (hits.length) pick(hi); }
    else if (e.key === 'Escape') { q.value = ''; swap = -1; q.placeholder = '음식 이름 검색 (예: 닭가슴살)'; hits = []; drawSug(); }
  });
  $('muAdd').addEventListener('click', () => { if (hits.length) pick(hi); else if (q.value.trim()) search(); else q.focus(); });
  sug.addEventListener('click', e => { const b = e.target.closest('[data-a]'); if (b) pick(+b.dataset.a); });
  document.addEventListener('click', e => { if (!e.target.closest('.mu-srow')) sug.hidden = true; });

  // 탄단지 직접 수정: 탄단지를 바꾸면 바뀐 만큼 칼로리도 같이 (탄·단 4, 지 9kcal/g)
  $('muList').addEventListener('input', e => {
    const t = e.target.closest('[data-f]'); if (!t) return;
    const i = +t.dataset.i, x = foods[i], k = t.dataset.f, v = Math.min(9999, Math.max(0, parseFloat(t.value) || 0));
    const own = x.own ? Object.assign({}, x.own) : {kcal: num(x.kcal), carb: num(x.carb), protein: num(x.protein), fat: num(x.fat)};
    const old = own[k] * x.qty;
    own[k] = v / x.qty;
    if (k !== 'kcal') {
      own.kcal = Math.max(0, own.kcal + (v - old) * (k === 'fat' ? 9 : 4) / x.qty);
      t.closest('.mu-ed').querySelector('[data-f=kcal]').value = Math.round(own.kcal * x.qty);
    }
    x.own = own; syncRow(i);
  });

  // 인분·수정·바꾸기·빼기
  $('muList').addEventListener('click', e => {
    const ed = e.target.closest('[data-edit]'); if (ed) { const x = foods[+ed.dataset.edit]; x.open = !x.open; draw(); return; }
    const dn = e.target.closest('[data-done]'); if (dn) { foods[+dn.dataset.done].open = false; draw(); return; }
    const rs = e.target.closest('[data-reset]'); if (rs) { foods[+rs.dataset.reset].own = null; draw(); return; }
    const v = e.target.closest('[data-v]'); if (v) { foods[+v.dataset.i].qty = +v.dataset.v; draw(); return; }
    const sw = e.target.closest('[data-swap]'); if (sw) { swap = +sw.dataset.swap; q.placeholder = foods[swap].name + ' 대신 넣을 음식 검색'; q.focus(); return; }
    const dl = e.target.closest('[data-del]'); if (dl) { foods.splice(+dl.dataset.del, 1); draw(); }
  });

  // ---------- 11/25 사진 음식 인식 ----------
  // 사진 → POST /record/meal/recognize → 칩. 초록 = 음식 목록(food_db)에 있음, 파랑 = 없음 → 식약처 후보 + 먹은 g
  const box = $('faBox'), HEAD = '<span class="fa-tag">AI 인식</span>';
  let ai = [], aiSeq = 0, lastPhoto = null, govOpen = -1, govHits = null, govSeq = 0, govPick = 0, govG = 100, govMsg = '';
  const getJson = r => r.json().catch(() => ({})).then(j => ({ok: r.ok && !r.redirected, j}));

  // 큰 사진은 긴 변 1280px JPEG로 줄여서 보냄 (전송·인식 시간 줄이기). 못 읽으면 원본
  function shrink(f) {
    return new Promise(res => {
      const im = new Image(), u = URL.createObjectURL(f);
      im.onload = () => {
        const s = Math.min(1, 1280 / Math.max(im.width, im.height)), c = document.createElement('canvas');
        c.width = Math.round(im.width * s); c.height = Math.round(im.height * s);
        c.getContext('2d').drawImage(im, 0, 0, c.width, c.height); URL.revokeObjectURL(u);
        c.toBlob(b => res(b || f), 'image/jpeg', 0.85);
      };
      im.onerror = () => { URL.revokeObjectURL(u); res(f); };
      im.src = u;
    });
  }
  function recognize(f) {
    lastPhoto = f; const my = ++aiSeq; ai = []; govOpen = -1;
    box.hidden = false;
    box.innerHTML = '<p class="fa-h"><span class="fa-spin" aria-hidden="true"></span> 사진 속 음식을 찾고 있어요 ' + HEAD + '</p>'
      + '<p class="fa-p">보통 5~15초 걸려요. 기다리는 동안 오른쪽에서 직접 검색해서 넣어도 돼요. 사진은 음식 이름을 찾는 데만 쓰고 바디톡에 저장하지 않아요.</p>';
    shrink(f).then(b => { const fd = new FormData(); fd.append('file', b, b.type === 'image/jpeg' ? 'meal.jpg' : (f.name || 'meal')); return fetch(ctx + '/record/meal/recognize', {method: 'POST', body: fd, credentials: 'same-origin'}); })
      .then(getJson)
      .then(({ok, j}) => { if (my !== aiSeq) return; if (!ok) { aiFail(j.message); return; } ai = (j.foods || []).map(x => ({name: x.name, match: x.match, done: false})); drawAi(); })
      .catch(() => { if (my === aiSeq) aiFail(); });
  }
  function aiFail(msg) {
    box.innerHTML = '<p class="fa-h">사진 속 음식을 찾지 못했어요 ' + HEAD + '</p><p class="fa-p">' + esc(msg || '잠시 뒤 다시 시도하거나 오른쪽에서 음식 이름을 검색해 주세요.') + '</p>'
      + '<div class="fa-acts"><button type="button" class="btn" data-ai="retry">다시 인식</button></div>';
  }
  function drawAi() {
    if (!ai.length) {
      box.innerHTML = '<p class="fa-h">사진에서 음식을 찾지 못했어요 ' + HEAD + '</p><p class="fa-p">다른 사진을 고르거나 오른쪽에서 음식 이름을 검색해 주세요.</p>'
        + '<div class="fa-acts"><button type="button" class="btn" data-ai="retry">다시 인식</button></div>';
      return;
    }
    const left = ai.filter(x => x.match && !x.done).length;
    const chips = ai.map((x, i) => {
      // 11/25 칩에는 실제로 들어갈 이름(음식 목록 이름)만. AI가 부른 이름이 다르면 마우스를 올렸을 때 보여 줌
      const label = x.match ? x.match.name : x.name, said = label !== x.name ? ' title="사진에서 찾은 이름: ' + esc(x.name) + '"' : '';
      return '<button type="button" class="fa-chip ' + (x.match ? 'db' : 'gov') + (x.done ? ' done' : '') + (i === govOpen ? ' open' : '') + '" data-chip="' + i + '"'
        + said + (x.done ? ' aria-disabled="true"' : '') + '>' + (x.done ? '✓ ' : '') + esc(label) + '</button>';
    }).join('');
    box.innerHTML = '<p class="fa-h">AI가 찾은 음식 ' + ai.length + '개 ' + HEAD + '</p>'
      + '<p class="fa-p">눌러서 오른쪽 목록에 넣어요. 사진만으로는 먹은 양을 알 수 없어서 <b>1인분</b>으로 넣고, 인분은 오른쪽에서 바꿀 수 있어요.</p>'
      + '<div class="fa-chips">' + chips + '</div>' + (govOpen >= 0 ? govHtml() : '')
      + '<div class="fa-acts">' + (left > 1 ? '<button type="button" class="btn dark" data-ai="all">음식 목록에 있는 ' + left + '개 모두 추가</button>' : '')
      + '<button type="button" class="btn" data-ai="retry">다시 인식</button></div>';
  }
  function addAi(i) { const x = ai[i]; if (!x || x.done || !x.match) return; foods.push(Object.assign({}, x.match, {qty: 1})); x.done = true; }

  // 식약처 후보: 값은 기준량(보통 100g) 기준이라 먹은 g을 받아서 계산
  const govKcal = () => { const d = govHits && govHits[govPick]; return d ? Math.round(num(d.kcal) * govG / (num(d.baseG) || 100)) : 0; };
  function openGov(i) {
    govOpen = i; govHits = null; govMsg = ''; govPick = 0; govG = 100; drawAi();
    const my = ++govSeq;
    fetch(ctx + '/record/meal/gov?q=' + encodeURIComponent(ai[i].name), {credentials: 'same-origin'})
      .then(getJson)
      .then(({ok, j}) => { if (my !== govSeq) return; if (ok && Array.isArray(j)) govHits = j; else { govHits = []; govMsg = j.message || ''; } drawAi(); })
      .catch(() => { if (my === govSeq) { govHits = []; govMsg = '식약처 영양 DB에서 찾지 못했어요. 잠시 뒤 다시 시도해 주세요'; drawAi(); } });
  }
  function govHtml() {
    const x = ai[govOpen], h = '<div class="fa-gov"><h4>' + esc(x.name) + ' · 식약처 영양 DB 후보</h4>';
    if (govHits == null) return h + '<p class="fa-p">찾고 있어요…</p></div>';
    if (!govHits.length) return h + '<p class="fa-p">' + esc(govMsg || '"' + x.name + '"은(는) 식약처 영양 DB에도 없어요. 오른쪽에서 비슷한 이름으로 검색해 주세요.') + '</p>'
      + '<div class="row2"><button type="button" class="btn dark" data-ai="gsearch">"' + esc(x.name) + '" 음식 목록에서 검색</button><button type="button" class="btn" data-ai="gclose" style="margin-left:auto">닫기</button></div></div>';
    return h + govHits.map((d, k) => '<label><span><input type="radio" name="faG" form="faNone" value="' + k + '"' + (k === govPick ? ' checked' : '') + '> <b>' + esc(d.name) + '</b>'
        + (d.maker ? ' <small>' + esc(d.maker) + '</small>' : '') + '</span><span class="num">' + esc(d.baseG) + 'g 기준 · ' + Math.round(num(d.kcal)) + 'kcal · 탄 ' + r1(num(d.carb))
        + ' · 단 ' + r1(num(d.protein)) + ' · 지 ' + r1(num(d.fat)) + '</span></label>').join('')
      + '<div class="row2">먹은 양 <input type="number" id="faGram" form="faNone" inputmode="numeric" min="1" max="2000" step="10" value="' + govG + '" aria-label="먹은 양 (g)"> g → <b class="num" id="faKc">' + govKcal() + ' kcal</b>'
      + '<button type="button" class="btn dark" data-ai="gadd" style="margin-left:auto">목록에 추가</button></div></div>';
  }
  function govAdd() {
    const d = govHits && govHits[govPick], x = ai[govOpen]; if (!d || !x) return;
    if (!(govG > 0)) { $('faGram').focus(); return; }
    const r = govG / (num(d.baseG) || 100);
    foods.push({id: null, gov: true, grams: govG, name: d.name, kcal: num(d.kcal) * r, carb: num(d.carb) * r, protein: num(d.protein) * r, fat: num(d.fat) * r, qty: 1});
    x.done = true; govOpen = -1; draw(); drawAi();
  }
  box.addEventListener('click', e => {
    const a = e.target.closest('[data-ai]');
    if (a) {
      const v = a.dataset.ai;
      if (v === 'retry') { if (lastPhoto) recognize(lastPhoto); }
      else if (v === 'all') { ai.forEach((_, i) => addAi(i)); draw(); drawAi(); }
      else if (v === 'gadd') govAdd();
      else if (v === 'gclose') { govOpen = -1; drawAi(); }
      else if (v === 'gsearch') { const x = ai[govOpen]; if (x) { q.value = x.name; q.focus(); search(); } }   // 11/25 오른쪽 검색칸에 이름을 채워서 바로 검색
      return;
    }
    const c = e.target.closest('[data-chip]'); if (!c) return;
    const i = +c.dataset.chip, x = ai[i]; if (!x || x.done) return;
    if (x.match) { addAi(i); draw(); drawAi(); return; }
    if (!GOV) { q.value = x.name; q.focus(); search(); return; }   // 식약처 키가 없으면 검색칸으로
    if (govOpen === i) { govOpen = -1; drawAi(); } else openGov(i);
  });
  box.addEventListener('change', e => { if (e.target.name === 'faG') { govPick = +e.target.value; $('faKc').textContent = govKcal() + ' kcal'; } });
  box.addEventListener('input', e => { if (e.target.id === 'faGram') { govG = Math.min(2000, Math.max(0, parseFloat(e.target.value) || 0)); $('faKc').textContent = govKcal() + ' kcal'; } });
  box.addEventListener('keydown', e => { if (e.key === 'Enter' && e.target.id === 'faGram') { e.preventDefault(); govAdd(); } });

  $('muForm').addEventListener('submit', e => {
    if (!foods.length) { e.preventDefault(); return; }
    const on = $('muSeg').querySelector('.on');
    $('muMeal').value = on ? on.textContent : '';
  });
})();
</script>
</main>
</body>
</html>
