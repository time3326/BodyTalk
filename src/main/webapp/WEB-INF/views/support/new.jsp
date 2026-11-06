<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="문의하기"/></head>
<body>
<%-- S-24 문의 작성 (cs_board_02) · 등록 시 inquiry 1행, 상태 WAIT --%>
<bt:gnb active="settings"/>
<main class="wrap page">
  <a class="back" href="${ctx}/support">‹ 고객센터</a>
  <div class="phead tight"><div><h1>문의하기</h1><p class="sub">모든 칸을 채워 주세요</p></div></div>
  <c:if test="${not empty error}"><p class="hint amber">${fn:escapeXml(error)}</p></c:if>
  <form class="stack" style="max-width:720px" action="${ctx}/support/new" method="post">
    <span class="label">분류</span>
    <input type="hidden" name="category" id="cat">
    <div class="seg" style="align-self:flex-start" onclick="if(event.target.tagName==='BUTTON')document.getElementById('cat').value=event.target.textContent">
      <button type="button">계정·로그인</button><button type="button">기록</button><button type="button">코칭</button><button type="button">운동·영상</button><button type="button">기타</button></div>
    <label class="label" for="qt">제목</label>
    <div class="field"><input id="qt" name="title" maxlength="100" required></div>
    <label class="label" for="qc">내용</label>
    <textarea id="qc" name="content" class="area" maxlength="2000" required data-count="cnt"></textarea>
    <span class="count num" id="cnt"></span>
    <div class="row mt8"><a class="btn" style="height:48px" href="${ctx}/support">취소</a><button class="btn dark" style="height:48px;padding:0 28px" type="submit">등록</button></div>
    <p class="note">채팅이 아니라 게시판이에요. 등록하면 "대기"로 접수되고, 관리자가 답변하면 "답변 완료"로 바뀌어요.</p>
  </form>
</main>
</body>
</html>
