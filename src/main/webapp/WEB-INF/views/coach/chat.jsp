<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="AI 코치"/>
<style>
/* 대화창은 화면 크기와 상관없이 높이를 고정하고 안에서만 스크롤 (좁은 화면에서도 동일) */
body.coach-chat .grid-main { align-items: start; }
body.coach-chat .grid-main > section.chat { display: flex; flex-direction: column; height: calc(100dvh - 280px); min-height: 380px; }
body.coach-chat .chat .msgs { flex: 1; min-height: 0; overflow-y: auto; }
body.coach-chat .chat .composer { flex: none; }
body.coach-chat .chat .msgs b { font-weight: 700; }
body.coach-chat .chip.on { font-weight: 700; outline: 2px solid currentColor; }
/* 11/23 코치 소개 칸 */
.co-head { display: flex; gap: 14px; align-items: center; }
.co-head img { width: 84px; height: 84px; object-fit: contain; flex: none; mix-blend-mode: multiply; }
.co-head h2 { margin: 0; }
.co-role { margin: 4px 0 0; font-size: 13px; color: var(--ink-3); }
.co-can { list-style: none; margin: 18px 0 0; padding: 0; display: grid; gap: 10px; }
.co-can li { display: grid; grid-template-columns: 84px 1fr; gap: 8px; font-size: 13px; line-height: 1.55; word-break: keep-all; }  /* 12/03 낱말 중간에서 줄 안 바뀌게 */
.co-can b { font-weight: 700; color: var(--ink); }
.co-can span { color: var(--ink-2); }
#guideSheet li { word-break: keep-all; }
/* AI 답변 기다리는 동안 보이는 말풍선 + 사용자가 방금 보낸 말풍선 (답변이 오면 서버 화면으로 통째로 교체됨) */
.bt-me { display: block; width: fit-content; max-width: 78%; margin: 14px 0 14px auto; padding: 12px 18px; border-radius: 18px; background: var(--ink, #111a17); color: #fff; font-size: 14.5px; line-height: 1.5; word-break: break-word; white-space: pre-wrap; }
.bt-typing { display: flex; gap: 10px; align-items: flex-start; margin: 14px 0; }
.bt-typing img { width: 36px; height: 36px; border-radius: 50%; object-fit: cover; flex: none; }
.bt-who { display: block; margin-bottom: 4px; font-size: 12px; color: var(--ink-3, #6b7772); }
.bt-tb { display: inline-flex; align-items: center; padding: 12px 18px; border: 1px solid #e3e8e5; border-radius: 18px; background: #fff; font-size: 14.5px; color: var(--ink-2, #444f4a); }
.bt-dots { display: inline-flex; gap: 4px; margin-left: 8px; }
.bt-dots i { display: block; width: 6px; height: 6px; border-radius: 50%; background: currentColor; opacity: .35; animation: btDot 1.2s infinite ease-in-out; }
.bt-dots i:nth-child(2) { animation-delay: .15s; }
.bt-dots i:nth-child(3) { animation-delay: .3s; }
@keyframes btDot { 0%, 60%, 100% { transform: translateY(0); opacity: .35; } 30% { transform: translateY(-6px); opacity: 1; } }
@media (prefers-reduced-motion: reduce) { .bt-dots i { animation: none; opacity: .6; } }
/* 11/27 홈 [식단/운동 다시 추천 받기]로 들어왔을 때: 첫 질문 + [그냥 다른 걸로] + 아래 [새 추천 받기] 줄 */
.chips-q { display: flex; gap: 6px; flex-wrap: wrap; margin-top: 10px; }
.chips-q form { margin: 0; }
.regen-bar { flex: none; padding: 10px 12px 0; background: #fff; border-top: 1px solid var(--line); }
.regen-bar .btn { width: 100%; }
.regen-bar + .composer { border-top: 0; }
/* 12/03 추천에 반영할 내용: 칸 제목 아이콘 · 초록 테두리 버튼 · 고른 장소 연한 초록 (웹·앱) */
.cp-sec { margin-top: 20px; padding-top: 18px; border-top: 1px solid var(--line-2); }
.cp-sec.first { margin-top: 14px; padding-top: 0; border-top: 0; }
.cp-h { display: flex; align-items: center; gap: 8px; margin: 0 0 8px; font-size: 14px; font-weight: 700; color: var(--ink); }
.cp-h i { width: 26px; height: 26px; border-radius: 8px; background: #E6F4EF; display: flex; align-items: center; justify-content: center; flex: none; }
.cp-h i svg { width: 15px; height: 15px; stroke: #0B7A5F; fill: none; stroke-width: 2; stroke-linecap: round; stroke-linejoin: round; }
.cp-h .opt { font-weight: 400; font-size: 12px; color: var(--ink-3); }
.btn.add-btn { height: 44px; padding: 0 16px; background: #fff; border: 1.5px solid #0B7A5F; color: var(--ink); border-radius: 8px; }
.btn.add-btn:hover, .btn.go-btn:hover { background: #F2FAF6; }
.btn.add-btn:active, .btn.go-btn:active { background: #0B7A5F; color: #fff; }
body.coach-chat .place .chip { height: 36px; padding: 0 16px; font-size: 14px; }
body.coach-chat .place .chip.on { background: #E6F4EF; border-color: #0B7A5F; color: #075C47; font-weight: 700; outline: none; box-shadow: inset 0 0 0 1px #0B7A5F; }
.btn.go-btn { background: #fff; border: 1.5px solid #0B7A5F; color: var(--ink); height: 48px; font-size: 15px; border-radius: 10px; }
.go-note { text-align: center; }
/* 12/03 대화창 + · 보내기 ↑ 동그랗게, 보내기는 흰 바탕 + 초록 → 올리거나 누르면 초록 채움 */
body.coach-chat .composer .sq { border-radius: 50%; }
body.coach-chat .composer .sq:not(.dark):hover { border-color: #0B7A5F; color: #0B7A5F; }
body.coach-chat .composer .sq.dark { background: #fff; border: 1.5px solid #0B7A5F; color: #0B7A5F; font-size: 18px; transition: background .15s, color .15s; }
body.coach-chat .composer .sq.dark:hover, body.coach-chat .composer .sq.dark:active, body.coach-chat .composer .sq.dark:focus-visible { background: #0B7A5F; color: #fff; }
</style></head>
<body class="coach-chat">
<%-- S-12 AI 코치 채팅 (coach_chat_01) · 값: chatToday (chatbot_log), todayPlan, coachMemory. 답변은 FastAPI(LLM+RAG) --%>
<bt:gnb active="coach"/>
<c:set var="onMed" value="${me != null and me.onMedication()}"/>
<%-- 11/27 topic: meal(식단) / ex(운동) / 빈 값(그냥 챗봇). 홈의 [식단·운동 다시 추천 받기]가 /coach?topic=meal|ex 로 보냄 --%>
<c:set var="topic" value="${param.topic eq 'ex' ? 'ex' : (param.topic eq 'meal' ? 'meal' : '')}"/>
<c:set var="topicName" value="${topic eq 'ex' ? '운동' : '식단'}"/>
<main class="wrap page">
  <div class="phead"><div><h1>AI 코치</h1>
    <c:if test="${me != null and me.chatRemaining() != null and me.plan != 'PAID'}"><p class="sub">오늘 남은 질문 <b class="num">${me.chatRemaining()} / ${me.chatLimit}</b> · 무료 플랜</p></c:if></div>
    <div class="end"><c:if test="${onMed}"><a class="tag" href="${ctx}/coach/medication"><span class="pip"></span>약 복용 중 코칭 기준 적용</a></c:if></div></div>
  <div class="grid-main">
    <section class="chat" aria-label="코치 대화">
      <%-- 11/25 휴대폰에서만 보이는 위 한 줄 (오른쪽 칸은 휴대폰에서 숨김) --%>
      <div class="cbar"><img src="${ctx}/img/char/coach-ai-face.png" alt=""><b>코치 비만두</b><span class="sub">식단 · 운동</span><button class="btn sm" type="button" id="guideOpen" aria-controls="guideSheet">가이드 보기</button></div>
      <div class="msgs">
        <c:if test="${onMed}"><span class="sys">복용 중인 약과 관련된 결정은 꼭 의사와 상의해 주세요</span></c:if>
        <bt:chat chats="${chats}" hideEmpty="${not empty topic}"/>
        <c:if test="${not empty topic}">
        <%-- 11/27 첫 질문: 첫 메시지를 보내면 사라지고(아래 스크립트) 이후는 서버 대화 목록이 보여 줌 --%>
        <div class="ch-bot" id="btStart"><img class="coach-av" src="${ctx}/img/char/coach-ai-face.png" alt=""><div><span class="who">코치 비만두</span>
          <div class="bub bot">${topic eq 'ex' ? '어떤 운동을 바꾸고 싶으세요? 못 하는 운동이나 오늘 몸 상태를 알려 주세요.' : '어떤 음식을 바꾸고 싶으세요? 먹기 싫거나 못 먹는 음식을 알려 주세요.'}
            <div class="chips-q"><form action="${ctx}/coach/regenerate" method="post" onsubmit="var b=this.querySelector('button');b.disabled=true;b.textContent='추천을 만들고 있어요…';">
              <input type="hidden" name="topic" value="${topic}"><input type="hidden" name="fresh" value="1"><button class="chip" type="submit">그냥 다른 걸로</button></form></div>
          </div></div></div>
        </c:if>
      </div>
      <form class="composer" action="${ctx}/coach/send" method="post" autocomplete="off">
        <input type="hidden" name="topic" value="${topic}">
        <a class="sq" href="${ctx}/record/meal/upload" aria-label="사진 첨부">+</a>
        <div class="field"><input name="message" placeholder="코치에게 물어보기" required></div>
        <button class="sq dark" type="submit" aria-label="보내기">↑</button>
      </form>
    </section>
    <aside>
      <%-- 11/23 오늘 계획 칸 → 코치 소개·여기서 할 수 있는 것 --%>
      <div class="box co-intro">
        <div class="co-head">
          <img src="${ctx}/img/char/coach-ai.png" alt="">
          <div><h2>코치 비만두</h2><p class="co-role">식단 · 운동 담당 코치</p></div>
        </div>
        <ul class="co-can">
          <li><b>물어보기</b><span>먹은 음식, 운동 방법, 몸 상태를 편하게 물어보세요.<br>예) "오늘 저녁 뭐 먹을까?"</span></li>
          <li><b>추천 바꾸기</b><span>아래에 못 먹는 음식 · 못 하는 운동 · 운동 장소를 넣고<br>[이대로 추천 받기]를 누르면 홈 추천이 바뀌어요.</span></li>
          <li><b>사진으로 기록</b><span>대화창 왼쪽 + 를 누르면 식단 기록 화면으로 가요.</span></li>
        </ul>
      </div>
      <div class="box">
        <h2>추천에 반영할 내용</h2>
        <div class="cp-sec first">
        <p class="cp-h"><i><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M7 3v8M5 3v5a2 2 0 0 0 4 0V3M7 11v10"/><path d="M17 21V3c-2 1-3 4-3 7 0 2 1 3 3 3"/></svg></i>못 먹는 음식</p>
        <div class="chips">
          <c:forEach var="f" items="${avoidFoods}">
          <form action="${ctx}/coach/preference/remove" method="post" style="display:inline">
            <input type="hidden" name="type" value="AVOID_FOOD"><input type="hidden" name="item" value="${fn:escapeXml(f)}">
            <button class="chip x" type="submit" aria-label="${fn:escapeXml(f)} 삭제">${fn:escapeXml(f)}</button>
          </form>
          </c:forEach>
          <c:if test="${empty avoidFoods}"><span class="small muted">아직 없어요</span></c:if>
        </div>
        <form class="row mt8" action="${ctx}/coach/preference/add" method="post">
          <input type="hidden" name="type" value="AVOID_FOOD">
          <div class="field" style="flex:1"><input name="item" placeholder="예: 우유, 새우" maxlength="100" required></div>
          <button class="btn sm add-btn" type="submit">추가</button>
        </form>
        </div>
        <div class="cp-sec">
        <p class="cp-h"><i><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M6 8v8M3 10v4M18 8v8M21 10v4M6 12h12"/></svg></i>못 하는 운동</p>
        <div class="chips">
          <c:forEach var="x" items="${avoidExercises}">
          <form action="${ctx}/coach/preference/remove" method="post" style="display:inline">
            <input type="hidden" name="type" value="AVOID_EXERCISE"><input type="hidden" name="item" value="${fn:escapeXml(x)}">
            <button class="chip x" type="submit" aria-label="${fn:escapeXml(x)} 삭제">${fn:escapeXml(x)}</button>
          </form>
          </c:forEach>
          <c:if test="${empty avoidExercises}"><span class="small muted">아직 없어요</span></c:if>
        </div>
        <form class="row mt8" id="exAddForm" action="${ctx}/coach/preference/add" method="post">
          <input type="hidden" name="type" value="AVOID_EXERCISE">
          <div class="field" style="flex:1"><input name="item" placeholder="예: 점프, 런지" maxlength="100" required></div>
          <button class="btn sm add-btn" type="submit">추가</button>
        </form>
        </div>
        <%-- 11/27 오늘만 제외한 음식·운동 (모델 todayAvoids: 문자열 목록, 없으면 칸 숨김. 자정이 지나면 서버가 빼서 보여 줌) --%>
        <c:if test="${not empty todayAvoids}">
        <div class="cp-sec">
        <p class="cp-h"><i><svg viewBox="0 0 24 24" aria-hidden="true"><rect x="4" y="5" width="16" height="15" rx="2"/><path d="M4 10h16M9 3v4M15 3v4"/></svg></i>오늘만 제외 <span class="opt">(자정에 사라져요)</span></p>
        <div class="chips"><c:forEach var="ta" items="${todayAvoids}"><span class="chip">${fn:escapeXml(ta)}</span></c:forEach></div>
        </div>
        </c:if>
        <div class="cp-sec">
        <p class="cp-h"><i><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M12 21s-6-5.5-6-11a6 6 0 0 1 12 0c0 5.5-6 11-6 11z"/><circle cx="12" cy="10" r="2"/></svg></i>운동 장소</p>
        <div class="chips place">
          <c:forEach var="pl" items="집,야외,헬스장,모두">
          <form action="${ctx}/coach/preference/exercise-place" method="post" style="display:inline">
            <input type="hidden" name="place" value="${pl}">
            <button class="chip ${exercisePlace == pl ? 'on' : ''}" type="submit" aria-pressed="${exercisePlace == pl}">${pl}</button>
          </form>
          </c:forEach>
        </div>
        </div>
        <form action="${ctx}/coach/regenerate" method="post"
              onsubmit="var b=this.querySelector('button');b.disabled=true;b.textContent='추천을 만들고 있어요… (10~30초)';">
          <button class="btn go-btn full mt16" type="submit">이대로 추천 받기</button>
        </form>
        <p class="note mt8 go-note">누르면 바뀐 추천이 홈 화면에 나와요.</p>
      </div>
    </aside>
  </div>
  <%-- 11/25 휴대폰 [가이드 보기] 창 --%>
  <div class="sheet-bg" id="guideBg" hidden></div>
  <div class="sheet" id="guideSheet" role="dialog" aria-modal="true" aria-labelledby="guideH" hidden>
    <div class="grab"></div>
    <h3 id="guideH">코치 비만두에게 이렇게 물어보세요</h3>
    <ul>
      <li><b>물어보기</b>먹은 음식, 운동 방법, 몸 상태를 편하게 물어보세요.<br>예) "오늘 저녁 뭐 먹을까?"</li>
      <li><b>사진으로 기록</b>대화창 왼쪽 + 를 누르면 식단 기록 화면으로 가요.</li>
      <li><b>추천 바꾸기</b>못 먹는 음식 · 못 하는 운동은 내 정보에서 바꿀 수 있어요.</li>
    </ul>
    <a class="btn" href="${ctx}/settings?edit=cx">내 정보에서 코칭 제약 바꾸기</a>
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
<script>
  // 코치 답변의 **굵게** 를 진짜 굵은 글씨(<b>)로 바꿈 (글자 노드만 바꾸므로 HTML이 끼어들 수 없어 안전)
  // 대화창이 새로 채워질 때마다 다시 쓰므로 함수로 둠
  function boldify(root) {
    if (!root) return;
    var w = document.createTreeWalker(root, NodeFilter.SHOW_TEXT, null), nodes = [], n;
    while ((n = w.nextNode())) if (n.nodeValue.indexOf('**') > -1) nodes.push(n);
    nodes.forEach(function (t) {
      var parts = t.nodeValue.split(/\*\*([^*\n]+?)\*\*/);   // 홀수 번째 조각이 굵게 할 글자
      if (parts.length < 2) return;
      var f = document.createDocumentFragment();
      parts.forEach(function (p, i) {
        if (!p) return;
        if (i % 2) { var b = document.createElement('b'); b.textContent = p; f.appendChild(b); }
        else f.appendChild(document.createTextNode(p.replace(/\*\*/g, '')));   // 짝이 안 맞아 남은 ** 는 지움
      });
      t.parentNode.replaceChild(f, t);
    });
  }
  boldify(document.querySelector('.chat .msgs'));

  // 채팅: 새로고침 없이 보내기. 보내면 내 말풍선 + "답변 쓰는 중…" 말풍선(점이 위아래로 통통)이 바로 뜨고,
  // 답변이 오면 서버가 만든 대화 목록으로 대화창만 교체한다. (서버 코드는 그대로: POST /coach/send 후 /coach 화면을 받아서 대화창 부분만 사용)
  (function () {
    var form = document.querySelector('form.composer'), msgs = document.querySelector('.chat .msgs');
    if (!form || !msgs) return;
    var input = form.querySelector('input[name=message]'), btn = form.querySelector('button[type=submit]');
    var sending = false;
    var PHRASES = ['비만두가 답변을 쓰고 있어요', '좋은 답을 고민하고 있어요', '차근차근 정리하고 있어요', '조금만 기다려 주세요'];

    function down() { msgs.scrollTop = msgs.scrollHeight; }

    function addMe(text) {
      var d = document.createElement('div'); d.className = 'bt-me'; d.textContent = text;   // textContent: 입력한 글이 HTML로 해석되지 않음
      msgs.appendChild(d);
    }

    function addTyping() {
      var el = document.createElement('div'); el.className = 'bt-typing'; el.setAttribute('role', 'status'); el.setAttribute('aria-live', 'polite');
      var img = document.createElement('img'); img.src = '${ctx}/img/char/coach-ai.png'; img.alt = '';
      var box = document.createElement('div');
      var who = document.createElement('span'); who.className = 'bt-who'; who.textContent = '코치 비만두';
      var tb = document.createElement('div'); tb.className = 'bt-tb';
      var tx = document.createElement('span'); tx.textContent = PHRASES[0];
      var dots = document.createElement('span'); dots.className = 'bt-dots'; dots.innerHTML = '<i></i><i></i><i></i>';
      tb.appendChild(tx); tb.appendChild(dots); box.appendChild(who); box.appendChild(tb);
      el.appendChild(img); el.appendChild(box); msgs.appendChild(el);
      var k = 0, timer = setInterval(function () { k = (k + 1) % PHRASES.length; tx.textContent = PHRASES[k]; }, 2800);   // 기다리는 동안 문구가 바뀜
      return {
        stop: function () { clearInterval(timer); },
        fail: function (m) { clearInterval(timer); tx.textContent = m; if (dots.parentNode) dots.parentNode.removeChild(dots); }
      };
    }

    // 서버가 돌려준 /coach 화면에서 대화창(과 남은 질문 수)만 꺼내 끼운다
    function apply(html) {
      var doc = new DOMParser().parseFromString(html, 'text/html');
      var nm = doc.querySelector('.chat .msgs'); if (!nm) return false;
      msgs.innerHTML = nm.innerHTML; boldify(msgs);
      var ns = doc.querySelector('.phead .sub'), os = document.querySelector('.phead .sub');
      if (ns && os) os.innerHTML = ns.innerHTML;
      down();
      return true;
    }
    function refresh() { return fetch('${ctx}/coach', { credentials: 'same-origin' }).then(function (r) { return r.text(); }).then(function (h) { if (!apply(h)) throw new Error('parse'); }); }

    form.addEventListener('submit', function (e) {
      e.preventDefault();
      if (sending) return;
      var text = input.value.trim(); if (!text) return;
      sending = true; input.readOnly = true; btn.disabled = true;
      var body = new URLSearchParams(new FormData(form)); body.set('message', text);
      input.value = '';
      var st = document.getElementById('btStart'); if (st) st.remove();   // 11/27 첫 질문은 첫 메시지를 보내면 치움
      addMe(text);
      var typing = addTyping(); down();

      var ctrl = new AbortController(), tm = setTimeout(function () { ctrl.abort(); }, 120000);
      fetch(form.action, { method: 'POST', body: body, credentials: 'same-origin', signal: ctrl.signal })
        .then(function (r) {
          if (r.redirected && /login/i.test(r.url)) { location.href = r.url; throw new Error('login'); }   // 로그인이 풀렸으면 로그인 화면으로
          return r.text();
        })
        .then(function (h) { if (!apply(h)) throw new Error('parse'); })
        .catch(function (err) {
          if (err && err.message === 'login') return;
          typing.stop();
          // 답변은 서버에 저장됐을 수 있으니, 먼저 대화 목록을 다시 불러와 본다 (그래야 같은 질문이 두 번 저장되지 않음)
          return refresh().catch(function () { typing.fail('답변을 가져오지 못했어요. 잠시 후 다시 물어봐 주세요.'); input.value = text; });
        })
        .then(function () {
          typing.stop(); clearTimeout(tm);
          sending = false; input.readOnly = false; btn.disabled = false; input.focus();
        });
    });
  })();
  // 11/23 PC(901px 이상)에서는 대화창 아래 끝을 오른쪽 '못 하는 운동' 입력칸 아래 끝에 맞춤
  (function () {
    var chat = document.querySelector('section.chat'), end = document.getElementById('exAddForm');
    if (!chat || !end) return;
    function fit() {
      if (window.innerWidth < 901) { chat.style.height = ''; return; }
      var h = end.getBoundingClientRect().bottom - chat.getBoundingClientRect().top;
      chat.style.height = Math.max(380, Math.round(h)) + 'px';
    }
    fit(); window.addEventListener('resize', fit);
  })();
  // 대화창을 맨 아래(가장 최근 대화)로
  (function () { var m = document.querySelector('.chat .msgs'); if (m) m.scrollTop = m.scrollHeight; })();
</script>
</body>
</html>
