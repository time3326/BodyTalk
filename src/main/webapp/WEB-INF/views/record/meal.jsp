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
</style>
</head>
<body>
<%-- S-10 식단 기록 (11/19 식단 사진 올리기 화면을 식단 탭으로 합침. 예전 남은 칼로리·탄단지 카드, '사진으로 기록' 버튼 삭제)
     왼쪽: 사진 → 이번 식사 영양(도넛·탄단지) → 오늘 기록한 식사(mealsToday) / 오른쪽: 음식 검색 + [음식 추가] → 먹은 음식(0.5~2인분) → 끼니 → [저장하기]
     검색: GET /record/meal/foods?q= (food_db, 1인분 기준) · 저장: POST /record/meal/save (foodId_n, servings_n, 직접 고친 kcal_n·carb_n·protein_n·fat_n, mealType, inputMethod)
     TODO(AI): 사진 속 음식 자동 인식(FastAPI)이 연결되면 사진을 고른 뒤 결과를 목록(foods)에 넣기. 지금은 사진은 미리보기만 하고 서버로 보내지 않음 --%>
<bt:gnb active="record"/>
<main class="wrap page">
  <c:set var="recordTab" value="meal"/>
  <%@ include file="/WEB-INF/views/common/record-tabs.jspf" %>
  <%-- 11/20 비만두 안내 카드 --%>
  <div class="rc-guide"><img src="${ctx}/img/char/rec-meal.png" alt="" width="180" height="140"><div class="rc-say"><b>먹은 음식을 사진이나 이름으로 추가해요</b><p>인분을 고르고, 칼로리·탄단지가 다르면 [수정]으로 바꿀 수 있어요. 끼니를 고르고 [저장하기]를 눌러 주세요.</p></div></div>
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
  const q = $('muQ'), sug = $('muSug');
  let foods = [], hits = [], hi = 0, swap = -1, timer, seq = 0;
  const esc = s => String(s).replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
  const r1 = x => Math.round(x * 10) / 10;
  const num = v => v == null ? 0 : Number(v);

  // 끼니: 지금 시각으로 먼저 골라 둠 (4~10시 아침, 10~15시 점심, 15~21시 저녁, 그 밖 간식)
  const h = new Date().getHours();
  const def = h >= 4 && h < 10 ? 0 : h < 15 && h >= 10 ? 1 : h < 21 && h >= 15 ? 2 : 3;
  $('muSeg').children[def].classList.add('on');

  // 사진: 미리보기만 (AI 연결 전)
  $('muFile').addEventListener('change', e => {
    const f = e.target.files[0]; if (!f) return;
    const img = $('muImg'); img.src = URL.createObjectURL(f); img.hidden = false;
    $('muDrop').classList.add('has'); document.querySelector('.mu-chg').hidden = false;
    $('muAi').hidden = false; $('muMethod').value = 'PHOTO';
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
      + '<span class="mu-qty" role="group" aria-label="' + esc(x.name) + ' 양">' + QTY.map(v => '<button type="button" data-i="' + i + '" data-v="' + v + '" aria-pressed="' + (x.qty === v) + '">' + v + '인분</button>').join('') + '</span>'
      + '<span class="mu-acts"><button type="button" class="mu-link" data-swap="' + i + '">바꾸기</button><button type="button" class="mu-link" data-del="' + i + '">빼기</button></span></div>' + (x.open ? edHtml(x, i) : '') + '</div>').join('') + '</div>';
  }
  const nameHtml = x => esc(x.name) + (x.own ? '<span class="mu-tag">직접 수정</span>' : '');
  const macHtml = x => '<span>탄 ' + r1(val(x, 'carb')) + 'g</span><span>단 ' + r1(val(x, 'protein')) + 'g</span><span>지 ' + r1(val(x, 'fat')) + 'g</span>';
  function edHtml(x, i) {
    const f = (k, lab, u) => '<label>' + lab + '<span class="in"><input type="number" inputmode="decimal" min="0" max="9999" step="' + (k === 'kcal' ? 1 : 0.1) + '" data-f="' + k + '" data-i="' + i + '" value="' + (k === 'kcal' ? Math.round(val(x, k)) : r1(val(x, k))) + '"><span class="u">' + u + '</span></span></label>';
    return '<div class="mu-ed"><div class="fs">' + f('kcal', '칼로리', 'kcal') + f('carb', '탄수화물', 'g') + f('protein', '단백질', 'g') + f('fat', '지방', 'g') + '</div>'
      + '<p class="h">지금 고른 <b>' + x.qty + '인분</b> 기준이에요. 탄단지를 바꾸면 칼로리도 같이 바뀌어요 (탄·단 1g = 4kcal, 지 1g = 9kcal). 이번 기록에만 적용되고 음식 목록 값은 그대로예요.</p>'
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
  function drawHidden() {
    $('muHidden').innerHTML = foods.map((x, i) => '<input type="hidden" name="foodId_' + (i + 1) + '" value="' + x.id + '"><input type="hidden" name="servings_' + (i + 1) + '" value="' + x.qty + '">'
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
