<%@ tag pageEncoding="UTF-8" body-content="empty" trimDirectiveWhitespaces="true" %>
<%-- 공통 상단 메뉴. 사용: <bt:gnb active="home"/>
     me(로그인 회원), isAdmin은 GlobalModel에서 넣어 준다. --%>
<%@ attribute name="active" required="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<header class="gnb">
  <%-- 11/26 관리자는 전용 헤더: 문의 관리 · 챌린지 관리 · 회원 관리만 (회원 화면 메뉴·내 정보 없음, 멘토 피드백) --%>
  <c:if test="${isAdmin}">
  <div class="gnb-in gnb-admin">
    <a class="logo" href="${ctx}/admin/inquiries">
      <span class="logo-mark"><svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="#fff" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3 12h4l3-7 4 14 3-7h4"/></svg></span>바디톡<span class="adm-tag" style="margin-left:8px;font-size:12px;font-weight:600;color:#fff;background:var(--ink);border-radius:6px;padding:2px 8px">관리자</span>
    </a>
    <nav class="menu" aria-label="관리자 메뉴">
      <a href="${ctx}/admin/inquiries" class="${active == 'admin' ? 'on' : ''}">문의 관리</a>
      <a href="${ctx}/admin/challenges" class="${active == 'adminChallenge' ? 'on' : ''}">챌린지 관리</a>
      <a href="${ctx}/admin/members" class="${active == 'adminMember' ? 'on' : ''}">회원 관리</a>
    </nav>
    <div class="gnb-user">
      <span class="nick">${fn:escapeXml(me.nickname)}</span>
      <span class="sep" aria-hidden="true"></span>
      <a href="${ctx}/logout">로그아웃</a>
    </div>
  </div>
  </c:if>
  <c:if test="${!isAdmin}">
  <div class="gnb-in">
    <a class="logo" href="${ctx}/home">
      <span class="logo-mark"><svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="#fff" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3 12h4l3-7 4 14 3-7h4"/></svg></span>바디톡
    </a>
    <nav class="menu" aria-label="주 메뉴">
      <a href="${ctx}/home" class="${active == 'home' ? 'on' : ''}">홈</a>
      <a href="${ctx}/record/meal" class="${active == 'record' ? 'on' : ''}">기록</a>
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
        <span class="nick"><i class="nick-av"><img src="${ctx}/img/mandu/m${me.avatar}.png" alt=""></i>${fn:escapeXml(me.nickname)}님</span>
        <span class="sep" aria-hidden="true"></span>
        <%-- 11/23 내 정보는 로그아웃 옆으로, 개인정보 수정은 내 정보 화면 제목 밑으로 옮김 --%>
        <a class="my-link ${active == 'settings' ? 'on' : ''}" href="${ctx}/settings">내 정보</a>
        <span class="sep" aria-hidden="true"></span>
        <a href="${ctx}/logout">로그아웃</a>
      </c:if>
      <c:if test="${me == null}"><a href="${ctx}/login">로그인</a></c:if>
    </div>
    <%-- 11/25 휴대폰(720px 이하): 위 메뉴 대신 오른쪽 프로필 동그라미 = 내 정보 --%>
    <c:if test="${me != null}"><a class="gnb-me ${active == 'settings' ? 'on' : ''}" href="${ctx}/settings" aria-label="내 정보"><img src="${ctx}/img/mandu/m${me.avatar}.png" alt=""></a></c:if>
  </div>
  </c:if>
</header>
<%-- 11/25 휴대폰(720px 이하) 하단 메뉴 5개 (멘토 피드백). 관리자는 모바일 대응 안 함 --%>
<c:if test="${me != null and !isAdmin}">
<nav class="bnav" aria-label="하단 메뉴">
  <a href="${ctx}/home" class="${active == 'home' ? 'on' : ''}"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M3 11l9-7 9 7v9a1 1 0 0 1-1 1h-5v-6h-6v6H4a1 1 0 0 1-1-1z"/></svg>홈</a>
  <a href="${ctx}/record/meal" class="${active == 'record' ? 'on' : ''}"><svg viewBox="0 0 24 24" aria-hidden="true"><rect x="5" y="3" width="14" height="18" rx="2"/><path d="M9 8h6M9 12h6M9 16h4"/></svg>기록</a>
  <a href="${ctx}/coach" class="${active == 'coach' ? 'on' : ''}"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 5h16v11H9l-5 4z"/><path d="M8 10h8"/></svg>AI 코치</a>
  <a href="${ctx}/challenge" class="${active == 'challenge' ? 'on' : ''}"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M5 21V4h11l-2 4 2 4H5"/></svg>챌린지</a>
  <a href="${ctx}/report" class="${active == 'report' ? 'on' : ''}"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 20V10M10 20V4M16 20v-7M22 20H2"/></svg>리포트</a>
</nav>
</c:if>
