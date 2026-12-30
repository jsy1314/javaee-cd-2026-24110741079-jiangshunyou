# javaee-cd-2026-24110741079-jiangshunyou

自然音乐歌单推荐与收藏系统（ProjectSong / 自然之音）——Java Web 课程设计。

- 学生：蒋顺友（学号 24110741079，24 软工 2 班）
- 技术栈：JDK 21 / Tomcat 11 / Jakarta EE 10（Servlet 6.0、JSP、JSTL 3.0）/ MySQL 9.x / Maven
- 架构：MVC 分层（entity · dao · servlet · util · JSP）

## 文档

- [需求文档](需求文档.md)
- [架构与数据库文档](架构与数据库文档.md)
- [AI_LOG](AI_LOG.md)
- 建库脚本：`sql/song_db.sql`

## 运行

1. 执行 `sql/song_db.sql` 建库并导入初始数据；
2. 按 `src/main/java/com/demo/util/DBUtil.java` 配置数据库连接；
3. `mvn clean package` 生成 `ProjectSong.war`，部署到 Tomcat 11；
4. 访问 `http://localhost:8080/ProjectSong/`，默认账号 `admin / 123456`。

## 界面演示（中期演示材料）

以下为核心功能真实运行截图（JDK 21 / Tomcat 11 / MySQL 9.7）：

| 功能 | 截图 |
| --- | --- |
| 用户登录页 | ![登录页](docs/screenshots/01_login.png) |
| 全部歌单列表页（含搜索、标签、收藏数） | ![歌单列表页](docs/screenshots/02_playlist_list.png) |
| 我的收藏管理页（收藏 / 取消收藏） | ![我的收藏页](docs/screenshots/03_my_collection.png) |
