# 接口：管理员创建用户

## 接口名

管理员创建用户

## 接口说明

管理员在后台创建新用户，并设置初始密码和角色。

## 使用场景

站点管理员邀请作者或创建新的管理员账号。

## 请求

```http
POST /api/v1/admin/users
Content-Type: application/json
```

```json
{
  "username": "writer",
  "email": "writer@example.com",
  "displayName": "Writer",
  "password": "ChangeMe123!",
  "roles": ["USER"]
}
```

## 响应

```json
{
  "code": "OK",
  "message": "success",
  "data": {
    "id": 2,
    "username": "writer",
    "email": "writer@example.com",
    "displayName": "Writer",
    "avatarUrl": "",
    "bio": "",
    "roles": ["USER"]
  }
}
```

## 约定与限制

- 仅管理员可调用。
- 用户名和邮箱必须唯一。
- 密码不会明文返回。
- Web 表单创建路径为 `POST /admin/users`。
