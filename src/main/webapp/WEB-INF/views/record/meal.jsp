<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="식단 기록"/></head>
<body>
<%-- S-10 하루 식단 요약 (record_meal_01) · 값: mealsToday (meal_log), nutritionToday --%>
<bt:gnb active="record"/>
<main class="wrap page">
  <c:set var="recordTab" value="meal"/>
  <%@ include file="/WEB-INF/views/common/record-tabs.jspf" %>
  <div class="grid-main">
    <div>
      <div class="box">
        <div class="spread"><h2>오늘 먹은 것</h2><a class="btn dark sm" href="${ctx}/record/meal/upload">+ 사진으로 기록</a></div>
        <c:choose>
          <c:when test="${not empty meals}">
          <ul class="list">
            <c:forEach var="m" items="${meals}">
            <li><span class="meal">${fn:escapeXml(m.mealType)}</span>
              <span class="grow"><span>${fn:escapeXml(m.foods)}</span><c:if test="${m.time != null}"><span class="sub"><bt:date value="${m.time}" pattern="HH:mm"/> · ${fn:escapeXml(m.source)}</span></c:if></span>
              <span class="kcal num"><fmt:formatNumber value="${m.kcal}" pattern="#,##0"/>kcal</span></li>
            </c:forEach>
          </ul>
          </c:when>
          <c:otherwise><p class="first-empty">오늘 기록한 식사가 없어요.</p></c:otherwise>
        </c:choose>
      </div>
      <a class="btn mt16" href="${ctx}/coach">코치에게 다음 끼니 추천받기</a>
    </div>
    <div class="box">
      <h2>오늘 영양</h2>
      <c:set var="n" value="${nutrition}"/>
      <c:choose>
        <c:when test="${n != null}">
        <div class="big-kcal num"><b><fmt:formatNumber value="${n.kcal}" pattern="#,##0"/></b><span>/ <fmt:formatNumber value="${n.kcalGoal}" pattern="#,##0"/> kcal</span></div>
        <p class="note"><fmt:formatNumber value="${n.kcalLeft()}" pattern="#,##0"/>kcal 남았어요.</p>
        <div class="bars num">
          <div class="b"><div class="spread"><span>탄수화물</span><span><b>${n.carb}</b> / ${n.carbGoal}g</span></div><div class="meter2"><i style="width:${n.carbPct()}%"></i></div></div>
          <div class="b"><div class="spread"><span>단백질</span><span><b>${n.protein}</b> / ${n.proteinGoal}g</span></div><div class="meter2 bl"><i style="width:${n.proteinPct()}%"></i></div></div>
          <div class="b"><div class="spread"><span>지방</span><span><b>${n.fat}</b> / ${n.fatGoal}g</span></div><div class="meter2"><i style="width:${n.fatPct()}%"></i></div></div>
        </div>
        </c:when>
        <c:otherwise><p class="first-empty">식단을 기록하면 오늘 섭취량이 보여요.</p></c:otherwise>
      </c:choose>
    </div>
  </div>
</main>
</body>
</html>
