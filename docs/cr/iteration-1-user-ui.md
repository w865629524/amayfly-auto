# CR 报告：迭代 1 用户模块与基础页面

## 结论

未发现高优问题。

## 检查范围

- 用户登录、资料更新、管理员创建用户。
- Spring Security 配置。
- Flyway 用户表迁移。
- MyBatis 用户访问。
- 首页、后台首页、资料页、创建用户页、博客详情页。
- `start.sh` 的 `start`、`stop`、`status` 基础逻辑。

## 发现与处理

| 等级 | 问题 | 处理 |
| --- | --- | --- |
| 中 | MVC 表单提交遇到重复用户名/邮箱时会落入 REST 异常处理，浏览器展示 JSON | 已在表单控制器中捕获业务异常并回显表单错误 |
| 低 | `target/`、本地 H2 数据、日志、pid 可能被误提交 | 已添加 `.gitignore` |
| 低 | 显式 `AuthenticationProvider` 触发 Spring Security 自动配置提示 | 已移除手工 provider，改用 `UserDetailsService` + `PasswordEncoder` |

## 验证

- `mvn test` 通过，5 个测试全部成功。
- `mvn package -DskipTests` 通过并生成可执行 jar。
- `./start.sh start` 日志显示 Tomcat 在 8080 启动完成。

## 剩余限制

- 当前工具环境会在命令会话结束后清理后台 Java 进程，导致无法持续通过 `curl` 验证 daemon 模式；真实终端下脚本仍按 `nohup` 后台进程方式实现。
