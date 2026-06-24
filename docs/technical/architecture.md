# 技术方案文档

## 1. 设计目标

- 在 2C2G 阿里云服务器上稳定运行。
- P0/P1 先交付博客核心闭环，减少基础设施数量。
- 数据、权限、正文存储、渲染和发布流程边界清晰。
- 为 P4 主题和插件预留扩展点，但不在首版实现复杂运行时。
- 长期规模按博客总数不超过 1,000,000、用户数不超过 10,000 设计，避免提前引入重型分布式组件。

## 2. 技术选型

| 层次 | 推荐方案 | 理由 |
| --- | --- | --- |
| 语言 | Java 21 | Spring 生态成熟，适合单体服务和长期维护 |
| 后端框架 | Spring Boot 3.5.x | Spring Boot 官方仍维护 3.5.x 稳定线；相比 4.x 更利于兼容现有库 |
| Web | Spring MVC + Thymeleaf | 单进程部署，减少 2C2G 环境下 Node SSR 资源开销 |
| 安全 | Spring Security | 登录、角色、会话、CSRF、密码哈希能力完整 |
| 数据库 | MySQL 8 | 符合既定基础设施，支持事务、索引和 FULLTEXT |
| DB 迁移 | Flyway | 版本化 DDL，便于部署和回滚 |
| ORM/SQL | MyBatis 或 jOOQ 二选一 | SQL 可控；首版建议 MyBatis，学习和调试成本低 |
| 对象存储 | 阿里云 OSS SDK | 保存正文、附件、封面、主题资源 |
| CLI | Java Picocli 或独立 Go CLI | 首版建议 Picocli，共享 DTO 和认证逻辑 |
| AI | 阿里云百炼 API | 仅在确认 AI 场景后接入 |

官方依据：

- Spring Boot 支持独立、生产级应用，并内置安全、指标、健康检查、外部化配置等能力；官方文档当前列出 3.5.x、4.0.x、4.1.x 稳定线。
- MySQL 8.4 文档提供 FULLTEXT 搜索能力，可作为 P3 低成本搜索方案。
- Next.js 适合 React SSR/SSG，但会引入 Node 运行时和前后端分离复杂度；本项目在 2C2G 单机上首选 Spring 单体。
- 在 1,000,000 篇博客、10,000 用户以内，单体应用配合 MySQL 合理索引、分页、批处理任务和 OSS 对象存储可以覆盖首版和中期需求。

## 3. 架构总览

```text
Browser / CLI
    |
    | HTTP / REST
    v
Spring Boot Monolith
    |
    +-- Web MVC: 前台页面、后台页面
    +-- REST API: CLI 和后台异步操作
    +-- Security: 登录、角色、权限、CSRF
    +-- Blog Domain: 文章、版本、标签、发布、权限
    +-- Render Service: Markdown -> sanitized HTML
    +-- Storage Service: OSS 对象读写
    +-- Theme Service: 主题解析和模板选择，P4 扩展
    +-- Plugin Hooks: 事件与扩展点，P4 扩展
    |
    +-- MySQL 8: 元数据、权限、索引、搜索文本、用户、审计
    +-- Aliyun OSS: 正文、附件、封面、渲染快照、主题资源
```

## 4. 模块划分

建议首版包结构：

```text
com.amayfly.blog
  config
  security
  user
  post
  tag
  storage
  render
  theme
  plugin
  cli
  common
```

模块职责：

- `user`：账号、角色、资料、密码。
- `post`：文章元数据、版本、发布流、权限。
- `tag`：标签维护和文章标签关系。
- `storage`：OSS key 生成、上传、下载、删除标记。
- `render`：Markdown 渲染、HTML 清洗、摘要抽取、搜索文本抽取。
- `theme`：主题清单、模板解析、静态资源路径；P4 再完善。
- `plugin`：事件定义和 Hook 接口；P4 再实现插件加载。
- `cli`：CLI 命令或客户端 SDK；P2 再启用。

## 5. 数据模型草案

核心表：

- `users`
- `roles`
- `user_roles`
- `posts`
- `post_revisions`
- `tags`
- `post_tags`
- `assets`
- `site_settings`
- `access_tokens`
- `post_access_grants`
- `audit_logs`

`posts` 关键字段：

- `id`
- `author_id`
- `title`
- `slug`
- `summary`
- `cover_asset_id`
- `status`
- `visibility`
- `password_hash`
- `unlisted_token_hash`
- `current_revision_id`
- `published_at`
- `updated_at`
- `deleted_at`
- `search_text`

`post_access_grants` 关键字段：

- `id`
- `post_id`
- `user_id`
- `grant_type`
- `created_by`
- `created_at`

`post_revisions` 关键字段：

- `id`
- `post_id`
- `version`
- `source_format`
- `source_object_key`
- `rendered_object_key`
- `content_hash`
- `created_by`
- `created_at`

## 6. 存储策略

OSS key 建议：

```text
posts/{postId}/revisions/{version}/source.md
posts/{postId}/revisions/{version}/rendered.html
posts/{postId}/assets/{assetId}/{filename}
themes/{themeId}/{version}/...
```

原则：

- OSS 保存正文和资源的 canonical file，包括 Markdown 原文和渲染 HTML 快照。
- MySQL 严禁保存 Markdown 正文，只保存对象 key、hash、状态、搜索文本和索引字段。
- `search_text` 是发布时从 Markdown 抽取的纯文本索引材料，不作为正文源使用。
- 发布时生成不可变 revision；更新时创建新 revision。
- 删除文章先软删除 MySQL 元数据，OSS 清理通过后台任务或运维命令处理。

## 7. 权限设计

权限等级：

| 业务含义 | 建议枚举 | 列表 | 详情 |
| --- | --- | --- | --- |
| 任何人可访问 | PUBLIC | 公开列表可见 | 所有人可读 |
| 有链接可访问 | UNLISTED | 不可见 | 持有链接 token 可读 |
| 有链接指定用户可访问 | UNLISTED_ASSIGNED | 不可见 | 持有链接 token 且命中授权用户可读 |
| 输入密码可访问 | PASSWORD | 不可见 | 密码正确可读 |
| 指定用户可访问 | ASSIGNED | 授权用户可见 | 命中授权用户可读 |
| 仅自己可访问 | PRIVATE | 作者/管理员可见 | 作者/管理员可读 |

权限判断统一由服务端 `PostAccessService` 处理：

```text
canList(post, principal)
canRead(post, principal, accessCredential)
canEdit(post, principal)
canPublish(post, principal)
canDelete(post, principal)
```

列表查询和详情查询分开：

- 列表查询只返回可列表展示的文章。
- 详情查询先定位文章，再执行访问权限判断。
- UNLISTED、UNLISTED_ASSIGNED 和 PASSWORD 不进入公开列表和公开搜索。
- ASSIGNED 可进入授权用户自己的后台列表和搜索，不进入公开列表和公开搜索。

## 8. 渲染与安全

发布流程：

1. 保存 Markdown 到 OSS。
2. 抽取标题、摘要、纯文本搜索内容。
3. 渲染 Markdown 为 HTML。
4. 使用 HTML 白名单清洗。
5. 保存渲染结果到 OSS。
6. 更新 `posts.current_revision_id` 和发布状态。

安全要求：

- 禁止未清洗 HTML 直接输出。
- 后台表单启用 CSRF。
- OSS 私有 bucket 优先，通过应用代理访问正文；公开图片资源可按需使用签名 URL 或公开读策略。

## 9. 主题扩展预留

P4 之前只保留边界：

- 主题包目录包含 `theme.json`、模板、静态资源。
- 模板变量由 `ThemeModel` 提供，不允许主题直接访问数据库。
- 默认主题内置在应用中。
- 自定义主题可从 OSS 或本地目录加载，需管理员启用。

## 10. 插件扩展预留

P4 之前只定义事件，不实现第三方代码加载：

- `PostDraftCreated`
- `PostPublished`
- `PostUnpublished`
- `PostDeleted`
- `UserCreated`
- `AssetUploaded`

首版插件接口可以由应用内部 Bean 实现。未来若支持第三方插件，需要单独确认沙箱、安全、版本兼容和管理 UI。

## 11. 部署方案

首版部署：

```text
Nginx -> Spring Boot jar -> MySQL 8
                       -> Aliyun OSS
```

建议：

- JVM 最大堆控制在 768MB 到 1GB。
- Nginx 负责 HTTPS、静态缓存和反向代理。
- 应用配置通过环境变量或外部配置文件注入。
- MySQL 与应用可同机部署，但需要保留备份脚本和慢查询日志。

## 12. 待确认技术决策

| 决策 | 推荐 | 需确认原因 |
| --- | --- | --- |
| SQL 框架 | MyBatis | 决定 DAO 写法和测试方式 |
| CLI 实现 | Picocli + REST API | 决定是否和服务端共用代码 |

## 13. 已确认技术约束

- 正文使用 Markdown，但 Markdown 原文必须保存在 OSS，不能保存到 MySQL。
- 首版可以不使用前后端分离。
- 搜索首版可以使用 MySQL FULLTEXT。
- 主题和插件首版只做架构预留。
- 长期规模上限为 1,000,000 篇博客和 10,000 用户，开发时可优先选择轻量实现。

## 14. 参考资料

- Spring Boot Reference Documentation: https://docs.spring.io/spring-boot/index.html
- MySQL 8.4 Full-Text Search Functions: https://dev.mysql.com/doc/refman/8.4/en/fulltext-search.html
- Next.js Documentation: https://nextjs.org/docs
