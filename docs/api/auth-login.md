# 接口：用户登录

## 接口名

用户登录

## 接口说明

通过 Spring Security 表单登录完成认证。

## 使用场景

用户访问后台前，在登录页输入用户名和密码。

## 请求

```http
POST /login
Content-Type: application/x-www-form-urlencoded
```

参数：

| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| username | string | 是 | 用户名 |
| password | string | 是 | 密码 |

示例：

```text
username=admin&password=admin-password
```

## 响应

登录成功：

```http
302 Location: /admin
```

登录失败：

```http
302 Location: /login?error
```

## 约定与限制

- 登录使用 Cookie Session。
- 登录表单启用 CSRF。
- 禁用用户不能登录。
