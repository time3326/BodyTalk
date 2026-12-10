<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="식단 기록"/>
<style>
/* 음식 사진 올리기 박스: 체성분 화면과 같은 가로형 + 같은 글씨 크기 (사진을 고른 뒤(.has)에는 기존 미리보기 그대로) */
.mu-col label.drop.mu-drop:not(.has){display:flex!important;align-items:center;justify-content:center;height:auto!important;min-height:0!important;aspect-ratio:auto!important;padding:16px 18px;text-align:center;cursor:pointer}
.mu-col label.drop.mu-drop:not(.has) .mu-pick{display:grid!important;grid-template-columns:56px minmax(0,1fr) auto;gap:16px;align-items:center;width:100%;text-align:left}
/* 11/24 오늘 합계 아래 하루 권장 칼로리 + 남은 칼로리 (상태 클래스는 전역 .ok와 겹치지 않게 s-ok/s-low/s-over) */
.kc-box{margin-top:14px;padding:16px 18px;border:1px solid var(--line);border-radius:12px;background:#fafbfa}
.kc-row{display:flex;justify-content:space-between;align-items:baseline;gap:12px;font-size:14px;color:var(--ink-3)}
.kc-row b{font-size:15px;color:var(--ink);font-weight:700}
.kc-left{margin-top:6px}.kc-left small{font-size:12px}.kc-left b{font-size:22px}.kc-left b small{font-size:14px;font-weight:600;margin-left:2px}
.kc-left.s-ok b{color:#1f7a4d}.kc-left.s-low b{color:#c77700}.kc-left.s-over b{color:#c2410c}
.kc-bar{position:relative;height:10px;margin:14px 0 6px;border-radius:999px;background:#eceeec}
.kc-bar .zone{position:absolute;top:0;bottom:0;background:#cdebd9;border-radius:2px}
.kc-bar .fill{position:absolute;left:0;top:0;bottom:0;max-width:100%;border-radius:999px;background:#1f7a4d}
.kc-bar.s-low .fill{background:#e8a33d}.kc-bar.s-over .fill{background:#d9622b}
.kc-ticks{position:relative;height:16px;font-size:11px;color:var(--ink-4)}
.kc-ticks span{position:absolute;transform:translateX(-50%)}.kc-ticks span:first-child{transform:none}
.kc-say{margin:8px 0 0;font-size:13px;color:var(--ink-3);line-height:1.55}
/* 11/25 사진 음식 인식 칸 (전역 .tag·.ok와 겹치지 않게 fa- 이름만 씀) */
.fa-box{margin-top:14px}
.fa-h{display:flex;align-items:center;flex-wrap:wrap;gap:8px;font-size:15px;font-weight:700;margin:0}
.fa-tag{font-size:11px;font-weight:600;padding:2px 8px;border-radius:999px;background:#EEF4FC;color:#2B5CA8}
.fa-p{margin:6px 0 0;font-size:13px;color:var(--ink-3);line-height:1.55}
.fa-spin{width:18px;height:18px;border:3px solid #d9e6df;border-top-color:#1f7a4d;border-radius:50%;display:inline-block;animation:fa-rot .8s linear infinite}
@keyframes fa-rot{to{transform:rotate(360deg)}}
@media (prefers-reduced-motion:reduce){.fa-spin{animation-duration:3s}}
.fa-chips{display:flex;flex-wrap:wrap;gap:8px;margin-top:12px}
.fa-chip{display:inline-flex;align-items:center;gap:6px;padding:7px 12px;border:1px solid var(--line);border-radius:999px;background:#fff;font:inherit;font-size:14px;color:var(--ink);cursor:pointer}
.fa-chip small{font-size:11px;color:var(--ink-4)}
.fa-chip.db small{color:#1f7a4d}.fa-chip.gov{border-color:#BFD3F2}.fa-chip.gov small{color:#2B5CA8}
.fa-chip.done{background:#E9F6EF;border-color:#9fd3b6;color:#1f7a4d;cursor:default}.fa-chip.done small{color:#1f7a4d}
.fa-chip.open{border-color:#2B5CA8;box-shadow:0 0 0 2px #dbe7f8}
.fa-chip:focus-visible{outline:2px solid #2B5CA8;outline-offset:2px}
.fa-acts{display:flex;flex-wrap:wrap;gap:8px;margin-top:12px}
/* 12/01 후보 선택 시트 (칩을 누르면 아래에서 올라옴. 후보를 고르고 [목록에 추가]를 눌러야 들어감) */
.fs-dim{position:fixed;inset:0;background:rgba(16,22,20,.42);opacity:0;pointer-events:none;transition:opacity .22s;z-index:1000}
.fs-dim.show{opacity:1;pointer-events:auto}
.fs-sheet{position:fixed;left:50%;bottom:0;width:100%;max-width:480px;max-height:74vh;max-height:74dvh;display:flex;flex-direction:column;background:#fff;border-radius:22px 22px 0 0;box-shadow:0 -10px 34px rgba(16,22,20,.18);transform:translate(-50%,105%);visibility:hidden;transition:transform .28s cubic-bezier(.2,.8,.2,1),visibility 0s .28s;z-index:1001}
.fs-sheet.show{transform:translate(-50%,0);visibility:visible;transition:transform .28s cubic-bezier(.2,.8,.2,1),visibility 0s}
.fs-grab{width:40px;height:4px;border-radius:9px;background:#d3d9d6;margin:10px auto 2px}
.fs-h{display:flex;align-items:flex-start;justify-content:space-between;gap:12px;padding:10px 20px 12px}
.fs-h h3{margin:0;font-size:19px;letter-spacing:-.01em}
.fs-h p{margin:4px 0 0;font-size:13px;color:var(--ink-3)}
.fs-x{width:36px;height:36px;border-radius:50%;border:0;background:#f1f4f3;display:grid;place-items:center;flex:none;cursor:pointer;color:var(--ink)}
.fs-opts{overflow-y:auto;overscroll-behavior:contain;padding:0 12px 6px;-webkit-overflow-scrolling:touch}
.fs-opt{display:flex;align-items:center;justify-content:space-between;width:100%;min-height:54px;padding:0 10px;border:0;border-bottom:1px solid #eff2f1;background:none;font:inherit;font-size:16px;font-weight:600;text-align:left;color:var(--ink);cursor:pointer}
.fs-opt:last-of-type{border-bottom:0}
.fs-opt .r{width:22px;height:22px;border-radius:50%;border:2px solid #cbd3cf;display:grid;place-items:center;flex:none;transition:.15s}
.fs-opt .r svg{width:12px;height:12px;opacity:0}
.fs-opt.sel{background:#f1f8f4;border-radius:10px;color:#1f7a4d}
.fs-opt.sel .r{background:#1f7a4d;border-color:#1f7a4d}.fs-opt.sel .r svg{opacity:1}
.fs-msg{margin:10px 10px 14px;font-size:14px;color:var(--ink-3);line-height:1.55}
.fs-foot{padding:12px 20px calc(14px + env(safe-area-inset-bottom,0px));border-top:1px solid #eff2f1;background:#fff}
.fs-foot .btn{width:100%;height:52px;font-size:16px}
.fs-foot .btn:disabled{background:#e6ebe9;border-color:#e6ebe9;color:var(--ink-4);cursor:default}
.fs-foot small{display:block;margin-top:9px;text-align:center;font-size:12px;color:var(--ink-4)}
@media (prefers-reduced-motion:reduce){.fs-sheet,.fs-sheet.show,.fs-dim{transition:none}}
/* 12/03 식단 탭 새 색: 바디톡 초록 + 흰 카드 (칙칙함 줄이기) — 웹·앱 같이 */
.mu-sec{border-top:0;background:#fff;border:1px solid var(--line);border-radius:16px;padding:18px 20px 20px;box-shadow:0 1px 2px rgba(14,26,22,.04)}
.mu-sec h2{font-size:17px;letter-spacing:-.01em}
.rc-guide{background:#fff}
/* 사진 칸: 연한 초록 바탕 + 카메라 + 흰 [사진 올리기] */
.mu-col label.drop.mu-drop:not(.has){background:linear-gradient(135deg,#E6F4EF 0%,#F3F8EC 100%);border:1.5px dashed #A9D6C6;border-radius:16px;padding:22px 20px}
.mu-col label.drop.mu-drop:not(.has):hover{border-color:#0B7A5F}
.mu-pick .cam{width:56px;height:56px;border-radius:50%;background:#fff;display:grid;place-items:center;box-shadow:0 2px 8px rgba(11,122,95,.18)}
.mu-pick .cam svg{width:26px;height:26px;fill:none;stroke:#0B7A5F;stroke-width:1.9;stroke-linecap:round;stroke-linejoin:round}
.mu-pick b{display:block;font-size:17px;color:var(--ink);line-height:1.3}
.mu-pick small{display:block;font-size:13px;color:var(--ink-3);margin-top:2px}
.mu-pick .go{background:#fff;color:var(--ink);border:1px solid var(--line);font-weight:700;font-size:14px;border-radius:999px;padding:10px 16px;white-space:nowrap}
/* 검색 + [음식 추가] */
.mu-sbox{border-radius:12px;border-color:var(--line);background:#F7F8F7;height:48px}
.mu-sbox:focus-within{border-color:#0B7A5F;background:#fff;box-shadow:0 0 0 3px #E6F4EF}
.mu-srow .btn.dark{background:#fff;color:var(--ink);border:1.5px solid #0B7A5F;border-radius:12px;height:48px;font-weight:700}
.mu-empty{color:var(--ink-3);background:#F7F8F7;border-radius:10px;padding:14px 16px;font-size:14px}
/* 빈 '이번 식사 영양': 연한 도넛·막대 미리보기 */
.nut-ghost{display:grid;grid-template-columns:112px minmax(0,1fr);gap:20px;align-items:center}
.nut-ghost .dn{width:112px;height:112px;border-radius:50%;background:conic-gradient(#F6D9A8 0 50%,#BFE0D1 50% 80%,#F3C3B7 80% 100%);position:relative;display:grid;place-items:center}
.nut-ghost .dn::after{content:"";position:absolute;inset:16px;border-radius:50%;background:#fff}
.nut-ghost .dn span{position:relative;z-index:1;font-size:12px;color:var(--ink-3);text-align:center;line-height:1.3}
.nut-ghost .dn b{display:block;font-size:20px;color:var(--ink-4)}
.nut-ghost ul{list-style:none;margin:0;padding:0;display:flex;flex-direction:column;gap:9px;font-size:14px;color:var(--ink-3)}
.nut-ghost li{display:grid;grid-template-columns:5.5em minmax(0,1fr) 3em;gap:10px;align-items:center}
.nut-ghost li i{height:8px;border-radius:4px;background:#F0F2F1}
.nut-ghost li span::before{content:"";display:inline-block;width:8px;height:8px;border-radius:2px;margin-right:6px;background:var(--c)}
.nut-ghost li em{font-style:normal;text-align:right;color:var(--ink-4)}
.nut-ghost p{grid-column:1/-1;margin:0;font-size:13px;color:var(--ink-3)}
/* 먹은 음식 목록 · 인분 */
.mu-foods{border-top:0;gap:8px}
.mu-food{border:1px solid var(--line);border-radius:12px;padding:12px 14px}
.mu-qty{border-radius:999px}
.mu-qty button[aria-pressed=true]{background:#E6F4EF;color:#075C47;box-shadow:inset 0 0 0 1.5px #0B7A5F;font-weight:700}
/* 12/03 끼니 칩: 운동 탭 분류 칩과 같게 (흰 바탕 + 연회색 테두리, 고르면 초록 테두리 + 굵은 검정 글씨) */
.mu-row .seg{border:0;background:none;gap:8px;padding:0;flex-wrap:wrap}
.mu-row .seg button{border:1px solid var(--line);border-radius:999px;height:36px;padding:0 16px;background:#fff;color:var(--ink-2);font-size:14px}
.mu-row .seg button.on{background:#E6F4EF;border:1px solid #0B7A5F;color:#075C47;font-weight:700;box-shadow:inset 0 0 0 1px #0B7A5F}   /* 12/03 고르면 AI 코치 장소 칩처럼 연초록 + 굵은 초록 테두리 */
/* [끼니 저장]: [음식 추가]와 같은 흰 바탕 + 초록 테두리 + 검정 글씨 */
.mu-save,.mu-save:disabled{border-radius:12px;height:52px;background:#fff;border:1.5px solid #0B7A5F;color:var(--ink);font-weight:700;opacity:1}
/* 오늘 기록한 식사 */
.mu-today li{align-items:center}
.mu-today li b{display:inline-block;font-size:12px;font-weight:700;color:#2F4D0E;background:linear-gradient(135deg,#E3F3BE,#C6E57A);border-radius:999px;padding:2px 9px;margin-right:8px}
.mu-sum{background:#F7F8F7;border-radius:10px;padding:10px 12px;margin:0}
.kc-box{background:#fff}
/* 12/10 오늘 총 영양 도넛 (칼로리 카드 아래) */
.mu-tnut{margin-top:18px;padding-top:16px;border-top:1px solid var(--line)}
.mu-tnut h3{font-size:15px;font-weight:700;margin:0 0 12px;letter-spacing:-.01em}
@media (max-width:720px){
  .mu-col label.drop.mu-drop:not(.has) .mu-pick{grid-template-columns:48px minmax(0,1fr)}
  .mu-pick .go{grid-column:1/-1;text-align:center;padding:12px}
  .mu-pick .cam{width:48px;height:48px}
  .mu-sec{padding:16px}
  .mu-row .seg{gap:6px}
  .mu-row .seg button{padding:0 14px}
  .nut-ghost{grid-template-columns:96px minmax(0,1fr)}.nut-ghost .dn{width:96px;height:96px}
}
</style>
</head>
<body>
<%-- S-10 식단 기록 (11/19 식단 사진 올리기 화면을 식단 탭으로 합침. 예전 남은 칼로리·탄단지 카드, '사진으로 기록' 버튼 삭제)
     왼쪽: 사진 → 이번 식사 영양(도넛·탄단지) → 오늘 기록한 식사(mealsToday) / 오른쪽: 음식 검색 + [음식 추가] → 먹은 음식(0.5~2인분) → 끼니 → [저장하기]
     검색: GET /record/meal/foods?q= (food_db, 1인분 기준) · 저장: POST /record/meal/save (foodId_n, servings_n, 직접 고친 kcal_n·carb_n·protein_n·fat_n, mealType, inputMethod)
     12/01 사진 음식 인식 (비전 LLM → 음식 DB → 식약처): 사진을 고르면 POST /record/meal/recognize (스프링 → AI 서버 /recognize/food).
       음식 DB(food_db)에서 찾은 음식은 클릭 없이 바로 먹은 음식 목록에 1인분으로 들어간다. 못 찾은 음식만 칩으로 남고,
       GET /record/meal/gov?q=&cat= (식약처, 키 FOOD_API_KEY, 값은 AI가 알려 준 음식 분류의 1회 제공량 기준)을 미리 불러 와서
       못 정한 음식은 칩을 누르면 아래에서 올라오는 시트에 '비슷한 음식 후보(음식 DB 후보 + 식약처)' 이름만 나열 → 하나 고르고 [목록에 추가]를 눌러야 들어감. 그래도 없으면 닫고 검색칸으로 찾는다 (직접 입력·건너뛰기 없음).
       식약처 음식 저장: foodName_n·foodKcal_n·foodCarb_n·foodProtein_n·foodFat_n. 인식 결과는 저장 버튼을 누르기 전까지 저장되지 않음 --%>
<bt:gnb active="record"/>
<main class="wrap page">
  <c:set var="recordTab" value="meal"/>
  <%@ include file="/WEB-INF/views/common/record-tabs.jspf" %>
  <%-- 11/20 비만두 안내 카드 --%>
  <%-- 11/25 안내 카드는 접어 두고 [비만두 식단 가이드 보기]를 누르면 펼침 --%>
  <%-- 12/03 웹: 비만두 그림 + 이 화면에서 할 수 있는 것 5칸 (휴대폰은 아래 접기 줄) --%>
  <div class="rc-web rc-pc"><img src="${ctx}/img/char/rec-meal.png?v=1203" alt="" width="180" height="140"><div class="rw-body">
    <p class="rw-h"><b>비만두 식단 가이드</b></p>
    <ul class="rw-list">
      <li><b>사진 올리기</b><span>사진 속 음식을 찾아 1인분씩 목록에 담아요.<br>못 찾은 음식은 칩을 눌러 후보에서 골라요.</span></li>
      <li><b>이름 검색</b><span>검색칸에 음식 이름을 쓰고 [음식 추가]를 눌러요.</span></li>
      <li><b>양 고치기</b><span>0.5~2인분을 고르고, 칼로리·탄단지가 다르면 [수정]으로 고쳐요.<br>[바꾸기]·[빼기]도 있어요.</span></li>
      <li><b>끼니 저장</b><span>아침·점심·저녁·간식을 고르고 [끼니 저장]을 눌러요.</span></li>
      <li><b>오늘 칼로리</b><span>오늘 먹은 합계와 하루 권장 칼로리, 남은 칼로리를 아래에서 봐요.</span></li>
    </ul>
  </div></div>
  <details class="rc-fold"><summary><span class="rf-av"><img src="${ctx}/img/char/rec-meal-face.png?v=1203" alt=""></span><span class="rf-tx"><b>비만두 식단 가이드</b><small>사진 한 장이면 음식이 담겨요</small></span><span class="rf-ch" aria-hidden="true"><svg viewBox="0 0 24 24"><path d="M6 9l6 6 6-6"/></svg></span></summary>
  <%-- 12/03 앱에서 펼치면 그림 없이 이 화면에서 쓰는 기능만 --%>
  <ul class="rf-list">
    <li><b>사진 올리기</b><span>사진 속 음식을 찾아 1인분씩 목록에 담아요. 못 찾은 음식은 칩을 눌러 후보에서 골라요.</span></li>
    <li><b>이름 검색</b><span>검색칸에 음식 이름을 쓰고 [음식 추가]를 눌러요.</span></li>
    <li><b>양 고치기</b><span>0.5~2인분을 고르고, 칼로리·탄단지가 다르면 [수정]으로 고쳐요. [바꾸기]·[빼기]도 있어요.</span></li>
    <li><b>끼니 저장</b><span>아침·점심·저녁·간식을 고르고 [끼니 저장]을 눌러요.</span></li>
    <li><b>오늘 칼로리</b><span>오늘 먹은 합계와 하루 권장 칼로리, 남은 칼로리를 아래에서 봐요.</span></li>
  </ul>
  </details>
  <form class="mu-cols" id="muForm" action="${ctx}/record/meal/save" method="post">
    <input type="hidden" name="inputMethod" id="muMethod" value="SEARCH">
    <input type="hidden" name="mealType" id="muMeal" value="">

    <div class="mu-col">
      <label class="drop mu-drop" id="muDrop">
        <input type="file" id="muFile" accept="image/*" hidden>
        <span class="mu-pick">
          <span class="cam" aria-hidden="true"><svg viewBox="0 0 24 24"><path d="M4 8h3l2-3h6l2 3h3v11H4z"/><circle cx="12" cy="13" r="3.5"/></svg></span>
          <span><b>사진으로 빠르게 기록해요</b><small>위에서 내려다본 사진이 가장 잘 인식돼요</small></span>
          <span class="go">사진 올리기</span>
        </span>
        <img id="muImg" alt="고른 음식 사진" hidden>
        <span class="mu-chg" hidden>사진 바꾸기</span>
      </label>
      <p class="mu-ai small" id="muAi" hidden>사진 속 음식 자동 인식은 아직 준비 중이에요. 오른쪽에서 음식 이름을 찾아 추가해 주세요.</p>
      <div class="fa-box" id="faBox" aria-live="polite" hidden></div>

      <section class="mu-sec" aria-labelledby="mu-nut-h">
        <h2 id="mu-nut-h">이번 식사 영양</h2>
        <div id="muNut"><div class="nut-ghost"><div class="dn"><span><b>0</b>kcal</span></div><ul><li style="--c:#E9A23B"><span>탄수화물</span><i></i><em>0g</em></li><li style="--c:#2F8F6B"><span>단백질</span><i></i><em>0g</em></li><li style="--c:#D9674E"><span>지방</span><i></i><em>0g</em></li></ul><p>음식을 고르면 칼로리와 탄단지가 채워져요</p></div></div>
      </section>

      <section class="mu-sec" aria-labelledby="mu-today-h">
        <h2 id="mu-today-h">오늘 기록한 식사</h2>
        <c:choose>
          <c:when test="${not empty meals}">
          <c:set var="todaySum" value="0"/>
          <c:set var="sumC" value="0"/><c:set var="sumP" value="0"/><c:set var="sumF" value="0"/>
          <ul class="mu-today">
            <c:forEach var="m" items="${meals}">
            <c:set var="todaySum" value="${todaySum + (m.kcal == null ? 0 : m.kcal)}"/>
            <c:set var="sumC" value="${sumC + (m.carbsG == null ? 0 : m.carbsG)}"/>
            <c:set var="sumP" value="${sumP + (m.proteinG == null ? 0 : m.proteinG)}"/>
            <c:set var="sumF" value="${sumF + (m.fatG == null ? 0 : m.fatG)}"/>
            <li><span class="grow"><b>${fn:escapeXml(m.mealType)}</b>${fn:escapeXml(m.foods)}</span><span class="num">${m.kcal} kcal</span></li>
            </c:forEach>
          </ul>
          <p class="mu-sum"><span>오늘 합계</span><b class="num"><fmt:formatNumber value="${todaySum}"/> kcal</b></p>
          </c:when>
          <c:otherwise><p class="mu-empty">오늘 기록한 식사가 없어요.</p></c:otherwise>
        </c:choose>
        <%-- 11/24 하루 권장 칼로리 = 데일리 '내 범위'(kcalLow ~ kcalHigh). 남은 칼로리는 최대까지, 부족하면 최소까지, 넘으면 넘은 양 --%>
        <c:set var="sumK" value="${empty todaySum ? 0 : todaySum}"/>
        <c:choose>
          <c:when test="${kr != null and kr.kcalTarget != null and !kr.exerciseOnly}">
          <c:set var="lo" value="${kr.kcalLow}"/><c:set var="hi" value="${kr.kcalHigh}"/>
          <c:set var="mx" value="${(hi > sumK ? hi : sumK) * 1.25}"/>
          <c:set var="kst" value="${sumK lt lo ? 'low' : (sumK gt hi ? 'over' : 'ok')}"/>
          <div class="kc-box">
            <div class="kc-row"><span>하루 권장 칼로리</span><b class="num"><fmt:formatNumber value="${lo}" pattern="#,##0"/> ~ <fmt:formatNumber value="${hi}" pattern="#,##0"/> kcal</b></div>
            <div class="kc-bar s-${kst}"><span class="zone" style="left:${lo * 100 / mx}%;width:${(hi - lo) * 100 / mx}%"></span><span class="fill" style="width:${sumK * 100 / mx}%"></span></div>
            <div class="kc-ticks"><span style="left:0">0</span><span style="left:${lo * 100 / mx}%"><fmt:formatNumber value="${lo}" pattern="#,##0"/></span><span style="left:${hi * 100 / mx}%;margin-left:14px"><fmt:formatNumber value="${hi}" pattern="#,##0"/></span></div>
            <c:choose>
              <c:when test="${kst == 'low'}">
              <div class="kc-row kc-left s-low"><span>더 먹어야 할 칼로리 <small>(최소까지)</small></span><b class="num"><fmt:formatNumber value="${lo - sumK}" pattern="#,##0"/><small>kcal</small></b></div>
              <p class="kc-say">아직 권장 최소보다 적어요. <fmt:formatNumber value="${lo - sumK}" pattern="#,##0"/>kcal 이상 더 먹으면 오늘 데일리 칸이 초록이 돼요.</p>
              </c:when>
              <c:when test="${kst == 'over'}">
              <div class="kc-row kc-left s-over"><span>권장 최대보다</span><b class="num"><fmt:formatNumber value="${sumK - hi}" pattern="#,##0"/><small>kcal 넘음</small></b></div>
              <p class="kc-say">권장 최대보다 <fmt:formatNumber value="${sumK - hi}" pattern="#,##0"/>kcal 많이 먹었어요. 오늘 데일리 칸은 주황이에요.</p>
              </c:when>
              <c:otherwise>
              <div class="kc-row kc-left s-ok"><span>남은 칼로리 <small>(최대까지)</small></span><b class="num"><fmt:formatNumber value="${hi - sumK}" pattern="#,##0"/><small>kcal</small></b></div>
              <p class="kc-say">지금 권장 범위 안이에요. <fmt:formatNumber value="${hi - sumK}" pattern="#,##0"/>kcal까지는 더 먹어도 오늘 데일리 칸이 초록이에요.</p>
              </c:otherwise>
            </c:choose>
          </div>
          </c:when>
          <c:when test="${kr != null and kr.kcalTarget == null}"><p class="kc-say">체성분을 기록하면 하루 권장 칼로리와 남은 칼로리가 여기 나와요.</p></c:when>
        </c:choose>
        <%-- 12/10 오늘 총 영양: 오늘 기록한 끼니들의 탄단지 합을 도넛으로 ('이번 식사 영양'과 같은 모양·색). 탄·단 1g = 4kcal, 지 1g = 9kcal --%>
        <c:set var="macK" value="${empty meals ? 0 : sumC * 4 + sumP * 4 + sumF * 9}"/>
        <c:if test="${macK > 0}">
        <c:set var="pc" value="${sumC * 4 * 100 / macK}"/><c:set var="pp" value="${sumP * 4 * 100 / macK}"/>
        <fmt:formatNumber var="pcR" value="${pc}" maxFractionDigits="0" groupingUsed="false"/>
        <fmt:formatNumber var="ppR" value="${pp}" maxFractionDigits="0" groupingUsed="false"/>
        <div class="mu-tnut">
          <h3>오늘 총 영양</h3>
          <div class="mu-nutb">
            <div class="mu-donut" role="img" aria-label="오늘 총 ${todaySum}kcal, 탄수화물 ${sumC}g, 단백질 ${sumP}g, 지방 ${sumF}g" style="background:conic-gradient(var(--mu-carb) 0 ${pc}%,var(--mu-prot) ${pc}% ${pc + pp}%,var(--mu-fat) ${pc + pp}% 100%)"><span><span><b class="num"><fmt:formatNumber value="${todaySum}" pattern="#,##0"/></b><small>kcal</small></span></span></div>
            <div class="mu-mac">
              <div class="r carb"><span>탄수화물</span><span class="t"><i style="width:${pc}%"></i></span><span class="g"><fmt:formatNumber value="${sumC}" maxFractionDigits="1"/>g</span></div>
              <div class="r prot"><span>단백질</span><span class="t"><i style="width:${pp}%"></i></span><span class="g"><fmt:formatNumber value="${sumP}" maxFractionDigits="1"/>g</span></div>
              <div class="r fat"><span>지방</span><span class="t"><i style="width:${100 - pc - pp}%"></i></span><span class="g"><fmt:formatNumber value="${sumF}" maxFractionDigits="1"/>g</span></div>
              <p class="small muted">비율 탄 ${pcR} : 단 ${ppR} : 지 ${100 - pcR - ppR}</p>
            </div>
          </div>
        </div>
        </c:if>
      </section>
    </div>

    <div class="mu-col">
      <section class="mu-sec" aria-labelledby="mu-eat-h">
        <h2 id="mu-eat-h">먹은 음식</h2>
        <div class="mu-srow">
          <label class="mu-sbox" for="muQ">
            <svg viewBox="0 0 20 20" aria-hidden="true"><circle cx="8.5" cy="8.5" r="6" fill="none" stroke="currentColor" stroke-width="2"/><path d="M13 13l5 5" stroke="currentColor" stroke-width="2" stroke-linecap="round"/></svg>
            <input id="muQ" type="search" placeholder="음식 이름 검색 (예: 닭가슴살)" autocomplete="off" role="combobox" aria-expanded="false" aria-controls="muSug" aria-label="음식 이름 검색">
          </label>
          <button type="button" class="btn dark" id="muAdd">음식 추가</button>
          <div class="mu-sug" id="muSug" role="listbox" hidden></div>
        </div>
        <div id="muHidden" hidden></div>
        <div id="muList"><p class="mu-empty">음식 이름을 검색해서 추가하세요.</p></div>
        <div class="mu-row"><span class="muted">끼니</span>
          <div class="seg" id="muSeg"><button type="button">아침</button><button type="button">점심</button><button type="button">저녁</button><button type="button">간식</button></div>
        </div>
        <button class="btn dark full mu-save" type="submit" id="muSave" disabled>끼니 저장</button>
      </section>
    </div>
  </form>
</main>
<%-- 12/01 후보 선택 시트: 못 정한 음식의 칩을 누르면 올라온다. 후보를 고른 뒤 [목록에 추가]를 눌러야 먹은 음식에 들어감 --%>
<div class="fs-dim" id="fsDim"></div>
<section class="fs-sheet" id="fsSheet" role="dialog" aria-modal="true" aria-labelledby="fsT">
  <div class="fs-grab"></div>
  <div class="fs-h"><div><h3 id="fsT"></h3><p>비슷한 음식을 하나 골라 주세요</p></div>
    <button type="button" class="fs-x" id="fsX" aria-label="닫기"><svg width="16" height="16" viewBox="0 0 16 16" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M3 3l10 10M13 3L3 13"/></svg></button></div>
  <div class="fs-opts" id="fsOpts"></div>
  <div class="fs-foot"><button type="button" class="btn dark" id="fsOk" disabled>목록에 추가</button><small>찾는 음식이 없으면 닫고 검색칸에서 찾아 주세요</small></div>
</section>
<script>
(function () {
  const $ = id => document.getElementById(id);
  const ctx = '${ctx}', QTY = [0.5, 1, 1.5, 2];
  const AI = ${aiReady == true}, GOV = ${govReady == true};   // 11/25 키가 설정돼 있는지
  const q = $('muQ'), sug = $('muSug');
  let foods = [], hits = [], hi = 0, swap = -1, timer, seq = 0;
  const esc = s => String(s).replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
  const r1 = x => Math.round(x * 10) / 10;
  const num = v => v == null ? 0 : Number(v);
  // 12/01 같은 음식 판별: 띄어쓰기를 뺀 이름이 같으면 같은 음식 (음식 목록·식약처 어디서 왔든). 같은 음식은 목록에 한 번만 들어간다
  const fkey = x => String(x.name || '').replace(/\s+/g, '');
  const hasFood = x => foods.some(y => fkey(y) === fkey(x));

  // 끼니: 지금 시각으로 먼저 골라 둠 (4~10시 아침, 10~15시 점심, 15~21시 저녁, 그 밖 간식)
  const h = new Date().getHours();
  const def = h >= 4 && h < 10 ? 0 : h < 15 && h >= 10 ? 1 : h < 21 && h >= 15 ? 2 : 3;
  $('muSeg').children[def].classList.add('on');

  // 사진: 미리보기 + (키가 있으면) 음식 인식
  $('muFile').addEventListener('change', e => {
    const f = e.target.files[0]; if (!f) return;
    const img = $('muImg'); img.src = URL.createObjectURL(f); img.hidden = false;
    $('muDrop').classList.add('has'); document.querySelector('.mu-chg').hidden = false;
    $('muMethod').value = 'PHOTO';
    if (AI) recognize(f); else $('muAi').hidden = false;
  });

  // 11/20 탄단지 직접 수정: x.own = 고친 1인분 값 {kcal, carb, protein, fat} (없으면 food_db 값). 이번 기록에만 쓰고 food_db는 그대로
  const per = (x, k) => x.own ? x.own[k] : num(x[k]);
  const val = (x, k) => per(x, k) * x.qty;
  function totals() {
    let K = 0, C = 0, P = 0, F = 0;
    foods.forEach(x => { K += val(x, 'kcal'); C += val(x, 'carb'); P += val(x, 'protein'); F += val(x, 'fat'); });
    return {K, C, P, F};
  }
  function drawNut() {
    if (!foods.length) { $('muNut').innerHTML = '<div class="nut-ghost"><div class="dn"><span><b>0</b>kcal</span></div><ul><li style="--c:#E9A23B"><span>탄수화물</span><i></i><em>0g</em></li><li style="--c:#2F8F6B"><span>단백질</span><i></i><em>0g</em></li><li style="--c:#D9674E"><span>지방</span><i></i><em>0g</em></li></ul><p>음식을 고르면 칼로리와 탄단지가 채워져요</p></div>'; return; }
    const {K, C, P, F} = totals(), kc = C * 4 + P * 4 + F * 9 || 1, pc = C * 4 / kc * 100, pp = P * 4 / kc * 100;
    const rows = [['탄수화물', C, C * 4, 'carb'], ['단백질', P, P * 4, 'prot'], ['지방', F, F * 9, 'fat']]
      .map(([n, g, k, c]) => '<div class="r ' + c + '"><span>' + n + '</span><span class="t"><i style="width:' + (k / kc * 100) + '%"></i></span><span class="g">' + r1(g) + 'g</span></div>').join('');
    $('muNut').innerHTML = '<div class="mu-nutb"><div class="mu-donut" role="img" aria-label="총 ' + Math.round(K) + 'kcal" style="background:conic-gradient(var(--mu-carb) 0 ' + pc + '%,var(--mu-prot) ' + pc + '% ' + (pc + pp) + '%,var(--mu-fat) ' + (pc + pp) + '% 100%)"><span><span><b class="num">' + Math.round(K).toLocaleString() + '</b><small>kcal</small></span></span></div>'
      + '<div class="mu-mac">' + rows + '<p class="small muted">비율 탄 ' + Math.round(pc) + ' : 단 ' + Math.round(pp) + ' : 지 ' + (100 - Math.round(pc) - Math.round(pp)) + '</p></div></div>';
  }
  function drawList() {
    $('muSave').disabled = !foods.length;
    $('muSave').textContent = foods.length ? '끼니 저장 (음식 ' + foods.length + '개 · ' + Math.round(totals().K).toLocaleString() + ' kcal)' : '끼니 저장';
    drawHidden();
    if (!foods.length) { $('muList').innerHTML = '<p class="mu-empty">음식 이름을 검색해서 추가하세요.</p>'; return; }
    $('muList').innerHTML = '<div class="mu-foods">' + foods.map((x, i) =>
      '<div class="mu-food' + (x.own ? ' edited' : '') + '"><div class="n">' + nameHtml(x) + '</div><div class="kc num">' + Math.round(val(x, 'kcal')) + ' kcal</div>'
      + '<div class="m num"><span class="mac">' + macHtml(x) + '</span>'
      + '<button type="button" class="mu-edit-btn" data-edit="' + i + '" aria-expanded="' + !!x.open + '">수정</button>'
      + (x.manual ? ''
        : '<span class="mu-qty" role="group" aria-label="' + esc(x.name) + ' 양">' + QTY.map(v => '<button type="button" data-i="' + i + '" data-v="' + v + '" aria-pressed="' + (x.qty === v) + '">' + v + '인분</button>').join('') + '</span>')
      + '<span class="mu-acts"><button type="button" class="mu-link" data-swap="' + i + '">바꾸기</button><button type="button" class="mu-link" data-del="' + i + '">빼기</button></span></div>' + (x.open ? edHtml(x, i) : '') + '</div>').join('') + '</div>';
  }
  const nameHtml = x => esc(x.name) + (x.own ? '<span class="mu-tag">직접 수정</span>' : '') + (x.manual ? '<span class="mu-tag">직접 입력</span>' : x.gov ? '<span class="mu-tag">식약처 DB</span>' : '');
  const macHtml = x => x.manual && !x.own && !(x.carb || x.protein || x.fat) ? '<span>탄단지 0g (입력 안 함)</span>' : '<span>탄 ' + r1(val(x, 'carb')) + 'g</span><span>단 ' + r1(val(x, 'protein')) + 'g</span><span>지 ' + r1(val(x, 'fat')) + 'g</span>';
  function edHtml(x, i) {
    const f = (k, lab, u) => '<label>' + lab + '<span class="in"><input type="number" inputmode="decimal" min="0" max="9999" step="' + (k === 'kcal' ? 1 : 0.1) + '" data-f="' + k + '" data-i="' + i + '" value="' + (k === 'kcal' ? Math.round(val(x, k)) : r1(val(x, k))) + '"><span class="u">' + u + '</span></span></label>';
    return '<div class="mu-ed"><div class="fs">' + f('kcal', '칼로리', 'kcal') + f('carb', '탄수화물', 'g') + f('protein', '단백질', 'g') + f('fat', '지방', 'g') + '</div>'
      + '<p class="h">지금 고른 <b>' + (x.manual ? '입력한 양' : x.qty + '인분') + '</b> 기준이에요. 탄단지를 바꾸면 칼로리도 같이 바뀌어요 (탄·단 1g = 4kcal, 지 1g = 9kcal). 이번 기록에만 적용되고 음식 목록 값은 그대로예요.</p>'
      + '<div class="act">' + (x.own ? '<button type="button" class="btn" data-reset="' + i + '">원래대로</button>' : '') + '<button type="button" class="btn dark" data-done="' + i + '">완료</button></div></div>';
  }
  // 입력 중에는 칸을 다시 그리지 않고(커서 유지) 글자·그래프·보낼 값만 바꾼다
  function syncRow(i) {
    const x = foods[i], row = $('muList').querySelectorAll('.mu-food')[i];
    row.classList.toggle('edited', !!x.own);
    row.querySelector('.n').innerHTML = nameHtml(x);
    row.querySelector('.kc').textContent = Math.round(val(x, 'kcal')) + ' kcal';
    row.querySelector('.mac').innerHTML = macHtml(x);
    drawNut(); drawHidden();
  }
  // 저장할 값: foodId_n, servings_n (+ 직접 고쳤으면 kcal_n·carb_n·protein_n·fat_n = 인분 곱한 값)
  // 식약처·직접 입력 음식(food_db에 없음): foodName_n + foodKcal_n·foodCarb_n·foodProtein_n·foodFat_n (고른 인분 곱한 값)
  const GOVF = [['kcal', 'foodKcal_'], ['carb', 'foodCarb_'], ['protein', 'foodProtein_'], ['fat', 'foodFat_']];
  function drawHidden() {
    $('muHidden').innerHTML = foods.map((x, i) => x.gov
      ? '<input type="hidden" name="foodName_' + (i + 1) + '" value="' + esc(x.name) + '">' + GOVF.map(([k, p]) => '<input type="hidden" name="' + p + (i + 1) + '" value="' + r1(val(x, k)) + '">').join('')
      : '<input type="hidden" name="foodId_' + (i + 1) + '" value="' + x.id + '"><input type="hidden" name="servings_' + (i + 1) + '" value="' + x.qty + '">'
      + (x.own ? ['kcal', 'carb', 'protein', 'fat'].map(k => '<input type="hidden" name="' + k + '_' + (i + 1) + '" value="' + r1(val(x, k)) + '">').join('') : '')).join('');
  }
  function draw() { drawNut(); drawList(); }

  // 검색 (food_db)
  function drawSug() {
    const v = q.value.trim();
    if (!v) { sug.hidden = true; q.setAttribute('aria-expanded', 'false'); return; }
    sug.hidden = false; q.setAttribute('aria-expanded', 'true');
    hi = Math.min(hi, Math.max(hits.length - 1, 0));
    sug.innerHTML = hits.length ? hits.map((d, i) =>
      '<button type="button" role="option" class="' + (i === hi ? 'on' : '') + '" data-a="' + i + '"><span class="nm">' + esc(d.name) + '</span><span class="kc num">' + Math.round(num(d.kcal)) + ' kcal</span></button>').join('')
      : '<div class="none">"' + esc(v) + '"은(는) 음식 목록에 없어요. 다른 이름으로 찾아보세요.</div>';
  }
  function search() {
    const v = q.value.trim(), my = ++seq;
    if (!v) { hits = []; drawSug(); return; }
    fetch(ctx + '/record/meal/foods?q=' + encodeURIComponent(v), {credentials: 'same-origin'})
      .then(r => r.ok && !r.redirected ? r.json() : [])
      .then(list => { if (my === seq) { hits = list; hi = 0; drawSug(); } })
      .catch(() => {});
  }
  function pick(i) {
    const d = hits[i]; if (!d) return;
    const f = Object.assign({}, d, {qty: 1});
    const dup = foods.findIndex(x => fkey(x) === fkey(f));
    let msg = '';
    if (swap >= 0) { if (dup >= 0 && dup !== swap) foods.splice(swap, 1); else foods[swap] = f; swap = -1; }   // 바꾼 음식이 이미 목록에 있으면 하나로 합침
    else if (dup >= 0) msg = f.name + '은(는) 이미 목록에 있어요';
    else foods.push(f);
    q.value = ''; q.placeholder = msg || '음식 이름 검색 (예: 닭가슴살)'; hits = []; drawSug(); draw();
  }
  q.addEventListener('input', () => { clearTimeout(timer); timer = setTimeout(search, 200); });
  q.addEventListener('keydown', e => {
    if (e.key === 'ArrowDown') { e.preventDefault(); hi = Math.min(hi + 1, hits.length - 1); drawSug(); }
    else if (e.key === 'ArrowUp') { e.preventDefault(); hi = Math.max(hi - 1, 0); drawSug(); }
    else if (e.key === 'Enter') { e.preventDefault(); if (hits.length) pick(hi); }
    else if (e.key === 'Escape') { q.value = ''; swap = -1; q.placeholder = '음식 이름 검색 (예: 닭가슴살)'; hits = []; drawSug(); }
  });
  $('muAdd').addEventListener('click', () => { if (hits.length) pick(hi); else if (q.value.trim()) search(); else q.focus(); });
  sug.addEventListener('click', e => { const b = e.target.closest('[data-a]'); if (b) pick(+b.dataset.a); });
  document.addEventListener('click', e => { if (!e.target.closest('.mu-srow')) sug.hidden = true; });

  // 탄단지 직접 수정: 탄단지를 바꾸면 바뀐 만큼 칼로리도 같이 (탄·단 4, 지 9kcal/g)
  $('muList').addEventListener('input', e => {
    const t = e.target.closest('[data-f]'); if (!t) return;
    const i = +t.dataset.i, x = foods[i], k = t.dataset.f, v = Math.min(9999, Math.max(0, parseFloat(t.value) || 0));
    const own = x.own ? Object.assign({}, x.own) : {kcal: num(x.kcal), carb: num(x.carb), protein: num(x.protein), fat: num(x.fat)};
    const old = own[k] * x.qty;
    own[k] = v / x.qty;
    if (k !== 'kcal') {
      own.kcal = Math.max(0, own.kcal + (v - old) * (k === 'fat' ? 9 : 4) / x.qty);
      t.closest('.mu-ed').querySelector('[data-f=kcal]').value = Math.round(own.kcal * x.qty);
    }
    x.own = own; syncRow(i);
  });

  // 인분·수정·바꾸기·빼기
  $('muList').addEventListener('click', e => {
    const ed = e.target.closest('[data-edit]'); if (ed) { const x = foods[+ed.dataset.edit]; x.open = !x.open; draw(); return; }
    const dn = e.target.closest('[data-done]'); if (dn) { foods[+dn.dataset.done].open = false; draw(); return; }
    const rs = e.target.closest('[data-reset]'); if (rs) { foods[+rs.dataset.reset].own = null; draw(); return; }
    const v = e.target.closest('[data-v]'); if (v) { foods[+v.dataset.i].qty = +v.dataset.v; draw(); return; }
    const sw = e.target.closest('[data-swap]'); if (sw) { swap = +sw.dataset.swap; q.placeholder = foods[swap].name + ' 대신 넣을 음식 검색'; q.focus(); return; }
    const dl = e.target.closest('[data-del]'); if (dl) { foods.splice(+dl.dataset.del, 1); draw(); }
  });

  // ---------- 12/01 사진 음식 인식 ----------
  // 사진 → POST /record/meal/recognize → 음식 DB에서 찾은 음식은 바로 목록에 넣고, 못 찾은 음식만 칩 + 후보(음식 DB 후보·식약처) 선택
  const box = $('faBox'), HEAD = '<span class="fa-tag">AI 인식</span>';
  let ai = [], aiSeq = 0, lastPhoto = null, govOpen = -1;
  const getJson = r => r.json().catch(() => ({})).then(j => ({ok: r.ok && !r.redirected, j}));

  // 큰 사진은 긴 변 1280px JPEG로 줄여서 보냄 (전송·인식 시간 줄이기). 못 읽으면 원본
  function shrink(f) {
    return new Promise(res => {
      const im = new Image(), u = URL.createObjectURL(f);
      im.onload = () => {
        const s = Math.min(1, 1280 / Math.max(im.width, im.height)), c = document.createElement('canvas');
        c.width = Math.round(im.width * s); c.height = Math.round(im.height * s);
        c.getContext('2d').drawImage(im, 0, 0, c.width, c.height); URL.revokeObjectURL(u);
        c.toBlob(b => res(b || f), 'image/jpeg', 0.85);
      };
      im.onerror = () => { URL.revokeObjectURL(u); res(f); };
      im.src = u;
    });
  }
  function recognize(f) {
    lastPhoto = f; const my = ++aiSeq; ai = []; govOpen = -1; hideSheet();
    box.hidden = false;
    box.innerHTML = '<p class="fa-h"><span class="fa-spin" aria-hidden="true"></span> 사진 속 음식을 찾고 있어요 ' + HEAD + '</p>'
      + '<p class="fa-p">보통 5~15초 걸려요. 기다리는 동안 검색칸에서 직접 찾아 넣어도 돼요. 사진은 음식 이름을 찾는 데만 쓰고 바디톡에 저장하지 않아요.</p>';
    shrink(f).then(b => { const fd = new FormData(); fd.append('file', b, b.type === 'image/jpeg' ? 'meal.jpg' : (f.name || 'meal')); return fetch(ctx + '/record/meal/recognize', {method: 'POST', body: fd, credentials: 'same-origin'}); })
      .then(getJson)
      .then(({ok, j}) => { if (my !== aiSeq) return; if (!ok) { aiFail(j.message); return; } start(j.foods || [], my); })
      .catch(() => { if (my === aiSeq) aiFail(); });
  }
  function aiFail(msg) {
    box.innerHTML = '<p class="fa-h">사진 속 음식을 찾지 못했어요 ' + HEAD + '</p><p class="fa-p">' + esc(msg || '잠시 뒤 다시 시도하거나 음식 이름을 검색해 주세요.') + '</p>';
  }
  // 인식 결과: 음식 DB 확정(match)은 바로 목록에 1인분으로. 나머지는 식약처 후보를 미리 불러 오고 못 정한 음식은 칩을 눌러야 후보 시트가 올라옴
  function start(list, my) {
    ai = list.map(x => ({name: x.name, match: x.match, cands: x.cands || [], cat: x.category, done: false, skip: false, hits: null, msg: '', pick: null}));
    // 사진을 여러 장 올려도 같은 음식은 한 번만: 이미 목록에 있으면 넣지 않고 '완료'로만 표시
    ai.forEach(x => {
      if (x.match) { if (!hasFood(x.match)) foods.push(Object.assign({}, x.match, {qty: 1})); x.done = true; }
      else if (hasFood(x)) { x.done = true; x.skip = true; }
    });
    draw();
    ai.forEach(x => { if (!x.done) loadGov(x, my); });
    drawAi();   // 시트는 자동으로 열지 않음: 사용자가 못 정한 칩(파란 테두리)을 눌렀을 때만 올라옴
  }
  function loadGov(x, my) {
    if (!GOV) { x.hits = []; return; }   // 식약처 키가 없으면 음식 DB 후보와 직접 입력만
    fetch(ctx + '/record/meal/gov?q=' + encodeURIComponent(x.name) + (x.cat ? '&cat=' + encodeURIComponent(x.cat) : ''), {credentials: 'same-origin'})
      .then(getJson)
      .then(({ok, j}) => { if (my !== aiSeq) return; if (ok && Array.isArray(j)) x.hits = j; else { x.hits = []; x.msg = j.message || ''; } drawAi(); })
      .catch(() => { if (my === aiSeq) { x.hits = []; drawAi(); } });
  }
  // 후보 = 음식 DB 후보(cands) 먼저, 그다음 식약처(hits). 처음엔 아무것도 골라져 있지 않고 사용자가 직접 고른다
  const opts = x => x.cands.map(d => ({src: 'db', d})).concat((x.hits || []).map(d => ({src: 'gov', d})));

  // ----- 후보 선택 시트 -----
  const CHK = '<svg viewBox="0 0 12 12" fill="none" stroke="#fff" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M2 6.4l2.6 2.6L10 3.4"/></svg>';
  let sheetOn = false;
  const toast = t => { if (window.showToast) window.showToast(t); };   // app.js 공통 토스트
  function hideSheet() { sheetOn = false; $('fsDim').classList.remove('show'); $('fsSheet').classList.remove('show'); document.body.style.overflow = ''; }
  function closeSheet() { hideSheet(); govOpen = -1; drawAi(); }
  function openSheet(i) {
    const x = ai[i]; if (!x || x.done) return;
    govOpen = i; x.pick = null; sheetOn = true;
    $('fsDim').classList.add('show'); $('fsSheet').classList.add('show'); document.body.style.overflow = 'hidden';
    drawAi(); $('fsOpts').scrollTop = 0; $('fsX').focus();
  }
  // 후보 목록: 이름만. 누르면 '선택'만 표시하고, 아래 [목록에 추가]를 눌러야 들어간다
  function drawSheet() {
    const x = ai[govOpen]; if (!x) return;
    const o = opts(x), loading = GOV && x.hits == null, box2 = $('fsOpts'), st = box2.scrollTop;
    $('fsT').textContent = x.name;
    box2.innerHTML = o.map((a, k) => '<button type="button" class="fs-opt' + (x.pick === k ? ' sel' : '') + '" data-k="' + k + '" aria-pressed="' + (x.pick === k) + '"><span>' + esc(a.d.name) + '</span><span class="r">' + CHK + '</span></button>').join('')
      + (loading ? '<p class="fs-msg">식약처 영양 DB에서 비슷한 음식을 찾고 있어요…</p>'
        : !o.length ? '<p class="fs-msg">' + esc(x.msg || '"' + x.name + '"은(는) 음식 목록과 식약처 영양 DB에 없어요. 검색칸에서 다른 이름으로 찾아 주세요.') + '</p>' : '');
    box2.scrollTop = st;
    const ok = $('fsOk'); ok.disabled = x.pick == null || !o[x.pick]; ok.textContent = ok.disabled ? '목록에 추가' : o[x.pick].d.name + ' 목록에 추가';
  }

  function drawAi() {
    if (!ai.length) {
      box.innerHTML = '<p class="fa-h">사진에서 음식을 찾지 못했어요 ' + HEAD + '</p><p class="fa-p">다른 사진을 고르거나 음식 이름을 검색해 주세요.</p>';
      return;
    }
    const chips = ai.map((x, i) => '<button type="button" class="fa-chip ' + (x.match ? 'db' : 'gov') + (x.done ? ' done' : '') + (sheetOn && i === govOpen ? ' open' : '') + '" data-chip="' + i + '"'
      + (x.done ? ' aria-disabled="true"' : '') + '>' + (x.done ? (x.skip ? '– ' : '✓ ') : '') + esc(x.match ? x.match.name : x.name) + '</button>').join('');
    box.innerHTML = '<div class="fa-chips" style="margin-top:0">' + chips + '</div>';
    if (sheetOn) drawSheet();
  }
  // 고른 후보를 먹은 음식 목록에 1인분으로 넣고 시트를 닫는다 (다음 못 정한 음식은 사용자가 그 칩을 눌러서)
  function govAdd() {
    const x = ai[govOpen]; if (!x || x.pick == null) return;
    const a = opts(x)[x.pick]; if (!a) return;
    const f = a.src === 'db' ? Object.assign({}, a.d, {qty: 1})
      : {id: null, gov: true, name: a.d.name, portion: a.d.portion, kcal: num(a.d.kcal), carb: num(a.d.carb), protein: num(a.d.protein), fat: num(a.d.fat), qty: 1};
    if (!hasFood(f)) foods.push(f);   // 이미 있는 음식이면 다시 넣지 않음
    x.done = true;
    draw(); closeSheet(); toast(f.name + ' 추가했어요');
  }
  box.addEventListener('click', e => {
    const c = e.target.closest('[data-chip]'); if (!c) return;
    openSheet(+c.dataset.chip);
  });
  $('fsOpts').addEventListener('click', e => { const b = e.target.closest('[data-k]'); if (!b || !ai[govOpen]) return; ai[govOpen].pick = +b.dataset.k; drawSheet(); });
  $('fsOk').addEventListener('click', govAdd);
  $('fsX').addEventListener('click', closeSheet);
  $('fsDim').addEventListener('click', closeSheet);
  document.addEventListener('keydown', e => { if (e.key === 'Escape' && sheetOn) closeSheet(); });

  $('muForm').addEventListener('submit', e => {
    const seenK = new Set(); foods = foods.filter(x => !seenK.has(fkey(x)) && seenK.add(fkey(x)));
    drawHidden();
    if (!foods.length) { e.preventDefault(); return; }
    const on = $('muSeg').querySelector('.on');
    $('muMeal').value = on ? on.textContent : '';
  });
})();
</script>
</main>
</body>
</html>
