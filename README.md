<div align="center">

# Hx · 图片社区后端

为图片与视频作品、账号资料、好友私信和社交互动提供服务端接口。

![Java 17](https://img.shields.io/badge/Java%2017-e76f00?style=flat-square) ![Spring Boot 4.1](https://img.shields.io/badge/Spring%20Boot%204.1-6db33f?style=flat-square) ![MyBatis](https://img.shields.io/badge/MyBatis-c02a2a?style=flat-square) ![MySQL](https://img.shields.io/badge/MySQL-4479a1?style=flat-square)

</div>

---

<p align="center"><a href="https://wek486.github.io/Hx/#/find"><b>在线访问</b></a> · <a href="https://github.com/wek486/Hx">配套前端</a> · <a href="./ACCOUNT-FEATURES.md">账号接口说明</a> · <a href="./SOCIAL-BACKEND.md">社交接口说明</a></p>

## 配套界面

以下保留原 README 的界面图片，展示本后端配套的前端效果。

<p align="center"><img src="https://github.com/user-attachments/assets/ac84279e-cbc5-432b-9094-055daf67e169" alt="Hx 配套前端现有截图" width="960"></p>

## 功能模块

| 模块 | 内容 |
| --- | --- |
| 图片 | 图片列表与搜索，作者及作品目录 |
| 账号 | 登录注册、JWT 校验、个人资料与密码修改 |
| 头像 | PNG/JPEG 校验、裁剪、重新编码与存储 |
| 作品 | 上传图片（jpg/png/gif/webp，10MB 内）和视频（mp4/webm，200MB 内），校验格式与大小；管理员批量上传 |
| 好友 | 搜索用户、发送和处理好友申请、拉黑与解除 |
| 私信 | 好友间聊天、收件箱、未读提醒、已读同步 |
| 社交 | 关注、点赞、本人互动列表 |
| 评论 | 发布、本人删除与管理员审核（管理员名单在 `application.properties`） |

## 请求流程

```mermaid
flowchart LR
  A[Vue 前端] --> B[Controller]
  B --> C[Service]
  C --> D[MyBatis Mapper / XML]
  D --> E[(MySQL)]
```

## 本地运行

需要 JDK 17、Maven 和可访问的 MySQL。

1. 克隆仓库并在 IDE 中导入 Maven 项目。
2. 用环境变量提供配置，不要把密钥写进仓库：`SPRING_DATASOURCE_URL`、`SPRING_DATASOURCE_USERNAME`、`SPRING_DATASOURCE_PASSWORD`（也可用 `application.yml` 里的 `name`、`password`），`JWT_SECRET`，以及上传用的 `OSS_ACCESS_KEY_ID`、`OSS_ACCESS_KEY_SECRET`。
3. 准备原有的 `acg` 图片表。社交、好友、私信和作品相关的表由 `social-schema.sql` 在启动时自动创建（`CREATE TABLE IF NOT EXISTS`），并把 `acg` 中的作品同步到作品目录。
4. 解析依赖后运行 `com.cw.hx.HxApplication`，配套前端开发代理默认连接 8080 端口。

```sh
mvn spring-boot:run
```

打包：`mvn -DskipTests package`，产物为 `target/hx-0.0.1-SNAPSHOT.jar`。

## 部署

线上用 systemd 运行 jar，配置放在只有 root 可读的环境文件里：

```ini
[Service]
EnvironmentFile=/path/to/hx.env
ExecStart=/usr/bin/java -jar /path/to/hx-0.0.1-SNAPSHOT.jar
Restart=on-failure
```

更新时先备份旧 jar 再替换、重启；新表会在启动时自动创建。

## 代码导览

| 位置 | 职责 |
| --- | --- |
| `controller/` | 图片、搜索与登录等入口 |
| `account/` | 个人资料、头像与密码 |
| `social/` | 关注、点赞、评论与审核，好友私信（`FriendChat*`），作品上传（`Work*`） |
| `mapper/` | 数据访问接口 |
| `resources/com/cw/hx/` | MyBatis XML |
| `utils/` | JWT、拦截器与跨域配置 |
| `src/test/` | 账号、社交、好友私信与作品上传的集成测试 |

## 接口与验证资料

- [账号、头像与密码接口](./ACCOUNT-FEATURES.md)：请求字段、限制与登录失效规则。
- [关注、点赞与评论接口](./SOCIAL-BACKEND.md)：路径、权限、审核状态及数据库说明。
- 好友与私信（需登录）：`GET /social/friends`、`GET /social/friends/search`、`PUT|PATCH /social/friends/{peer}/request`、`PUT|DELETE /social/friends/{peer}/block`、`GET /social/chats/inbox`、`GET|POST /social/chats/{peer}`、`PUT /social/chats/{peer}/read`。
- 作品上传：`POST /social/works`（multipart），管理员批量 `POST /social/admin/works/batch`。

集成测试会连接数据库并创建测试数据，执行前应指定独立测试库。本文按现有源码和说明整理，不代表本次已完成集成测试。
