<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="header.jspf" %>
<section><p class="eyebrow">TRA CỨU DỮ LIỆU MYSQL</p><h1><c:out value="${title}"/></h1><p><c:out value="${description}"/></p>
<c:if test="${scoped and not empty seasons}">
<form method="get" action="<c:url value='${pagePath}'/>" class="filter">
<label for="season">Mùa giải</label><select name="season" id="season">
<c:forEach items="${seasons}" var="s"><option value="<c:out value='${s.id}'/>" <c:if test="${s.id == selectedSeason}">selected</c:if>><c:out value="${s.label}"/></option></c:forEach>
</select><button type="submit">Xem dữ liệu</button></form></c:if>
<c:choose><c:when test="${empty rows}"><div class="empty">Chưa có dữ liệu công bố.</div></c:when>
<c:otherwise><p class="count">Số bản ghi: <c:out value="${rows.size()}"/> (tối đa 500)</p><div class="table-wrap"><table><thead><tr><c:forEach items="${headers}" var="h"><th scope="col"><c:out value="${h}"/></th></c:forEach></tr></thead>
<tbody><c:forEach items="${rows}" var="row"><tr><c:forEach items="${row}" var="cell"><td><c:out value="${cell}"/></td></c:forEach></tr></c:forEach></tbody></table></div></c:otherwise></c:choose></section>
<%@ include file="footer.jspf" %>
