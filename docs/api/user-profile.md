# 接口：当前用户资料

## 接口名

当前用户资料查看与更新

## 接口说明

登录用户查看和更新自己的基础资料。

## 使用场景

用户进入后台资料页，修改昵称、邮箱、头像链接和简介。

## 查看请求

```http
GET /api/v1/users/me
```

## 查看响应

```json
{
  "code": "OK",
  "message": "success",
  "data": {
    "id": 1,
    "username": "admin",
    "email": "admin@example.com",
    "displayName": "Admin",
    "avatarUrl": "",
    "bio": "",
    "roles": ["ADMIN"]
  }
}
```

## 更新请求

```http
PATCH /api/v1/users/me
Content-Type: application/json
```

```json
{
  "email": "admin@example.com",
  "displayName": "Admin",
  "avatarUrl": "https://example.com/avatar.png",
  "bio": "Blog owner"
}
```

## 更新响应

```json
{
  "code": "OK",
  "message": "success",
  "data": {
    "id": 1,
    "username": "admin",
    "email": "admin@example.com",
    "displayName": "Admin",
    "avatarUrl": "https://example.com/avatar.png",
    "bio": "Blog owner",
    "roles": ["ADMIN"]
  }
}
```

## 约定与限制

- 必须登录。
- 用户名不可通过该接口修改。
- 邮箱需要唯一。
- Web 表单更新路径为 `POST /admin/profile`。
