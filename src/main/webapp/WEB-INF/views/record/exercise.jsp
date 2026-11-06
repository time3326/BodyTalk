<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="운동 기록"/></head>
<body>
<%-- S-11 운동 기록 (record_exercise_01) · 값: exerciseCatalog (운동·MET 테이블), exercisesToday (exercise_log). 소모 kcal = MET × 체중 × 시간 --%>
<bt:gnb active="record"/>
<main class="wrap page">
  <c:set var="recordTab" value="exercise"/>
  <%@ include file="/WEB-INF/views/common/record-tabs.jspf" %>
  <div class="grid-main">
    <div class="stack">
      <div class="row">
        <div class="field" style="flex:1;min-width:200px"><input placeholder="운동 이름 검색"></div>
        <div class="chips" data-single="cat"><button type="button" class="chip on">전체</button><button type="button" class="chip">근력</button><button type="button" class="chip">유산소</button><button type="button" class="chip">맨몸</button></div>
      </div>
      <div class="box mt8">
        <h2>기본 운동</h2>
        <c:choose>
          <c:when test="${not empty catalog}">
          <ul class="list check-list" style="columns:2;column-gap:32px">
            <c:forEach var="e" items="${catalog}">
            <li style="break-inside:avoid"><label class="check grow"><input type="checkbox" name="exerciseId" form="exForm" value="${e.id}"><span>${fn:escapeXml(e.name)}</span></label>
              <c:if test="${not empty e.videoUrl}"><a class="vid" href="${fn:escapeXml(e.videoUrl)}" target="_blank" rel="noopener">영상</a></c:if></li>
            </c:forEach>
          </ul>
          </c:when>
          <c:otherwise><p class="first-empty">운동 목록을 불러오지 못했어요.</p></c:otherwise>
        </c:choose>
      </div>
      <button class="btn" type="button" style="align-self:flex-start" data-toast="운동 이름과 횟수·시간을 입력하는 칸이 열려요">+ 목록에 없는 운동 추가</button>
    </div>
    <form class="box" id="exForm" action="${ctx}/record/exercise/save" method="post">
      <h2>오늘 한 운동</h2>
      <c:choose>
        <c:when test="${not empty todayEx}">
        <c:set var="sum" value="0"/>
        <ul class="list">
          <c:forEach var="e" items="${todayEx}">
          <c:set var="sum" value="${sum + (e.kcal == null ? 0 : e.kcal)}"/>
          <li><span class="grow">${fn:escapeXml(e.name)}</span><span class="r num">${fn:escapeXml(e.amount)}</span></li>
          </c:forEach>
        </ul>
        <p class="hint num mt8">예상 소모 약 ${sum}kcal · MET 기준</p>
        </c:when>
        <c:otherwise><p class="first-empty">왼쪽에서 오늘 한 운동을 골라 주세요.</p></c:otherwise>
      </c:choose>
      <button class="btn dark full mt16" type="submit">저장</button>
    </form>
  </div>
</main>
</body>
</html>
