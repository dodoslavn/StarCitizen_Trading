<%--
  One side of a commodity's trade: the terminals, their price and how full
  they are. Used for both the buy and the sell column.
--%>
<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="rows" required="true" type="java.util.List" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<c:choose>
  <c:when test="${empty rows}">
    <p class="empty">No terminals trade this.</p>
  </c:when>
  <c:otherwise>
    <table class="quotes">
      <thead>
        <tr><th>Terminal</th><th>Price</th><th>Stock</th></tr>
      </thead>
      <tbody>
        <c:forEach var="r" items="${rows}">
          <tr class="${r.rowClass}">
            <td class="terminal"
                title="<c:out value="${r.terminal}" /> &#10;<c:out value="${r.locationTrail}" /> &#10;Boxes: <c:out value="${r.boxSizes}" /> &#10;Updated: <c:out value="${r.updated}" />">
              <c:out value="${r.terminal}" />
            </td>
            <td class="num" title="<c:out value="${r.priceTitle}" />">${r.price}</td>
            <td class="num" title="<c:out value="${r.stockTitle}" />">${r.stock}</td>
          </tr>
        </c:forEach>
      </tbody>
    </table>
  </c:otherwise>
</c:choose>
