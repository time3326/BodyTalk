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
      <span class="logo-mark" aria-hidden="true"></span>바디톡<span class="adm-tag" style="margin-left:8px;font-size:12px;font-weight:600;color:#fff;background:var(--ink);border-radius:6px;padding:2px 8px">관리자</span>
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
      <span class="logo-mark" aria-hidden="true"></span>바디톡
    </a>
    <nav class="menu" aria-label="주 메뉴">
      <a href="${ctx}/home" class="${active == 'home' ? 'on' : ''}">홈</a>
      <a href="${ctx}/record/meal" class="${active == 'record' ? 'on' : ''}">기록</a>
      <a href="${ctx}/coach" class="${active == 'coach' ? 'on' : ''}">AI 코치</a>
      <a href="${ctx}/challenge" class="${active == 'challenge' ? 'on' : ''}">챌린지</a>
      <a href="${ctx}/report" class="${active == 'report' ? 'on' : ''}">목표 리포트</a>
      <%-- 12/3 A안: 내 정보를 주 메뉴로, 고객센터는 오른쪽 프로필 메뉴 안으로 (목업 LdeMyPDHaNVCscdiRJ7vy6) --%>
      <a href="${ctx}/settings" class="${active == 'settings' ? 'on' : ''}">내 정보</a>
      <c:if test="${isAdmin}"><a href="${ctx}/admin/inquiries" class="${active == 'admin' ? 'on' : ''}">문의 관리</a></c:if>
      <c:if test="${isAdmin}"><a href="${ctx}/admin/challenges" class="${active == 'adminChallenge' ? 'on' : ''}">챌린지 관리</a></c:if>
    </nav>
    <%-- 12/3 A안 웹: 오른쪽 [만두 닉네임님 ⌄] 누르면 작은 창 (개인정보 수정 · 고객센터 · 로그아웃). 회원 탈퇴는 개인정보 수정 화면 맨 아래 --%>
    <div class="gnb-user pf">
      <c:if test="${me != null}">
        <button class="pf-btn" type="button" id="pfBtn" aria-expanded="false" aria-controls="pfMenu"><i class="nick-av"><img src="${ctx}/img/mandu/m${me.avatar}.png" alt=""></i>${fn:escapeXml(me.nickname)}님<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M6 9l6 6 6-6"/></svg></button>
        <div class="pf-menu" id="pfMenu" hidden>
          <div class="pf-head"><i class="nick-av"><img src="${ctx}/img/mandu/m${me.avatar}.png" alt=""></i><span><b>${fn:escapeXml(me.nickname)}님</b><small>아이디 ${fn:escapeXml(me.memberId)}</small></span></div>
          <a href="${ctx}/settings/profile"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 20h4l10-10-4-4L4 16z"/></svg>개인정보 수정</a>
          <a href="${ctx}/settings?avatar=1"><svg viewBox="0 0 24 24" aria-hidden="true"><ellipse cx="12" cy="14" rx="8" ry="6"/><path d="M8 9c1-3 3-5 4-5s3 2 4 5"/></svg>만두 바꾸기</a>
          <a href="${ctx}/support" class="${active == 'support' ? 'on' : ''}"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 5h16v11H9l-5 4z"/><path d="M9 10h6"/></svg>고객센터</a>
          <a class="out" href="${ctx}/logout"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M15 4h4v16h-4M10 8l-4 4 4 4M6 12h10"/></svg>로그아웃</a>
        </div>
      </c:if>
      <c:if test="${me == null}"><a href="${ctx}/login">로그인</a></c:if>
    </div>
    <%-- 12/3 A안 앱(720px 이하): 오른쪽 위 내 만두 누르면 아래에서 창 (아래 #meSheet) --%>
    <c:if test="${me != null}"><button class="gnb-me ${active == 'settings' || active == 'support' ? 'on' : ''}" type="button" id="meBtn" aria-label="내 메뉴 열기" aria-controls="meSheet" aria-expanded="false"><img src="${ctx}/img/mandu/m${me.avatar}.png" alt=""></button></c:if>
  </div>
  </c:if>
</header>
<%-- 11/25 휴대폰(720px 이하) 하단 메뉴 5개 (멘토 피드백). 관리자는 모바일 대응 안 함 --%>
<c:if test="${me != null and !isAdmin}">
<div class="me-dim" id="meDim" hidden></div>
<div class="me-sheet" id="meSheet" role="dialog" aria-modal="true" aria-label="내 메뉴" hidden>
  <div class="grab"></div>
  <div class="pf-head"><i class="nick-av"><img src="${ctx}/img/mandu/m${me.avatar}.png" alt=""></i><span><b>${fn:escapeXml(me.nickname)}님</b><small>아이디 ${fn:escapeXml(me.memberId)}</small></span></div>
  <a class="big" href="${ctx}/settings"><svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="12" cy="8" r="4"/><path d="M4 21c1-4 4-6 8-6s7 2 8 6"/></svg>내 정보</a>
  <a href="${ctx}/settings/profile"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 20h4l10-10-4-4L4 16z"/></svg>개인정보 수정</a>
  <%-- 12/03 앱만: 만두 바꾸기 → 내 정보에서 만두 고르기 창을 바로 열어 줌 --%>
  <a href="${ctx}/settings?avatar=1"><svg viewBox="0 0 24 24" aria-hidden="true"><ellipse cx="12" cy="14" rx="8" ry="6"/><path d="M8 9c1-3 3-5 4-5s3 2 4 5"/></svg>만두 바꾸기</a>
  <a href="${ctx}/support"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 5h16v11H9l-5 4z"/><path d="M9 10h6"/></svg>고객센터</a>
  <a href="${ctx}/logout"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M15 4h4v16h-4M10 8l-4 4 4 4M6 12h10"/></svg>로그아웃</a>
</div>
<script>
/* 12/3 A안: 웹 프로필 메뉴(#pfMenu) · 앱 아래 창(#meSheet) 열기/닫기. 바깥 누르기·Esc로 닫힘 */
(function () {
  var pb = document.getElementById('pfBtn'), pm = document.getElementById('pfMenu');
  var mb = document.getElementById('meBtn'), sh = document.getElementById('meSheet'), dim = document.getElementById('meDim');
  function pf(open) { if (!pb) return; pm.hidden = !open; pb.setAttribute('aria-expanded', String(open)); }
  function me(open) { if (!mb) return; sh.hidden = dim.hidden = !open; mb.setAttribute('aria-expanded', String(open)); }
  if (pb) pb.addEventListener('click', function (e) { e.stopPropagation(); pf(pm.hidden); });
  if (mb) mb.addEventListener('click', function () { me(true); });
  dim.addEventListener('click', function () { me(false); });
  document.addEventListener('click', function (e) { if (pb && !pm.hidden && !e.target.closest('.pf')) pf(false); });
  document.addEventListener('keydown', function (e) { if (e.key === 'Escape') { pf(false); me(false); } });
})();
</script>
<nav class="bnav" aria-label="하단 메뉴">
  <a href="${ctx}/home" class="${active == 'home' ? 'on' : ''}"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M3 11l9-7 9 7v9a1 1 0 0 1-1 1h-5v-6h-6v6H4a1 1 0 0 1-1-1z"/></svg>홈</a>
  <a href="${ctx}/record/meal" class="${active == 'record' ? 'on' : ''}"><svg viewBox="0 0 24 24" aria-hidden="true"><rect x="5" y="3" width="14" height="18" rx="2"/><path d="M9 8h6M9 12h6M9 16h4"/></svg>기록</a>
  <a href="${ctx}/coach" class="${active == 'coach' ? 'on' : ''}"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 5h16v11H9l-5 4z"/><path d="M8 10h8"/></svg>AI 코치</a>
  <a href="${ctx}/challenge" class="${active == 'challenge' ? 'on' : ''}"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M5 21V4h11l-2 4 2 4H5"/></svg>챌린지</a>
  <a href="${ctx}/report" class="${active == 'report' ? 'on' : ''}"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 20V10M10 20V4M16 20v-7M22 20H2"/></svg>리포트</a>
</nav>
</c:if>
