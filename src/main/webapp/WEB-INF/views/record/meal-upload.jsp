<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="식단 사진 올리기"/></head>
<body>
<%-- S-08 식단 사진 올리기 (11/19 배치 변경)
     왼쪽: 사진 → 이번 식사 영양(도넛·탄단지) → 오늘 기록한 식사 / 오른쪽: 음식 검색 + [음식 추가] → 먹은 음식(0.5~2인분) → 끼니 → [저장하기]
     검색: GET /record/meal/foods?q= (food_db, 1인분 기준) · 저장: POST /record/meal/save (foodId_n, servings_n, mealType, from=upload)
     TODO(AI): 사진 속 음식 자동 인식(FastAPI)이 연결되면 사진을 고른 뒤 결과를 muAdd()로 목록에 넣기. 지금은 사진은 미리보기만 하고 서버로 보내지 않음 --%>
<bt:gnb active="record"/>
<main class="wrap page">
  <a class="back" href="${ctx}/record/meal">‹ 식단</a>
  <div class="phead tight"><div><h1>식단 사진 올리기</h1><p class="sub">한 장에 여러 음식이 있어도 괜찮아요. 사진 없이 이름으로 찾아도 돼요.</p></div></div>

  <form class="mu-cols" id="muForm" action="${ctx}/record/meal/save" method="post">
    <input type="hidden" name="from" value="upload">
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

  function totals() {
    let K = 0, C = 0, P = 0, F = 0;
    foods.forEach(x => { K += num(x.kcal) * x.qty; C += num(x.carb) * x.qty; P += num(x.protein) * x.qty; F += num(x.fat) * x.qty; });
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
    $('muHidden').innerHTML = foods.map((x, i) => '<input type="hidden" name="foodId_' + (i + 1) + '" value="' + x.id + '"><input type="hidden" name="servings_' + (i + 1) + '" value="' + x.qty + '">').join('');
    if (!foods.length) { $('muList').innerHTML = '<p class="mu-empty">음식 이름을 검색해서 추가하세요.</p>'; return; }
    $('muList').innerHTML = '<div class="mu-foods">' + foods.map((x, i) =>
      '<div class="mu-food"><div class="n">' + esc(x.name) + '</div><div class="kc num">' + Math.round(num(x.kcal) * x.qty) + ' kcal</div>'
      + '<div class="m num"><span>탄 ' + r1(num(x.carb) * x.qty) + 'g</span><span>단 ' + r1(num(x.protein) * x.qty) + 'g</span><span>지 ' + r1(num(x.fat) * x.qty) + 'g</span>'
      + '<span class="mu-qty" role="group" aria-label="' + esc(x.name) + ' 양">' + QTY.map(v => '<button type="button" data-i="' + i + '" data-v="' + v + '" aria-pressed="' + (x.qty === v) + '">' + v + '인분</button>').join('') + '</span>'
      + '<button type="button" class="mu-link" data-swap="' + i + '">바꾸기</button><button type="button" class="mu-link" data-del="' + i + '">빼기</button></div></div>').join('') + '</div>';
  }
  function draw() { drawNut(); drawList(); }

  // 검색 (food_db)
  function drawSug() {
    const v = q.value.trim();
    if (!v) { sug.hidden = true; q.setAttribute('aria-expanded', 'false'); return; }
    sug.hidden = false; q.setAttribute('aria-expanded', 'true');
    hi = Math.min(hi, Math.max(hits.length - 1, 0));
    sug.innerHTML = hits.length ? hits.map((d, i) =>
      '<button type="button" role="option" class="' + (i === hi ? 'on' : '') + '" data-a="' + i + '"><span class="nm">' + esc(d.name) + '</span><span class="kc num">' + Math.round(num(d.kcal)) + ' kcal</span>'
      + '<span class="mm num">1인분' + (d.portion ? ' ' + esc(d.portion) : '') + ' · 탄 ' + num(d.carb) + 'g · 단 ' + num(d.protein) + 'g · 지 ' + num(d.fat) + 'g</span></button>').join('')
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

  // 인분·바꾸기·빼기
  $('muList').addEventListener('click', e => {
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
</body>
</html>
