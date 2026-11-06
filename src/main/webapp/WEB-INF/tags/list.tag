<%@ tag pageEncoding="UTF-8" body-content="empty" trimDirectiveWhitespaces="true" %>
<%-- 코칭 항목(CoachItemDto) 목록. 사용: <bt:list items="${plan}" emptyText="비어 있을 때 문구"/> --%>
<%@ attribute name="items" required="true" type="java.util.List" %>
<%@ attribute name="emptyText" required="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:choose>
  <c:when test="${not empty items}">
  <ul class="list">
    <c:forEach var="it" items="${items}">
    <li>
      <c:if test="${not empty it.tag}">
        <c:set var="tagClass" value="st"/>
        <c:if test="${it.tag == '추가' or it.tag == '달성' or it.tag == '완료'}"><c:set var="tagClass" value="st add"/></c:if>
        <c:if test="${it.tag == '줄이기' or it.tag == '절반'}"><c:set var="tagClass" value="st cut"/></c:if>
        <span class="${tagClass}">${fn:escapeXml(it.tag)}</span>
      </c:if>
      <span class="grow"><span>${fn:escapeXml(it.content)}</span><c:if test="${it.group != null and it.group != '식단' and it.group != '운동'}"><span class="sub">${fn:escapeXml(it.group)}</span></c:if></span>
      <c:if test="${not empty it.note}"><span class="r num">${fn:escapeXml(it.note)}</span></c:if>
      <c:if test="${not empty it.videoUrl}"><a class="vid" href="${fn:escapeXml(it.videoUrl)}" target="_blank" rel="noopener">영상</a></c:if>
    </li>
    </c:forEach>
  </ul>
  </c:when>
  <c:otherwise><p class="first-empty">${fn:escapeXml(emptyText)}</p></c:otherwise>
</c:choose>
