<div align="center">

# Hx · 图片社区后端

为图片浏览、账号资料与社交互动提供服务端接口。

![Java 17](https://img.shields.io/badge/Java%2017-e76f00?style=flat-square) ![Spring Boot](https://img.shields.io/badge/Spring%20Boot-6db33f?style=flat-square) ![MySQL](https://img.shields.io/badge/MySQL-4479a1?style=flat-square)

</div>

---

<p align="center"><a href="https://github.com/wek486/Hx">配套前端</a> · <a href="./ACCOUNT-FEATURES.md">账号接口说明</a> · <a href="./SOCIAL-BACKEND.md">社交接口说明</a></p>

## 配套界面

以下保留原 README 的界面图片，展示本后端配套的前端效果。

<p align="center"><img src="https://github.com/user-attachments/assets/ac84279e-cbc5-432b-9094-055daf67e169" alt="Hx 配套前端现有截图" width="960"></p>

## 功能模块

| 模块 | 内容 |
| --- | --- |
| 图片 | 图片列表与搜索，作者及作品目录 |
| 账号 | 登录注册、JWT 校验、个人资料与密码修改 |
| 头像 | PNG/JPEG 校验、裁剪、重新编码与存储 |
| 社交 | 关注、点赞、本人互动列表 |
| 评论 | 发布、本人删除与管理员审核 |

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
2. 检查 `src/main/resources/application.yml` 中的数据库连接和配置。当前配置引用环境变量 `name`、`password` 和 `JWT_SECRET`，需在运行配置中提供对应值。
3. 准备项目原有图片及用户数据结构。新增账号和社交表的处理方式见下方专题文档；仓库并未提供一个完整的演示数据库包。
4. 解析依赖后运行 `com.cw.hx.HxApplication`，配套前端开发代理默认连接 8080 端口。

```sh
mvn spring-boot:run
```

**依赖现状：** 当前 `pom.xml` 的依赖清单较少，而源码还使用 MyBatis、JWT 等组件。若出现缺少类型或包的编译错误，需要先补齐实际使用的依赖。本次仅整理文档，未验证该仓库可直接构建。

## 代码导览

| 位置 | 职责 |
| --- | --- |
| `controller/` | 图片、搜索与登录等入口 |
| `account/` | 个人资料、头像与密码 |
| `social/` | 关注、点赞、评论与审核 |
| `mapper/` | 数据访问接口 |
| `resources/com/cw/hx/` | MyBatis XML |
| `utils/` | JWT、拦截器与跨域配置 |
| `src/test/` | 账号及社交集成测试 |

## 接口与验证资料

- [账号、头像与密码接口](./ACCOUNT-FEATURES.md)：请求字段、限制与登录失效规则。
- [关注、点赞与评论接口](./SOCIAL-BACKEND.md)：路径、权限、审核状态及数据库说明。

集成测试会连接数据库并创建测试数据，执行前应指定独立测试库。本文按现有源码和说明整理，不代表本次已完成集成测试。
