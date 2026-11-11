<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="건강 정보"/></head>
<body>
<%-- S-20 건강 정보 (auth_health_01) · DB: member.medication_type, 약 이름 칸(medication_name, 11/06 추가 결정), 동의·철회는 consent_history, 약 주의사항은 drug_db
     11/09 팀장 안건: 다이어트약은 "사용 중이거나 최근 중단"으로 묻고, 2단계에서 사용 상태를 고른다.
     2단계는 같은 form 안에서 화면만 바꾼다(주소·컨트롤러 그대로). 새로 보내는 값: medicationStatus(USING/STOPPED) → 백엔드 저장 필요 --%>
<c:set var="rx" value="${me.medicationType}"/>
<c:set var="edit" value="${param.mode == 'edit'}"/>
<div class="auth-bg">
  <%@ include file="/WEB-INF/views/common/auth-top.jspf" %>
  <main class="auth">
    <form class="auth-card w" id="healthForm" action="${ctx}/onboarding/health" method="post">
      <input type="hidden" name="medicationType" id="rxv" value="${fn:escapeXml(rx)}">
      <input type="hidden" name="mode" value="${edit ? 'edit' : ''}">

      <%-- 1단계: 약 종류 --%>
      <div class="stack" id="step1" style="gap:10px">
        <div class="spread"><a class="back" style="margin-top:0" href="${ctx}${edit ? '/settings' : '/signup'}">‹ 이전</a><span class="small muted">선택 입력</span></div>
        <h1>지금 복용 중인 약이 있나요?</h1>
        <c:if test="${not empty error}"><p class="hint amber">${fn:escapeXml(error)}</p></c:if>
        <p class="lead">답에 따라 AI 코치가 추천하는 식단과 운동이 달라져요. 건너뛰면 "약 없음"으로 시작하고, 나중에 내 정보에서 바꿀 수 있어요.</p>

        <div class="stack" data-single="rx" onclick="const b=event.target.closest('.pick');if(b){document.getElementById('rxv').value=b.dataset.v;healthStep.sync()}">
          <button type="button" class="pick ${rx == 'NONE' ? 'on' : ''}" data-show="none" data-v="NONE"><span class="radio"></span><b>복용 중인 약이 없어요</b><span>체성분과 식단에 맞춘 일반 맞춤 추천을 받아요</span></button>
          <button type="button" class="pick ${rx == 'DIET_DRUG' ? 'on' : ''}" data-show="obesity" data-v="DIET_DRUG"><span class="radio"></span><b>다이어트약(마운자로·위고비 등)을 사용 중이거나 최근 중단했어요</b><span>주사형·먹는 약 모두 해당돼요. 다음 화면에서 지금 상태를 골라요.</span></button>
          <button type="button" class="pick ${rx == 'OTHER' ? 'on' : ''}" data-show="other" data-v="OTHER"><span class="radio"></span><b>다른 질환으로 진단받고 약을 먹고 있어요</b><span>고혈압·당뇨·갑상선 질환 등. 진통제·소화제처럼 잠깐 먹는 약은 빼 주세요.</span></button>
        </div>

        <p class="hint mt8" data-panel-of="rx" data-panel="obesity" ${rx != 'DIET_DRUG' ? 'hidden' : ''}>약 이름과 지금 사용 상태는 다음 화면에서 물어볼게요.</p>
        <p class="hint green mt8" data-panel-of="rx" data-panel="none" ${rx != 'NONE' ? 'hidden' : ''}>입력한 체성분과 식단에 맞춰 일반적인 맞춤 식단·운동을 추천해요.</p>
        <div class="stack mt8" data-panel-of="rx" data-panel="other" ${rx != 'OTHER' ? 'hidden' : ''}>
          <p class="hint amber"><b>반드시 담당 의사와 상의한 뒤 진행하세요.</b> 기본 식단·운동 추천은 제공하지만, 이 안내가 화면과 코치 답변에 항상 함께 보여요.</p>
          <label class="label" for="cond">질환이나 약 이름 <span class="opt">(선택)</span></label>
          <div class="field"><input id="cond" name="conditionName" placeholder="예: 고혈압약" value="${rx == 'OTHER' ? fn:escapeXml(me.medicationName) : ''}"></div>
        </div>

        <label class="check mt16" id="consentRow1" ${rx == 'DIET_DRUG' ? 'hidden' : ''}><input type="checkbox" id="consent1" name="sensitiveConsent" ${me != null and me.sensitiveConsent ? 'checked' : ''}><span><b>민감정보(건강 정보) 수집·이용 동의</b> · 약 정보를 입력하면 필수<br><span class="small muted">약 정보는 코칭 안내에만 쓰고, 동의를 철회하면 바로 삭제돼요.</span></span></label>
        <p class="note mt8">바디톡은 약의 처방·용량·중단을 판단하지 않아요.</p>
        <div class="row mt8">
          <a class="btn" style="height:48px" href="${ctx}${edit ? '/settings' : '/onboarding/goal'}">${edit ? '취소' : '건너뛰기'}</a>
          <button class="btn dark" style="flex:1;height:48px" type="submit" id="next1">${rx == 'DIET_DRUG' ? '다음: 사용 상태' : (edit ? '저장하기' : '다음: 목표 설정')}</button>
        </div>
      </div>

      <%-- 2단계: 다이어트약 사용 상태 (1단계에서 다이어트약을 고르고 "다음"을 누르면 보임) --%>
      <div class="stack" id="step2" style="gap:10px" hidden>
        <div class="spread"><button type="button" class="back link-btn" style="margin-top:0" id="back2">‹ 이전</button><span class="small muted">2 / 2</span></div>
        <h1>지금도 사용 중인가요?</h1>
        <p class="lead">사용 중일 때와 끊은 뒤에는 조심할 점이 달라요. 지금 상태에 맞춰 코칭을 바꿔 드려요.</p>

        <div class="stack" data-single="rxs" data-name="medicationStatus">
          <button type="button" class="pick two" data-show="using" data-v="USING"><span class="radio"></span><b>현재 사용 중이에요</b></button>
          <button type="button" class="pick two" data-show="stopped" data-v="STOPPED"><span class="radio"></span><b>중단했어요</b></button>
        </div>

        <label class="label" for="drug">어떤 약인가요?</label>
        <div class="field"><input id="drug" name="medicationName" placeholder="약 이름 (예: 마운자로)" value="${rx == 'DIET_DRUG' ? fn:escapeXml(me.medicationName) : ''}"></div>

        <p class="hint green mt8" data-panel-of="rxs" data-panel="using" hidden>AI 코치가 이 약의 주의사항 데이터와 대조해서, 피해야 할 음식은 거르고 먹을 수 있는 식단 위주로 추천해요. 근손실을 막도록 단백질과 근력운동도 먼저 챙겨요.</p>

        <label class="check mt16"><input type="checkbox" id="consent2" name="sensitiveConsent" ${me != null and me.sensitiveConsent ? 'checked' : ''}><span><b>민감정보(건강 정보) 수집·이용 동의</b> · 필수<br><span class="small muted">약 정보는 코칭 안내에만 쓰고, 동의를 철회하면 바로 삭제돼요.</span></span></label>
        <p class="note mt8">바디톡은 약의 처방·용량·중단을 판단하지 않아요.</p>
        <div class="row mt8">
          <button class="btn dark" style="flex:1;height:48px" type="submit" id="next2" disabled>${edit ? '저장하기' : '다음: 목표 설정'}</button>
        </div>
      </div>
    </form>
  </main>
</div>
<script>
// 다이어트약이면 1단계 "다음"에서 2단계로 넘기고, 아니면 바로 저장한다.
// 보이지 않는 단계의 동의 체크박스는 꺼서(disabled) 같은 이름 값이 두 번 가지 않게 한다.
const EDIT = ${edit};   // 내 정보에서 수정하러 온 경우 true
window.healthStep = (function () {
  const f = document.getElementById('healthForm'), rxv = document.getElementById('rxv');
  const s1 = document.getElementById('step1'), s2 = document.getElementById('step2');
  const next1 = document.getElementById('next1'), next2 = document.getElementById('next2');
  const c1 = document.getElementById('consent1'), c2 = document.getElementById('consent2');
  const isDiet = () => rxv.value === 'DIET_DRUG';
  const val = n => (f.querySelector('input[type=hidden][name="' + n + '"]') || {}).value || '';
  function check2() {
    const st = val('medicationStatus');
    next2.disabled = !(c2.checked && st);
  }
  function show(step) {
    s1.hidden = step !== 1; s2.hidden = step !== 2;
    c1.disabled = step === 2; c2.disabled = step === 1;
    window.scrollTo(0, 0);
  }
  function sync() {
    document.getElementById('consentRow1').hidden = isDiet();
    next1.textContent = isDiet() ? '다음: 사용 상태' : (EDIT ? '저장하기' : '다음: 목표 설정');
  }
  f.addEventListener('submit', e => {
    if (!s1.hidden && isDiet()) { e.preventDefault(); show(2); return; }
    if (!s1.hidden) {   // 다이어트약이 아니면 2단계 값은 보내지 않는다
      ['medicationStatus'].forEach(n => { const i = f.querySelector('input[type=hidden][name="' + n + '"]'); if (i) i.remove(); });
      document.getElementById('drug').disabled = true;
    }
  });
  document.getElementById('back2').addEventListener('click', () => show(1));
  s2.addEventListener('click', () => setTimeout(check2));
  c2.addEventListener('change', check2);
  show(1);
  return { sync };
})();
</script>
</body>
</html>
