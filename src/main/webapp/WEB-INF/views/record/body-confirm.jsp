<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="인식 결과 확인"/></head>
<body>
<%-- S-07 체성분 인식 결과 확인·수정 (record_body_02) · 값: ocrResult (FastAPI OCR). 저장 시 body_composition에 1행 --%>
<bt:gnb active="record"/>
<c:set var="o" value="${ocr}"/>
<c:set var="lowFat" value="${o != null and o.bodyFatRate != null and o.bodyFatRate < 5}"/>
<main class="wrap page">
  <a class="back" href="${ctx}/record/body">‹ 체성분 기록</a>
  <div class="phead tight"><div><h1>${o != null ? '인식 결과 확인' : '체성분 직접 입력'}</h1><p class="sub">${o != null ? '틀린 값은 눌러서 고쳐 주세요' : '측정 결과지의 숫자를 그대로 적어 주세요'}</p></div></div>
  <c:if test="${not empty error}"><p class="hint amber">${fn:escapeXml(error)}</p></c:if>
  <div class="${imageUrl != null ? 'grid2' : ''}">
    <c:if test="${imageUrl != null}"><div class="shot"><img src="${fn:escapeXml(imageUrl)}" alt="올린 캡처" style="width:100%;height:100%;object-fit:contain"></div></c:if>
    <form class="stack" style="max-width:640px" action="${ctx}/record/body/save" method="post">
      <div class="fgrid">
        <div class="f" style="grid-column:1/-1"><label class="lbl" for="d">측정일</label><div class="field"><input id="d" type="date" name="inputDate" value="${o != null and o.inputDate != null ? o.inputDate : today}"></div></div>
        <div class="f"><label class="lbl" for="w">체중</label><div class="field"><input id="w" class="num" name="weight" inputmode="decimal" value="${o.weight}"><span class="unit">kg</span></div></div>
        <div class="f"><label class="lbl" for="sm">골격근량</label><div class="field"><input id="sm" class="num" name="skeletalMuscle" inputmode="decimal" value="${o.skeletalMuscle}"><span class="unit">kg</span></div></div>
        <div class="f"><label class="lbl" for="fm">체지방량</label><div class="field"><input id="fm" class="num" name="bodyFatMass" inputmode="decimal" value="${o.bodyFatMass}"><span class="unit">kg</span></div></div>
        <div class="f"><label class="lbl" for="fr">체지방률</label><div class="field ${lowFat ? 'warn' : ''}"><input id="fr" class="num" name="bodyFatRate" inputmode="decimal" value="${o.bodyFatRate}"><span class="unit">%</span></div>
          <c:if test="${lowFat}"><span class="small" style="color:var(--amber)">값이 너무 작아요. 소수점을 잘못 읽었는지 확인해 주세요.</span></c:if></div>
        <div class="f"><label class="lbl" for="bmi">BMI</label><div class="field auto"><input id="bmi" class="num" name="bmi" value="${o.bmi}" readonly><span class="unit">자동 계산</span></div></div>
        <div class="f"><label class="lbl" for="bmr">기초대사량</label><div class="field"><input id="bmr" class="num" name="bmr" inputmode="numeric" value="${o.bmr}"><span class="unit">kcal</span></div></div>
      </div>
      <div class="row mt16"><a class="btn" href="${ctx}/record/body">다시 올리기</a><button class="btn dark" style="flex:1" type="submit">저장</button></div>
      <p class="note">저장하면 마지막 측정일이 바뀌고 7일을 다시 세요. 처음 저장이면 코칭 시작 화면으로 넘어가요.</p>
    </form>
  </div>
</main>
</body>
</html>
