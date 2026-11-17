<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="챌린지 관리"/></head>
<body>
<%-- 11/17 관리자 챌린지 관리 · 값: challenges(ChallengeService.adminList), 저장 실패 시 errors·form(flash). role=ADMIN만 --%>
<bt:gnb active="adminChallenge"/>
<c:set var="vt" value="${empty form.verifyType ? 'DIET' : form.verifyType}"/>
<c:set var="rt" value="${empty form.ruleType ? 'TOTAL_DAYS' : form.ruleType}"/>
<main class="wrap page">
  <div class="phead"><div><h1>챌린지 관리</h1><p class="sub">관리자 전용 · 전체 ${challenges.size()}개</p></div></div>
  <div class="grid-main ac-grid">
    <div>
      <c:choose>
      <c:when test="${not empty challenges}">
      <div class="tbl-wrap"><table class="tbl ac-tbl">
        <thead><tr><th>번호</th><th>제목 · 기준</th><th>기간</th><th>상태</th><th>참여</th><th></th></tr></thead>
        <tbody>
        <c:forEach var="c" items="${challenges}">
          <tr>
            <td class="num muted">${c.id}</td>
            <td><a style="color:inherit;text-decoration:none" href="${ctx}/challenge/detail?id=${c.id}"><b>${fn:escapeXml(c.title)}</b></a>
              <span class="small muted ac-desc">${c.verifyLabel} · ${c.ruleText} · ${fn:escapeXml(c.description)}</span></td>
            <td class="small num"><bt:date value="${c.startDate}" pattern="M/d"/> ~ <bt:date value="${c.endDate}" pattern="M/d"/>
              <span class="muted ac-desc">모집 <c:choose><c:when test="${c.recruitStartDate != null}"><bt:date value="${c.recruitStartDate}" pattern="M/d"/>부터</c:when><c:otherwise>바로</c:otherwise></c:choose></span></td>
            <td><span class="st ${c.badgeCss}">${c.badge}</span></td>
            <td class="num">${c.participants}명</td>
            <td><form action="${ctx}/admin/challenges/delete" method="post" class="ac-del"
                      data-title="${fn:escapeXml(c.title)}" data-people="${c.participants}" data-phase="${c.phaseLabel}">
                <input type="hidden" name="id" value="${c.id}"><button class="btn sm ghost-red" type="submit">삭제</button></form></td>
          </tr>
        </c:forEach>
        </tbody>
      </table></div>
      </c:when>
      <c:otherwise><p class="first-empty">아직 만든 챌린지가 없어요. 오른쪽에서 첫 챌린지를 만들어 보세요.</p></c:otherwise>
      </c:choose>
    </div>

    <form class="box stack ac-form" style="gap:12px" action="${ctx}/admin/challenges" method="post">
      <h2 style="margin:0">새 챌린지 만들기</h2>
      <c:if test="${not empty errors}"><div class="hint amber"><c:forEach var="e" items="${errors}">${fn:escapeXml(e)}<br></c:forEach></div></c:if>

      <div class="f"><label class="label" for="acTitle">제목</label>
        <div class="field"><input id="acTitle" name="title" maxlength="100" required placeholder="예: 14일 식단 기록 챌린지" value="${fn:escapeXml(form.title)}"></div></div>
      <div class="f"><label class="label" for="acDesc">설명</label>
        <textarea id="acDesc" name="description" class="area" maxlength="300" required rows="3" placeholder="예: 2주 동안 하루 한 끼 이상 식단을 기록해요.">${fn:escapeXml(form.description)}</textarea></div>

      <div class="f"><span class="label">인증 기록</span>
        <input type="hidden" name="verifyType" id="acVt" value="${vt}">
        <div><div class="seg" data-target="acVt">
          <button type="button" data-v="DIET" class="${vt == 'DIET' ? 'on' : ''}">식단</button>
          <button type="button" data-v="EXERCISE" class="${vt == 'EXERCISE' ? 'on' : ''}">운동</button>
          <button type="button" data-v="BODY" class="${vt == 'BODY' ? 'on' : ''}">체성분</button>
        </div></div>
        <span class="small muted">그날 이 기록이 있으면 자동으로 인증돼요.</span></div>

      <div class="f"><span class="label">달성 기준</span>
        <input type="hidden" name="ruleType" id="acRt" value="${rt}">
        <div><div class="seg" data-target="acRt">
          <button type="button" data-v="TOTAL_DAYS" class="${rt == 'TOTAL_DAYS' ? 'on' : ''}">기간 중 N일</button>
          <button type="button" data-v="WEEKLY" class="${rt == 'WEEKLY' ? 'on' : ''}">매주 N회</button>
        </div></div>
        <div class="field mt8" style="max-width:180px"><input id="acCnt" name="requiredCount" inputmode="numeric" class="num" required value="${empty form.requiredCount ? '12' : fn:escapeXml(form.requiredCount)}"><span class="unit" id="acUnit">${rt == 'WEEKLY' ? '회 / 주' : '일'}</span></div></div>

      <div class="ac-dates">
        <div class="f"><label class="label" for="acRec">모집 시작일</label>
          <div class="field"><input id="acRec" name="recruitStartDate" type="date" value="${fn:escapeXml(form.recruitStartDate)}"></div></div>
        <div class="f"><label class="label" for="acStart">시작일</label>
          <div class="field"><input id="acStart" name="startDate" type="date" required value="${fn:escapeXml(form.startDate)}"></div></div>
        <div class="f"><label class="label" for="acEnd">종료일</label>
          <div class="field"><input id="acEnd" name="endDate" type="date" required value="${fn:escapeXml(form.endDate)}"></div></div>
      </div>

      <p class="ac-preview" id="acPreview">기간과 기준을 입력하면 회원에게 보일 문장이 여기에 나와요.</p>
      <button class="btn dark full" type="submit">챌린지 만들기</button>
      <p class="note">모집 시작일을 비우면 바로 모집해요. 만든 챌린지는 모집 시작일부터 회원 챌린지 목록에 보여요. 모집은 시작일 전날까지예요.</p>
    </form>
  </div>
</main>
<script>
(function () {
  const $ = id => document.getElementById(id);
  // 인증 기록·달성 기준 버튼 → 숨은 칸 값
  document.querySelectorAll('.ac-form .seg').forEach(seg => seg.addEventListener('click', e => {
    const b = e.target.closest('button'); if (!b) return;
    seg.querySelectorAll('button').forEach(x => x.classList.toggle('on', x === b));
    $(seg.dataset.target).value = b.dataset.v; draw();
  }));
  const label = { DIET: '식단', EXERCISE: '운동', BODY: '체성분' };
  const md = s => { const d = new Date(s + 'T00:00'); return (d.getMonth() + 1) + '/' + d.getDate(); };
  function draw() {
    const weekly = $('acRt').value === 'WEEKLY';
    $('acUnit').textContent = weekly ? '회 / 주' : '일';
    const s = $('acStart').value, e = $('acEnd').value, n = parseInt($('acCnt').value, 10);
    if (!s || !e || !n || e < s) { $('acPreview').textContent = '기간과 기준을 입력하면 회원에게 보일 문장이 여기에 나와요.'; return; }
    const days = Math.round((new Date(e) - new Date(s)) / 86400000) + 1, weeks = Math.ceil(days / 7);
    const rule = weekly ? weeks + '주 동안 매주 ' + n + '회 이상' : days + '일 중 ' + n + '일 이상';
    $('acPreview').innerHTML = '<b>' + md(s) + ' ~ ' + md(e) + ' (' + days + '일)</b> · ' + label[$('acVt').value] + ' 기록 ' + rule + '이면 달성이에요.';
  }
  // 삭제 전 확인: 참여자가 있으면 몇 명의 참여 기록이 같이 지워지는지 알려 줌
  document.querySelectorAll('.ac-del').forEach(f => f.addEventListener('submit', e => {
    const n = +f.dataset.people;
    const msg = '\'' + f.dataset.title + '\' 챌린지를 삭제할까요?\n'
      + (n > 0 ? '참여 중인 ' + n + '명의 참여 기록과 한마디도 함께 지워지고 되돌릴 수 없어요.\n(회원의 식단·운동·체성분 기록은 남아요)' : '되돌릴 수 없어요.');
    if (!confirm(msg)) e.preventDefault();
  }));
  ['acStart', 'acEnd', 'acCnt'].forEach(id => $(id).addEventListener('input', draw));
  draw();
})();
</script>
</body>
</html>
