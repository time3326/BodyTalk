<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="아이디·비밀번호 찾기"/>
<style>
/* 12/2 아이디·비밀번호 찾기 (이 화면 전용) */
.auth-card h1.fd-h{font-size:20px}
.fd-tabs{display:grid;grid-template-columns:1fr 1fr;border:1px solid var(--line);border-radius:10px;overflow:hidden;margin:4px 0 10px}
.fd-tabs a{height:46px;display:flex;align-items:center;justify-content:center;font-size:15px;color:var(--ink-3);text-decoration:none;background:#fff}
.fd-tabs a + a{border-left:1px solid var(--line)}
.fd-tabs a.on{background:var(--ink);color:#fff;font-weight:600}
.fd-res{background:var(--green-soft);border-radius:10px;padding:16px 18px;display:flex;flex-direction:column;gap:6px}
.fd-res p{margin:0;font-size:14px;color:var(--ink-2)}
.fd-res b{font-size:20px;letter-spacing:.04em;color:var(--green-ink);font-variant-numeric:tabular-nums}
.fd-help{font-size:13px;color:var(--ink-3);line-height:1.6;margin:6px 0 0}
.fd-ok{display:flex;justify-content:space-between;align-items:center;gap:8px;font-size:14px;color:var(--ink-2);background:var(--bg-2);border-radius:10px;padding:12px 14px}
.fd-ok a{font-size:13px;color:var(--ink-3)}
</style>
</head>
<body>
<%-- 12/2 아이디·비밀번호 찾기 · 값: tab(id/pw), ids(찾은 아이디, 가려짐), idError, pwOk(생년월일 확인된 아이디), pwError, resetError --%>
<div class="auth-bg">
  <%@ include file="/WEB-INF/views/common/auth-top.jspf" %>
  <main class="auth">
    <div class="auth-card">
      <h1 class="fd-h">아이디·비밀번호 찾기</h1>
      <nav class="fd-tabs" aria-label="찾기 종류">
        <a href="${ctx}/find" class="${tab == 'id' ? 'on' : ''}">아이디 찾기</a>
        <a href="${ctx}/find?tab=pw" class="${tab == 'pw' ? 'on' : ''}">비밀번호 찾기</a>
      </nav>

      <c:choose>
      <c:when test="${tab == 'id'}">
        <c:choose>
        <c:when test="${not empty ids}">
          <div class="fd-res">
            <p>${fn:escapeXml(nickname)}님의 아이디예요</p>
            <c:forEach var="x" items="${ids}"><b>${fn:escapeXml(x)}</b></c:forEach>
          </div>
          <p class="fd-help">개인정보 보호를 위해 아이디 앞 두 글자만 보여 드려요.</p>
          <a class="btn dark full" href="${ctx}/login">로그인하러 가기</a>
          <a class="btn full" href="${ctx}/find?tab=pw">비밀번호 찾기</a>
        </c:when>
        <c:otherwise>
          <form action="${ctx}/find/id" method="post" style="display:flex;flex-direction:column;gap:10px">
            <p class="lead">가입할 때 적은 닉네임과 생년월일을 입력해 주세요.</p>
            <c:if test="${not empty idError}"><p class="hint amber">${idError}</p></c:if>
            <label class="label" for="fNick">닉네임</label>
            <div class="field"><input id="fNick" name="nickname" value="${fn:escapeXml(nickname)}" placeholder="닉네임 입력" required></div>
            <label class="label" for="fBirth">생년월일</label>
            <div class="field"><input id="fBirth" name="birthDate" type="date" value="${birthDate}" required></div>
            <button class="btn dark full" type="submit">아이디 찾기</button>
          </form>
        </c:otherwise>
        </c:choose>
      </c:when>

      <c:when test="${not empty pwOk}">
        <form action="${ctx}/find/pw/reset" method="post" style="display:flex;flex-direction:column;gap:10px">
          <div class="fd-ok"><span><b>${fn:escapeXml(pwOk)}</b> 본인 확인을 마쳤어요</span><a href="${ctx}/find/pw/cancel">다른 아이디</a></div>
          <c:if test="${not empty resetError}"><p class="hint amber">${resetError}</p></c:if>
          <label class="label" for="fPw">새 비밀번호</label>
          <div class="field"><input id="fPw" name="newPassword" type="password" inputmode="numeric" maxlength="8" placeholder="숫자 8자리" autocomplete="new-password" required></div>
          <label class="label" for="fPw2">새 비밀번호 확인</label>
          <div class="field"><input id="fPw2" name="newPasswordCheck" type="password" inputmode="numeric" maxlength="8" placeholder="한 번 더 입력" autocomplete="new-password" required></div>
          <button class="btn dark full" type="submit">비밀번호 바꾸기</button>
        </form>
      </c:when>

      <c:otherwise>
        <form action="${ctx}/find/pw" method="post" style="display:flex;flex-direction:column;gap:10px">
          <p class="lead">아이디와 생년월일이 맞으면 바로 새 비밀번호를 정할 수 있어요.</p>
          <c:if test="${not empty pwError}"><p class="hint amber">${pwError}</p></c:if>
          <label class="label" for="fId">아이디</label>
          <div class="field"><input id="fId" name="memberId" value="${fn:escapeXml(memberId)}" placeholder="아이디 입력" autocomplete="username" required></div>
          <label class="label" for="fBirth2">생년월일</label>
          <div class="field"><input id="fBirth2" name="birthDate" type="date" required></div>
          <button class="btn dark full" type="submit">본인 확인</button>
        </form>
      </c:otherwise>
      </c:choose>

      <div class="spread mt8 small">
        <a class="link" href="${ctx}/login">‹ 로그인</a>
        <a class="link gray" href="${ctx}/signup">회원가입</a>
      </div>
    </div>
  </main>
</div>
</body>
</html>
