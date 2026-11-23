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
<%-- 11/23 회원 탈퇴 직후 한 번만 뜨는 창 (ProfileController.leave 의 flash leaveDone) --%>
<c:if test="${leaveDone}">
<style>
.bye-pop{position:fixed;inset:0;background:rgba(20,24,30,.45);display:flex;align-items:center;justify-content:center;z-index:50;padding:16px}
.bye-pop[hidden]{display:none}
.bye-pop .card{background:#fff;border-radius:16px;width:min(360px,100%);padding:28px 24px 22px;text-align:center;display:flex;flex-direction:column;align-items:center;gap:8px}
.bye-pop img{width:120px;height:120px;object-fit:contain;mix-blend-mode:multiply}
.bye-pop h2{margin:4px 0 0;font-size:19px}
.bye-pop p{margin:0;font-size:14px;color:var(--ink-3);line-height:1.6}
.bye-pop .btn{width:100%;height:46px;justify-content:center;margin-top:10px}
</style>
<div class="bye-pop" id="byePop" role="dialog" aria-modal="true" aria-labelledby="byeTitle">
  <div class="card">
    <img src="${ctx}/img/char/coach-green.png" alt="">
    <h2 id="byeTitle">탈퇴가 완료되었습니다</h2>
    <p>회원님의 기록은 모두 삭제되었어요.<br>그동안 바디톡과 함께해 주셔서 고마워요.</p>
    <button class="btn dark" type="button" id="byeOk">확인</button>
  </div>
</div>
<script>
(function () {
  var pop = document.getElementById('byePop'), ok = document.getElementById('byeOk');
  ok.focus();
  ok.addEventListener('click', function () { pop.hidden = true; });
  document.addEventListener('keydown', function (e) { if (e.key === 'Escape') pop.hidden = true; });
})();
</script>
</c:if>
</body>
</html>
