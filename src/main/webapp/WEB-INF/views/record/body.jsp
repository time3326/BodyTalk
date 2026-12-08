<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="체성분 기록"/>
<style>
/* 체성분 입력: 업로드 영역 축소 + 잘 인식되는 캡처 안내 (이 화면 전용) */
.grid-main .stack label.drop{display:flex;flex-direction:row;align-items:center;justify-content:center;gap:14px;height:auto;min-height:0;padding:16px 18px;text-align:center;cursor:pointer}
.grid-main .stack label.drop .plus{flex:none;margin:0;width:40px;height:40px;font-size:22px}
.grid-main .stack label.drop .dtxt{display:flex;flex-direction:column;align-items:center;text-align:center;gap:2px}
.grid-main .stack label.drop .dtxt b{font-size:17px;line-height:1.3}
.grid-main .stack label.drop .dtxt .small{font-size:14px!important;line-height:1.25}
.grid-main .stack .btn.loadbtn{display:flex;flex-direction:column;align-items:center;justify-content:center;gap:4px;line-height:1.3;text-align:center;font-size:17px}
.grid-main .stack .btn.loadbtn small{display:block;font-weight:400;font-size:14px;opacity:.7;line-height:1.25}
.cap-tips{margin-top:6px}
.grid-main .stack label.drop{min-height:98px}   /* 11/25 웹: 캡처 칸·불러오기 1.3배 (76→98, 77→100px) */
.grid-main .stack .btn.loadbtn{width:100%;height:100px}
.grid-main .stack .btn.loadbtn .lm{display:none}
/* 11/25 B안은 휴대폰(720px 이하)만: 캡처 칸 줄이고 불러오기는 한 줄 버튼, '잘 읽혀요'는 못 읽었을 때만, 7일 문구 숨김 */
@media (max-width:720px){
  .grid-main .stack label.drop{padding:12px 16px;min-height:88px}
  .grid-main .stack label.drop .plus{width:32px;height:32px;font-size:18px}
  .grid-main .stack label.drop .dtxt b{font-size:16px}
  .grid-main .stack .btn.loadbtn{height:44px;flex-direction:row;gap:8px;font-size:15px}
  .grid-main .stack .btn.loadbtn small{display:inline;font-size:12px}
  .grid-main .stack .btn.loadbtn .lp{display:none}
  .grid-main .stack .btn.loadbtn .lm{display:inline}
  .cap-tips.tip-off,.body-note{display:none}
}
.cap-tips h4{margin:0 0 8px;font-size:14px}
.cap-ex{display:grid;grid-template-columns:repeat(3,1fr);gap:10px}
.cap-ex .cx{border:1px solid #e3e8e5;border-radius:10px;overflow:hidden;font-size:12px;background:#fff;display:block;margin:0;padding:0;height:auto;min-height:0}
.cap-ex .cx.cx-good{border-color:#0f7a5c}
.cap-ex .cx-sh{display:flex;flex-direction:column;gap:5px;justify-content:center;height:78px;background:#f4f6f5;padding:8px;overflow:hidden}
.cap-ex .cx-sh i{display:block;height:7px;border-radius:3px;background:#6b7772;opacity:.55}
.cap-ex .cx-sh i:nth-child(2){width:70%}.cap-ex .cx-sh i:nth-child(3){width:85%}
.cap-ex .cx-cut i:nth-child(3){width:160%}
.cap-ex .cx-blur i{filter:blur(2.5px)}
.cap-ex .cx-cp{display:block;padding:6px 8px;font-weight:600;text-align:left}
.cap-ex .cx-good .cx-cp{color:#0f7a5c}.cap-ex .cx-bad .cx-cp{color:#c2410c}
.cap-rules{margin:12px 0 0;padding:0;list-style:none;font-size:13px;color:#6b7772}
.cap-rules li{position:relative;padding-left:14px}.cap-rules li:before{content:"·";position:absolute;left:3px}
/* 11/26 7일 알림: 휴대폰(720px 이하)은 홈(notice-rm)처럼 화살표를 누르면 아래 글자가 펼쳐짐. PC는 한 줄로 다 보임 */
.notice-rm .nt-arr{display:none}
.notice-rm .nt-d{margin-left:4px}
@media (max-width:720px){
  .notice-rm{flex-direction:column;align-items:flex-start;gap:14px}
  .notice-rm p{flex:none;min-width:0;width:100%}
  .notice-rm .nt-arr{display:inline-flex;align-items:center;justify-content:center;width:28px;height:28px;margin:-4px 0 -4px 2px;vertical-align:middle;color:var(--ink-3);cursor:pointer;outline:0;-webkit-tap-highlight-color:transparent}
  .notice-rm .nt-arr:focus-visible{outline:2px solid var(--ink-3);border-radius:6px}
  .notice-rm .nt-arr svg{width:18px;height:18px;transition:transform .15s}
  .notice-rm.open .nt-arr svg{transform:rotate(180deg)}
  .notice-rm .nt-d{display:none;margin:14px 0 0}
  .notice-rm.open .nt-d{display:block}
}
/* 12/03 식단·운동과 같은 초록 톤 (웹·앱): 캡처 칸 = 식단 사진 칸 모양, 불러오기·저장 = 흰 바탕 + 초록 테두리 + 검정 글씨. 저장 아래 안내 문구 삭제 */
.grid-main .stack label.drop{background:linear-gradient(135deg,#E6F4EF 0%,#F3F8EC 100%);border:1.5px dashed #A9D6C6;border-radius:16px;padding:20px;justify-content:flex-start;text-align:left;gap:16px}
.grid-main .stack label.drop:hover{border-color:#0B7A5F}
.drop .cam{display:grid;flex:none;width:56px;height:56px;border-radius:50%;background:#fff;place-items:center;box-shadow:0 2px 8px rgba(11,122,95,.18)}
.drop .cam svg{width:26px;height:26px;fill:none;stroke:#0B7A5F;stroke-width:1.9;stroke-linecap:round;stroke-linejoin:round}
.drop .ntxt{display:block;flex:1;min-width:0}
.drop .ntxt b{display:block;font-size:17px;color:var(--ink);line-height:1.3}
.drop .ntxt small{display:block;font-size:13px;color:var(--ink-3);margin-top:2px}
.drop .go{display:block;flex:none;background:#fff;color:var(--ink);border:1px solid var(--line);font-weight:700;font-size:14px;border-radius:999px;padding:10px 16px;white-space:nowrap}
.grid-main .stack .btn.loadbtn{background:#fff;border:1.5px solid #0B7A5F;color:var(--ink);border-radius:16px;font-weight:700}
.grid-main .stack .btn.loadbtn small{color:var(--ink-3);opacity:1;font-weight:500}
#saveBtn{background:#fff;border:1.5px solid #0B7A5F;color:var(--ink);font-weight:700;height:52px!important;border-radius:12px}
@media (max-width:720px){
  .grid-main .stack label.drop{flex-wrap:wrap;padding:16px;gap:12px}
  .drop .cam{width:48px;height:48px}
  .drop .go{flex-basis:100%;text-align:center;padding:12px}
  .grid-main .stack .btn.loadbtn{border-radius:12px;height:48px}
}
</style>
</head>
<body>
<%-- S-06 체성분 기록 (record_body_01) · 값: history (body_composition, 최신순)
     왼쪽: 캡처 올리기 + 최근 체성분데이터 불러오기(최근 값을 오른쪽 칸에 채움) / 오른쪽: 직접 입력 후 저장(POST /record/body/save)
     저장하면 체성분 저장 → AI 추천 생성·저장 → 홈 (추천 생성에 10~30초 걸려서 저장 중에는 버튼을 막고 안내함) --%>
<bt:gnb active="record"/>
<main class="wrap page">
  <c:set var="recordTab" value="body"/>
  <%@ include file="/WEB-INF/views/common/record-tabs.jspf" %>
  <%-- 11/26 불러오기 버튼도 7일 알림과 같은 '마지막 직접 측정'(lastReal) 기준. 직접 측정이 하나도 없으면 가장 최근 기록 --%>
  <c:set var="last" value="${lastReal != null ? lastReal : (empty history ? null : history[0])}"/>

  <%-- 직접 측정한 지 7일이 지나면 알림 띠 (최근 값 불러오기로 저장한 기록은 세지 않음)
       11/26 제목은 실제 지난 일수, 휴대폰은 화살표를 누르면 아래 글자 펼침 (홈과 같은 방식) --%>
  <c:if test="${lastReal != null and lastReal.expired()}">
  <div class="notice notice-rm" role="alert">
    <p><b>직접 측정한 지 ${lastReal.daysAgo()}일이 지났어요.</b><span class="nt-arr" role="button" tabindex="0" aria-label="자세히 보기" aria-expanded="false"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M6 9l6 6 6-6"/></svg></span>
      <span class="nt-d"><span class="num"><bt:date value="${lastReal.inputDate}" pattern="M/d (E)"/></span> 이후 새 측정이 없어요. 새로 측정한 결과로 업데이트해 주세요.</span></p>
  </div>
  </c:if>
  <c:if test="${not empty error}"><p class="hint amber" style="margin-bottom:16px">${fn:escapeXml(error)}</p></c:if>
  <%-- 11/20 비만두 안내 카드 --%>
  <%-- 11/25 안내 카드는 접어 두고 [비만두 체성분 가이드 보기]를 누르면 펼침 --%>
  <%-- 12/03 웹: 비만두 그림 + 이 화면에서 할 수 있는 것 5칸 (휴대폰은 아래 접기 줄) --%>
  <div class="rc-web rc-pc"><img src="${ctx}/img/char/rec-body.png?v=1203" alt="" width="180" height="140"><div class="rw-body">
    <p class="rw-h"><b>비만두 체성분 가이드</b></p>
    <ul class="rw-list">
      <li><b>캡처 올리기</b><span>측정 결과 화면을 올리면 숫자를 읽어 칸을 채워요.<br>맞는지 꼭 확인해 주세요.</span></li>
      <li><b>불러오기</b><span>최근 기록 값을 그대로 채워요.<br>새로 잰 게 아니라 7일 알림은 그대로예요.</span></li>
      <li><b>직접 입력</b><span>체중·골격근량·체지방량·기초대사량을 쓰면 체지방률·BMI는 자동으로 나와요.</span></li>
      <li><b>저장</b><span>[저장하고 오늘의 추천 받기]를 누르면 오늘 식단·운동 추천을 만들어 홈으로 가요.<br>(10~30초)</span></li>
      <li><b>7일마다</b><span>직접 잰 지 7일이 지나면 위에 알림이 떠요.</span></li>
    </ul>
  </div></div>
  <details class="rc-fold"><summary><span class="rf-av"><img src="${ctx}/img/char/rec-body-face.png?v=1203" alt=""></span><span class="rf-tx"><b>비만두 체성분 가이드</b><small>캡처를 올리면 숫자가 채워져요</small></span><span class="rf-ch" aria-hidden="true"><svg viewBox="0 0 24 24"><path d="M6 9l6 6 6-6"/></svg></span></summary>
  <%-- 12/03 앱에서 펼치면 그림 없이 이 화면에서 쓰는 기능만 --%>
  <ul class="rf-list">
    <li><b>캡처 올리기</b><span>측정 결과 화면을 올리면 숫자를 읽어 칸을 채워요. 맞는지 꼭 확인해 주세요.</span></li>
    <li><b>불러오기</b><span>최근 기록 값을 그대로 채워요. 새로 잰 게 아니라 7일 알림은 그대로예요.</span></li>
    <li><b>직접 입력</b><span>체중·골격근량·체지방량·기초대사량을 쓰면 체지방률·BMI는 자동으로 나와요.</span></li>
    <li><b>저장</b><span>[저장하고 오늘의 추천 받기]를 누르면 오늘 식단·운동 추천을 만들어 홈으로 가요. (10~30초)</span></li>
    <li><b>7일마다</b><span>직접 잰 지 7일이 지나면 위에 알림이 떠요.</span></li>
  </ul>
  </details>

  <div class="grid-main mt24">
    <div class="stack">
      <label class="drop">
        <input type="file" id="shot" accept="image/jpeg,image/png,image/webp" hidden>
        <span class="cam" aria-hidden="true"><svg viewBox="0 0 24 24"><path d="M4 8h3l2-3h6l2 3h3v11H4z"/><circle cx="12" cy="13" r="3.5"/></svg></span>
        <span class="ntxt"><b>측정 결과 화면 캡처 올리기</b><small>숫자가 다 보이게 찍으면 자동으로 채워져요</small></span>
        <span class="go">사진 올리기</span>
      </label>
      <c:choose>
        <c:when test="${last != null}">
        <button type="button" class="btn loadbtn" id="loadLast"
          data-date="<bt:date value="${last.inputDate}" pattern="M/d (E)"/>"
          data-weight="${last.weight}" data-muscle="${last.skeletalMuscle}" data-fat-mass="${last.bodyFatMass}"
          data-fat-rate="${last.bodyFatRate}" data-bmr="${last.bmr}">최근 체성분데이터 불러오기
          <small class="lp"><bt:date value="${last.inputDate}" pattern="M/d (E)"/></small><small class="lm">· <bt:date value="${last.inputDate}" pattern="M/d (E)"/></small></button>
        </c:when>
        <c:otherwise><button type="button" class="btn loadbtn" disabled title="아직 저장한 기록이 없어요">최근 체성분데이터 불러오기</button></c:otherwise>
      </c:choose>
      <p class="hint" id="ocrMsg" hidden></p>
      <p class="hint" id="ocrWarn" hidden style="background:#fdecec;color:#b3261e;white-space:pre-line"></p>
      <%-- 11/25 휴대폰은 사진을 못 읽었거나 숫자가 덜 채워졌을 때만 보임 (tip-off), PC는 늘 보임 --%>
      <div class="cap-tips tip-off" id="capTips">
        <h4>이렇게 찍으면 잘 읽혀요</h4>
        <div class="cap-ex">
          <div class="cx cx-good"><div class="cx-sh"><i></i><i></i><i></i></div><div class="cx-cp">✓ 숫자가 다 보임</div></div>
          <div class="cx cx-bad"><div class="cx-sh cx-cut"><i></i><i></i><i></i></div><div class="cx-cp">✕ 숫자 잘림</div></div>
          <div class="cx cx-bad"><div class="cx-sh cx-blur"><i></i><i></i><i></i></div><div class="cx-cp">✕ 흐림</div></div>
        </div>
        <ul class="cap-rules">
          <li>체중·골격근량·체지방량이 모두 보이게</li>
          <li>화면을 정면에서, 흔들리지 않게</li>
          <li>읽은 값은 오른쪽에서 꼭 확인해 주세요</li>
        </ul>
      </div>
    </div>

    <form class="box" id="bodyForm" action="${ctx}/record/body/save" method="post">
      <div class="spread"><h2>체성분 입력</h2></div>
      <p class="hint green" id="loadedMsg" style="margin-bottom:14px" hidden></p>
      <input type="hidden" name="copied" id="copied" value="1" disabled>
      <input type="hidden" name="source" id="source" value="OCR" disabled>
      <div class="fgrid">
        <div class="f" style="grid-column:1/-1"><label class="lbl" for="d">측정일</label><div class="field"><input id="d" type="date" name="inputDate" value="${not empty form.inputDate ? fn:escapeXml(form.inputDate) : today}" max="${today}"></div></div>
        <div class="f"><label class="lbl" for="w">체중</label><div class="field"><input id="w" class="num" name="weight" inputmode="decimal" value="${fn:escapeXml(form.weight)}" required><span class="unit">kg</span></div></div>
        <div class="f"><label class="lbl" for="sm">골격근량</label><div class="field"><input id="sm" class="num" name="skeletalMuscle" inputmode="decimal" value="${fn:escapeXml(form.skeletalMuscle)}" required><span class="unit">kg</span></div></div>
        <div class="f"><label class="lbl" for="fm">체지방량</label><div class="field"><input id="fm" class="num" name="bodyFatMass" inputmode="decimal" value="${fn:escapeXml(form.bodyFatMass)}" required><span class="unit">kg</span></div></div>
        <div class="f"><label class="lbl" for="fr">체지방률</label><div class="field"><input id="fr" class="num" name="bodyFatRate" inputmode="decimal"><span class="unit">% 자동</span></div></div>
        <div class="f"><label class="lbl" for="bmi">BMI</label><div class="field"><input id="bmi" class="num" name="bmi" inputmode="decimal" value="${fn:escapeXml(form.bmi)}"><span class="unit">자동</span></div></div>
        <div class="f"><label class="lbl" for="bmr">기초대사량</label><div class="field"><input id="bmr" class="num" name="bmr" inputmode="numeric" value="${fn:escapeXml(form.bmr)}" required><span class="unit">kcal</span></div></div>
      </div>
      <button class="btn dark mt16" id="saveBtn" style="width:100%;height:48px" type="submit">저장하고 오늘의 추천 받기</button>
    </form>
  </div>
</main>
<script>
(function () {
  var heightCm = ${me != null and me.height != null ? me.height : 0};
  var $ = function (id) { return document.getElementById(id); };
  // BMI·체지방률은 자동으로 채우되 직접 고칠 수도 있다.
  //  - BMI: 사진(OCR)에서 읽은 값이 있으면 그 값, 없으면 체중(kg) ÷ 키(m)². 키가 없으면 비워 두고 서버가 계산.
  //         직접 고치면(bmiManual) 그 값을 그대로 쓰고, 체중을 다시 고치면 자동 계산으로 돌아간다.
  //  - 체지방률 % = 체지방량 ÷ 체중 × 100. DB에는 체지방량만 저장하므로(체지방률은 읽을 때 계산),
  //         체지방률을 직접 고치면 체지방량(= 체중 × 체지방률 ÷ 100)을 그 값에 맞춰 바꾼다.
  //  - 기초대사량(kcal): 사진에 있으면 그 값, 없으면 Mifflin 공식 = 10×체중 + 6.25×키 − 5×나이 + (남 5 / 여 −161). 직접 고칠 수도 있다.
  var gender = '${me != null ? me.gender : ""}', birth = '${me != null ? me.birthDate : ""}';
  function age() {
    var b = birth.split('-').map(Number), t = new Date();
    if (b.length !== 3) return null;
    var a = t.getFullYear() - b[0];
    if (t.getMonth() + 1 < b[1] || (t.getMonth() + 1 === b[1] && t.getDate() < b[2])) a--;
    return a;
  }
  var ocrBmi = null, bmiManual = false, bmrManual = false;
  function calcBmr() {
    if (bmrManual) return;
    var w = parseFloat($('w').value), a = age();
    $('bmr').value = (w > 0 && heightCm > 0 && a != null && gender)
      ? Math.round(10 * w + 6.25 * heightCm - 5 * a + (gender === 'M' ? 5 : -161)) : '';
  }
  function calcBmi() {
    if (bmiManual) return;
    if (ocrBmi != null) { $('bmi').value = ocrBmi; return; }
    var w = parseFloat($('w').value), h = heightCm / 100;
    $('bmi').value = (w > 0 && h > 0) ? (w / (h * h)).toFixed(1) : '';
  }
  function calcFat() {
    var w = parseFloat($('w').value), f = parseFloat($('fm').value);
    $('fr').value = (w > 0 && f >= 0) ? (f / w * 100).toFixed(1) : '';
  }
  // 체중·체지방량을 고치면 BMI·체지방률·기초대사량이 자동 계산으로 돌아간다 (직접 고친 값은 그 뒤에 다시 고치면 됨)
  $('w').addEventListener('input', function () { ocrBmi = null; bmiManual = false; bmrManual = false; calcBmi(); calcFat(); calcBmr(); });
  $('fm').addEventListener('input', function () { bmrManual = false; calcFat(); calcBmr(); });
  $('bmi').addEventListener('input', function () { bmiManual = true; });
  $('bmr').addEventListener('input', function () { bmrManual = true; });
  $('fr').addEventListener('input', function () {
    var w = parseFloat($('w').value), r = parseFloat($('fr').value);
    if (w > 0 && r >= 0) { $('fm').value = (w * r / 100).toFixed(1); bmrManual = false; calcBmr(); }
  });
  // 오류로 돌아왔을 때: 직접 고쳤던 BMI·기초대사량이 있으면 그대로 두고, 아니면 자동 계산
  var prevBmi = $('bmi').value, prevBmr = $('bmr').value;
  calcBmi(); calcFat(); calcBmr();
  if (prevBmi) { $('bmi').value = prevBmi; bmiManual = true; }
  if (prevBmr) { $('bmr').value = prevBmr; bmrManual = true; }

  // 오늘 날짜(YYYY-MM-DD). 측정일 칸의 max가 오늘이고, 없으면 브라우저 날짜
  function today() {
    if ($('d').max) return $('d').max;
    var t = new Date();
    return t.getFullYear() + '-' + String(t.getMonth() + 1).padStart(2, '0') + '-' + String(t.getDate()).padStart(2, '0');
  }

  var btn = $('loadLast');
  if (btn) btn.addEventListener('click', function () {
    var d = btn.dataset;
    $('w').value = d.weight || ''; $('sm').value = d.muscle || ''; $('fm').value = d.fatMass || '';
    $('bmr').value = d.bmr || '';
    ocrBmi = null; bmiManual = false; bmrManual = true;   // 불러온 기초대사량은 그대로 쓴다
    calcBmi(); calcFat();
    $('copied').disabled = false;   // 불러오기로 시작한 저장 → 서버에서 COPY로 기록
    $('source').disabled = true;    // 사진으로 채웠던 표시는 해제
    var msg = $('loadedMsg');
    msg.textContent = d.date + ' 측정값을 불러왔어요. 새로 측정했다면 사진을 올리거나 직접 입력해 주세요.';
    msg.hidden = false;
  });

  // 11/26 7일 알림 화살표: 누르면 아래 글자 펼치기/접기 (홈과 같은 코드)
  var arr = document.querySelector('.nt-arr');
  if (arr) {
    var ntBox = arr.closest('.notice');
    var ntToggle = function () { var o = ntBox.classList.toggle('open'); arr.setAttribute('aria-expanded', o); };
    arr.addEventListener('click', ntToggle);
    arr.addEventListener('keydown', function (e) { if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); ntToggle(); } });
  }

  // 캡처 사진을 고르면 페이지 이동 없이 AI로 수치를 읽어서 오른쪽 칸을 채운다 (저장은 사용자가 확인한 뒤 저장 버튼으로)
  var shot = $('shot');
  shot.addEventListener('change', function () {
    var file = shot.files[0];
    if (!file) return;
    var msg = $('ocrMsg');
    if (file.size > 10 * 1024 * 1024) {
      msg.className = 'hint amber'; msg.textContent = '사진은 10MB 이하로 올려 주세요'; msg.hidden = false;
      shot.value = ''; return;
    }
    msg.className = 'hint'; msg.textContent = '사진을 읽는 중이에요… (5~15초)'; msg.hidden = false;
    $('ocrWarn').hidden = true;

    var fd = new FormData();
    fd.append('file', file);
    fetch('${ctx}/record/body/ocr', { method: 'POST', body: fd })
      .then(function (r) { return r.json().then(function (j) { return { ok: r.ok, j: j }; }); })
      .then(function (res) {
        if (!res.ok) throw new Error(res.j.message || '사진을 읽지 못했어요');
        var j = res.j, filled = 0;
        // 사진에서 못 읽은 칸은 이전 입력/불러온 값이 남지 않게 반드시 비운다 (옛 값이 섞여 들어가는 것 방지)
        [['w', 'weight'], ['sm', 'skeletalMuscle'], ['fm', 'bodyFatMass'], ['bmr', 'bmr'], ['d', 'inputDate']]
          .forEach(function (p) {
            var has = j[p[1]] != null && j[p[1]] !== '';
            $(p[0]).value = has ? j[p[1]] : '';
            if (has) filled++;
          });
        var noBmr = !(j.bmr != null && j.bmr !== '');
        bmrManual = !noBmr;                    // 사진에 기초대사량이 있으면 그 값, 없으면 키·체중·나이로 계산
        var noDate = !(j.inputDate != null && j.inputDate !== '');
        if (noDate) $('d').value = today();   // 사진에 측정일이 없으면 오늘 날짜
        ocrBmi = (j.bmi != null && j.bmi !== '') ? j.bmi : null;   // 사진에 BMI가 없으면 키로 계산
        bmiManual = false;
        calcBmi(); calcFat(); calcBmr();
        $('copied').disabled = true;    // 불러오기 표시 해제
        $('source').disabled = false;   // 사진으로 채움 → 저장할 때 OCR로 기록
        $('loadedMsg').hidden = true;
        $('capTips').classList.toggle('tip-off', !!($('w').value && $('sm').value && $('fm').value));   // 체중·골격근량·체지방량 중 빈 칸이 있으면 찍는 법 안내
        // 서버 메시지 분리: "[안내] ..."는 초록 박스, 그 외(확인 필요한 경고)는 빨간 박스
        var notes = [], warns = [];
        (j.warnings || []).forEach(function (w) {
          if (w.indexOf('[안내] ') === 0) notes.push(w.slice(5)); else warns.push(w);
        });
        msg.className = 'hint green';
        msg.textContent = filled + '개 항목을 채웠어요. 숫자가 맞는지 확인하고 틀린 건 고쳐 주세요.'
          + (noDate ? ' 사진에 측정일이 없어 오늘 날짜로 두었어요.' : '')
          + (noBmr && $('bmr').value ? ' 기초대사량은 사진에 없어 키·체중·나이로 계산했어요.' : '')
          + (notes.length ? ' ' + notes.join(' ') : '');
        var wb = $('ocrWarn');
        wb.textContent = warns.join('\n');
        wb.hidden = warns.length === 0;
      })
      .catch(function (e) { msg.className = 'hint amber'; msg.textContent = e.message; $('ocrWarn').hidden = true; $('capTips').classList.remove('tip-off'); })
      .then(function () { shot.value = ''; });   // 같은 사진을 다시 골라도 동작하게
  });

  // 저장하면 AI 추천까지 만드느라 시간이 걸려서, 중복 제출을 막고 안내를 보여 준다
  var form = $('bodyForm');
  form.addEventListener('submit', function (e) {
    var bmiVal = $('bmi').value.trim();   // 직접 고친 BMI가 이상한 값이면 저장 전에 막는다
    if (bmiVal !== '' && !(parseFloat(bmiVal) >= 8 && parseFloat(bmiVal) <= 80)) {
      e.preventDefault();
      alert('BMI를 확인해 주세요 (8~80 사이 숫자)');
      return;
    }
    var bmrVal = parseFloat($('bmr').value);   // 기초대사량도 이상한 값이면 막는다
    if (!(bmrVal >= 500 && bmrVal <= 4000)) {
      e.preventDefault();
      alert('기초대사량을 확인해 주세요 (500~4000 kcal)');
      return;
    }
    var b = $('saveBtn');
    b.disabled = true;
    b.textContent = '추천을 만들고 있어요… (10~30초)';
  });
})();
</script>
</body>
</html>
