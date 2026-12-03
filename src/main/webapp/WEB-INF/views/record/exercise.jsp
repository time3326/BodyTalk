<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="운동 기록"/>
<style>
/* 12/03 운동 탭 새 색 (식단 탭과 같은 초록 톤) — 웹·앱 같이 */
/* 분류 칩: 원래 흰 칩 그대로, 누른 칩만 흰 바탕 + 초록 테두리 + 검정 글씨 (불러오기·저장 버튼과 같은 모양) */
#exCat .chip{height:36px;padding:0 16px;font-size:14px}
#exCat .chip.on{background:#E6F4EF;border:1px solid #0B7A5F;color:#075C47;font-weight:700;box-shadow:inset 0 0 0 1px #0B7A5F}   /* 12/03 끼니·AI 코치 장소 칩과 같게 */
/* [저장]: 식단 [끼니 저장]과 같은 흰 바탕 + 초록 테두리 + 검정 글씨 */
#exSave,#exSave:disabled{background:#fff;border:1.5px solid #0B7A5F;color:var(--ink);font-weight:700;height:52px;border-radius:12px;opacity:1}
/* 웹(2칸)일 때 오른쪽 '오늘 한 운동' 위 줄을 왼쪽 '기본 운동' 위 줄 높이에 맞춤 (검색칸 46px + 간격 12px + 8px) */
@media (min-width:901px){#exForm{margin-top:66px}}
</style>
</head>
<body>
<%-- S-11 운동 기록 (record_exercise_01) · 값: catalog (exercise_db), todayEx (오늘 exercise_log), exWeight(최근 체중). 11/20: 왼쪽 체크 → 바로 오른쪽 "추가한 운동 · 아직 저장 전" 칸 → 양 입력(세트×횟수 sets_/reps_, 세트×초 sets_/sec_, 분 min_) → [저장 (n개)] --%>
<bt:gnb active="record"/>
<main class="wrap page">
  <c:set var="recordTab" value="exercise"/>
  <%@ include file="/WEB-INF/views/common/record-tabs.jspf" %>
  <%-- 11/20 비만두 안내 카드 --%>
  <%-- 11/25 안내 카드는 접어 두고 [비만두 운동 가이드 보기]를 누르면 펼침 --%>
  <%-- 12/03 웹: 비만두 그림 + 이 화면에서 할 수 있는 것 5칸 (휴대폰은 아래 접기 줄) --%>
  <div class="rc-web rc-pc"><img src="${ctx}/img/char/rec-exercise.png" alt="" width="180" height="140"><div class="rw-body">
    <p class="rw-h"><b>비만두 운동 가이드</b><span>이 화면에서 할 수 있는 것</span></p>
    <ul class="rw-list">
      <li><b>찾기</b><span>이름으로 검색하거나 전체·근력·유산소·맨몸으로 골라 봐요.</span></li>
      <li><b>체크</b><span>운동을 체크하면 오른쪽 '추가한 운동 · 아직 저장 전' 칸에 담겨요.</span></li>
      <li><b>양 고치기</b><span>세트×횟수나 시간(분)을 바꾸면 소모 칼로리가 바로 바뀌어요.<br>[빼기]로 뺄 수 있어요.</span></li>
      <li><b>영상</b><span>[영상]을 누르면 자세를 볼 수 있어요.</span></li>
      <li><b>저장</b><span>[저장]을 누르면 오늘 한 운동에 들어가요.<br>잘못 넣었으면 [삭제]해요.</span></li>
    </ul>
  </div></div>
  <details class="rc-fold"><summary><span class="rf-av"><img src="${ctx}/img/char/rec-exercise-face.png" alt=""></span><span class="rf-tx"><b>비만두 운동 가이드</b><small>체크하면 바로 아래에 담겨요</small></span><span class="rf-ch" aria-hidden="true"><svg viewBox="0 0 24 24"><path d="M6 9l6 6 6-6"/></svg></span></summary>
  <%-- 12/03 앱에서 펼치면 그림 없이 이 화면에서 쓰는 기능만 --%>
  <ul class="rf-list">
    <li><b>찾기</b><span>이름으로 검색하거나 전체·근력·유산소·맨몸으로 골라 봐요.</span></li>
    <li><b>체크</b><span>운동을 체크하면 '추가한 운동 · 아직 저장 전' 칸에 담겨요.</span></li>
    <li><b>양 고치기</b><span>세트×횟수나 시간(분)을 바꾸면 소모 칼로리가 바로 바뀌어요. [빼기]로 뺄 수 있어요.</span></li>
    <li><b>영상</b><span>[영상]을 누르면 자세를 볼 수 있어요.</span></li>
    <li><b>저장</b><span>[저장]을 누르면 오늘 한 운동에 들어가요. 잘못 넣었으면 [삭제]해요.</span></li>
  </ul>
  </details>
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
          <ul class="list check-list ex-cols">
            <c:forEach var="e" items="${catalog}">
            <li style="break-inside:avoid" data-cat="${fn:escapeXml(e.category)}" data-name="${fn:escapeXml(e.name)}" data-part="${fn:escapeXml(e.bodyPart)}" data-met="${e.met}" data-min="${e.minutes}" data-sets="${e.sets}" data-reps="${e.reps}"><label class="check grow"><input type="checkbox" value="${e.id}"><span>${fn:escapeXml(e.name)}<c:if test="${not empty e.bodyPart}"><span class="ex-bp">(${fn:escapeXml(e.bodyPart)})</span></c:if></span></label>
              <c:choose>
                <c:when test="${not empty e.videoUrl}"><a class="ex-vid" href="${fn:escapeXml(e.videoUrl)}" target="_blank" rel="noopener" aria-label="${fn:escapeXml(e.name)} 영상 보기">영상</a></c:when>
                <c:otherwise><button type="button" class="ex-vid" data-video aria-label="${fn:escapeXml(e.name)} 영상 보기">영상</button></c:otherwise>
              </c:choose></li>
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
          <li class="ex-today"><span class="grow">${fn:escapeXml(e.name)}<c:if test="${not empty e.bodyPart}"> <span class="ex-bp">(${fn:escapeXml(e.bodyPart)})</span></c:if></span><span class="r num">${fn:escapeXml(e.amount)}<c:if test="${e.kcal != null}"> · ${e.kcal}kcal</c:if></span>
            <button type="submit" class="ex-del" form="exDel" name="logId" value="${e.id}" aria-label="${fn:escapeXml(e.name)} 기록 삭제">삭제</button></li>
          </c:forEach>
        </ul>
        <p class="hint num mt8">예상 소모 약 ${sum}kcal · MET 기준</p>
        </c:when>
        <c:otherwise><p class="first-empty" id="exEmpty">아직 저장한 운동이 없어요. 왼쪽에서 운동을 체크해 주세요.</p></c:otherwise>
      </c:choose>
      <button class="btn dark full mt16" id="exSave" type="submit" disabled>저장</button>
    </form>
    <form id="exDel" action="${ctx}/record/exercise/delete" method="post" hidden></form>
  </div>
  <div class="ex-modal" id="exModal" hidden>
    <div class="ex-mbox" role="dialog" aria-modal="true" aria-labelledby="exMt">
      <div class="ex-mtop"><h2 id="exMt">운동 영상</h2><button type="button" class="ex-del" id="exMclose">닫기</button></div>
      <div class="ex-screen"><span class="pl" aria-hidden="true"></span><span>영상 준비 중이에요</span></div>
      <p class="hint" id="exMm"></p>
      <a class="ex-yt" id="exMl" href="#" target="_blank" rel="noopener">유튜브에서 자세 찾아보기 ↗</a>
    </div>
  </div>
</main>
<script>
  // 11/20 왼쪽에서 체크하면 바로 오른쪽 "추가한 운동 · 아직 저장 전" 칸으로. 체크를 풀거나 [빼기]를 누르면 빠짐
  // 양 입력: 기본 세트·횟수 둘 다 있으면 세트×횟수, 세트만 있으면 세트×초(버티기), 그 밖은 분
  (function () {
    var checks = document.querySelectorAll('.check-list input[type=checkbox]');
    var save = document.getElementById('exSave'), box = document.getElementById('exPendBox');
    var list = document.getElementById('exPend'), send = document.getElementById('exSend');
    if (!save || !list) return;
    var weight = ${exWeight}, HOLD = 30; // 최근 체중(kg, 없으면 60) · 버티기 1세트 기본 30초 (서버 RecordService.HOLD_SECONDS와 같음)
    var pend = {}, order = [];
    function info(id) {
      var li = document.querySelector('.check-list input[value="' + id + '"]').closest('li'), d = li.dataset;
      var sets = parseInt(d.sets, 10) || 0, reps = parseInt(d.reps, 10) || 0;
      return {name: d.name, part: d.part, met: parseFloat(d.met) || 0, min: parseInt(d.min, 10) || 10, sets: sets, reps: reps,
              kind: sets && reps ? 'sr' : (sets ? 'hold' : 'min')};
    }
    function minutes(id) { // 서버 계산과 같은 식
      var e = info(id), p = pend[id], m;
      if (e.kind === 'sr') m = e.min * (p.s * p.r) / (e.sets * e.reps);
      else if (e.kind === 'hold') m = p.s * p.sec / 60;
      else m = p.m;
      return Math.max(1, Math.min(600, m));
    }
    function kcal(id) { var e = info(id); return e.met ? Math.floor(Math.round(e.met * weight * minutes(id) / 6) / 10) : null; }
    function el(tag, cls, txt) { var x = document.createElement(tag); if (cls) x.className = cls; if (txt != null) x.textContent = txt; return x; }
    function num(id, key, val, min, max, label) {
      var i = el('input'); i.type = 'number'; i.min = min; i.max = max; i.value = val; i.inputMode = 'numeric';
      i.dataset.id = id; i.dataset.k = key; i.setAttribute('aria-label', label); return i;
    }
    function hidden(name, val) { var i = el('input'); i.type = 'hidden'; i.name = name; i.value = val; return i; }
    function est(id) { return info(id).kind === 'min' ? '' : '약 ' + Math.round(minutes(id)) + '분'; }
    function drawSend() {
      send.textContent = '';
      order.forEach(function (id) {
        var e = info(id), p = pend[id];
        send.appendChild(hidden('exerciseId', id));
        if (e.kind === 'min') send.appendChild(hidden('min_' + id, p.m));
        else { send.appendChild(hidden('sets_' + id, p.s)); send.appendChild(hidden(e.kind === 'sr' ? 'reps_' + id : 'sec_' + id, e.kind === 'sr' ? p.r : p.sec)); }
      });
    }
    function draw() {
      list.textContent = '';
      order.forEach(function (id) {
        var e = info(id), p = pend[id], row = el('li', 'ex-prow');
        var nm = el('span', 'ex-pn', e.name); if (e.part) { nm.appendChild(document.createTextNode(' ')); nm.appendChild(el('span', 'ex-bp', '(' + e.part + ')')); }
        var k = kcal(id), kc = el('span', 'ex-pk num', k == null ? '' : k + 'kcal'); kc.id = 'exK' + id;
        var amt = el('span', 'ex-amt');
        if (e.kind === 'min') { amt.appendChild(num(id, 'm', p.m, 1, 600, e.name + ' 운동 시간(분)')); amt.appendChild(document.createTextNode('분')); }
        else {
          amt.appendChild(num(id, 's', p.s, 1, 20, e.name + ' 세트 수')); amt.appendChild(document.createTextNode('세트 ×'));
          if (e.kind === 'sr') { amt.appendChild(num(id, 'r', p.r, 1, 500, e.name + ' 한 세트 횟수')); amt.appendChild(document.createTextNode('회')); }
          else { amt.appendChild(num(id, 'sec', p.sec, 5, 600, e.name + ' 한 세트 버티는 시간(초)')); amt.appendChild(document.createTextNode('초')); }
          var t = el('span', 'ex-est', est(id)); t.id = 'exE' + id; amt.appendChild(t);
        }
        var x = el('button', 'ex-del', '빼기'); x.type = 'button'; x.dataset.x = id; x.setAttribute('aria-label', e.name + ' 빼기');
        row.appendChild(nm); row.appendChild(kc); row.appendChild(amt); row.appendChild(x); list.appendChild(row);
      });
      box.hidden = order.length === 0;
      save.disabled = order.length === 0;
      save.textContent = order.length ? '저장 (' + order.length + '개)' : '저장';
      drawSend();
    }
    function add(id) {
      if (id in pend) return;
      var e = info(id);
      pend[id] = e.kind === 'sr' ? {s: e.sets, r: e.reps} : e.kind === 'hold' ? {s: e.sets, sec: HOLD} : {m: e.min};
      order.push(id);
    }
    function remove(id) { delete pend[id]; order = order.filter(function (i) { return i !== id; }); }
    checks.forEach(function (cb) {
      cb.checked = false; // 뒤로 가기로 돌아왔을 때 체크만 남는 것 방지
      cb.addEventListener('change', function () { if (cb.checked) add(cb.value); else remove(cb.value); draw(); });
    });
    list.addEventListener('input', function (ev) {
      var t = ev.target.closest('[data-k]'); if (!t) return;
      var v = parseInt(t.value, 10); if (!(v >= 1)) return; // 지우는 중에는 그대로 두고, 저장 때는 마지막 값
      pend[t.dataset.id][t.dataset.k] = Math.min(parseInt(t.max, 10), Math.max(parseInt(t.min, 10), v));
      var k = kcal(t.dataset.id), kc = document.getElementById('exK' + t.dataset.id); if (kc) kc.textContent = k == null ? '' : k + 'kcal';
      var es = document.getElementById('exE' + t.dataset.id); if (es) es.textContent = est(t.dataset.id);
      drawSend();
    });
    list.addEventListener('click', function (ev) {
      var b = ev.target.closest('[data-x]'); if (!b) return;
      remove(b.dataset.x);
      var cb = document.querySelector('.check-list input[value="' + b.dataset.x + '"]'); if (cb) cb.checked = false;
      draw();
    });
    draw();
  })();

  // 11/20 영상: video_url이 있으면 그 주소로, 없으면 "영상 준비 중" 창 + 유튜브 검색 링크
  (function () {
    var m = document.getElementById('exModal'); if (!m) return;
    function close() { m.hidden = true; }
    document.querySelector('.check-list') && document.querySelector('.check-list').addEventListener('click', function (ev) {
      var b = ev.target.closest('[data-video]'); if (!b) return;
      var d = b.closest('li').dataset;
      document.getElementById('exMt').textContent = d.name + ' 영상';
      document.getElementById('exMm').textContent = [d.cat, d.part, d.met ? 'MET ' + d.met : ''].filter(Boolean).join(' · ');
      document.getElementById('exMl').href = 'https://www.youtube.com/results?search_query=' + encodeURIComponent(d.name + ' 자세');
      m.hidden = false; document.getElementById('exMclose').focus();
    });
    document.getElementById('exMclose').addEventListener('click', close);
    m.addEventListener('click', function (ev) { if (ev.target === m) close(); });
    document.addEventListener('keydown', function (ev) { if (ev.key === 'Escape') close(); });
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
