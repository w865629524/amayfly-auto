# Iteration 1 Screenshot Debug CR

## Scope

- 新增 `docs/screenshots/` 用于保存页面调试截图。
- 覆盖首页、登录页、博客内容页、管理后台首页、个人资料页、创建用户页，并补充移动端首页截图。
- 新增 `tools/capture-screenshots.mjs`，用于通过本机 Chrome DevTools 复现截图采集流程，不新增项目依赖。
- 修复截图调试发现的 favicon 404、表单 CSRF hidden 字段重复、移动端顶部栏换行不自然问题。

## Findings

- High：无。
- Medium：无。
- Low：favicon 缺失导致浏览器请求 `/favicon.ico` 返回 404，已新增 `/favicon.svg` 并在模板中引用。
- Low：登录/退出表单手写 CSRF 字段与 Spring Security 自动注入重复，已移除手写字段。
- Low：移动端顶部栏原先上下分行，视觉不够紧凑，已调整为横向换行。

## Validation

- `mvn test`：通过，5 tests, 0 failures, 0 errors。
- `mvn package -DskipTests`：通过。
- 本地截图复测：7 张截图已保存到 `docs/screenshots/`。
- 页面日志复测：无页面级 warn/error。

## Residual Risk

- 当前截图验证基于本机 Chrome headless 和本地 H2 数据；未覆盖 Safari、Firefox、真实 MySQL/OSS 环境。
