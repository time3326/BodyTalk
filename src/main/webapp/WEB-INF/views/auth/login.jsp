<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="로그인"/></head>
<body>
<%-- S-01 로그인 (auth_login_01) · DB: member.member_id / password, role(USER/ADMIN)로 메뉴 구분 --%>
<div class="auth-bg">
  <%@ include file="/WEB-INF/views/common/auth-top.jspf" %>
  <main class="auth">
    <form class="auth-card" action="${ctx}/login" method="post">
      <h1>로그인</h1>
      <c:if test="${not empty error}"><p class="hint amber">${fn:escapeXml(error)}</p></c:if>
      <p class="lead">체성분·식단·운동 기록으로 받는 AI 건강코칭</p>
      <label class="label" for="id">아이디</label>
      <div class="field"><input id="id" name="memberId" placeholder="아이디 입력" autocomplete="username" required></div>
      <label class="label" for="pw">비밀번호</label>
      <div class="field"><input id="pw" name="password" type="password" placeholder="비밀번호 입력" autocomplete="current-password"></div>
      <button class="btn dark full" type="submit">로그인</button>
      <div class="spread mt8 small">
        <a class="link" href="${ctx}/signup">회원가입</a>
        <button class="link gray" type="button" data-toast="비밀번호 찾기는 선택 구현 기능이에요">비밀번호 찾기</button>
      </div>
    </form>
  </main>
</div>
</body>
</html>
