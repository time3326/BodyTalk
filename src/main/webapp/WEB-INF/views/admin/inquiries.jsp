<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="문의 관리"/>
<style>
/* 12/2 멘토: 오른쪽 칸 윗선을 왼쪽 표 머리줄(번호·분류…) 선과 같은 높이로 */
.aq-col{min-width:0}
.aq-h{font-size:12px;font-weight:600;color:var(--ink-3);padding:0 0 10px;border-bottom:1px solid var(--ink)}
.aq-col .box{border-top:0}
</style>
</head>
<body>
<%-- S-26 관리자 문의 관리 (cs_admin_01) · 값: allInquiries, 선택한 문의(sel). role=ADMIN만 접근. 답변 시 관리자 id·답변 일시 저장 --%>
<bt:gnb active="admin"/>
<c:set var="doneCnt" value="0"/>
<c:forEach var="q" items="${inquiries}"><c:if test="${q.done()}"><c:set var="doneCnt" value="${doneCnt + 1}"/></c:if></c:forEach>
<main class="wrap page">
  <div class="phead"><div><h1>문의 관리</h1><p class="sub">관리자 전용 · 답변 대기 ${inquiries.size() - doneCnt}건</p></div></div>
  <div class="chips" data-single="a" style="margin-bottom:20px">
    <button type="button" class="chip" data-show="all">전체 ${inquiries.size()}</button>
    <button type="button" class="chip on" data-show="wait">답변 대기중 ${inquiries.size() - doneCnt}</button>
    <button type="button" class="chip" data-show="done">답변 완료 ${doneCnt}</button>
  </div>
  <div class="grid-main">
    <div>
      <c:choose>
      <c:when test="${not empty inquiries}">
      <div class="tbl-wrap"><table class="tbl">
        <thead><tr><th style="width:50px">번호</th><th style="width:96px">분류</th><th>제목</th><th style="width:70px">회원</th><th style="width:60px">작성일</th><th style="width:110px">상태</th></tr></thead>
        <tbody data-panel-of="a" data-panel="wait"><c:forEach var="q" items="${inquiries}"><c:if test="${!q.done()}"><bt:inqRow q="${q}" href="${ctx}/admin/inquiries?id=${q.id}" showMember="true" selected="${sel != null and sel.id == q.id}"/></c:if></c:forEach></tbody>
        <tbody data-panel-of="a" data-panel="all" hidden><c:forEach var="q" items="${inquiries}"><bt:inqRow q="${q}" href="${ctx}/admin/inquiries?id=${q.id}" showMember="true" selected="${sel != null and sel.id == q.id}"/></c:forEach></tbody>
        <tbody data-panel-of="a" data-panel="done" hidden><c:forEach var="q" items="${inquiries}"><c:if test="${q.done()}"><bt:inqRow q="${q}" href="${ctx}/admin/inquiries?id=${q.id}" showMember="true" selected="${sel != null and sel.id == q.id}"/></c:if></c:forEach></tbody>
      </table></div>
      </c:when>
      <c:otherwise><p class="first-empty">들어온 문의가 없어요.</p></c:otherwise>
      </c:choose>
    </div>
    <div class="aq-col">
    <div class="aq-h">문의 내용 · 답변</div>
    <c:choose>
    <c:when test="${sel != null}">
    <form class="box stack" style="gap:8px" action="${ctx}/admin/inquiries/answer" method="post">
      <input type="hidden" name="id" value="${sel.id}">
      <div class="spread" style="margin:0"><span class="small muted num"><bt:categoryLabel value="${sel.category}"/> · ${fn:escapeXml(sel.memberId)} · <bt:date value="${sel.createdAt}" pattern="M/d"/></span><span class="st ${sel.done() ? 'done' : ''}">${sel.done() ? '답변 완료' : '답변 대기중'}</span></div>
      <b style="font-size:17px">${fn:escapeXml(sel.title)}</b>
      <span class="muted small" style="white-space:pre-line">${fn:escapeXml(sel.content)}</span>
      <label class="label mt8" for="ans">답변</label>
      <textarea id="ans" name="answer" class="area" maxlength="2000" required placeholder="답변을 입력하세요" data-count="acnt">${fn:escapeXml(sel.answer)}</textarea>
      <span class="count num" id="acnt"></span>
      <button class="btn dark full" type="submit">${sel.done() ? '답변 수정' : '답변 등록'}</button>
      <p class="note">등록하면 답변한 관리자 아이디와 답변 일시가 함께 저장돼요.</p>
    </form>
    </c:when>
    <c:otherwise><div class="box"><p class="first-empty">왼쪽 목록에서 답변할 문의를 고르세요.</p></div></c:otherwise>
    </c:choose>
    </div>
  </div>
</main>
</body>
</html>
