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
          <c:choose><c:when test="${param.back == 'report'}"><div class="spread"><a class="back" style="margin-top:0" href="${ctx}/report">‹ 목표 리포트</a></div></c:when><c:otherwise><div class="spread"><a class="back" style="margin-top:0" href="${ctx}/settings">‹ 내 정보</a></div></c:otherwise></c:choose>
        </c:when>
        <c:otherwise>
          <bt:joinSteps current="3"/>
          <div class="spread"><a class="back" style="margin-top:0" href="${ctx}/onboarding/health">‹ 이전</a></div>
        </c:otherwise>
      </c:choose>
      <input type="hidden" name="mode" value="${edit ? 'edit' : ''}">
      <input type="hidden" name="back" value="${param.back == 'report' ? 'report' : ''}">
      <h1>어떤 목표로 시작할까요?</h1>
      <input type="hidden" name="goalType" id="gt" value="${fn:escapeXml(goal.goalType)}">
      <div class="grid3 goal2" data-single="goal" onclick="const b=event.target.closest('.pick');if(b){document.getElementById('gt').value=b.dataset.v;btMuscle();}">
        <button type="button" class="pick ${goal.goalType == '체중 감량' ? 'on' : ''}" data-v="체중 감량"><b>체중 감량</b><span>몸무게와 체지방을 함께 줄여요</span></button>
        <button type="button" class="pick ${goal.goalType == '탄탄한 몸' ? 'on' : ''}" data-v="탄탄한 몸"><b>탄탄한 몸</b><span>몸무게는 그대로, 군살 없이 단단해져요</span></button>
      </div>
      <div class="fgrid mt16">
        <div class="f" id="twWrap"><label class="label" for="tw">목표 체중</label><div class="field"><input id="tw" name="targetWeight" inputmode="decimal" class="num" required value="${goal.targetWeight}"><span class="unit">kg</span></div></div>
        <%-- 11/19 탄탄한 몸 → 목표 체지방률 (성별은 가입 1단계 member.gender). 값은 RecordService.FAT_STEPS_F/M과 같게 --%>
        <c:set var="male" value="${me.gender == 'M'}"/>
        <div class="f fat-wrap" id="fatWrap" ${goal.goalType == '탄탄한 몸' ? '' : 'hidden'}>
          <span class="label">목표 체지방률 <span class="small muted">· ${male ? '남성' : '여성'} 기준</span></span>
          <p class="fat-say">체중보다 체지방률이 중요해요. 근력 운동과 단백질로 근육은 지키면서 체지방률을 낮춰요.</p>
          <c:set var="fsel" value="${goal != null and goal.muscleGoal() and goal.targetFatRate != null ? goal.targetFatRate : (male ? 15 : 23)}"/>
          <input type="hidden" name="targetFatRate" id="fr" value="${fsel}">
          <c:choose><c:when test="${male}">
          <div class="fat-grid" data-single="fat" onclick="const b=event.target.closest('.pick');if(b)document.getElementById('fr').value=b.dataset.v;">
            <button type="button" class="pick ${fsel == 19 ? 'on' : ''}" data-v="19"><b>옷핏이 달라져요 <em>19%</em></b><span>배·옆구리 군살이 정리돼요</span></button>
            <button type="button" class="pick ${fsel == 15 ? 'on' : ''}" data-v="15"><b>근육 라인이 보여요 <em>15%</em> <i class="rec">추천</i></b><span>어깨·가슴 윤곽이 잡히고, 가장 건강한 구간이에요</span></button>
            <button type="button" class="pick ${fsel == 13 ? 'on' : ''}" data-v="13"><b>복근이 보여요 <em>13%</em></b><span>식단을 꽤 엄격하게 지켜야 하고, 시간이 오래 걸려요</span></button>
            <button type="button" class="pick" data-v=""><b>아직 모르겠어요</b><span>첫 체성분을 기록하면 맞는 단계를 추천해 드려요</span></button>
          </div>
          <p class="fat-warn">건강을 위해 <b>10% 이하는 목표로 정할 수 없어요.</b> 피로나 호르몬 문제가 생기기 쉬워요.</p>
          </c:when><c:otherwise>
          <div class="fat-grid" data-single="fat" onclick="const b=event.target.closest('.pick');if(b)document.getElementById('fr').value=b.dataset.v;">
            <button type="button" class="pick ${fsel == 27 ? 'on' : ''}" data-v="27"><b>옷핏이 달라져요 <em>27%</em></b><span>뱃살·옆구리 군살이 줄어서 바지 허리가 편해져요</span></button>
            <button type="button" class="pick ${fsel == 23 ? 'on' : ''}" data-v="23"><b>몸 라인이 살아나요 <em>23%</em> <i class="rec">추천</i></b><span>팔뚝·허벅지가 단단해지고 허리 라인이 또렷해져요. 가장 건강한 구간이에요</span></button>
            <button type="button" class="pick ${fsel == 20 ? 'on' : ''}" data-v="20"><b>복근 라인이 보여요 <em>20%</em></b><span>배에 세로 라인이 살짝 보여요. 식단을 꽤 엄격하게 지켜야 하고 시간이 오래 걸려요</span></button>
            <button type="button" class="pick" data-v=""><b>아직 모르겠어요</b><span>첫 체성분을 기록하면 나에게 맞는 단계를 추천해 드려요</span></button>
          </div>
          <p class="fat-warn">건강을 위해 <b>18% 이하는 목표로 정할 수 없어요.</b> 생리 불순이나 호르몬 문제가 생기기 쉬워요.</p>
          </c:otherwise></c:choose>
        </div>
        <%-- 기간: − / + 로 1~20주. 값은 hidden weeks로 보냄 (app.js 공통 스테퍼가 data-min/max/unit을 읽음) --%>
        <c:set var="wk" value="${goal != null and goal.totalWeeks() >= 1 ? (goal.totalWeeks() > 20 ? 20 : goal.totalWeeks()) : 4}"/>
        <div class="f" id="wkWrap" ${goal.goalType == '탄탄한 몸' ? 'hidden' : ''}><span class="label">기간</span>
          <input type="hidden" name="weeks" value="${wk}">
          <div class="stepper wide" data-name="weeks" data-min="1" data-max="20" data-unit="주">
            <button type="button" data-d="-" aria-label="1주 줄이기" ${wk <= 1 ? 'disabled' : ''}>−</button><span class="num">${wk}주</span><button type="button" data-d="+" aria-label="1주 늘리기" ${wk >= 20 ? 'disabled' : ''}>+</button>
          </div>
        </div>
      </div>
      <c:if test="${goal == null or goal.currentWeight == null}"><p class="hint mt8" id="curHint">현재 체중은 가입 후 체성분을 기록하면 자동으로 들어가요.</p></c:if>
      <c:if test="${goal != null and goal.currentWeight != null}"><p class="hint green mt8 num">현재 ${goal.currentWeight}kg<c:if test="${goal.currentFatRate != null}"> · 체지방률 ${goal.currentFatRate}%</c:if> 기준이에요.</p></c:if>
      <script>
        function btMuscle(){ const on=document.getElementById('gt').value==='탄탄한 몸', tw=document.getElementById('tw');
          document.getElementById('fatWrap').hidden=!on; document.getElementById('twWrap').hidden=on; document.getElementById('wkWrap').hidden=on; tw.required=!on;
          const h=document.getElementById('curHint'); if(h) h.textContent=on?'현재 체지방률은 가입 후 체성분을 기록하면 자동으로 들어가요.':'현재 체중은 가입 후 체성분을 기록하면 자동으로 들어가요.'; }
      </script>
      <button class="btn dark full" type="submit">${edit ? '저장하기' : '다음'}</button>
    </form>
  </main>
</div>
</body>
</html>
