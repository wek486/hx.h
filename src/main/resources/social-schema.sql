CREATE TABLE IF NOT EXISTS hx_author
--     ① hx_author：作者资料
--     作者和本站账号分开，是因为你现有图片里的作者不一定注册过你的网站。
(
 id BIGINT PRIMARY KEY AUTO_INCREMENT,
 name VARCHAR(255) NOT NULL,
 name_hash CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL UNIQUE,
 avatar_url TEXT NULL,
 user_id BIGINT NULL,
--     如果作者以后拥有本站账号，可以关联这个账号；外部作者没有账号时就保持 NULL
 FOREIGN KEY (user_id) REFERENCES `user`(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
-- hx_author ──→ hx_image：作者有哪些图片
CREATE TABLE IF NOT EXISTS hx_image (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,
 author_id BIGINT NOT NULL,
 url TEXT NOT NULL,
 url_hash CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL UNIQUE,
 title VARCHAR(1024) NULL,
 base_likes BIGINT NOT NULL DEFAULT 0,
 FOREIGN KEY (author_id) REFERENCES hx_author(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS hx_follow (

 user_id BIGINT NOT NULL,
 author_id BIGINT NOT NULL,
 created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 PRIMARY KEY(user_id,author_id),
--     PRIMARY KEY(user_id, author_id)
--     这是联合主键，保证同一个用户不能重复关注同一个作者，所以不需要再单独增加一个自增 ID。
 FOREIGN KEY(user_id) REFERENCES `user`(id),
 FOREIGN KEY(author_id) REFERENCES hx_author(id),
 INDEX idx_author(author_id)
--     普通索引提升效率
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS hx_like (
 user_id BIGINT NOT NULL,
 image_id BIGINT NOT NULL,
 created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 PRIMARY KEY(user_id,image_id),
 FOREIGN KEY(user_id) REFERENCES `user`(id),
 FOREIGN KEY(image_id) REFERENCES hx_image(id),
 INDEX idx_image(image_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS hx_comment (
-- 评论需要独立的自增 id，因为同一用户可以对同一张图片发表多条评论。
 id BIGINT PRIMARY KEY AUTO_INCREMENT,
 user_id BIGINT NOT NULL,
 image_id BIGINT NOT NULL,
 content VARCHAR(500) NOT NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
 flag VARCHAR(255) NULL,
 created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 reviewed_at DATETIME(6) NULL,
 reviewed_by BIGINT NULL,
 FOREIGN KEY(user_id) REFERENCES `user`(id),
 FOREIGN KEY(image_id) REFERENCES hx_image(id),
 INDEX idx_comments(image_id,status,created_at),
 INDEX idx_user_time(user_id,created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS hx_profile (
 user_id BIGINT PRIMARY KEY,
 nickname VARCHAR(32) NOT NULL DEFAULT '',
 bio VARCHAR(200) NOT NULL DEFAULT '',
 avatar MEDIUMBLOB NULL,
--     当前实现直接保存头像图片的二进制数据。它和 hx_author.avatar_url 不同：后者保存的是图片地址。
 avatar_version BIGINT NOT NULL DEFAULT 0,
--     头像更新时递增，让头像 URL 改变，帮助浏览器加载新头像
 token_version BIGINT NOT NULL DEFAULT 0,
--     修改密码时递增。后端将 JWT 中的版本与数据库版本比较，不一致就拒绝旧 token，实现旧登录失效。
 FOREIGN KEY(user_id) REFERENCES `user`(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS hx_friend (
 user_low BIGINT NOT NULL,
 user_high BIGINT NOT NULL,
 requested_by BIGINT NOT NULL,
 status VARCHAR(12) NOT NULL,
 block_low BOOLEAN NOT NULL DEFAULT FALSE,
 block_high BOOLEAN NOT NULL DEFAULT FALSE,
 PRIMARY KEY(user_low,user_high),
 INDEX idx_friend_high(user_high,user_low),
 FOREIGN KEY(user_low) REFERENCES `user`(id),
 FOREIGN KEY(user_high) REFERENCES `user`(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS hx_chat_message (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,
 sender_id BIGINT NOT NULL,
 recipient_id BIGINT NOT NULL,
 content VARCHAR(1000) NOT NULL DEFAULT '',
 work_id BIGINT NULL,
 created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 INDEX idx_chat_direction(sender_id,recipient_id,id),
 INDEX idx_chat_inbox(recipient_id,sender_id,id),
 FOREIGN KEY(sender_id) REFERENCES `user`(id),
 FOREIGN KEY(recipient_id) REFERENCES `user`(id),
 FOREIGN KEY(work_id) REFERENCES hx_image(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS hx_chat_state (
 user_id BIGINT NOT NULL,
 peer_id BIGINT NOT NULL,
 read_through BIGINT NOT NULL DEFAULT 0,
 dismissed_through BIGINT NOT NULL DEFAULT 0,
 PRIMARY KEY(user_id,peer_id),
 FOREIGN KEY(user_id) REFERENCES `user`(id),
 FOREIGN KEY(peer_id) REFERENCES `user`(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS hx_work_media (
 image_id BIGINT PRIMARY KEY,
 media_type VARCHAR(8) NOT NULL,
 FOREIGN KEY(image_id) REFERENCES hx_image(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
