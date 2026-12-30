<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%--
    渲染歌单的全部标签（主标签 + 附加标签）。
    使用前需 <c:set var="p" value="..."/>，或外层已有变量 p。
--%>
<c:forEach var="tg" items="${p.tags}" varStatus="ts">
    <span class="tag tag-mini" style="color:${fn:escapeXml(tg.color)};"
          title="${ts.first ? '主标签' : '附加标签'}">${fn:escapeXml(tg.name)}</span>
</c:forEach>
