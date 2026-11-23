<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="개인정보 수정"/>
<style>
/* 11/23 회원 탈퇴 확인 창 */
.leave-pop{position:fixed;inset:0;background:rgba(20,24,30,.45);display:flex;align-items:center;justify-content:center;z-index:50;padding:16px}
.leave-pop[hidden]{display:none}
.leave-pop .card{background:#fff;border-radius:16px;width:min(400px,100%);padding:24px;display:flex;flex-direction:column;gap:10px}
.leave-pop h2{margin:0;font-size:18px}
.leave-pop p{margin:0;font-size:14px;color:var(--ink-2);line-height:1.6}
.leave-pop ul{margin:0 0 4px;padding:12px 14px 12px 30px;background:var(--amber-soft);border-radius:10px;font-size:13px;color:var(--ink-2);line-height:1.8}
.leave-pop .lbl{font-size:13px;color:var(--ink-3)}
.leave-pop .err{font-size:13px;color:var(--amber)}
.leave-pop .row2{display:grid;grid-template-columns:1fr 1fr;gap:8px;margin-top:6px}
.leave-pop .btn{height:46px;justify-content:center}
.leave-pop .btn.danger{background:#C2410C;border-color:#C2410C;color:#fff}
</style></head>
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
      <div class="field ${errorField == 'newPassword' ? 'warn' : ''}"><input id="pw1" type="password" name="newPassword" maxlength="8" inputmode="numeric" autocomplete="new-password" placeholder="숫자 8자리"></div>
      <span class="small" id="pwRule" style="color:var(--amber)" hidden>숫자 8자리로 입력해 주세요.</span></div>
    <div class="f"><label class="lbl" for="pw2">새 비밀번호 확인</label>
      <div class="field ${errorField == 'newPassword' ? 'warn' : ''}"><input id="pw2" type="password" name="newPasswordCheck" maxlength="8" inputmode="numeric" autocomplete="new-password" placeholder="새 비밀번호를 다시 입력하세요"></div>
      <span class="small" id="pwMismatch" style="color:var(--amber)" hidden>새 비밀번호와 같지 않아요.</span></div>

    <p class="note">아이디는 바꿀 수 없어요. 비밀번호를 바꿀 때는 현재 비밀번호를 같이 입력해 주세요.</p>
    <button class="btn dark" style="width:100%;height:48px" type="submit">수정사항 저장하기</button>
    <button class="leave" type="button" id="leaveOpen">회원 탈퇴</button>
  </form>
  <%-- 11/23 회원 탈퇴 확인 창: 한 번 더 묻고, 비밀번호를 받아야 탈퇴 --%>
  <div class="leave-pop" id="leavePop" ${empty leaveError ? 'hidden' : ''} role="dialog" aria-modal="true" aria-labelledby="leaveTitle">
    <form class="card" action="${ctx}/settings/profile/leave" method="post">
      <h2 id="leaveTitle">정말 탈퇴할까요?</h2>
      <p>탈퇴하면 아래 기록이 모두 지워지고 <b>되돌릴 수 없어요.</b></p>
      <ul><li>체성분 · 식단 · 운동 기록</li><li>목표, AI 코치 대화와 추천</li><li>참여한 챌린지, 카드와 뱃지</li><li>고객센터 문의</li></ul>
      <label class="lbl" for="leavePw">확인을 위해 비밀번호를 입력해 주세요</label>
      <div class="field ${not empty leaveError ? 'warn' : ''}"><input id="leavePw" type="password" name="password" autocomplete="current-password" required></div>
      <c:if test="${not empty leaveError}"><p class="err">${fn:escapeXml(leaveError)}</p></c:if>
      <div class="row2"><button class="btn" type="button" id="leaveCancel">취소</button><button class="btn danger" type="submit">탈퇴하기</button></div>
    </form>
  </div>
</main>
<script>
(function () {
  var a = document.getElementById('pw1'), b = document.getElementById('pw2'), m = document.getElementById('pwMismatch');
  function check() { m.hidden = !b.value || a.value === b.value; }
  var r = document.getElementById('pwRule');
  function rule() { r.hidden = !a.value || /^[0-9]{8}$/.test(a.value); }
  a.addEventListener('input', check); b.addEventListener('input', check); a.addEventListener('input', rule);
  // 회원 탈퇴 확인 창 열기 / 닫기
  var pop = document.getElementById('leavePop');
  document.getElementById('leaveOpen').addEventListener('click', function () { pop.hidden = false; document.getElementById('leavePw').focus(); });
  document.getElementById('leaveCancel').addEventListener('click', function () { pop.hidden = true; });
  pop.addEventListener('click', function (e) { if (e.target === pop) pop.hidden = true; });
  document.addEventListener('keydown', function (e) { if (e.key === 'Escape') pop.hidden = true; });
})();
</script>
</body>
</html>
