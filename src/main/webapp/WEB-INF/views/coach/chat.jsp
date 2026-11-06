<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="AI 코치"/></head>
<body>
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
      <form class="composer" action="${ctx}/coach/send" method="post">
        <a class="sq" href="${ctx}/record/meal/upload" aria-label="사진 첨부">+</a>
        <div class="field"><input name="message" placeholder="코치에게 물어보기" required></div>
        <button class="sq dark" type="submit" aria-label="보내기">↑</button>
      </form>
    </section>
    <aside>
      <div class="box"><h2>오늘 계획</h2><bt:list items="${plan}" emptyText="오늘 계획이 아직 없어요."/></div>
      <div class="box">
        <div class="spread"><h2>코치가 기억하는 것</h2><a class="link gray" href="${ctx}/settings">내 정보에서 수정</a></div>
        <bt:list items="${memory}" emptyText="아직 기억한 내용이 없어요."/>
        <p class="note mt8">대화 중에 "기억해 줘"라고 하면 여기에 추가돼요.</p>
      </div>
      <c:if test="${me == null or me.plan != 'PAID'}"><a class="lock mt24" href="${ctx}/plan"><span><b>질문 무제한 · 맞춤 코칭</b><br>유료 플랜에서 쓸 수 있어요</span><span>›</span></a></c:if>
    </aside>
  </div>
</main>
</body>
</html>
