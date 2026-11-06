<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="건강 정보"/></head>
<body>
<%-- S-20 건강 정보 (auth_health_01) · DB: member.medication_type, 약 이름 칸(medication_name, 11/06 추가 결정), 동의·철회는 consent_history, 약 주의사항은 drug_db --%>
<c:set var="rx" value="${me.medicationType}"/>
<div class="auth-bg">
  <%@ include file="/WEB-INF/views/common/auth-top.jspf" %>
  <main class="auth">
    <form class="auth-card w" action="${ctx}/onboarding/health" method="post">
      <div class="spread"><a class="back" style="margin-top:0" href="${ctx}/signup">‹ 이전</a><span class="small muted">선택 입력</span></div>
      <h1>지금 복용 중인 약이 있나요?</h1>
      <c:if test="${not empty error}"><p class="hint amber">${fn:escapeXml(error)}</p></c:if>
      <p class="lead">답에 따라 AI 코치가 추천하는 식단과 운동이 달라져요. 건너뛰면 "약 없음"으로 시작하고, 나중에 내 정보에서 바꿀 수 있어요.</p>

      <input type="hidden" name="medicationType" id="rxv" value="${fn:escapeXml(rx)}">
      <div class="stack" data-single="rx" onclick="const b=event.target.closest('.pick');if(b)document.getElementById('rxv').value=b.dataset.v">
        <button type="button" class="pick ${rx == 'NONE' ? 'on' : ''}" data-show="none" data-v="NONE"><span class="radio"></span><b>복용 중인 약이 없어요</b><span>체성분과 식단에 맞춘 일반 맞춤 추천을 받아요</span></button>
        <button type="button" class="pick ${rx == 'OBESITY' ? 'on' : ''}" data-show="obesity" data-v="OBESITY"><span class="radio"></span><b>비만 치료제를 투약 중이에요</b><span>예: 마운자로, 위고비 (주사형·먹는 약 모두)</span></button>
        <button type="button" class="pick ${rx == 'OTHER' ? 'on' : ''}" data-show="other" data-v="OTHER"><span class="radio"></span><b>다른 질환으로 진단받고 약을 먹고 있어요</b><span>고혈압·당뇨·갑상선 질환 등. 진통제·소화제처럼 잠깐 먹는 약은 빼 주세요.</span></button>
      </div>

      <div class="stack mt8" data-panel-of="rx" data-panel="obesity" ${rx != 'OBESITY' ? 'hidden' : ''}>
        <label class="label" for="drug">어떤 약인가요?</label>
        <div class="field"><input id="drug" name="medicationName" placeholder="약 이름 (예: 마운자로)" value="${rx == 'OBESITY' ? fn:escapeXml(me.medicationName) : ''}"></div>
        <p class="hint green">AI 코치가 이 약의 주의사항 데이터와 대조해서, 피해야 할 음식은 거르고 먹을 수 있는 식단 위주로 추천해요. 근손실을 막도록 단백질과 근력운동도 먼저 챙겨요.</p>
      </div>
      <p class="hint green mt8" data-panel-of="rx" data-panel="none" ${rx != 'NONE' ? 'hidden' : ''}>입력한 체성분과 식단에 맞춰 일반적인 맞춤 식단·운동을 추천해요.</p>
      <div class="stack mt8" data-panel-of="rx" data-panel="other" ${rx != 'OTHER' ? 'hidden' : ''}>
        <p class="hint amber"><b>반드시 담당 의사와 상의한 뒤 진행하세요.</b> 기본 식단·운동 추천은 제공하지만, 이 안내가 화면과 코치 답변에 항상 함께 보여요.</p>
        <label class="label" for="cond">질환이나 약 이름 <span class="opt">(선택)</span></label>
        <div class="field"><input id="cond" name="conditionName" placeholder="예: 고혈압약" value="${rx == 'OTHER' ? fn:escapeXml(me.medicationName) : ''}"></div>
      </div>

      <label class="check mt16"><input type="checkbox" name="sensitiveConsent" ${me != null and me.sensitiveConsent ? 'checked' : ''}><span><b>민감정보(건강 정보) 수집·이용 동의</b> · 약 정보를 입력하면 필수<br><span class="small muted">약 정보는 코칭 안내에만 쓰고, 동의를 철회하면 바로 삭제돼요.</span></span></label>
      <p class="note mt8">바디톡은 약의 처방·용량·중단을 판단하지 않아요.</p>
      <div class="row mt8">
        <a class="btn" style="height:48px" href="${ctx}/onboarding/goal">건너뛰기</a>
        <button class="btn dark" style="flex:1;height:48px" type="submit">다음: 목표 설정</button>
      </div>
    </form>
  </main>
</div>
</body>
</html>
