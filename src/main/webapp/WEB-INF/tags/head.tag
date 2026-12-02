<%@ tag pageEncoding="UTF-8" body-content="empty" trimDirectiveWhitespaces="true" %>
<%-- 공통 head 내용. 사용: <head><bt:head title="화면 이름"/></head> --%>
<%@ attribute name="title" required="true" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>${fn:escapeXml(title)} · 바디톡</title>
<link rel="stylesheet" href="https://cdn.jsdelivr.net/gh/orioncactus/pretendard@v1.3.9/dist/web/variable/pretendardvariable-dynamic-subset.min.css">
<link rel="stylesheet" href="${pageContext.request.contextPath}/css/app.css?v=1202a">
<script defer src="${pageContext.request.contextPath}/js/app.js"></script>
