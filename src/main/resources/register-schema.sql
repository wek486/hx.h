CREATE TABLE IF NOT EXISTS `user` (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(32) NOT NULL,
    password VARCHAR(255) NOT NULL,
    UNIQUE KEY uk_user_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
-- 有主键搜索更快，唯一索引也行，但是这里用唯一索引是因为可以防止用户同时注册同名和同密码的时候，用唯一索引规避
-- 表名和字段名要换成你的实际名称。这样同时注册时，一个成功，另一个插入会被数据库拒绝。后端再把对应的重复键异常转换成“用户名已存在”，不要直接返回服务器错误。