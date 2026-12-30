# 自然之音 · 自然音乐歌单推荐与收藏系统

JavaEE 课程设计：基于 JSP + Servlet + DAO（MVC 分层）的自然音乐歌单系统。
功能：用户注册/登录、歌单管理、标签筛选、收藏管理、在线音乐播放。

## 技术栈
Jakarta EE 10（jakarta.*，Servlet 6.0 / JSP 3.1 / JSTL 3.0）/ Apache Tomcat 11 / JDK 21 / Maven 3.9+ / MySQL 9.7 / JSP + JSTL + JDBC

## 本地启动
mysql -uroot -p < sql/song_db.sql
mvn clean package -DskipTests
将 target/ProjectSong.war 放入 Tomcat 11 的 webapps，启动后访问 http://localhost:8080/ProjectSong/

## 部署
见 DEPLOY.md。

## 配对部署验证
（请填写：本项目已由 XXX 在 XXX 环境中独立部署成功，证据见其仓库 commit / 截图。）
