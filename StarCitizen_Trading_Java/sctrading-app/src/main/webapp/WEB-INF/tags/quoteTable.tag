<%--
  One side of a commodity's trade: sell-to or buy-from terminals.
  label: "Demand" for the sell side, "In stock" for the buy side.
--%>
<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="rows"  required="true" type="java.util.List" %>
<%@ attribute name="label" required="true" type="java.lang.String" %>
<%@ taglib prefix="c"  uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>

<table>
  <tr><th>Location</th><th>Price (avg)</th><th>${fn:escapeXml(label)} (avg)</th></tr>
  <c:choose>
    <c:when test="${empty rows}">
      <tr><td>-</td><td>-</td><td>-</td></tr>
    </c:when>
    <c:otherwise>
      <c:forEach var="r" items="${rows}">
        <tr class="${fn:escapeXml(r.rowClass)}">
          <td data-tip="${fn:escapeXml(r.tip)}" data-tname="${fn:escapeXml(r.terminal)}" data-loc="${fn:escapeXml(r.locationTrail)}"><c:out value="${r.terminal}" /></td>
          <td>${r.price} (~${r.priceAvg})</td>
          <td title="${fn:escapeXml(r.capacityTitle)}">${r.stock} (~${r.stockAvg}) ${r.capacity}</td>
        </tr>
      </c:forEach>
    </c:otherwise>
  </c:choose>
</table>
