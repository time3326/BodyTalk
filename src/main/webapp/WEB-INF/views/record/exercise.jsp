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
        <div class="field" style="flex:1;min-width:200px"><input id="exQ" type="search" placeholder="운동 이름 검색" autocomplete="off" aria-label="운동 이름 검색"></div>
        <div class="chips" data-single="cat" id="exCat"><button type="button" class="chip on" data-cat="">전체</button><button type="button" class="chip" data-cat="근력">근력</button><button type="button" class="chip" data-cat="유산소">유산소</button><button type="button" class="chip" data-cat="맨몸">맨몸</button></div>
      </div>
      <div class="box mt8">
        <h2 id="exTitle">기본 운동</h2>
        <c:choose>
          <c:when test="${not empty catalog}">
          <ul class="list check-list" style="columns:2;column-gap:32px">
            <c:forEach var="e" items="${catalog}">
            <li style="break-inside:avoid" data-cat="${fn:escapeXml(e.category)}" data-name="${fn:escapeXml(e.name)}"><label class="check grow"><input type="checkbox" name="exerciseId" form="exForm" value="${e.id}" data-min="ex-min-${e.id}"><span>${fn:escapeXml(e.name)}</span></label>
              <span class="ex-min"><input id="ex-min-${e.id}" type="number" name="min_${e.id}" form="exForm" value="${e.minutes}" min="1" max="600" inputmode="numeric" aria-label="${fn:escapeXml(e.name)} 운동 시간(분)" disabled>분</span>
              <c:if test="${not empty e.videoUrl}"><a class="vid" href="${fn:escapeXml(e.videoUrl)}" target="_blank" rel="noopener">영상</a></c:if></li>
            </c:forEach>
          </ul>
          <p class="first-empty" id="exNone" hidden>찾는 운동이 없어요. 다른 이름이나 분류로 찾아보세요.</p>
          </c:when>
          <c:otherwise><p class="first-empty">운동 목록을 불러오지 못했어요.</p></c:otherwise>
        </c:choose>
      </div>
    </div>
    <form class="box" id="exForm" action="${ctx}/record/exercise/save" method="post">
      <h2>오늘 한 운동</h2>
      <c:choose>
        <c:when test="${not empty todayEx}">
        <c:set var="sum" value="0"/>
        <ul class="list">
          <c:forEach var="e" items="${todayEx}">
          <c:set var="sum" value="${sum + (e.kcal == null ? 0 : e.kcal)}"/>
          <li class="ex-today"><span class="grow">${fn:escapeXml(e.name)}</span><span class="r num">${fn:escapeXml(e.amount)}<c:if test="${e.kcal != null}"> · ${e.kcal}kcal</c:if></span>
            <button type="submit" class="ex-del" form="exDel" name="logId" value="${e.id}" aria-label="${fn:escapeXml(e.name)} 기록 삭제">삭제</button></li>
          </c:forEach>
        </ul>
        <p class="hint num mt8">예상 소모 약 ${sum}kcal · MET 기준</p>
        </c:when>
        <c:otherwise><p class="first-empty">왼쪽에서 오늘 한 운동을 골라 주세요.</p></c:otherwise>
      </c:choose>
      <button class="btn dark full mt16" type="submit">저장</button>
    </form>
    <form id="exDel" action="${ctx}/record/exercise/delete" method="post" hidden></form>
  </div>
</main>
<script>
  // 운동을 체크하면 옆 시간(분) 칸이 열린다. 체크 안 한 운동의 시간은 보내지 않는다(disabled)
  document.querySelectorAll('input[data-min]').forEach(function (cb) {
    var box = document.getElementById(cb.dataset.min);
    function sync() { box.disabled = !cb.checked; box.parentNode.classList.toggle('on', cb.checked); }
    cb.addEventListener('change', sync); sync();
  });

  // 11/20 검색칸 + 분류(전체·근력·유산소·맨몸): 화면 안에서 목록을 거른다. 가려진 운동도 체크는 그대로 남아 저장된다
  (function () {
    var q = document.getElementById('exQ'), cats = document.getElementById('exCat'), none = document.getElementById('exNone');
    var items = document.querySelectorAll('.check-list li[data-name]');
    if (!q || !cats || !items.length) return;
    var cat = '';
    function norm(s) { return (s || '').replace(/\s+/g, '').toLowerCase(); }
    function filter() {
      var k = norm(q.value), shown = 0;
      items.forEach(function (li) {
        var ok = (!cat || li.dataset.cat === cat) && (!k || norm(li.dataset.name).indexOf(k) >= 0);
        li.hidden = !ok; if (ok) shown++;
      });
      if (none) none.hidden = shown > 0;
    }
    q.addEventListener('input', filter);
    q.addEventListener('keydown', function (e) { if (e.key === 'Enter') e.preventDefault(); });
    cats.addEventListener('click', function (e) {
      var b = e.target.closest('[data-cat]'); if (!b) return;
      cat = b.dataset.cat; filter();
      var t = document.getElementById('exTitle'); if (t) t.textContent = cat || '기본 운동'; // 분류를 누르면 제목도 그 분류 이름으로
    });
  })();
</script>
</body>
</html>
