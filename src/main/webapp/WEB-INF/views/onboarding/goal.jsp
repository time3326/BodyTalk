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
          <div class="spread"><a class="back" style="margin-top:0" href="${ctx}/onboarding/health">‹ 이전</a><span class="small muted num">1 / 2</span></div>
          <div class="steps"><i class="on"></i><i></i></div>
        </c:otherwise>
      </c:choose>
      <input type="hidden" name="mode" value="${edit ? 'edit' : ''}">
      <h1>어떤 목표로 시작할까요?</h1>
      <input type="hidden" name="goalType" id="gt" value="${fn:escapeXml(goal.goalType)}">
      <div class="grid3" data-single="goal" onclick="const b=event.target.closest('.pick');if(b)document.getElementById('gt').value=b.dataset.v">
        <button type="button" class="pick ${goal.goalType == '다이어트' ? 'on' : ''}" data-v="다이어트"><b>다이어트</b><span>체지방을 줄이고 근육은 지켜요</span></button>
        <button type="button" class="pick ${goal.goalType == '벌크업' ? 'on' : ''}" data-v="벌크업"><b>벌크업</b><span>근육량을 늘려요</span></button>
        <button type="button" class="pick ${goal.goalType == '식단 관리' ? 'on' : ''}" data-v="식단 관리"><b>식단 관리</b><span>영양 균형과 식습관을 바로잡아요</span></button>
      </div>
      <div class="fgrid mt16">
        <div class="f"><label class="label" for="tw">목표 체중</label><div class="field"><input id="tw" name="targetWeight" inputmode="decimal" class="num" required value="${goal.targetWeight}"><span class="unit">kg</span></div></div>
        <div class="f"><label class="label" for="per">기간</label><div class="field"><select id="per" name="weeks">
          <c:forEach var="w" begin="4" end="16" step="4"><option value="${w}" ${goal != null and goal.totalWeeks() == w ? 'selected' : ''}>${w}주</option></c:forEach>
        </select></div></div>
      </div>
      <c:if test="${goal != null and goal.currentWeight != null}"><p class="hint green mt8 num">현재 ${goal.currentWeight}kg 기준이에요.</p></c:if>
      <button class="btn dark full" type="submit">${edit ? '저장하기' : '다음'}</button>
    </form>
  </main>
</div>
</body>
</html>
