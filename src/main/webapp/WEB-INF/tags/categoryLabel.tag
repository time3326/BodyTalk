<%@ tag pageEncoding="UTF-8" body-content="empty" trimDirectiveWhitespaces="true" %>
<%-- 문의 분류 표시용. DB에 영어 코드(SUGGESTION/ERROR/USAGE)가 있어도 한글로 보여 줌. 사용: <bt:categoryLabel value="${q.category}"/> --%>
<%@ attribute name="value" type="java.lang.String" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:choose><c:when test="${value == 'SUGGESTION'}">운동·영상</c:when><c:when test="${value == 'ERROR'}">기록</c:when><c:when test="${value == 'USAGE'}">기록</c:when><c:otherwise>${fn:escapeXml(value)}</c:otherwise></c:choose>
