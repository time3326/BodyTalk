<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="체성분 기록"/></head>
<body>
<%-- S-06 체성분 기록 (record_body_01) · 값: bodyHistory (body_composition, 최신순). "이전 측정값 그대로 쓰기"는 행을 만들지 않음 --%>
<bt:gnb active="record"/>
<main class="wrap page">
  <c:set var="recordTab" value="body"/>
  <%@ include file="/WEB-INF/views/common/record-tabs.jspf" %>
  <c:set var="last" value="${empty history ? null : history[0]}"/>
  <p class="label" style="margin:0 0 10px">어떤 체성분 값으로 코칭받을까요?</p>
  <div class="grid2" style="gap:12px" data-single="src">
    <c:if test="${last != null}">
    <button type="button" class="pick" data-show="prev"><span class="radio"></span><b>이전 측정값 그대로 쓰기</b>
      <span class="num"><bt:date value="${last.inputDate}" pattern="M/d (E)"/> · ${last.weight}kg · 골격근량 ${last.skeletalMuscle}kg · 체지방률 ${last.bodyFatRate}%</span>
      <span class="small muted">측정한 지 ${last.daysAgo()}일. 7일 안에는 이 값을 그대로 써요.</span></button>
    </c:if>
    <button type="button" class="pick on" data-show="new"><span class="radio"></span><b>새로 측정해서 입력하기</b><span>인바디·스마트 체중계 결과 화면을 올리거나 숫자를 직접 입력해요</span></button>
  </div>
  <p class="note mt16">체성분은 7일마다 새로 올려 주세요. 7일이 지나면 홈에서 알려드리고, 새로 저장하면 그날부터 다시 7일을 세요.</p>

  <c:if test="${last != null}">
  <div class="box mt24" data-panel-of="src" data-panel="prev" hidden>
    <h2><bt:date value="${last.inputDate}" pattern="M/d (E)"/> 측정값으로 계속할게요</h2>
    <p class="hint">이전 측정값을 쓰면 새로 잰 기록으로 남지 않아요. 목표 리포트와 근손실 경고에는 원래 측정일 값으로만 남아요.</p>
    <div class="row mt16"><a class="btn dark" href="${ctx}/coach/start">이 측정값으로 계속</a><a class="link" href="${ctx}/report">지난 기록 보기</a></div>
  </div>
  </c:if>

  <div class="grid-main mt32" data-panel-of="src" data-panel="new">
    <form class="stack" action="${ctx}/record/body/upload" method="post" enctype="multipart/form-data">
      <label class="drop">
        <input type="file" name="file" accept="image/*" hidden onchange="this.form.submit()">
        <span class="plus">+</span>
        <b>측정 결과 화면 캡처 올리기</b>
        <span class="small muted">눌러서 고르세요 · JPG, PNG</span>
      </label>
      <a class="btn" href="${ctx}/record/body/confirm?manual=true">숫자 직접 입력하기</a>
      <p class="label">잘 인식되는 캡처</p>
      <div class="samples"><div class="good">숫자가 다 보임</div><div>숫자 잘림</div><div>흐림</div></div>
    </form>
    <div class="box">
      <div class="spread"><h2>최근 기록</h2><a class="link gray" href="${ctx}/report">추이 보기 ›</a></div>
      <c:choose>
        <c:when test="${not empty history}">
        <div class="tbl-wrap"><table class="tbl num">
          <thead><tr><th>측정일</th><th>체중</th><th>골격근량</th><th>체지방률</th></tr></thead>
          <tbody>
            <c:forEach var="r" items="${history}" end="5">
            <tr><td><bt:date value="${r.inputDate}" pattern="M/d (E)"/></td><td>${r.weight}</td><td>${r.skeletalMuscle}</td><td>${r.bodyFatRate}%</td></tr>
            </c:forEach>
          </tbody>
        </table></div>
        </c:when>
        <c:otherwise><p class="first-empty">아직 측정 기록이 없어요. 첫 기록을 올려 주세요.</p></c:otherwise>
      </c:choose>
    </div>
  </div>
</main>
</body>
</html>
