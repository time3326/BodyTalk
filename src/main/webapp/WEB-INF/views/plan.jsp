<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/init.jspf" %>
<!DOCTYPE html>
<html lang="ko">
<head><bt:head title="무료·유료 안내"/></head>
<body>
<%-- S-15 무료·유료 안내 (plan_info_01) · 결제는 데모에서 제공하지 않음 --%>
<bt:gnb active="settings"/>
<main class="wrap page">
  <a class="back" href="javascript:history.back()">‹ 돌아가기</a>
  <div class="phead tight"><div><h1>무료·유료 안내</h1><c:if test="${me != null}"><p class="sub">${me.plan == 'PAID' ? '지금 유료 플랜을 쓰고 있어요' : '지금은 무료 플랜을 쓰고 있어요'}</p></c:if></div></div>
  <div class="tbl-wrap" style="max-width:820px"><table class="tbl">
    <thead><tr><th style="width:28%"></th><th>무료 <c:if test="${me != null and me.plan != 'PAID'}"><span class="st done" style="margin-left:4px">이용 중</span></c:if></th><th>유료 <c:if test="${me != null and me.plan == 'PAID'}"><span class="st done" style="margin-left:4px">이용 중</span></c:if></th></tr></thead>
    <tbody>
      <tr><td><b>체성분</b></td><td>기본 기록</td><td>상세 분석</td></tr>
      <tr><td><b>목표 리포트</b></td><td>기본 목표 리포트</td><td>상세 분석 · 기간별 비교</td></tr>
      <tr><td><b>AI 코치</b></td><td class="num">하루 5회</td><td>무제한 · 맞춤 코칭</td></tr>
    </tbody>
  </table></div>
  <p class="note mt24">결제는 데모 버전에서 제공하지 않아요.</p>
  <button class="btn dark dis mt16" style="height:48px;padding:0 24px" type="button" data-toast="결제는 준비 중이에요">유료 플랜 시작하기 (준비 중)</button>
</main>
</body>
</html>
