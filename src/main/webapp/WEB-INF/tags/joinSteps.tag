<%@ tag pageEncoding="UTF-8" body-content="empty" trimDirectiveWhitespaces="true" %>
<%-- 회원가입 상단 단계 표시 (11/13 추가). 사용: <bt:joinSteps current="2"/>
     current: 1 계정 정보 · 2 건강 정보 · 3 목표 · 4 코칭 방식 · 5 가입 완료(모두 완료)
     지난 단계 = 초록 ✓ + "완료", 지금 단계 = 검은 동그라미 + "진행 중", 다음 단계 = 회색.
     내 정보에서 고칠 때(edit)는 넣지 않는다 (각 화면에서 c:if로 감쌈) --%>
<%@ attribute name="current" required="true" type="java.lang.Integer" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<ol class="join-steps ${current >= 5 ? 'all' : ''}" aria-label="회원가입 단계">
  <c:forTokens var="name" items="계정 정보,건강 정보,목표,코칭 방식" delims="," varStatus="s">
    <c:set var="n" value="${s.index + 1}"/>
    <li class="${n < current ? 'done' : (n == current ? 'now' : '')}"${n == current ? ' aria-current="step"' : ''}>
      <span class="n"><c:choose><c:when test="${n < current}"><svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="#fff" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"><path d="M5 12.5l4.5 4.5L19 7.5"/></svg></c:when><c:otherwise>${n}</c:otherwise></c:choose></span>
      <b>${name}</b>
      <small><c:choose><c:when test="${n < current}">완료</c:when><c:when test="${n == current}">진행 중</c:when></c:choose></small>
    </li>
  </c:forTokens>
</ol>
