<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="운동 기록"/></head>
<body>
<%-- S-11 운동 기록 (record_exercise_01) · 값: catalog (exercise_db), todayEx (오늘 exercise_log). 11/20 A안: 왼쪽 체크 → [운동 추가]로 오른쪽 "아직 저장 전" 칸에 담고 → [저장]이 담은 운동(exerciseId + min_{번호})만 보냄. 소모 kcal = MET × 체중 × 시간 --%>
<bt:gnb active="record"/>
<main class="wrap page">
  <c:set var="recordTab" value="exercise"/>
  <%@ include file="/WEB-INF/views/common/record-tabs.jspf" %>
  <div class="grid-main">
    <div class="stack">
      <div class="row">
        <div class="field" style="flex:1;min-width:200px"><input id="exQ" type="search" placeholder="운동 이름 검색" autocomplete="off" aria-label="운동 이름 검색"></div>
        <div class="chips" data-single="cat" id="exCat"><button type="button" class="chip on" data-cat="">전체</button><button type="button" class="chip" data-cat="근력">근력</button><button type="button" class="chip" data-cat="유산소">유산소</button><button type="button" class="chip" data-cat="맨몸">맨몸</button></div>
      </div>
      <div class="box mt8">
        <h2 id="exTitle">기본 운동</h2>
        <c:choose>
          <c:when test="${not empty catalog}">
          <ul class="list check-list" style="columns:2;column-gap:32px">
            <c:forEach var="e" items="${catalog}">
            <li style="break-inside:avoid" data-cat="${fn:escapeXml(e.category)}" data-name="${fn:escapeXml(e.name)}" data-met="${e.met}"><label class="check grow"><input type="checkbox" value="${e.id}" data-min="ex-min-${e.id}"><span>${fn:escapeXml(e.name)}</span></label>
              <span class="ex-min"><input id="ex-min-${e.id}" type="number" value="${e.minutes}" min="1" max="600" inputmode="numeric" aria-label="${fn:escapeXml(e.name)} 운동 시간(분)" disabled>분</span>
              <c:if test="${not empty e.videoUrl}"><a class="vid" href="${fn:escapeXml(e.videoUrl)}" target="_blank" rel="noopener">영상</a></c:if></li>
            </c:forEach>
          </ul>
          <p class="first-empty" id="exNone" hidden>찾는 운동이 없어요. 다른 이름이나 분류로 찾아보세요.</p>
          </c:when>
          <c:otherwise><p class="first-empty">운동 목록을 불러오지 못했어요.</p></c:otherwise>
        </c:choose>
      </div>
    </div>
    <form class="box" id="exForm" action="${ctx}/record/exercise/save" method="post">
      <h2>오늘 한 운동</h2>
      <button type="button" class="btn full ex-add" id="exAdd" disabled>운동 추가</button>
      <div class="ex-pend" id="exPendBox" hidden>
        <p class="ex-pend-h">추가한 운동 · 아직 저장 전</p>
        <ul class="list" id="exPend"></ul>
      </div>
      <div id="exSend" hidden></div>
      <c:choose>
        <c:when test="${not empty todayEx}">
        <c:set var="sum" value="0"/>
        <ul class="list">
          <c:forEach var="e" items="${todayEx}">
          <c:set var="sum" value="${sum + (e.kcal == null ? 0 : e.kcal)}"/>
          <li class="ex-today"><span class="grow">${fn:escapeXml(e.name)}</span><span class="r num">${fn:escapeXml(e.amount)}<c:if test="${e.kcal != null}"> · ${e.kcal}kcal</c:if></span>
            <button type="submit" class="ex-del" form="exDel" name="logId" value="${e.id}" aria-label="${fn:escapeXml(e.name)} 기록 삭제">삭제</button></li>
          </c:forEach>
        </ul>
        <p class="hint num mt8">예상 소모 약 ${sum}kcal · MET 기준</p>
        </c:when>
        <c:otherwise><p class="first-empty" id="exEmpty">아직 저장한 운동이 없어요. 왼쪽에서 고르고 [운동 추가]를 눌러 주세요.</p></c:otherwise>
      </c:choose>
      <button class="btn dark full mt16" id="exSave" type="submit" disabled>저장</button>
    </form>
    <form id="exDel" action="${ctx}/record/exercise/delete" method="post" hidden></form>
  </div>
</main>
<script>
  // 11/20 A안: 왼쪽에서 체크(+시간) → [운동 추가] → 오른쪽 "아직 저장 전" 칸 → [저장]
  (function () {
    var checks = document.querySelectorAll('input[data-min]');
    var add = document.getElementById('exAdd'), save = document.getElementById('exSave');
    var box = document.getElementById('exPendBox'), list = document.getElementById('exPend'), send = document.getElementById('exSend');
    var weight = ${exWeight}; // 최근 체중(kg), 없으면 60 — 서버 저장 계산과 같은 값
    var pend = {}, order = []; // 담은 운동 {번호: 분}, 담은 순서
    function sync(cb) { var m = document.getElementById(cb.dataset.min); m.disabled = !cb.checked; m.parentNode.classList.toggle('on', cb.checked); }
    function checkedCount() { var n = 0; checks.forEach(function (cb) { if (cb.checked) n++; }); return n; }
    function drawAdd() { var n = checkedCount(); add.disabled = n === 0; add.textContent = n ? '운동 ' + n + '개 추가' : '운동 추가'; }
    function el(tag, cls, txt) { var e = document.createElement(tag); if (cls) e.className = cls; if (txt != null) e.textContent = txt; return e; }
    function hidden(name, val) { var i = document.createElement('input'); i.type = 'hidden'; i.name = name; i.value = val; return i; }
    function drawPend() {
      list.textContent = ''; send.textContent = '';
      order.forEach(function (id) {
        var cb = document.querySelector('input[data-min][value="' + id + '"]'), li = cb.closest('li');
        var met = parseFloat(li.dataset.met), min = pend[id];
        var row = el('li', 'ex-today');
        row.appendChild(el('span', 'grow', li.dataset.name));
        row.appendChild(el('span', 'r num', min + '분' + (met ? ' · ' + Math.floor(Math.round(met * weight * min / 6) / 10) + 'kcal' : '')));
        var x = el('button', 'ex-del', '빼기'); x.type = 'button'; x.dataset.id = id; x.setAttribute('aria-label', li.dataset.name + ' 빼기');
        row.appendChild(x); list.appendChild(row);
        send.appendChild(hidden('exerciseId', id)); send.appendChild(hidden('min_' + id, min));
      });
      box.hidden = order.length === 0;
      save.disabled = order.length === 0;
      save.textContent = order.length ? '저장 (' + order.length + '개)' : '저장';
    }
    checks.forEach(function (cb) { cb.addEventListener('change', function () { sync(cb); drawAdd(); }); sync(cb); });
    add.addEventListener('click', function () {
      checks.forEach(function (cb) {
        if (!cb.checked) return;
        var m = document.getElementById(cb.dataset.min), v = parseInt(m.value, 10);
        if (!(v >= 1)) v = 1; if (v > 600) v = 600;
        if (!(cb.value in pend)) order.push(cb.value);
        pend[cb.value] = v; // 같은 운동을 다시 담으면 시간만 바꾼다
        cb.checked = false; sync(cb);
      });
      drawAdd(); drawPend();
    });
    list.addEventListener('click', function (e) {
      var b = e.target.closest('[data-id]'); if (!b) return;
      delete pend[b.dataset.id]; order = order.filter(function (i) { return i !== b.dataset.id; });
      drawPend();
    });
    drawAdd(); drawPend();
  })();

  // 11/20 검색칸 + 분류(전체·근력·유산소·맨몸): 화면 안에서 목록을 거른다. 가려진 운동도 체크는 그대로 남는다
  (function () {
    var q = document.getElementById('exQ'), cats = document.getElementById('exCat'), none = document.getElementById('exNone');
    var items = document.querySelectorAll('.check-list li[data-name]');
    if (!q || !cats || !items.length) return;
    var cat = '';
    function norm(s) { return (s || '').replace(/\s+/g, '').toLowerCase(); }
    function filter() {
      var k = norm(q.value), shown = 0;
      items.forEach(function (li) {
        var ok = (!cat || li.dataset.cat === cat) && (!k || norm(li.dataset.name).indexOf(k) >= 0);
        li.hidden = !ok; if (ok) shown++;
      });
      if (none) none.hidden = shown > 0;
    }
    q.addEventListener('input', filter);
    q.addEventListener('keydown', function (e) { if (e.key === 'Enter') e.preventDefault(); });
    cats.addEventListener('click', function (e) {
      var b = e.target.closest('[data-cat]'); if (!b) return;
      cat = b.dataset.cat; filter();
      var t = document.getElementById('exTitle'); if (t) t.textContent = cat || '기본 운동'; // 분류를 누르면 제목도 그 분류 이름으로
    });
  })();
</script>
</body>
</html>
