<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="고객센터"/></head>
<body>
<%-- S-23 고객센터 문의 목록 (cs_board_01) · 값: myInquiries (내가 쓴 문의만) --%>
<bt:gnb active="settings"/>
<c:set var="doneCnt" value="0"/>
<c:forEach var="q" items="${inquiries}"><c:if test="${q.done()}"><c:set var="doneCnt" value="${doneCnt + 1}"/></c:if></c:forEach>
<main class="wrap page">
  <a class="back" href="${ctx}/settings">‹ 내 정보</a>
  <div class="phead tight"><div><h1>고객센터</h1><p class="sub">내가 남긴 문의와 답변을 볼 수 있어요</p></div><div class="end"><a class="btn dark sm" href="${ctx}/support/new">+ 문의하기</a></div></div>
  <div class="chips" data-single="q" style="margin-bottom:20px">
    <button type="button" class="chip on" data-show="all">전체 ${inquiries.size()}</button>
    <button type="button" class="chip" data-show="wait">대기 ${inquiries.size() - doneCnt}</button>
    <button type="button" class="chip" data-show="done">답변 완료 ${doneCnt}</button>
  </div>
  <c:choose>
  <c:when test="${not empty inquiries}">
  <div class="tbl-wrap"><table class="tbl">
    <thead><tr><th style="width:60px">번호</th><th style="width:110px">분류</th><th>제목</th><th style="width:80px">작성일</th><th style="width:90px">상태</th></tr></thead>
    <tbody data-panel-of="q" data-panel="all"><c:forEach var="q" items="${inquiries}"><bt:inqRow q="${q}" href="${ctx}/support/detail?id=${q.id}"/></c:forEach></tbody>
    <tbody data-panel-of="q" data-panel="wait" hidden><c:forEach var="q" items="${inquiries}"><c:if test="${!q.done()}"><bt:inqRow q="${q}" href="${ctx}/support/detail?id=${q.id}"/></c:if></c:forEach></tbody>
    <tbody data-panel-of="q" data-panel="done" hidden><c:forEach var="q" items="${inquiries}"><c:if test="${q.done()}"><bt:inqRow q="${q}" href="${ctx}/support/detail?id=${q.id}"/></c:if></c:forEach></tbody>
  </table></div>
  </c:when>
  <c:otherwise><p class="first-empty">아직 남긴 문의가 없어요.</p></c:otherwise>
  </c:choose>
  <p class="note mt16">내가 쓴 문의만 보여요. 답변은 관리자가 문의마다 1건씩 달아요.</p>
</main>
</body>
</html>
