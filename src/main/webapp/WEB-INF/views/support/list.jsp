<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="고객센터"/>
<style>
/* 모바일: 표 대신 카드형 (분류·상태 / 제목 / 작성일) */
@media (max-width:640px){
  .cs-list .tbl,.cs-list .tbl tbody{display:block;width:100%}
  .cs-list .tbl tbody[hidden]{display:none}
  .cs-list .tbl thead{display:none}
  .cs-list .tbl tr{display:grid;grid-template-columns:1fr auto;align-items:center;row-gap:8px;padding:16px 0;border-bottom:1px solid #eee}
  .cs-list .tbl td{display:block;padding:0!important;border:0!important;width:auto!important;white-space:normal;word-break:keep-all}
  .cs-list .tbl td:nth-child(1){display:none}
  .cs-list .tbl td:nth-child(2){grid-column:1;grid-row:1;justify-self:start;background:#f1f3f5;color:#555;font-size:11px;font-weight:600;padding:3px 8px!important;border-radius:4px}
  .cs-list .tbl td:nth-child(5){grid-column:2;grid-row:1}
  .cs-list .tbl td:nth-child(3){grid-column:1/-1;grid-row:2;font-size:15px;font-weight:700;line-height:1.4}
  .cs-list .tbl td:nth-child(4){grid-column:1/-1;grid-row:3;font-size:12px;color:#888}
}
</style>
</head>
<body>
<%-- S-23 고객센터 문의 목록 (cs_board_01) · 값: myInquiries (내가 쓴 문의만) --%>
<bt:gnb active="support"/>
<c:set var="doneCnt" value="0"/>
<c:forEach var="q" items="${inquiries}"><c:if test="${q.done()}"><c:set var="doneCnt" value="${doneCnt + 1}"/></c:if></c:forEach>
<main class="wrap page">
  <div class="phead tight"><div><h1>고객센터</h1></div><div class="end"><a class="btn dark sm" href="${ctx}/support/new">+ 문의하기</a></div></div>
  <div class="chips" data-single="q" style="margin-bottom:20px">
    <button type="button" class="chip on" data-show="all">전체 ${inquiries.size()}</button>
    <button type="button" class="chip" data-show="wait">답변 대기중 ${inquiries.size() - doneCnt}</button>
    <button type="button" class="chip" data-show="done">답변 완료 ${doneCnt}</button>
  </div>
  <c:choose>
  <c:when test="${not empty inquiries}">
  <div class="tbl-wrap cs-list"><table class="tbl">
    <thead><tr><th style="width:60px">번호</th><th style="width:110px">분류</th><th>제목</th><th style="width:80px">작성일</th><th style="width:110px">상태</th></tr></thead>
    <tbody data-panel-of="q" data-panel="all"><c:forEach var="q" items="${inquiries}"><bt:inqRow q="${q}" href="${ctx}/support/detail?id=${q.id}"/></c:forEach></tbody>
    <tbody data-panel-of="q" data-panel="wait" hidden><c:forEach var="q" items="${inquiries}"><c:if test="${!q.done()}"><bt:inqRow q="${q}" href="${ctx}/support/detail?id=${q.id}"/></c:if></c:forEach></tbody>
    <tbody data-panel-of="q" data-panel="done" hidden><c:forEach var="q" items="${inquiries}"><c:if test="${q.done()}"><bt:inqRow q="${q}" href="${ctx}/support/detail?id=${q.id}"/></c:if></c:forEach></tbody>
  </table></div>
  </c:when>
  <c:otherwise><p class="first-empty">아직 남긴 문의가 없어요.</p></c:otherwise>
  </c:choose>
</main>
</body>
</html>
