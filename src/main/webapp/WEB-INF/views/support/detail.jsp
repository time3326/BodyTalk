<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="문의 상세"/></head>
<body>
<%-- S-25 문의 상세·답변 확인 (cs_board_03) · 값: inquiry(id) --%>
<bt:gnb active="support"/>
<main class="wrap page">
  <a class="back" href="${ctx}/support">‹ 목록으로</a>
  <div class="stack mt24" style="max-width:760px">
    <c:choose>
    <c:when test="${q != null}">
      <div class="qbox">
        <div class="spread"><span class="small muted num"><bt:categoryLabel value="${q.category}"/> · <bt:date value="${q.createdAt}" pattern="M/d"/> 작성</span><span class="st ${q.done() ? 'done' : ''}">${q.done() ? '답변 완료' : '답변 대기중'}</span></div>
        <b class="t">${fn:escapeXml(q.title)}</b>
        <span style="white-space:pre-line">${fn:escapeXml(q.content)}</span>
      </div>
      <c:choose>
        <c:when test="${q.done()}">
        <div class="qbox ans">
          <div class="spread"><b>관리자 답변</b><span class="small muted num"><bt:date value="${q.answeredAt}" pattern="M/d HH:mm"/></span></div>
          <span style="white-space:pre-line">${fn:escapeXml(q.answer)}</span>
        </div>
        </c:when>
        <c:otherwise><div class="qbox ans"><span class="muted">답변을 기다리고 있어요. 답변이 등록되면 여기에 보여요.</span></div></c:otherwise>
      </c:choose>
    </c:when>
    <c:otherwise><p class="first-empty">문의를 찾을 수 없어요.</p></c:otherwise>
    </c:choose>
    <div class="row mt8"><a class="btn" href="${ctx}/support">목록으로</a><a class="btn dark" href="${ctx}/support/new">새 문의 쓰기</a></div>
    <p class="note">추가로 궁금한 점은 새 문의로 남겨 주세요.</p>
  </div>
</main>
</body>
</html>
