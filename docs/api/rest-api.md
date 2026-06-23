# 接口文档草案

## 1. 通用约定

Base URL:

```text
/api/v1
```

响应格式：

```json
{
  "code": "OK",
  "message": "success",
  "data": {}
}
```

分页格式：

```json
{
  "items": [],
  "page": 1,
  "pageSize": 20,
  "total": 0
}
```

认证：

- Web 后台使用 Cookie Session。
- CLI 使用 Bearer Token。
- 写操作需要权限校验；Web 表单同时启用 CSRF。

## 2. 认证接口

| 方法 | 路径 | 说明 | 权限 |
| --- | --- | --- | --- |
| POST | `/auth/login` | 登录 | 匿名 |
| POST | `/auth/logout` | 退出 | 登录用户 |
| POST | `/auth/tokens` | 创建 CLI Token | 登录用户 |
| DELETE | `/auth/tokens/{id}` | 撤销 CLI Token | 登录用户 |

迭代 1 已实现表单登录，详见 [用户登录](auth-login.md)。

## 3. 用户接口

| 方法 | 路径 | 说明 | 权限 |
| --- | --- | --- | --- |
| GET | `/users/me` | 获取当前用户资料 | 登录用户 |
| PATCH | `/users/me` | 更新当前用户资料 | 登录用户 |
| PATCH | `/users/me/password` | 修改密码 | 登录用户 |
| POST | `/admin/users` | 创建用户 | 管理员 |
| GET | `/admin/users` | 用户列表 | 管理员 |
| PATCH | `/admin/users/{id}` | 更新用户状态或角色 | 管理员 |

迭代 1 已实现：

- [当前用户资料](user-profile.md)
- [管理员创建用户](admin-create-user.md)

创建用户请求：

```json
{
  "username": "writer",
  "email": "writer@example.com",
  "displayName": "Writer",
  "password": "plain-password",
  "roles": ["AUTHOR"]
}
```

## 4. 文章接口

| 方法 | 路径 | 说明 | 权限 |
| --- | --- | --- | --- |
| GET | `/posts` | 公开文章列表 | 匿名 |
| GET | `/posts/{slug}` | 文章详情 | 依文章权限 |
| GET | `/admin/posts` | 后台文章列表 | 登录用户 |
| POST | `/admin/posts` | 创建草稿 | 登录用户 |
| GET | `/admin/posts/{id}` | 后台文章详情 | 作者或管理员 |
| PATCH | `/admin/posts/{id}` | 更新文章元数据 | 作者或管理员 |
| PUT | `/admin/posts/{id}/content` | 保存正文 | 作者或管理员 |
| POST | `/admin/posts/{id}/publish` | 发布文章 | 作者或管理员 |
| POST | `/admin/posts/{id}/unpublish` | 取消发布 | 作者或管理员 |
| DELETE | `/admin/posts/{id}` | 删除文章 | 作者或管理员 |

创建草稿请求：

```json
{
  "title": "新的文章",
  "slug": "new-post",
  "summary": "",
  "visibility": "PUBLIC",
  "tagIds": []
}
```

保存正文请求：

```json
{
  "sourceFormat": "MARKDOWN",
  "content": "# Title\n\nContent"
}
```

说明：服务端接收 `content` 后必须写入 OSS，并在 MySQL 中只保存对象 key、hash 和索引字段，不保存 Markdown 正文。

发布请求：

```json
{
  "publishAt": null
}
```

## 5. 标签接口

| 方法 | 路径 | 说明 | 权限 |
| --- | --- | --- | --- |
| GET | `/tags` | 公开标签列表 | 匿名 |
| GET | `/admin/tags` | 后台标签列表 | 登录用户 |
| POST | `/admin/tags` | 创建标签 | 登录用户 |
| PATCH | `/admin/tags/{id}` | 更新标签 | 登录用户 |
| DELETE | `/admin/tags/{id}` | 删除未使用标签 | 登录用户 |

## 6. 资源接口

| 方法 | 路径 | 说明 | 权限 |
| --- | --- | --- | --- |
| POST | `/admin/assets` | 上传资源到 OSS | 登录用户 |
| GET | `/assets/{id}` | 访问资源 | 依资源归属和文章权限 |
| DELETE | `/admin/assets/{id}` | 删除未引用资源 | 上传者或管理员 |

## 7. 搜索接口

P3 实现：

| 方法 | 路径 | 说明 | 权限 |
| --- | --- | --- | --- |
| GET | `/search` | 公开搜索 | 匿名 |
| GET | `/admin/search/posts` | 后台文章搜索 | 登录用户 |

公开搜索参数：

```text
q=
tag=
author=
publishedFrom=
publishedTo=
sort=publishedAt|updatedAt|title
order=desc|asc
page=1
pageSize=20
```

公开搜索只返回 `PUBLIC` 文章。后台搜索可以按当前用户权限返回 `ASSIGNED`、`PRIVATE` 等非公开文章，但不能绕过 `post_access_grants`。

## 8. 文章授权接口

| 方法 | 路径 | 说明 | 权限 |
| --- | --- | --- | --- |
| GET | `/admin/posts/{id}/grants` | 查看文章授权用户 | 作者或管理员 |
| PUT | `/admin/posts/{id}/grants` | 替换文章授权用户 | 作者或管理员 |

替换授权用户请求：

```json
{
  "userIds": [1001, 1002]
}
```

## 9. 站点设置接口

| 方法 | 路径 | 说明 | 权限 |
| --- | --- | --- | --- |
| GET | `/site/profile` | 获取站点公开资料 | 匿名 |
| PATCH | `/admin/site/profile` | 更新博主介绍和站点资料 | 管理员 |

## 10. 状态码

| code | HTTP | 说明 |
| --- | --- | --- |
| OK | 200 | 成功 |
| CREATED | 201 | 创建成功 |
| BAD_REQUEST | 400 | 参数错误 |
| UNAUTHORIZED | 401 | 未登录 |
| FORBIDDEN | 403 | 无权限 |
| NOT_FOUND | 404 | 资源不存在 |
| CONFLICT | 409 | slug、用户名、邮箱等冲突 |
| VALIDATION_FAILED | 422 | 业务校验失败 |
| INTERNAL_ERROR | 500 | 服务端错误 |
