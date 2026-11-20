<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="체성분 기록"/></head>
<body>
<%-- S-06 체성분 기록 (record_body_01) · 값: history (body_composition, 최신순)
     왼쪽: 캡처 올리기 + 최근 체성분데이터 불러오기(최근 값을 오른쪽 칸에 채움) / 오른쪽: 직접 입력 후 저장(POST /record/body/save)
     저장하면 체성분 저장 → AI 추천 생성·저장 → 홈 (추천 생성에 10~30초 걸려서 저장 중에는 버튼을 막고 안내함) --%>
<bt:gnb active="record"/>
<main class="wrap page">
  <c:set var="recordTab" value="body"/>
  <%@ include file="/WEB-INF/views/common/record-tabs.jspf" %>
  <c:set var="last" value="${empty history ? null : history[0]}"/>

  <%-- 직접 측정한 지 7일이 지나면 알림 띠 (최근 값 불러오기로 저장한 기록은 세지 않음) --%>
  <c:if test="${lastReal != null and lastReal.expired()}">
  <div class="notice" role="alert">
    <p><b>직접 측정한 지 7일이 지났어요.</b>
      <span class="num"><bt:date value="${lastReal.inputDate}" pattern="M/d (E)"/></span> 이후 새 측정이 없어요. 새로 측정한 결과로 업데이트해 주세요.</p>
  </div>
  </c:if>
  <c:if test="${not empty error}"><p class="hint amber" style="margin-bottom:16px">${fn:escapeXml(error)}</p></c:if>
  <%-- 11/20 비만두 안내 카드 --%>
  <div class="rc-guide"><img src="${ctx}/img/char/rec-body.png" alt="" width="180" height="140"><div class="rc-say"><b>체성분은 7일마다 새로 재서 올려 주세요</b><p>오늘 날짜 체성분을 저장하면 오늘의 추천이 만들어져요. 최근 값 불러오기로 저장해도 되지만, 7일마다 새로 측정한 값으로 업데이트해 주세요.</p></div></div>

  <div class="grid-main mt24">
    <form class="stack" action="${ctx}/record/body/upload" method="post" enctype="multipart/form-data">
      <label class="drop">
        <input type="file" name="file" accept="image/*" hidden onchange="this.form.submit()">
        <span class="plus">+</span>
        <b>측정 결과 화면 캡처 올리기</b>
        <span class="small muted">눌러서 고르세요 · JPG, PNG</span>
      </label>
      <c:choose>
        <c:when test="${last != null}">
        <button type="button" class="btn" id="loadLast"
          data-date="<bt:date value="${last.inputDate}" pattern="M/d (E)"/>"
          data-weight="${last.weight}" data-muscle="${last.skeletalMuscle}" data-fat-mass="${last.bodyFatMass}"
          data-fat-rate="${last.bodyFatRate}" data-bmr="${last.bmr}">최근 체성분데이터 불러오기</button>
        </c:when>
        <c:otherwise><button type="button" class="btn" disabled title="아직 저장한 기록이 없어요">최근 체성분데이터 불러오기</button></c:otherwise>
      </c:choose>
      <p class="label">잘 인식되는 캡처</p>
      <div class="samples"><div class="good">숫자가 다 보임</div><div>숫자 잘림</div><div>흐림</div></div>
    </form>

    <form class="box" id="bodyForm" action="${ctx}/record/body/save" method="post">
      <div class="spread"><h2>체성분 입력</h2><a class="link gray" href="${ctx}/report">지난 기록 보기 ›</a></div>
      <p class="hint green" id="loadedMsg" style="margin-bottom:14px" hidden></p>
      <input type="hidden" name="copied" id="copied" value="1" disabled>
      <div class="fgrid">
        <div class="f" style="grid-column:1/-1"><label class="lbl" for="d">측정일</label><div class="field"><input id="d" type="date" name="inputDate" value="${not empty form.inputDate ? fn:escapeXml(form.inputDate) : today}" max="${today}"></div></div>
        <div class="f"><label class="lbl" for="w">체중</label><div class="field"><input id="w" class="num" name="weight" inputmode="decimal" value="${fn:escapeXml(form.weight)}" required><span class="unit">kg</span></div></div>
        <div class="f"><label class="lbl" for="sm">골격근량</label><div class="field"><input id="sm" class="num" name="skeletalMuscle" inputmode="decimal" value="${fn:escapeXml(form.skeletalMuscle)}" required><span class="unit">kg</span></div></div>
        <div class="f"><label class="lbl" for="fm">체지방량</label><div class="field"><input id="fm" class="num" name="bodyFatMass" inputmode="decimal" value="${fn:escapeXml(form.bodyFatMass)}" required><span class="unit">kg</span></div></div>
        <div class="f"><label class="lbl" for="fr">체지방률</label><div class="field"><input id="fr" class="num" name="bodyFatRate" inputmode="decimal" value="${fn:escapeXml(form.bodyFatRate)}"><span class="unit">%</span></div></div>
        <div class="f"><label class="lbl" for="bmi">BMI</label><div class="field auto"><input id="bmi" class="num" name="bmi" readonly tabindex="-1"><span class="unit">자동 계산</span></div></div>
        <div class="f"><label class="lbl" for="bmr">기초대사량</label><div class="field"><input id="bmr" class="num" name="bmr" inputmode="numeric" value="${fn:escapeXml(form.bmr)}" required><span class="unit">kcal</span></div></div>
      </div>
      <button class="btn dark mt16" id="saveBtn" style="width:100%;height:48px" type="submit">저장하고 오늘의 추천 받기</button>
      <p class="note mt16">직접 새로 측정해 저장했을 때만 7일을 다시 세요. 저장한 값으로 오늘의 식단·운동 추천을 만들어 홈으로 넘어가요. (10~30초 걸려요)</p>
    </form>
  </div>
</main>
<script>
(function () {
  var heightCm = ${me != null and me.height != null ? me.height : 0};
  var $ = function (id) { return document.getElementById(id); };
  // BMI = 체중(kg) ÷ 키(m)². 키가 없으면 비워 두고 서버가 계산
  function calcBmi() {
    var w = parseFloat($('w').value), h = heightCm / 100;
    $('bmi').value = (w > 0 && h > 0) ? (w / (h * h)).toFixed(1) : '';
  }
  $('w').addEventListener('input', calcBmi);
  calcBmi(); // 오류로 돌아왔을 때 다시 채운 체중으로 BMI 계산
  var btn = $('loadLast');
  if (btn) btn.addEventListener('click', function () {
    var d = btn.dataset;
    $('w').value = d.weight || ''; $('sm').value = d.muscle || ''; $('fm').value = d.fatMass || '';
    $('fr').value = d.fatRate || ''; $('bmr').value = d.bmr || '';
    calcBmi();
    $('copied').disabled = false;   // 불러오기로 시작한 저장 → 서버에서 COPY로 기록
    var msg = $('loadedMsg');
    msg.textContent = d.date + ' 측정값을 불러왔어요. 바뀐 값만 고쳐서 저장하세요.';
    msg.hidden = false;
  });

  // 저장하면 AI 추천까지 만드느라 시간이 걸려서, 중복 제출을 막고 안내를 보여 준다
  var form = $('bodyForm');
  form.addEventListener('submit', function () {
    var b = $('saveBtn');
    b.disabled = true;
    b.textContent = '추천을 만들고 있어요… (10~30초)';
  });
})();
</script>
</body>
</html>
