<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="운동 기록"/></head>
<body>
<%-- S-11 운동 기록 (record_exercise_01) · 값: catalog (exercise_db), todayEx (오늘 exercise_log). 체크한 운동마다 시간(분) min_{번호}를 같이 보냄. 소모 kcal = MET × 체중 × 시간 --%>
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
            <li style="break-inside:avoid"><label class="check grow"><input type="checkbox" name="exerciseId" form="exForm" value="${e.id}" data-min="ex-min-${e.id}"><span>${fn:escapeXml(e.name)}</span></label>
              <span class="ex-min"><input id="ex-min-${e.id}" type="number" name="min_${e.id}" form="exForm" value="${e.minutes}" min="1" max="600" inputmode="numeric" aria-label="${fn:escapeXml(e.name)} 운동 시간(분)" disabled>분</span>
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
<script>
  // 운동을 체크하면 옆 시간(분) 칸이 열린다. 체크 안 한 운동의 시간은 보내지 않는다(disabled)
  document.querySelectorAll('input[data-min]').forEach(function (cb) {
    var box = document.getElementById(cb.dataset.min);
    function sync() { box.disabled = !cb.checked; box.parentNode.classList.toggle('on', cb.checked); }
    cb.addEventListener('change', sync); sync();
  });
</script>
</body>
</html>
