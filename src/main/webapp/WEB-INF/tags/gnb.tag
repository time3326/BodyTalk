<%@ tag pageEncoding="UTF-8" body-content="empty" trimDirectiveWhitespaces="true" %>
<%-- 공통 상단 메뉴. 사용: <bt:gnb active="home"/>
     me(로그인 회원), isAdmin은 GlobalModel에서 넣어 준다. --%>
<%@ attribute name="active" required="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<header class="gnb">
  <div class="gnb-in">
    <a class="logo" href="${ctx}/home">
      <span class="logo-mark"><svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="#fff" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3 12h4l3-7 4 14 3-7h4"/></svg></span>바디톡
    </a>
    <nav class="menu" aria-label="주 메뉴">
      <a href="${ctx}/home" class="${active == 'home' ? 'on' : ''}">홈</a>
      <a href="${ctx}/record/body" class="${active == 'record' ? 'on' : ''}">기록</a>
      <a href="${ctx}/coach" class="${active == 'coach' ? 'on' : ''}">AI 코치</a>
      <a href="${ctx}/challenge" class="${active == 'challenge' ? 'on' : ''}">챌린지</a>
      <a href="${ctx}/report" class="${active == 'report' ? 'on' : ''}">목표 리포트</a>
      <%-- 11/23 휴대폰 폭에서는 오른쪽(닉네임·내 정보·로그아웃)이 숨겨져서, 내 정보 메뉴만 여기에 한 번 더 둠 (PC에선 안 보임) --%>
      <a href="${ctx}/settings" class="my-m ${active == 'settings' ? 'on' : ''}">내 정보</a>
      <c:if test="${!isAdmin}"><a href="${ctx}/support" class="${active == 'support' ? 'on' : ''}">고객센터</a></c:if>
      <c:if test="${isAdmin}"><a href="${ctx}/admin/inquiries" class="${active == 'admin' ? 'on' : ''}">문의 관리</a></c:if>
      <c:if test="${isAdmin}"><a href="${ctx}/admin/challenges" class="${active == 'adminChallenge' ? 'on' : ''}">챌린지 관리</a></c:if>
    </nav>
    <div class="gnb-user">
      <c:if test="${isAdmin}"><span class="st done">관리자</span></c:if>
      <c:if test="${me != null}">
        <span class="nick">${fn:escapeXml(me.nickname)}님</span>
        <span class="sep" aria-hidden="true"></span>
        <%-- 11/23 내 정보는 로그아웃 옆으로, 개인정보 수정은 내 정보 화면 제목 밑으로 옮김 --%>
        <a class="my-link ${active == 'settings' ? 'on' : ''}" href="${ctx}/settings">내 정보</a>
        <span class="sep" aria-hidden="true"></span>
        <a href="${ctx}/logout">로그아웃</a>
      </c:if>
      <c:if test="${me == null}"><a href="${ctx}/login">로그인</a></c:if>
    </div>
  </div>
</header>
