# amayfly-auto

`amayfly-auto` 是一个设计中的个人博客系统，目标是在阿里云 2C2G 服务器上运行，使用 MySQL 8 保存结构化数据，使用阿里云 OSS 保存博客正文和资源文件。

当前阶段：设计优先。业务代码、DDL、接口实现需要在关键技术方案确认后再开始。

## 文档入口

- [产品需求](docs/product/requirements.md)
- [功能说明](docs/product/feature-spec.md)
- [技术方案](docs/technical/architecture.md)
- [接口文档草案](docs/api/rest-api.md)
- [实施计划](docs/roadmap/implementation-plan.md)
- [技术选型 ADR](docs/decisions/adr-0001-tech-selection.md)
- [协作规范](AGENTS.md)
- 开发工作流 Skill：`~/.codex/skills/amayfly-development-workflow`，用于在 Codex `/skills` 列表中搜索和调用；该 skill 只应用于本项目。

## 当前推荐方案摘要

- 后端与页面渲染：Java 21 + Spring Boot 3.5.x + Spring MVC + Thymeleaf。
- 数据库：MySQL 8，优先使用普通索引和可解释 SQL；P3 搜索先用 MySQL FULLTEXT，后续可替换为独立搜索服务。
- 存储：OSS 保存 Markdown 正文、渲染快照、附件、封面图、静态资源；MySQL 不保存正文，只保存元数据、权限、对象 key、索引字段和搜索文本。
- 前端交互：服务端渲染为主，管理后台使用轻量 JS 增强；避免 2C2G 单机上引入独立 Node SSR 服务。
- 扩展：预留主题包、插件扩展点、事件总线和 Hook 接口，但 P0/P1 不实现第三方插件运行时。

## 已确认约束

1. 博客正文首版使用 Markdown，但 Markdown 原文必须存储在 OSS，不存储在 MySQL。
2. 首版可以不使用前后端分离。
3. 首版搜索可以使用 MySQL FULLTEXT 或等价的 MySQL 轻量方案。
4. P4 主题和插件首版只做架构预留，不实现完整第三方运行时。
5. 长期规模上限：博客总数小于等于 1,000,000，用户数小于等于 10,000，可优先使用轻量实现。

## 权限等级

- 任何人可访问。
- 有链接可访问：不支持搜索和列表。
- 有链接指定用户可访问：不支持搜索和列表，且需要登录为授权用户。
- 输入密码可访问：不支持搜索和列表。
- 指定用户可访问：仅授权用户可访问。
- 仅自己可访问：仅作者和管理员可访问。

## 本地运行

```bash
mvn test
mvn package -DskipTests
./start.sh start
./start.sh status
./start.sh stop
```

默认 `local` profile 使用本地 H2 文件数据库，便于开发验证。首次启动如果没有管理员，会创建默认管理员：

- 用户名：`admin`
- 密码：`admin123456`

生产环境需要使用 `prod` profile，并通过环境变量显式提供 MySQL 和管理员初始化配置。
