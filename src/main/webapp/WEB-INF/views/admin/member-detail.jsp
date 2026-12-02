<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="회원 상세"/>
<style>
/* 12/1 관리자 회원 상세 (멘토 피드백 1번, 이 화면 전용). 관리자 화면은 웹만 */
.md-back{display:inline-flex;align-items:center;gap:4px;font-size:14px;color:var(--ink-3);text-decoration:none;margin-bottom:12px}
.md-back:hover{color:var(--ink)}
.md-head{display:flex;justify-content:space-between;align-items:flex-end;gap:16px;flex-wrap:wrap;margin-bottom:20px}
.md-who{display:flex;align-items:center;gap:14px}
.md-av{width:56px;height:56px;border-radius:50%;background:var(--green-soft);display:flex;align-items:center;justify-content:center;font-weight:700;color:var(--green);font-size:20px;flex-shrink:0}
.md-who h1{margin:0}
.md-who h1 small{font-weight:400;color:var(--ink-3);font-size:18px;margin-left:4px}
.md-sub{font-size:14px;color:var(--ink-3);margin-top:6px;display:flex;gap:8px;flex-wrap:wrap;align-items:center}
.md-card{background:#fff;border:1px solid var(--line);border-radius:14px;padding:20px 22px;min-width:0}
.md-card h2{font-size:16px;margin:0 0 14px;display:flex;justify-content:space-between;align-items:baseline;gap:10px}
.md-card h2 small{font-size:12px;font-weight:400;color:var(--ink-3)}
.md-sum{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:12px;margin-bottom:16px}
.md-sum .md-card{padding:16px 18px}
.md-sum span{font-size:13px;color:var(--ink-3)}
.md-sum b{display:block;font-size:24px;margin-top:6px;font-variant-numeric:tabular-nums}
.md-sum b small{font-size:14px;font-weight:500;color:var(--ink-3);margin-left:2px}
.md-sum p{margin:4px 0 0;font-size:12px;color:var(--ink-3)}
.md-sum p.w{color:var(--amber)}
.md-grid{display:grid;grid-template-columns:minmax(0,5fr) minmax(0,7fr);gap:16px;margin-bottom:16px}
.md-mb{margin-bottom:16px}
.md-dl{display:grid;grid-template-columns:110px minmax(0,1fr);gap:11px 12px;margin:0;font-size:14px}
.md-dl dt{color:var(--ink-3)}
.md-dl dd{margin:0;color:var(--ink)}
.md-chips{display:flex;flex-wrap:wrap;gap:6px}
.md-chip{font-size:12px;padding:3px 9px;border-radius:999px;border:1px solid var(--line);color:var(--ink-2)}
.md-lock{font-size:12px;color:var(--ink-4);margin:14px 0 0;padding-top:12px;border-top:1px solid var(--line-2);line-height:1.6}
.md-t{width:100%;border-collapse:collapse;font-size:14px}
.md-t th{text-align:left;font-size:12px;font-weight:600;color:var(--ink-3);padding:10px 12px;border-bottom:1px solid var(--line);white-space:nowrap}
.md-t td{padding:12px;border-bottom:1px solid var(--line-2);color:var(--ink-2);white-space:nowrap}
.md-t tr:last-child td{border-bottom:0}
.md-t td.t{font-weight:600;color:var(--ink);white-space:normal}
.md-t a{color:inherit}
.md-empty{font-size:14px;color:var(--ink-3);margin:4px 0}
.md-pill{display:inline-block;font-size:12px;font-weight:600;padding:2px 9px;border-radius:999px;background:#F3F4F3;color:#6B7772;white-space:nowrap}
.md-pill.g,.md-pill.run,.md-pill.daily{background:#E6F4EC;color:#1F7A55}
.md-pill.solid,.md-pill.done{background:#1F7A55;color:#fff}
.md-pill.a,.md-pill.diet{background:#FDF1E4;color:#B4610A}
.md-pill.b,.md-pill.exercise{background:#E8F0FC;color:#2B59C3}
.md-pill.body{background:#EEEAFB;color:#5B45B0}
.md-pill.before{background:#EEF2F7;color:#4A5B70}
.md-pg{min-width:160px}
.md-pg div{font-size:13px;margin-bottom:5px}
.md-pg i{display:block;height:6px;border-radius:3px;background:var(--line-2);overflow:hidden}
.md-pg i b{display:block;height:100%;border-radius:3px;background:var(--green)}
.md-cal{display:grid;grid-template-columns:repeat(15,minmax(0,1fr));gap:6px}
.md-cal div{aspect-ratio:1;border-radius:8px;background:var(--bg-2);display:flex;flex-direction:column;align-items:center;justify-content:center;gap:3px;font-size:11px;color:var(--ink-4)}
.md-cal div.today{outline:2px solid var(--green);outline-offset:-2px;color:var(--ink)}
.md-dots{display:flex;gap:2px;height:6px}
.md-dots i,.md-leg i{width:6px;height:6px;border-radius:50%;display:inline-block}
.md-dots .m,.md-leg .m{background:#E08A2E}
.md-dots .e,.md-leg .e{background:#2B59C3}
.md-dots .b,.md-leg .b{background:#7A5BD0}
.md-leg{display:flex;gap:14px;font-size:12px;color:var(--ink-3);margin-top:12px;flex-wrap:wrap}
.md-leg span{display:inline-flex;align-items:center;gap:5px}
.md-flt{display:flex;gap:6px;margin-bottom:14px;flex-wrap:wrap}
.md-flt button{height:32px;padding:0 12px;border-radius:999px;border:1px solid var(--line);background:#fff;color:var(--ink-3);font:inherit;font-size:13px;cursor:pointer}
.md-flt button.on{background:var(--ink);color:#fff;border-color:var(--ink)}
.md-tl{list-style:none;margin:0;padding:0;max-height:520px;overflow-y:auto}
.md-tl li{display:grid;grid-template-columns:64px 14px minmax(0,1fr);gap:10px;padding:0 0 16px;font-size:14px}
.md-tl .d{color:var(--ink-3);font-size:13px;text-align:right;font-variant-numeric:tabular-nums}
.md-tl .p{position:relative}
.md-tl .p::before{content:"";position:absolute;left:4px;top:6px;width:7px;height:7px;border-radius:50%;background:var(--ink-4)}
.md-tl .p::after{content:"";position:absolute;left:7px;top:16px;bottom:-16px;width:1px;background:var(--line)}
.md-tl li:last-child .p::after{display:none}
.md-tl li.g .p::before{background:var(--green)}
.md-tl li.a .p::before{background:var(--amber)}
.md-tl li.b .p::before{background:#2B59C3}
.md-tl .x{color:var(--ink-2);line-height:1.5}
.md-tl .x b{color:var(--ink);font-weight:600}
@media (max-width:900px){.md-grid{grid-template-columns:minmax(0,1fr)}.md-sum{grid-template-columns:repeat(2,minmax(0,1fr))}.md-cal{grid-template-columns:repeat(10,minmax(0,1fr))}}
</style>
</head>
<body>
<%-- 12/1 관리자 회원 상세 · 값: d (AdminMemberService.detail Map), page (돌아갈 회원 목록 쪽) --%>
<bt:gnb active="adminMember"/>
<main class="wrap page">
  <a class="md-back" href="${ctx}/admin/members<c:if test="${page != null}">?page=${page}</c:if>">‹ 회원 관리</a>
  <div class="md-head">
    <div class="md-who">
      <div class="md-av">${fn:escapeXml(fn:substring(d.nickname, 0, 1))}</div>
      <div><h1>${fn:escapeXml(d.nickname)}<small>${fn:escapeXml(d.memberId)}</small></h1>
        <div class="md-sub">
          <c:if test="${not empty d.goalType}"><span class="md-pill b">${fn:escapeXml(d.goalType)}</span></c:if>
          <span>가입 <bt:date value="${d.joinedAt}" pattern="yy.M.d"/><c:if test="${d.joinDays != null}"> · ${d.joinDays}일째</c:if></span>
        </div></div>
    </div>
  </div>

  <div class="md-sum">
    <div class="md-card"><span>최근 30일 기록한 날</span><b>${d.recordDays}<small>일</small></b><p>식단 ${d.mealDays} · 운동 ${d.exDays} · 체성분 ${d.bodyDays}</p></div>
    <div class="md-card"><span>목표 진행</span><b><c:choose><c:when test="${d.goalPct != null}">${d.goalPct}<small>%</small></c:when><c:otherwise>-</c:otherwise></c:choose></b><p>${fn:escapeXml(d.goalPctText)}</p></div>
    <div class="md-card"><span>챌린지</span><b>${fn:length(d.joins)}<small>개 참여</small></b><p>달성 ${d.chAchieved} · 진행 중 ${d.chRunning} · 실패 ${d.chFailed}</p></div>
    <div class="md-card"><span>문의</span><b>${fn:length(d.inquiries)}<small>건</small></b><p class="${d.waiting > 0 ? 'w' : ''}">답변 대기 ${d.waiting}건</p></div>
  </div>

  <div class="md-grid">
    <div class="md-card">
      <h2>기본 정보</h2>
      <dl class="md-dl">
        <dt>성별 · 나이</dt><dd>${d.gender}<c:if test="${d.age != null}"> · ${d.age}세</c:if></dd>
        <dt>키</dt><dd><c:choose><c:when test="${d.height != null}">${d.height}cm</c:when><c:otherwise>-</c:otherwise></c:choose></dd>
        <dt>생활 패턴</dt><dd>${fn:escapeXml(d.life)}</dd>
        <dt>활동량</dt><dd>${empty d.activity ? '-' : fn:escapeXml(d.activity)}</dd>
        <dt>다이어트약</dt><dd>${d.dietDrug}</dd>
        <dt>안 먹는 음식</dt><dd><c:choose><c:when test="${not empty d.avoidFood}"><div class="md-chips"><c:forEach var="x" items="${d.avoidFood}"><span class="md-chip">${fn:escapeXml(x)}</span></c:forEach></div></c:when><c:otherwise>-</c:otherwise></c:choose></dd>
        <dt>빼는 운동</dt><dd><c:choose><c:when test="${not empty d.avoidEx}"><div class="md-chips"><c:forEach var="x" items="${d.avoidEx}"><span class="md-chip">${fn:escapeXml(x)}</span></c:forEach></div></c:when><c:otherwise>-</c:otherwise></c:choose></dd>
      </dl>
      <p class="md-lock">다이어트약 말고 다른 복용 약(민감정보 동의 항목)과 비밀번호는 관리자 화면에 보여 주지 않아요.</p>
    </div>
    <div class="md-card">
      <h2>목표 기록 <small>최근 순</small></h2>
      <c:choose>
      <c:when test="${not empty d.goals}">
      <div class="tbl-wrap"><table class="md-t">
        <thead><tr><th>목표</th><th>기간</th><th>시작 → 목표</th><th>상태</th></tr></thead>
        <tbody>
        <c:forEach var="g" items="${d.goals}">
          <tr><td>${fn:escapeXml(g.type)}</td>
            <td class="num"><bt:date value="${g.start}" pattern="M.d"/> ~ <bt:date value="${g.end}" pattern="M.d"/></td>
            <td class="num">${fn:escapeXml(g.range)}</td>
            <td><span class="md-pill ${g.statusCss}">${g.status}</span></td></tr>
        </c:forEach>
        </tbody>
      </table></div>
      </c:when>
      <c:otherwise><p class="md-empty">정한 목표가 없어요.</p></c:otherwise>
      </c:choose>
      <h2 style="margin-top:22px">체성분 측정 <small>최근 3번</small></h2>
      <c:choose>
      <c:when test="${not empty d.bodies}">
      <div class="tbl-wrap"><table class="md-t">
        <thead><tr><th>측정일</th><th>체중</th><th>골격근량</th><th>체지방량</th></tr></thead>
        <tbody>
        <c:forEach var="b" items="${d.bodies}">
          <tr><td class="num"><bt:date value="${b.inputDate}" pattern="M.d"/></td>
            <td class="num">${b.weight != null ? b.weight.stripTrailingZeros().toPlainString().concat('kg') : '-'}</td>
            <td class="num">${b.skeletalMuscleMass != null ? b.skeletalMuscleMass.stripTrailingZeros().toPlainString().concat('kg') : '-'}</td>
            <td class="num">${b.bodyFatMass != null ? b.bodyFatMass.stripTrailingZeros().toPlainString().concat('kg') : '-'}</td></tr>
        </c:forEach>
        </tbody>
      </table></div>
      </c:when>
      <c:otherwise><p class="md-empty">체성분 기록이 없어요.</p></c:otherwise>
      </c:choose>
    </div>
  </div>

  <div class="md-card md-mb">
    <h2>최근 30일 기록 <small><bt:date value="${d.from}" pattern="M.d"/> ~ 오늘</small></h2>
    <div class="md-cal">
      <c:forEach var="c" items="${d.days}">
        <div class="${c.today ? 'today' : ''}"><bt:date value="${c.date}" pattern="M.d"/><span class="md-dots"><c:if test="${c.m}"><i class="m"></i></c:if><c:if test="${c.e}"><i class="e"></i></c:if><c:if test="${c.b}"><i class="b"></i></c:if></span></div>
      </c:forEach>
    </div>
    <div class="md-leg"><span><i class="m"></i>식단</span><span><i class="e"></i>운동</span><span><i class="b"></i>체성분</span><span>빈 칸 = 기록 없음</span></div>
  </div>

  <div class="md-card md-mb" id="ch">
    <h2>참여한 챌린지 <small>최근 참여 순 · 그만둔 것도 보여요</small></h2>
    <c:choose>
    <c:when test="${not empty d.joins}">
    <div class="tbl-wrap"><table class="md-t">
      <thead><tr><th>챌린지</th><th>종류</th><th>기간</th><th>진행</th><th>상태</th></tr></thead>
      <tbody>
      <c:forEach var="j" items="${d.joins}">
        <tr><td class="t">${fn:escapeXml(j.title)}</td>
          <td><span class="md-pill ${j.kindCss}">${j.kind}</span></td>
          <td class="num"><bt:date value="${j.start}" pattern="M.d"/> ~ <bt:date value="${j.end}" pattern="M.d"/> ${j.periodNote}</td>
          <td class="md-pg"><div>${j.progressText}</div><i><b style="width:${j.pct}%"></b></i></td>
          <td><span class="md-pill ${j.statusCss}">${j.status}</span></td></tr>
      </c:forEach>
      </tbody>
    </table></div>
    </c:when>
    <c:otherwise><p class="md-empty">참여한 챌린지가 없어요.</p></c:otherwise>
    </c:choose>
  </div>

  <div class="md-grid">
    <div class="md-card">
      <h2>문의 내역</h2>
      <c:choose>
      <c:when test="${not empty d.inquiries}">
      <div class="tbl-wrap"><table class="md-t">
        <thead><tr><th>날짜</th><th>제목</th><th>상태</th></tr></thead>
        <tbody>
        <c:forEach var="q" items="${d.inquiries}">
          <tr><td class="num"><bt:date value="${q.createdAt}" pattern="M.d"/></td>
            <td class="t"><a href="${ctx}/admin/inquiries?id=${q.inquiryId}">${fn:escapeXml(q.title)}</a></td>
            <td><span class="md-pill ${q.status == 'ANSWERED' ? 'g' : 'a'}">${q.status == 'ANSWERED' ? '답변 완료' : '답변 대기'}</span></td></tr>
        </c:forEach>
        </tbody>
      </table></div>
      </c:when>
      <c:otherwise><p class="md-empty">남긴 문의가 없어요.</p></c:otherwise>
      </c:choose>
    </div>
    <div class="md-card">
      <h2>히스토리 <small>최근 순 · 가입부터 전체</small></h2>
      <div class="md-flt" id="mdFlt"><button type="button" class="on" data-f="all">전체</button><button type="button" data-f="goal">목표·체성분</button><button type="button" data-f="ch">챌린지</button><button type="button" data-f="qa">문의</button></div>
      <ul class="md-tl" id="mdTl">
        <c:forEach var="e" items="${d.history}">
          <li class="${e.css}" data-k="${e.kind}"><span class="d"><bt:date value="${e.date}" pattern="M.d"/></span><span class="p"></span><span class="x">${fn:escapeXml(e.pre)}<b>${fn:escapeXml(e.bold)}</b>${fn:escapeXml(e.post)}</span></li>
        </c:forEach>
      </ul>
    </div>
  </div>
</main>
<script>
// 히스토리 종류 거르기 (화면 안에서만)
document.querySelectorAll('#mdFlt button').forEach(function (b) {
  b.addEventListener('click', function () {
    document.querySelectorAll('#mdFlt button').forEach(function (x) { x.classList.toggle('on', x === b); });
    document.querySelectorAll('#mdTl li').forEach(function (li) { li.hidden = b.dataset.f !== 'all' && li.dataset.k !== b.dataset.f; });
  });
});
</script>
</body>
</html>
