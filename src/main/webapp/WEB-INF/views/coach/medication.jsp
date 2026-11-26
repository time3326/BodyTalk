<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="약 복용 중 AI 코칭"/></head>
<body>
<%-- S-21 약 복용 중 AI 코칭 (coach_med_01) · 값: chatToday, medicationRefs (member 약 정보 + drug_db), 근손실 비교 --%>
<bt:gnb active="coach"/>
<main class="wrap page">
  <a class="back" href="${ctx}/coach">‹ AI 코치</a>
  <div class="phead tight"><div><h1>약 복용 중 AI 코칭</h1>
    <c:choose>
      <c:when test="${me != null and me.onMedication()}"><p class="sub">${me.medicationType == 'OBESITY' ? '비만 치료제 투약 중' : '질환 약 복용 중'}<c:if test="${me.medicationName != null}"> · ${fn:escapeXml(me.medicationName)}</c:if></p></c:when>
      <c:otherwise><p class="sub">등록된 복용 정보가 없어요</p></c:otherwise>
    </c:choose></div>
    <div class="end"><a class="btn sm" href="${ctx}/onboarding/health">복용 정보 변경</a></div></div>
  <div class="grid-main">
    <section class="chat" aria-label="약 복용 중 코칭 대화">
      <div class="msgs">
        <span class="sys">바디톡은 생활습관만 코칭해요. 약의 처방·용량·중단은 꼭 의사와 상의해 주세요</span>
        <bt:chat chats="${chats}" mode="medication"/>
      </div>
      <form class="composer" action="${ctx}/coach/send" method="post">
        <input type="hidden" name="mode" value="medication">
        <a class="sq" href="${ctx}/record/meal/upload" aria-label="사진 첨부">+</a>
        <div class="field"><input name="message" placeholder="약 복용 중 식단·운동을 물어보세요" required></div>
        <button class="sq dark" type="submit" aria-label="보내기">↑</button>
      </form>
    </section>
    <aside>
      <div class="box"><h2>코치가 참고한 정보</h2><bt:list items="${refs}" emptyText="참고할 복용 정보가 없어요."/></div>
      <div class="box">
        <h2>근손실 경고</h2>
        <c:set var="diff" value="${h.muscleDiff()}"/>
        <c:choose>
          <c:when test="${diff != null}">
          <div class="spread num"><span class="muted">직전 측정(<bt:date value="${h.prevBody.inputDate}" pattern="M/d"/>) 대비 골격근량</span>
            <span class="${h.muscleWarn() ? 'bad' : 'ok'}">${diff >= 0 ? '+' : ''}${diff}kg</span></div>
          </c:when>
          <c:otherwise><p class="first-empty" style="padding:8px 0">체성분을 두 번 이상 측정하면 비교해 드려요.</p></c:otherwise>
        </c:choose>
        <p class="note mt8">새 체성분을 저장할 때마다 직전 측정과 비교해요. 기본은 0.5kg 이상 줄면 경고하고, 약 복용 중에는 기준을 0.3kg으로 낮춰요.</p>
      </div>
    </aside>
  </div>
</main>
</body>
</html>
