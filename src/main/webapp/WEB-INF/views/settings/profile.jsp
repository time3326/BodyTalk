<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="개인정보 수정"/></head>
<body>
<%-- 개인정보 수정 · 값: me (member). 저장: POST /settings/profile (닉네임, 비밀번호) --%>
<bt:gnb active="settings"/>
<c:set var="nickVal" value="${not empty nickname ? nickname : me.nickname}"/>
<main class="wrap page">
  <a class="back" href="${ctx}/settings">‹ 내 정보</a>
  <div class="phead tight"><div><h1>개인정보 수정</h1><p class="sub">닉네임과 비밀번호를 바꿀 수 있어요</p></div></div>
  <c:if test="${not empty error}"><p class="hint amber" style="max-width:520px;margin-bottom:16px">${fn:escapeXml(error)}</p></c:if>
  <form class="stack profile-form" action="${ctx}/settings/profile" method="post">
    <div class="f"><label class="lbl" for="nick">닉네임</label>
      <div class="field ${errorField == 'nickname' ? 'warn' : ''}"><input id="nick" name="nickname" value="${fn:escapeXml(nickVal)}" maxlength="30" required></div>
      <span class="small muted">30자 이하. 바꾸면 상단 이름도 같이 바뀌어요.</span></div>
    <div class="f"><label class="lbl" for="mid">아이디</label>
      <div class="field auto"><input id="mid" value="${fn:escapeXml(me.memberId)}" readonly tabindex="-1"></div></div>

    <p class="sec">비밀번호 변경</p>
    <div class="f"><label class="lbl" for="pw0">현재 비밀번호</label>
      <div class="field ${errorField == 'currentPassword' ? 'warn' : ''}"><input id="pw0" type="password" name="currentPassword" autocomplete="current-password" placeholder="비밀번호를 바꾸려면 입력하세요"></div></div>
    <div class="f"><label class="lbl" for="pw1">새 비밀번호</label>
      <div class="field ${errorField == 'newPassword' ? 'warn' : ''}"><input id="pw1" type="password" name="newPassword" minlength="8" autocomplete="new-password" placeholder="새 비밀번호 (8자 이상)"></div></div>
    <div class="f"><label class="lbl" for="pw2">새 비밀번호 확인</label>
      <div class="field ${errorField == 'newPassword' ? 'warn' : ''}"><input id="pw2" type="password" name="newPasswordCheck" autocomplete="new-password" placeholder="새 비밀번호를 다시 입력하세요"></div>
      <span class="small" id="pwMismatch" style="color:var(--amber)" hidden>새 비밀번호와 같지 않아요.</span></div>

    <p class="note">아이디는 바꿀 수 없어요. 비밀번호를 바꿀 때는 현재 비밀번호를 같이 입력해 주세요.</p>
    <button class="btn dark" style="width:100%;height:48px" type="submit">수정사항 저장하기</button>
    <button class="leave" type="button" data-toast="회원 탈퇴는 준비 중이에요">회원 탈퇴</button>
  </form>
</main>
<script>
(function () {
  var a = document.getElementById('pw1'), b = document.getElementById('pw2'), m = document.getElementById('pwMismatch');
  function check() { m.hidden = !b.value || a.value === b.value; }
  a.addEventListener('input', check); b.addEventListener('input', check);
})();
</script>
</body>
</html>
