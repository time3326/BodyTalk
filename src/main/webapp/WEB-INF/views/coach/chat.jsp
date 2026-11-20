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
</style></head>
<body class="coach-chat">
<%-- S-12 AI 코치 채팅 (coach_chat_01) · 값: chatToday (chatbot_log), todayPlan, coachMemory. 답변은 FastAPI(LLM+RAG) --%>
<bt:gnb active="coach"/>
<c:set var="onMed" value="${me != null and me.onMedication()}"/>
<main class="wrap page">
  <div class="phead"><div><h1>AI 코치</h1>
    <c:if test="${me != null and me.chatRemaining() != null and me.plan != 'PAID'}"><p class="sub">오늘 남은 질문 <b class="num">${me.chatRemaining()} / ${me.chatLimit}</b> · 무료 플랜</p></c:if></div>
    <div class="end"><c:if test="${onMed}"><a class="tag" href="${ctx}/coach/medication"><span class="pip"></span>약 복용 중 코칭 기준 적용</a></c:if></div></div>
  <div class="grid-main">
    <section class="chat" aria-label="코치 대화">
      <div class="msgs">
        <c:if test="${onMed}"><span class="sys">복용 중인 약과 관련된 결정은 꼭 의사와 상의해 주세요</span></c:if>
        <bt:chat chats="${chats}"/>
        <div class="chips">
          <button class="chip" type="button" data-ask="메스꺼워요">메스꺼워요</button>
          <button class="chip" type="button" data-ask="변비가 있어요">변비가 있어요</button>
          <button class="chip" type="button" data-ask="다른 추천 해 주세요">대체 추천 요청</button>
        </div>
      </div>
      <form class="composer" action="${ctx}/coach/send" method="post"
            onsubmit="this.querySelector('button[type=submit]').disabled=true;this.querySelector('input[name=message]').readOnly=true;">
        <a class="sq" href="${ctx}/record/meal/upload" aria-label="사진 첨부">+</a>
        <div class="field"><input name="message" placeholder="코치에게 물어보기" required></div>
        <button class="sq dark" type="submit" aria-label="보내기">↑</button>
      </form>
    </section>
    <aside>
      <%-- 11/20 오늘 계획을 오른쪽 맨 위로 --%>
      <div class="box"><h2>오늘 계획</h2>
        <c:choose>
          <c:when test="${empty plan}"><div class="ch-empty"><img src="${ctx}/img/char/coach-green.png" alt="" style="width:84px;height:84px"><p>오늘 계획이 아직 없어요.<br>코치에게 "오늘 뭐 먹을까?"라고 물어보세요.</p></div></c:when>
          <c:otherwise><bt:list items="${plan}" emptyText="오늘 계획이 아직 없어요."/></c:otherwise>
        </c:choose></div>
      <div class="box">
        <h2>추천에 반영할 내용</h2>
        <p class="note">저장한 내용은 이번 추천과 다음 추천에 계속 반영돼요. 쉼표(,)로 여러 개를 한 번에 넣을 수 있어요.</p>
        <p class="label" style="margin-top:0">못 먹는 음식</p>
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
          <button class="btn sm" type="submit">추가</button>
        </form>
        <p class="label">못 하는 운동</p>
        <div class="chips">
          <c:forEach var="x" items="${avoidExercises}">
          <form action="${ctx}/coach/preference/remove" method="post" style="display:inline">
            <input type="hidden" name="type" value="AVOID_EXERCISE"><input type="hidden" name="item" value="${fn:escapeXml(x)}">
            <button class="chip x" type="submit" aria-label="${fn:escapeXml(x)} 삭제">${fn:escapeXml(x)}</button>
          </form>
          </c:forEach>
          <c:if test="${empty avoidExercises}"><span class="small muted">아직 없어요</span></c:if>
        </div>
        <form class="row mt8" action="${ctx}/coach/preference/add" method="post">
          <input type="hidden" name="type" value="AVOID_EXERCISE">
          <div class="field" style="flex:1"><input name="item" placeholder="예: 점프, 런지" maxlength="100" required></div>
          <button class="btn sm" type="submit">추가</button>
        </form>
        <p class="label">하루 운동 시간</p>
        <div class="chips">
          <form action="${ctx}/coach/preference/exercise-minutes" method="post" style="display:inline">
            <input type="hidden" name="minutes" value="60">
            <button class="chip ${exerciseMinutes != 120 ? 'on' : ''}" type="submit" aria-pressed="${exerciseMinutes != 120}">1시간</button>
          </form>
          <form action="${ctx}/coach/preference/exercise-minutes" method="post" style="display:inline">
            <input type="hidden" name="minutes" value="120">
            <button class="chip ${exerciseMinutes == 120 ? 'on' : ''}" type="submit" aria-pressed="${exerciseMinutes == 120}">2시간</button>
          </form>
        </div>
        <p class="note mt8">스트레칭은 시간에 포함하지 않아요. 더 하고 싶을 때 2시간으로 바꿔 보세요.</p>
        <form action="${ctx}/coach/regenerate" method="post"
              onsubmit="var b=this.querySelector('button');b.disabled=true;b.textContent='추천을 만들고 있어요… (10~30초)';">
          <button class="btn dark full mt16" type="submit">이대로 추천 받기</button>
        </form>
        <p class="note mt8">누르면 바뀐 추천이 홈 화면에 나와요.</p>
      </div>
      <c:if test="${me == null or me.plan != 'PAID'}"><a class="lock mt24" href="${ctx}/plan"><span><b>질문 무제한 · 맞춤 코칭</b><br>유료 플랜에서 쓸 수 있어요</span><span>›</span></a></c:if>
    </aside>
  </div>
</main>
<script>
  // 코치 답변의 **굵게** 를 진짜 굵은 글씨(<b>)로 바꿈 (글자 노드만 바꾸므로 HTML이 끼어들 수 없어 안전)
  (function () {
    var root = document.querySelector('.chat .msgs'); if (!root) return;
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
  })();
  // 대화창을 맨 아래(가장 최근 대화)로
  (function () { var m = document.querySelector('.chat .msgs'); if (m) m.scrollTop = m.scrollHeight; })();
</script>
</body>
</html>
