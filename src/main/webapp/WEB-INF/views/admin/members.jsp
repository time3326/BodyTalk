<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="회원 관리"/>
<style>
/* 11/26 관리자 회원 관리 (이 화면 전용). 관리자 화면은 웹만 (멘토: 모바일 대응 필요 없음) */
.am-tbl td{font-size:15px}
.am-tbl tr.on > td{background:var(--bg-2)}
.am-warn{color:#A15C07}
.am-btn{display:inline-flex;align-items:center;gap:4px;height:36px;padding:0 14px;border:1px solid var(--line);border-radius:999px;background:#fff;color:var(--ink);font-size:14px;text-decoration:none;white-space:nowrap}
.am-btn:hover{border-color:var(--ink-3);color:var(--ink)}
.am-btn.on{border-color:var(--green);color:var(--green)}
.am-zero{color:var(--ink-3)}
.am-open > td{padding:0 0 16px!important;background:var(--bg-2)}
.am-box{padding:16px 20px 4px}
.am-box-h{display:flex;justify-content:space-between;align-items:baseline;gap:12px;margin-bottom:10px}
.am-box-h b{font-size:15px}
.am-box-h span{font-size:13px;color:var(--ink-3)}
.am-sub{width:100%;border-collapse:collapse;font-size:14px;background:#fff;border:1px solid var(--line-2);border-radius:10px;overflow:hidden}
.am-sub th{text-align:left;font-size:12px;font-weight:600;color:var(--ink-3);padding:10px 12px;border-bottom:1px solid var(--line-2);background:#FBFCFB}
.am-sub td{padding:12px;border-bottom:1px solid var(--line-2);vertical-align:middle;color:var(--ink-2)}
.am-sub tr:last-child td{border-bottom:0}
.am-sub td.t{font-weight:600;color:var(--ink)}
.am-pg{min-width:200px}
.am-pg div{font-size:13px;margin-bottom:5px}
.am-pg i{display:block;height:6px;border-radius:3px;background:var(--line-2);overflow:hidden}
.am-pg i b{display:block;height:100%;border-radius:3px;background:var(--green)}
.am-pill{display:inline-block;font-size:12px;font-weight:600;padding:2px 9px;border-radius:999px;background:#F3F4F3;color:#6B7772;white-space:nowrap}
.am-pill.diet{background:#FDF1E4;color:#B4610A}
.am-pill.exercise{background:#E8F0FC;color:#2B59C3}
.am-pill.body{background:#EEEAFB;color:#5B45B0}
.am-pill.daily,.am-pill.run{background:#E6F4EC;color:#1F7A55}
.am-pill.done{background:#1F7A55;color:#fff}
.am-pill.before{background:#EEF2F7;color:#4A5B70}
.am-tbl th small{display:block;font-size:11px;font-weight:400;color:var(--ink-3);margin-top:2px}
.am-pages{display:flex;justify-content:center;align-items:center;gap:6px;margin:24px 0 8px}
.am-pages a,.am-pages span{display:inline-flex;align-items:center;justify-content:center;min-width:36px;height:36px;padding:0 10px;border-radius:999px;font-size:14px;text-decoration:none;color:var(--ink-2)}
.am-pages a:hover{background:var(--bg-2)}
.am-pages .cur{background:var(--ink);color:#fff;font-weight:700}
.am-pages .off{color:var(--line)}
.am-pages-n{text-align:center;font-size:13px;color:var(--ink-3)}
</style>
</head>
<body>
<%-- 11/26 관리자 회원 관리 · 값: members(AdminMemberDto.Row), open(펼친 회원 아이디), joins(그 회원의 참여 챌린지 AdminMemberDto.Join)
     [참여 챌린지 n개]를 누르면 ?open=아이디로 다시 열려 그 줄 아래에 펼쳐진다 (한 번에 한 회원) --%>
<bt:gnb active="adminMember"/>
<main class="wrap page">
  <div class="phead"><div><h1>회원 관리</h1></div></div>
  <c:choose>
  <c:when test="${total > 0}">
  <div class="tbl-wrap"><table class="tbl am-tbl">
    <thead><tr><th>아이디</th><th>닉네임</th><th>가입일</th><th>목표</th><th>최근 기록<small>식단·운동·체성분</small></th><th>상태</th><th style="width:130px">참여 챌린지</th></tr></thead>
    <tbody>
    <c:forEach var="m" items="${members}">
      <c:set var="isOpen" value="${open == m.memberId}"/>
      <tr class="${isOpen ? 'on' : ''}" id="m-${fn:escapeXml(m.memberId)}">
        <td>${fn:escapeXml(m.memberId)}</td>
        <td>${fn:escapeXml(m.nickname)}</td>
        <td class="num"><c:if test="${m.joinedAt != null}"><bt:date value="${m.joinedAt}" pattern="yy.M.d"/></c:if></td>
        <td>${empty m.goalType ? '-' : fn:escapeXml(m.goalType)}</td>
        <td class="num"><c:choose><c:when test="${m.lastRecord != null}"><bt:date value="${m.lastRecord}" pattern="M.d"/></c:when><c:otherwise>-</c:otherwise></c:choose></td>
        <td class="${m.warn ? 'am-warn' : ''}">${m.statusLabel}</td>
        <td>
          <c:choose>
            <c:when test="${m.challengeCount == 0}"><span class="am-zero">0개</span></c:when>
            <c:when test="${isOpen}"><a class="am-btn on" href="${ctx}/admin/members?page=${page}#m-${fn:escapeXml(m.memberId)}" aria-expanded="true">${m.challengeCount}개 ▴</a></c:when>
            <c:otherwise><a class="am-btn" href="${ctx}/admin/members?page=${page}&open=${fn:escapeXml(m.memberId)}#m-${fn:escapeXml(m.memberId)}" aria-expanded="false">${m.challengeCount}개 ▾</a></c:otherwise>
          </c:choose>
        </td>
      </tr>
      <c:if test="${isOpen}">
      <tr class="am-open"><td colspan="7">
        <div class="am-box">
          <div class="am-box-h"><b>${fn:escapeXml(m.nickname)}(${fn:escapeXml(m.memberId)}) 님이 참여한 챌린지</b><span>최근 참여 순 · 그만둔 챌린지도 함께 보여요</span></div>
          <c:choose>
          <c:when test="${not empty joins}">
          <table class="am-sub">
            <thead><tr><th>챌린지</th><th>종류</th><th>기간</th><th>참여일</th><th>진행</th><th>상태</th></tr></thead>
            <tbody>
            <c:forEach var="j" items="${joins}">
              <tr>
                <td class="t">${fn:escapeXml(j.title)}</td>
                <td><span class="am-pill ${j.kindCss}">${j.kind}</span></td>
                <td class="num"><bt:date value="${j.start}" pattern="M.d"/> ~ <bt:date value="${j.end}" pattern="M.d"/> ${j.periodNote}</td>
                <td class="num"><c:if test="${j.joinedAt != null}"><bt:date value="${j.joinedAt}" pattern="M.d"/></c:if></td>
                <td class="am-pg"><div>${j.progressText}</div><i><b style="width:${j.pct}%"></b></i></td>
                <td><span class="am-pill ${j.statusCss}">${j.status}</span></td>
              </tr>
            </c:forEach>
            </tbody>
          </table>
          </c:when>
          <c:otherwise><p class="note">참여한 챌린지가 없어요.</p></c:otherwise>
          </c:choose>
        </div>
      </td></tr>
      </c:if>
    </c:forEach>
    </tbody>
  </table></div>
  <%-- 11/26 10명씩 쪽 나누기 (10명 이하면 안 보임) --%>
  <c:if test="${pages > 1}">
  <nav class="am-pages" aria-label="회원 목록 쪽">
    <c:choose><c:when test="${page > 1}"><a href="${ctx}/admin/members?page=${page - 1}" aria-label="이전 쪽">‹</a></c:when><c:otherwise><span class="off">‹</span></c:otherwise></c:choose>
    <c:forEach var="i" begin="1" end="${pages}">
      <c:choose><c:when test="${i == page}"><span class="cur" aria-current="page">${i}</span></c:when><c:otherwise><a href="${ctx}/admin/members?page=${i}">${i}</a></c:otherwise></c:choose>
    </c:forEach>
    <c:choose><c:when test="${page < pages}"><a href="${ctx}/admin/members?page=${page + 1}" aria-label="다음 쪽">›</a></c:when><c:otherwise><span class="off">›</span></c:otherwise></c:choose>
  </nav>
  <p class="am-pages-n">${(page - 1) * 10 + 1}–${(page - 1) * 10 + members.size()}번째 회원 / 전체 ${total}명</p>
  </c:if>
  </c:when>
  <c:otherwise><p class="first-empty">가입한 회원이 없어요.</p></c:otherwise>
  </c:choose>
</main>
</body>
</html>
