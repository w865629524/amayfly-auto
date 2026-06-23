# 迭代 1 技术方案：用户模块与基础页面

## 1. 背景

本迭代交付用户登录、用户资料更新、管理员创建用户，以及首页、管理后台首页、博客详情页的基础界面。当前仓库只有设计文档，需要先建立可运行的 Spring Boot 单体应用骨架。

## 2. 交付边界

包含：

- Spring Boot 工程骨架。
- Flyway 数据库迁移。
- MyBatis 数据访问。
- Spring Security 登录、退出、角色权限。
- 首次启动管理员初始化。
- 当前用户资料查看与更新。
- 管理员创建用户。
- 首页、管理后台首页、博客详情基础页面。
- `start.sh` 支持 `start`、`restart`、`stop`、`status`。

不包含：

- 博客发布、草稿、OSS 正文存储。
- 标签、搜索、文章权限。
- CLI。
- 主题和插件运行时。

## 3. 用户故事

- 作为访客，我可以打开首页和博客详情页，看到基础页面结构。
- 作为用户，我可以登录后台并更新自己的昵称、简介、头像链接和邮箱。
- 作为管理员，我可以在后台创建新用户，并赋予普通用户或管理员角色。

## 4. 技术方案

```mermaid
flowchart TD
    A[启动应用] --> B[Flyway迁移数据库]
    B --> C{是否存在管理员}
    C -- 否 --> D[读取 amayfly.admin 配置创建管理员]
    C -- 是 --> E[跳过初始化]
    D --> F[提供登录页]
    E --> F
    F --> G[用户登录]
    G --> H[进入管理后台]
    H --> I[更新当前用户资料]
    H --> J{是否管理员}
    J -- 是 --> K[创建用户]
    J -- 否 --> L[拒绝管理员功能]
```

## 5. 管理员初始化

首次启动时，如果系统中没有 `ADMIN` 角色用户，则根据配置创建管理员：

- `amayfly.admin.username`
- `amayfly.admin.email`
- `amayfly.admin.password`

本地开发环境提供默认值，便于启动验证。生产环境必须通过环境变量覆盖密码。

## 6. 数据模型

本迭代落地用户相关最小表：

- `users`
- `roles`
- `user_roles`

说明：

- 密码只保存 BCrypt hash。
- `users.enabled` 控制是否允许登录。
- 角色首版包含 `ADMIN` 和 `USER`。

## 7. 页面路由

| 路径 | 说明 | 权限 |
| --- | --- | --- |
| `/` | 首页 | 匿名 |
| `/posts/{slug}` | 博客详情占位页 | 匿名 |
| `/login` | 登录页 | 匿名 |
| `/admin` | 管理后台首页 | 登录用户 |
| `/admin/profile` | 当前用户资料页 | 登录用户 |
| `/admin/users/new` | 创建用户页 | 管理员 |

## 8. 新增依赖

- `spring-boot-starter-web`
- `spring-boot-starter-thymeleaf`
- `spring-boot-starter-security`
- `spring-boot-starter-validation`
- `mybatis-spring-boot-starter`
- `flyway-core`
- `flyway-mysql`
- `mysql-connector-j`
- `h2`，仅测试使用

## 9. 对现有功能影响

当前无业务代码，不涉及历史数据迁移和历史功能兼容。

## 10. 验收方式

- `mvn test` 通过。
- `./start.sh status` 能报告服务状态。
- 本地启动后可访问首页、登录页、后台页。
- 管理员可创建用户。
- 登录用户可更新自己的资料。
