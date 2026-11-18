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
    <%-- 11/18 오늘 영양: 남은 칼로리 막대 + 탄단지 도넛 (PageDataService.nutritionToday) --%>
    <c:set var="n" value="${nutrition}"/>
    <div class="nu">
      <c:choose>
      <c:when test="${n != null}">
      <div class="box nu-card">
        <div class="nu-t"><h2>남은 칼로리</h2><span class="num">목표 <fmt:formatNumber value="${n.kcalGoal}" pattern="#,##0"/> kcal</span></div>
        <c:choose>
          <c:when test="${n.kcalOver() > 0}"><div class="nu-big num over"><fmt:formatNumber value="${n.kcalOver()}" pattern="#,##0"/> <small>kcal 넘었어요</small></div></c:when>
          <c:otherwise><div class="nu-big num"><fmt:formatNumber value="${n.kcalLeft()}" pattern="#,##0"/> <small>kcal 더 먹을 수 있어요</small></div></c:otherwise>
        </c:choose>
        <div class="nu-bar"><i class="${n.kcalOver() > 0 ? 'over' : ''}" style="width:${n.kcalPct()}%"></i></div>
        <div class="nu-s num">지금 <fmt:formatNumber value="${n.kcal}" pattern="#,##0"/> kcal · ${n.kcalGoal == 0 ? 0 : (n.kcal * 100 / n.kcalGoal).intValue()}%</div>
      </div>
      <div class="box nu-card">
        <div class="nu-t"><h2>탄단지 비율</h2><span>권장 50 : 25 : 25</span></div>
        <c:choose>
          <c:when test="${n.macroKcal() > 0}">
          <c:set var="C" value="${326.73}"/>
          <div class="nu-d">
            <svg width="140" height="140" viewBox="0 0 140 140" role="img" aria-label="탄수화물 ${n.carbRatio()}%, 단백질 ${n.proteinRatio()}%, 지방 ${n.fatRatio()}%">
              <circle r="52" cx="70" cy="70" fill="none" stroke="var(--line-2)" stroke-width="18"/>
              <circle r="52" cx="70" cy="70" fill="none" stroke="#F2B84B" stroke-width="18" stroke-dasharray="${(C * n.carbRatio() / 100) += ' ' += C}" transform="rotate(-90 70 70)"/>
              <circle r="52" cx="70" cy="70" fill="none" stroke="var(--green)" stroke-width="18" stroke-dasharray="${(C * n.proteinRatio() / 100) += ' ' += C}" stroke-dashoffset="${-C * n.carbRatio() / 100}" transform="rotate(-90 70 70)"/>
              <circle r="52" cx="70" cy="70" fill="none" stroke="#7DB9EA" stroke-width="18" stroke-dasharray="${(C * n.fatRatio() / 100) += ' ' += C}" stroke-dashoffset="${-C * (n.carbRatio() + n.proteinRatio()) / 100}" transform="rotate(-90 70 70)"/>
              <text x="70" y="66" text-anchor="middle" font-size="12" fill="var(--ink-3)">오늘</text>
              <text x="70" y="86" text-anchor="middle" font-size="17" font-weight="700" fill="var(--ink)"><fmt:formatNumber value="${n.kcal}" pattern="#,##0"/></text>
            </svg>
            <div class="nu-l num">
              <div><i style="background:#F2B84B"></i>탄수화물 ${n.carbRatio()}% <span>${n.carb}g · ${n.carbNote()}</span></div>
              <div><i style="background:var(--green)"></i>단백질 ${n.proteinRatio()}% <span>${n.protein}g · ${n.proteinNote()}</span></div>
              <div><i style="background:#7DB9EA"></i>지방 ${n.fatRatio()}% <span>${n.fat}g · ${n.fatNote()}</span></div>
            </div>
          </div>
          </c:when>
          <c:otherwise><p class="first-empty">${empty meals ? '식단을 기록하면 탄단지 비율이 보여요.' : '기록한 음식에 탄단지 정보가 없어요.'}</p></c:otherwise>
        </c:choose>
      </div>
      </c:when>
      <c:otherwise><div class="box"><h2>오늘 영양</h2><p class="first-empty">체성분을 기록하면 목표 칼로리와 탄단지 비율을 보여 드려요.</p></div></c:otherwise>
      </c:choose>
    </div>
  </div>
</main>
</body>
</html>
