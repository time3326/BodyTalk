<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="목표 설정"/></head>
<body>
<%-- S-03 목표 설정 1/2 (goal_setup_01) · DB: member_goal(goal_type, target_weight, start_date, target_date, start_weight, goal_status) --%>
<c:set var="edit" value="${param.mode == 'edit'}"/>
<div class="auth-bg">
  <%@ include file="/WEB-INF/views/common/auth-top.jspf" %>
  <main class="auth">
    <form class="auth-card w" action="${ctx}/onboarding/goal" method="post">
      <c:choose>
        <c:when test="${edit}">
          <div class="spread"><a class="back" style="margin-top:0" href="${ctx}/settings">‹ 내 정보</a></div>
        </c:when>
        <c:otherwise>
          <bt:joinSteps current="3"/>
          <div class="spread"><a class="back" style="margin-top:0" href="${ctx}/onboarding/health">‹ 이전</a></div>
        </c:otherwise>
      </c:choose>
      <input type="hidden" name="mode" value="${edit ? 'edit' : ''}">
      <h1>어떤 목표로 시작할까요?</h1>
      <input type="hidden" name="goalType" id="gt" value="${fn:escapeXml(goal.goalType)}">
      <div class="grid3" data-single="goal" onclick="const b=event.target.closest('.pick');if(b){document.getElementById('gt').value=b.dataset.v;btMuscle();}">
        <button type="button" class="pick ${goal.goalType == '다이어트' ? 'on' : ''}" data-v="다이어트"><b>다이어트</b><span>체지방을 줄이고 근육은 지켜요</span></button>
        <button type="button" class="pick ${goal.goalType == '벌크업' ? 'on' : ''}" data-v="벌크업"><b>벌크업</b><span>근육량을 늘려요</span></button>
        <button type="button" class="pick ${goal.goalType == '식단 관리' ? 'on' : ''}" data-v="식단 관리"><b>식단 관리</b><span>영양 균형과 식습관을 바로잡아요</span></button>
      </div>
      <div class="fgrid mt16">
        <div class="f"><label class="label" for="tw">목표 체중</label><div class="field"><input id="tw" name="targetWeight" inputmode="decimal" class="num" required value="${goal.targetWeight}"><span class="unit">kg</span></div></div>
        <%-- 11/16 벌크업일 때만: 목표 골격근 (member_goal.target_muscle_mass, 근육 비만두 단계 계산) --%>
        <div class="f" id="tmWrap" ${goal.goalType == '벌크업' ? '' : 'hidden'}><label class="label" for="tm">목표 골격근</label><div class="field"><input id="tm" name="targetMuscle" inputmode="decimal" class="num" value="${goal.targetMuscle}" ${goal.goalType == '벌크업' ? 'required' : ''}><span class="unit">kg</span></div></div>
        <%-- 기간: − / + 로 1~20주. 값은 hidden weeks로 보냄 (app.js 공통 스테퍼가 data-min/max/unit을 읽음) --%>
        <c:set var="wk" value="${goal != null and goal.totalWeeks() >= 1 ? (goal.totalWeeks() > 20 ? 20 : goal.totalWeeks()) : 4}"/>
        <div class="f"><span class="label">기간</span>
          <input type="hidden" name="weeks" value="${wk}">
          <div class="stepper wide" data-name="weeks" data-min="1" data-max="20" data-unit="주">
            <button type="button" data-d="-" aria-label="1주 줄이기" ${wk <= 1 ? 'disabled' : ''}>−</button><span class="num">${wk}주</span><button type="button" data-d="+" aria-label="1주 늘리기" ${wk >= 20 ? 'disabled' : ''}>+</button>
          </div>
        </div>
      </div>
      <c:if test="${goal != null and goal.currentWeight != null}"><p class="hint green mt8 num">현재 ${goal.currentWeight}kg<c:if test="${goal.currentMuscle != null}"> · 골격근 ${goal.currentMuscle}kg</c:if> 기준이에요.</p></c:if>
      <script>
        function btMuscle(){ const on=document.getElementById('gt').value==='벌크업', w=document.getElementById('tmWrap'), i=document.getElementById('tm'); w.hidden=!on; i.required=on; }
      </script>
      <button class="btn dark full" type="submit">${edit ? '저장하기' : '다음'}</button>
    </form>
  </main>
</div>
</body>
</html>
