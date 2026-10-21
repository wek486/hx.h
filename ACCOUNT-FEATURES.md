# 个人主页、账号设置与头像

前端入口：/account（我的主页）、/setting（账号设置）、/update_avator（更换头像）。兼容 /settings 与 /update_avatar 别名。侧栏和顶部头像菜单均可进入。

## 行为

- 主页展示昵称、登录账号、简介、头像、关注数、点赞数、评论数，以及最近点赞和最近评论。最近评论包括自己的待审核和未通过记录，不会公开给别人。
- 账号设置支持昵称（1～32字）、简介（最多200字）及密码修改。登录用户名保持不变，因此不会因改昵称而影响登录或管理员身份，也不会自动认领同名外部作者的作品。
- 密码修改须验证当前密码；新密码8～64字符，UTF-8最长72字节。BCrypt存储。成功后增加账号的 token_version，已有JWT失效，重新登录才能访问受保护接口。
- 头像支持PNG/JPEG，输入文件最大2MB，最长边4096像素、最多1600万像素。后端读取真实图片格式及尺寸、居中裁成正方形并缩至最大512像素，重新编码为PNG后存数据库，不保留原始文件元数据。
- 前端预览同样使用居中裁剪，不拉伸。保存后更新当前会话中的用户资料，顶部栏、主页和新加载的评论同步显示头像与昵称。
- 新增 hx_profile 表，不修改已有 user 表。资料通过 user_id 外键关联，头像存于MEDIUMBLOB，版本号用于更新头像URL。当前无需额外配置OSS上传凭据。
- 登录凭据继续保存于原先选择的 sessionStorage/localStorage；个人资料以数据库为准。

## 接口

| 方法 | 地址 | 内容 |
|---|---|---|
| GET | /account/me | 当前用户资料与统计，不含密码 |
| PUT | /account/me | JSON：nickname、bio |
| GET | /account/activity | 最近6条点赞、最近6条本人评论 |
| PUT | /account/password | JSON：oldPassword、newPassword；成功后重新登录 |
| POST | /account/avatar | multipart/form-data，字段file |
| GET | /account/avatars/{id}?v=版本 | 公开PNG头像，可用于img标签 |

除读取公开头像外均须有效JWT；操作账号从JWT获取，不接受前端指定user_id。版本更新前的无ver字段JWT视为版本0，只有未改过密码的账号可继续使用。

## 代码与验证

后端：account/AccountController.java、AccountService.java，social-schema.sql 增加资料表；jwt、interceptor、signImpl 支持登录版本和完整资料；SocialService 评论查询增加头像、展示昵称。

前端：views/account.vue、setting.vue、update_avator.vue，api/account.js、components/AccountShell.vue；顶部栏、菜单、路由和评论头像展示同步更新。

AccountIntegrationTest 使用随机临时账号验证资料读写、无效头像拒绝、头像裁剪和公开读取、错误旧密码拒绝、修改后旧token失效、新旧密码登录行为。SocialIntegrationTest 同时回归关注/点赞/评论权限。测试结束仅删除自身创建的临时账号及资料。

## 账号SQL迁移到MyBatis

AccountService 已改用 mapper/AccountMapper.java 和 resources/com/cw/hx/accountmapper.xml，不再内嵌SQL或使用JdbcTemplate。Service 保留资料校验、BCrypt、头像处理及密码事务，Mapper/XML负责数据库操作。头像通过ByteArrayTypeHandler读取为byte[]。
