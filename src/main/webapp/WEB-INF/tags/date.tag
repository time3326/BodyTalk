<%@ tag pageEncoding="UTF-8" body-content="empty" trimDirectiveWhitespaces="true" %>
<%-- 날짜(LocalDate, LocalDateTime, LocalTime)를 글자로. 사용: <bt:date value="${b.inputDate}" pattern="M/d (E)"/>
     JSTL fmt:formatDate는 java.time을 못 받아서 따로 만듦. 값이 없으면 아무것도 안 찍음 --%>
<%@ attribute name="value" required="true" type="java.lang.Object" %>
<%@ attribute name="pattern" required="true" %>
<%@ tag import="java.time.format.DateTimeFormatter, java.time.temporal.TemporalAccessor, java.util.Locale" %>
<%
    Object v = jspContext.getAttribute("value");
    if (v instanceof TemporalAccessor) {
        String p = (String) jspContext.getAttribute("pattern");
        out.print(DateTimeFormatter.ofPattern(p, Locale.KOREAN).format((TemporalAccessor) v));
    }
%>
