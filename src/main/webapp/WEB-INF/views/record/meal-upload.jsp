<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="식단 사진 올리기"/></head>
<body>
<%-- S-08 식단 사진 올리기 (record_meal_02) · 사진은 FastAPI(Qwen3-VL)로 분석. 값: mealsToday --%>
<bt:gnb active="record"/>
<main class="wrap page">
  <a class="back" href="${ctx}/record/meal">‹ 식단</a>
  <div class="phead tight"><div><h1>식단 사진 올리기</h1><p class="sub">한 장에 여러 음식이 있어도 괜찮아요</p></div></div>
  <div class="grid-main">
    <form class="stack" action="${ctx}/record/meal/upload" method="post" enctype="multipart/form-data">
      <label class="drop" style="min-height:320px">
        <input type="file" name="file" accept="image/*" hidden onchange="this.form.submit()">
        <span class="plus">+</span>
        <b>음식 사진을 눌러서 고르세요</b>
        <span class="small muted">위에서 내려다본 사진이 가장 잘 인식돼요</span>
      </label>
      <button class="btn" type="button" data-toast="음식 검색 화면은 아직 준비 중이에요">사진 없이 음식 검색하기</button>
    </form>
    <div class="box">
      <h2>오늘 기록한 식사</h2>
      <c:choose>
        <c:when test="${not empty meals}">
        <ul class="list">
          <c:forEach var="m" items="${meals}"><li><span class="meal">${fn:escapeXml(m.mealType)}</span><span class="grow">${fn:escapeXml(m.foods)}</span><span class="kcal num">${m.kcal}kcal</span></li></c:forEach>
        </ul>
        </c:when>
        <c:otherwise><p class="first-empty">오늘 기록한 식사가 없어요.</p></c:otherwise>
      </c:choose>
    </div>
  </div>
</main>
</body>
</html>
