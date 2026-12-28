# AI 辅助开发日志（AI_LOG）

- **课程**：Java Web 技术整合应用与项目实践（课程设计）
- **项目名称**：自然音乐歌单推荐与收藏系统（ProjectSong / 自然之音）
- **仓库规范名**：`javaee-cd-2026-24110741079-jiangshunyou`
- **学生**：蒋顺友　**学号**：24110741079　**班级**：24 软工 2 班
- **技术环境**：JDK 21 / Apache Tomcat 11 / Jakarta EE 10（Servlet 6.0、JSP 3.1、JSTL 3.0）/ MySQL 9.7 / Maven 3.9.15
- **AI 工具**：WorkBuddy（对话式编码与设计辅助）

> 说明：本日志如实记录项目开发过程中使用 AI 辅助的环节、产出与人工复核情况。
> 项目的需求定义、架构取舍、业务代码编写与最终验收均由学生本人主导完成，
> AI 仅作为辅助工具用于方案讨论、问题排查、代码审阅与文档整理。

---

## 1. 使用原则

1. **学生主导**：需求、数据库设计、Servlet/DAO 实现与页面交互由学生自主完成；AI 不替代核心设计与编码决策。
2. **可追溯**：每次重要 AI 交互均记录目标、产出与人工复核结论，便于课程验收追溯。
3. **人工复核**：AI 给出的代码、SQL 与文档均需经学生阅读、运行验证后再采纳，不直接照搬。
4. **合规边界**：不将未经核实的外部内容直接提交，密码等敏感信息以本地开发配置为准。

---

## 2. 辅助记录

| 序号 | 阶段 | 辅助目标 | AI 产出 | 人工复核与调整 |
| --- | --- | --- | --- | --- |
| 1 | 环境搭建 | 解决 Jakarta EE / Tomcat 11 依赖兼容 | 明确使用 Servlet 6.0、JSP 3.1.1、JSTL 3.0（api + glassfish impl）组合，并指出 impl 将 api 声明为 provided，需单独引入 `jakarta.servlet.jsp.jstl-api` 以避免运行时 `ClassNotFoundException` | 按建议调整 `pom.xml`，部署到 Tomcat 11 验证 JSTL 标签正常解析 |
| 2 | 数据库设计 | 设计表结构与初始数据 | 给出用户表、标签表、歌单表、收藏表的字段、主外键与唯一索引 `uk_user_playlist` 方案，以及 8 种自然音标签与 8 张初始歌单 | 核对字段与 `entity` 类一一对应，执行 `sql/song_db.sql` 建库并导入 |
| 3 | 分层实现 | 梳理 MVC 分层与 DAO 复用 | 建议抽取 `PlaylistDao.BASE_SELECT` 公共查询与 `Binder` 回调减少重复 try-catch，统一由 `DBUtil` 管理连接与关闭 | 采纳重构；逐方法检查 PreparedStatement 参数绑定与资源释放 |
| 4 | 页面与交互 | 统一编码、导航与提示 | 建议在 `web.xml` 配置 `request/response-character-encoding` 与 JSP `page-encoding`，并用 `header.jsp` 抽取公共导航、`flash` 一次性提示 | 应用到全部 JSP，验证中文无乱码、登录态与提示显示正确 |
| 5 | 问题排查 | 登录/注册后页面空白、字段缺失等异常 | 定位转发与重定向路径、session 属性读取与数据库字段不一致等问题并给出修复思路 | 学生逐项修改源码并在 Tomcat 上回归测试，确认原有功能未被破坏 |
| 6 | 规范整改 | 仓库命名与必备文档齐备 | 依据 `javaee-cd-年份-学号-姓名拼音` 规范给出仓库名 `javaee-cd-2026-24110741079-jiangshunyou`；补齐 `AI_LOG.md`、`需求文档.md`、`架构与数据库文档.md` | 核对仓库名、学号与姓名拼音无误，审阅三份文档内容与源码一致后提交 |

---

## 3. 人工复核要点

- **依赖版本**：`pom.xml` 中 Servlet/JSP/JSTL 版本与 Tomcat 11 匹配，JSTL api 与 impl 同时存在。
- **SQL 安全**：DAO 全部使用 `PreparedStatement` 占位符传参，避免 SQL 注入；收藏表用联合唯一索引防止重复收藏。
- **会话管理**：登录成功写入 `session.loginUser`，退出调用 `invalidate()`；未登录访问收藏/新增等受保护操作会引导至登录页。
- **页面输出**：JSP 展示用户可控文本时使用 `fn:escapeXml` 转义，降低 XSS 风险。
- **功能保全**：每次调整后回归验证注册、登录、歌单浏览/搜索/详情/新增、标签筛选、收藏/取消收藏等既有功能。

---

## 4. 自查清单

- [x] 仓库名符合 `javaee-cd-2026-24110741079-jiangshunyou`
- [x] 已提供 `AI_LOG.md`（本文件）
- [x] 已提供 `需求文档.md`
- [x] 已提供 `架构与数据库文档.md`
- [x] `sql/song_db.sql` 可完整建库并含初始数据
- [x] Maven 可编译打包为 `ProjectSong.war` 并部署至 Tomcat 11
