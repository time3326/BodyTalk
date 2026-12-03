<%@ tag pageEncoding="UTF-8" body-content="empty" trimDirectiveWhitespaces="true" %>
<%-- 공통 head 내용. 사용: <head><bt:head title="화면 이름"/></head> --%>
<%@ attribute name="title" required="true" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>${fn:escapeXml(title)} · 바디톡</title>
<link rel="stylesheet" href="https://cdn.jsdelivr.net/gh/orioncactus/pretendard@v1.3.9/dist/web/variable/pretendardvariable-dynamic-subset.min.css">
<%-- 12/03 탭 아이콘 = 새 로고 --%>
<link rel="icon" type="image/png" sizes="32x32" href="${pageContext.request.contextPath}/img/favicon-32.png?v=1203">
<link rel="apple-touch-icon" href="${pageContext.request.contextPath}/img/apple-touch-icon.png?v=1203">
<link rel="stylesheet" href="${pageContext.request.contextPath}/css/app.css?v=1203o">
<script defer src="${pageContext.request.contextPath}/js/app.js"></script>
