<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="분석 결과 확인"/></head>
<body>
<%-- S-09 음식 분석 결과 확인·수정 (record_meal_03) · 값: foodAnalysis (FastAPI 결과, 영양값은 식약처 DB). 저장 시 meal_log --%>
<bt:gnb active="record"/>
<main class="wrap page">
  <a class="back" href="${ctx}/record/meal/upload">‹ 다시 올리기</a>
  <div class="phead tight"><div><h1>분석 결과 확인</h1><p class="sub">음식 이름이 틀리면 고쳐 주세요</p></div></div>
  <c:choose>
  <c:when test="${empty foods}">
  <div class="box" style="max-width:640px">
    <p class="first-empty">분석한 사진이 없어요. 식단 사진을 먼저 올려 주세요.</p>
    <a class="btn dark" href="${ctx}/record/meal/upload">사진 올리기</a>
  </div>
  </c:when>
  <c:otherwise>
  <div class="grid2">
    <div class="shot" style="aspect-ratio:1/1">
      <c:if test="${imageUrl != null}"><img src="${fn:escapeXml(imageUrl)}" alt="올린 음식 사진" style="width:100%;height:100%;object-fit:cover"></c:if>
      <c:forEach var="f" items="${foods}" varStatus="s"><c:if test="${f.x != null}"><span class="pin" style="left:${f.x}%;top:${f.y}%">${s.count}</span></c:if></c:forEach>
    </div>
    <form class="stack" action="${ctx}/record/meal/save" method="post">
      <c:set var="sum" value="0"/>
      <ul class="list">
        <c:forEach var="f" items="${foods}" varStatus="s">
        <c:set var="sum" value="${sum + (f.kcal == null ? 0 : f.kcal)}"/>
        <li style="${f.uncertain ? 'align-items:flex-start' : ''}">
          <span class="no">${s.count}</span>
          <input type="hidden" name="foodName_${s.count}" value="${fn:escapeXml(f.uncertain and not empty f.candidates ? f.candidates[0] : f.name)}">
          <input type="hidden" name="foodKcal_${s.count}" value="${f.kcal}">
          <c:choose>
            <c:when test="${!f.uncertain}">
            <span class="grow"><span>${fn:escapeXml(f.name)}</span><span class="sub">${fn:escapeXml(f.amount)}</span></span>
            <span class="kcal num">${f.kcal}kcal</span>
            <button class="link gray" type="button" data-toast="음식 이름 수정 창이 열려요">수정</button>
            </c:when>
            <c:otherwise>
            <span class="grow"><b>이 음식이 맞나요?</b>
              <span class="chips mt8" data-single="food${s.count}" data-name="foodName_${s.count}">
                <c:forEach var="cand" items="${f.candidates}" varStatus="cs"><button type="button" class="chip ${cs.first ? 'on' : ''}">${fn:escapeXml(cand)}</button></c:forEach>
                <button type="button" class="chip">직접 입력</button>
              </span></span>
            </c:otherwise>
          </c:choose>
        </li>
        </c:forEach>
      </ul>
      <button class="link" type="button" style="align-self:flex-start" data-toast="음식 추가 창이 열려요">+ 빠진 음식 추가</button>
      <p class="hint num">합계 ${sum}kcal</p>
      <div class="spread"><span class="label" style="margin:0">어느 끼니인가요?</span>
        <input type="hidden" name="mealType" value="">
        <div class="seg" data-name="mealType"><button type="button">아침</button><button type="button">점심</button><button type="button">저녁</button><button type="button">간식</button></div></div>
      <button class="btn dark full mt8" type="submit">저장</button>
    </form>
  </div>
  </c:otherwise>
  </c:choose>
</main>
</body>
</html>
