<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="page" value="my"/>
<c:set var="title" value="我的歌单"/>
<%@ include file="/WEB-INF/inc/header.jsp" %>

<main class="wrap">
    <div class="page-head">
        <div>
            <div class="eyebrow">My Playlists</div>
            <h1>我的歌单</h1>
            <p>
                <c:choose>
                    <c:when test="${not empty sessionScope.loginUser}">
                        ${fn:escapeXml(sessionScope.loginUser.nickname)} 创建了
                        ${empty myList ? 0 : fn:length(myList)} 张歌单
                    </c:when>
                    <c:otherwise>登录后可管理自己创建的歌单</c:otherwise>
                </c:choose>
            </p>
        </div>
        <a href="${pageContext.request.contextPath}/playlist?action=add" class="btn btn-sm">新建歌单</a>
    </div>

    <c:choose>
        <c:when test="${empty sessionScope.loginUser}">
            <div class="empty">
                <svg width="56" height="56" viewBox="0 0 24 24" fill="none" stroke="#9aa89a" stroke-width="1.3">
                    <circle cx="12" cy="12" r="9"/><path d="M9 15V9.5l6-1.5V14"/>
                    <circle cx="7.6" cy="15" r="1.6"/><circle cx="13.6" cy="14" r="1.6"/>
                </svg>
                <p>登录后才能查看和管理自己的歌单</p>
                <a href="${pageContext.request.contextPath}/login.jsp" class="btn">去登录</a>
            </div>
        </c:when>
        <c:when test="${empty myList}">
            <div class="empty">
                <p>还没有创建过歌单，去创建第一张吧</p>
                <a href="${pageContext.request.contextPath}/playlist?action=add" class="btn">新建歌单</a>
            </div>
        </c:when>
        <c:otherwise>
            <div class="grid">
                <c:forEach var="p" items="${myList}">
                    <div class="card" style="cursor:default;">
                        <a class="card-cover" style="display:block;"
                           href="${pageContext.request.contextPath}/playlist?action=detail&id=${p.id}">
                            <c:set var="coverKey" value="${p.cover}"/>
                            <%@ include file="/WEB-INF/inc/cover.jsp" %>
                        </a>
                        <div class="card-body">
                            <a class="card-title"
                               href="${pageContext.request.contextPath}/playlist?action=detail&id=${p.id}">
                                ${fn:escapeXml(p.title)}
                            </a>
                            <div class="card-desc">${fn:escapeXml(p.description)}</div>
                            <div class="card-foot">
                                <div class="tags-inline">
                                    <c:set var="p" value="${p}"/>
                                    <%@ include file="/WEB-INF/inc/tags.jsp" %>
                                </div>
                                <span>♡ ${p.collectCount}</span>
                            </div>
                            <div class="card-actions" style="margin-top:10px;">
                                <a href="${pageContext.request.contextPath}/playlist?action=edit&id=${p.id}"
                                   class="btn btn-ghost btn-sm">编辑</a>
                                <form action="${pageContext.request.contextPath}/playlist" method="post"
                                      onsubmit="return confirm('确定删除歌单「${fn:escapeXml(p.title)}」吗？此操作不可撤销。');">
                                    <input type="hidden" name="action" value="delete">
                                    <input type="hidden" name="id" value="${p.id}">
                                    <input type="hidden" name="csrfToken" value="${csrfToken}">
                                    <button type="submit" class="btn btn-danger btn-sm">删除</button>
                                </form>
                            </div>
                        </div>
                    </div>
                </c:forEach>
            </div>
        </c:otherwise>
    </c:choose>
</main>

<footer class="footer">
    <span>自然之音 · JavaEE 课程设计</span>
    <span>JDK 21 / Tomcat 11 / MySQL 9</span>
</footer>
</body>
</html>
