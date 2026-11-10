<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="회원가입"/></head>
<body>
<%-- S-02 회원가입 (auth_signup_01) · DB: member(아이디·비밀번호·닉네임·생년월일·성별·키, role=USER), 약관 동의는 consent_history --%>
<div class="auth-bg">
  <%@ include file="/WEB-INF/views/common/auth-top.jspf" %>
  <main class="auth">
    <form class="auth-card w" action="${ctx}/signup" method="post">
      <a class="back" style="margin-top:0" href="${ctx}/login">‹ 로그인</a>
      <h1>회원가입</h1>
      <c:if test="${not empty error}"><p class="hint amber">${fn:escapeXml(error)}</p></c:if>
      <label class="label" for="id">아이디</label>
      <div class="row"><div class="field" style="flex:1"><input id="id" name="memberId" required placeholder="영문·숫자 4~16자" value="${fn:escapeXml(form.memberId)}"></div><button class="btn" type="button" style="height:46px" data-check="id" data-for="id">중복 확인</button></div>
      <span class="small check-msg" id="id-msg" hidden></span>
      <div class="fgrid">
        <div class="f"><label class="label" for="pw">비밀번호</label><div class="field"><input id="pw" name="password" required minlength="8" type="password" placeholder="8자 이상"></div></div>
        <div class="f"><label class="label" for="pw2">비밀번호 확인</label><div class="field"><input id="pw2" type="password" placeholder="한 번 더 입력"></div><span class="small check-msg bad" id="pw-msg" hidden>비밀번호가 서로 달라요</span></div>
      </div>
      <label class="label" for="nick">닉네임</label>
      <div class="field"><input id="nick" name="nickname" required maxlength="30" placeholder="코치가 부를 이름" value="${fn:escapeXml(form.nickname)}"></div>
      <div class="label">기본 정보 <span class="opt">· 기초대사량과 권장 섭취량 계산에 써요</span></div>
      <div class="row">
        <input type="hidden" name="gender" id="gender" value="${fn:escapeXml(form.gender)}"><div class="seg" onclick="if(event.target.tagName==='BUTTON')document.getElementById('gender').value=event.target.dataset.v"><button type="button" data-v="F" class="${form.gender == 'F' ? 'on' : ''}">여성</button><button type="button" data-v="M" class="${form.gender == 'M' ? 'on' : ''}">남성</button></div>
        <div class="field" style="flex:1;min-width:120px"><input type="date" name="birthDate" required aria-label="생년월일" value="${fn:escapeXml(form.birthDate)}"></div>
        <div class="field" style="width:120px"><input name="height" placeholder="키" inputmode="decimal" required value="${fn:escapeXml(form.height)}"><span class="unit">cm</span></div>
      </div>
      <div class="stack mt16">
        <label class="check"><input type="checkbox" name="agreeTerms" required><span>이용약관에 동의해요 <a class="link" href="#" data-toast="약관 전문이 열려요">보기</a></span></label>
        <label class="check"><input type="checkbox" name="agreeNotice" required><span>바디톡은 생활습관 코칭 서비스이며, 진단·처방 같은 의료 판단은 하지 않는다는 안내를 확인했어요</span></label>
      </div>
      <button class="btn dark full" type="submit">다음: 건강 정보 (선택)</button>
    </form>
  </main>
</div>
<script>
// 아이디 "중복 확인": 서버(/signup/check)에 물어보고 결과를 칸 아래에 보여 준다.
// 확인한 뒤 값을 고치면 확인이 풀리고, 확인하지 않은 채로는 가입 버튼이 넘어가지 않는다.
(function () {
  var form = document.querySelector('form.auth-card');
  var checked = { id: null };   // 확인 통과한 아이디
  function msg(el, text, ok) {
    el.textContent = text; el.hidden = false;
    el.classList.toggle('good', ok); el.classList.toggle('bad', !ok);
  }
  document.querySelectorAll('[data-check]').forEach(function (btn) {
    var type = btn.dataset.check, input = document.getElementById(btn.dataset.for);
    var out = document.getElementById(btn.dataset.for + '-msg');
    input.addEventListener('input', function () { checked[type] = null; out.hidden = true; });
    btn.addEventListener('click', function () {
      var v = input.value.trim();
      fetch('${ctx}/signup/check?type=' + type + '&value=' + encodeURIComponent(v))
        .then(function (r) { return r.json(); })
        .then(function (d) { checked[type] = d.ok ? v : null; msg(out, d.message, d.ok); })
        .catch(function () { msg(out, '확인하지 못했어요. 잠시 뒤 다시 눌러 주세요', false); });
    });
  });
  var pw = document.getElementById('pw'), pw2 = document.getElementById('pw2'), pwMsg = document.getElementById('pw-msg');
  function pwCheck() { pwMsg.hidden = !pw2.value || pw.value === pw2.value; }
  pw.addEventListener('input', pwCheck); pw2.addEventListener('input', pwCheck);
  form.addEventListener('submit', function (e) {
    var idV = document.getElementById('id').value.trim();
    if (checked.id !== idV) { e.preventDefault(); msg(document.getElementById('id-msg'), '아이디 중복 확인을 눌러 주세요', false); return; }
    if (pw.value !== pw2.value) { e.preventDefault(); pwMsg.hidden = false; }
  });
})();
</script>
</body>
</html>
