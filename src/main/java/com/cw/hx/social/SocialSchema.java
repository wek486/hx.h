package com.cw.hx.social;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import javax.sql.DataSource;

//@Component：让 Spring 创建并管理这个对象。
//        implements ApplicationRunner：声明这个类需要执行启动任务。
//run(...)：启动时自动执行的具体方法。
@Component
public class SocialSchema implements ApplicationRunner {
    private final DataSource dataSource;
    private final JdbcTemplate db;
    public SocialSchema(DataSource dataSource, JdbcTemplate db) { this.dataSource = dataSource; this.db = db; }
    public void run(ApplicationArguments args) {
        new ResourceDatabasePopulator(new ClassPathResource("social-schema.sql")).execute(dataSource);
        syncCatalog();
    }
//    初始化数据表的操作
    public void syncCatalog() {
        db.update("""
            INSERT INTO hx_author(name,name_hash)
            SELECT MAX(COALESCE(NULLIF(TRIM(author),''),'未知作者')), SHA2(COALESCE(NULLIF(TRIM(author),''),'未知作者'),256)
            FROM acg source
            WHERE NOT EXISTS (SELECT 1 FROM hx_image i JOIN hx_work_media w ON w.image_id=i.id
                              WHERE i.url_hash=SHA2(source.url,256))
            GROUP BY SHA2(COALESCE(NULLIF(TRIM(author),''),'未知作者'),256)
            ON DUPLICATE KEY UPDATE name=hx_author.name
            """);
//        COALESCE() 是 SQL 函数，作用是：从左到右，返回第一个不是 NULL 的值。
//        ON DUPLICATE KEY：遇到主键或唯一键冲突。
//        UPDATE：不再新增，改为更新已有记录。
//        name = hx_author.name：把已有记录的名字，赋值成它自己原来的名字。
        db.update("""
            INSERT INTO hx_image(author_id,url,url_hash,title,base_likes)
            SELECT MIN(a.id), MAX(p.url), SHA2(p.url,256), MAX(p.title), GREATEST(0,MAX(COALESCE(p.likes,0)))
            FROM acg p JOIN hx_author a ON a.name_hash=SHA2(COALESCE(NULLIF(TRIM(p.author),''),'未知作者'),256)
            WHERE p.url IS NOT NULL AND p.url<>''
              AND NOT EXISTS (SELECT 1 FROM hx_work_media w WHERE w.image_id IN
                  (SELECT i.id FROM hx_image i WHERE i.url_hash=SHA2(p.url,256)))
            GROUP BY SHA2(p.url,256)
            ON DUPLICATE KEY UPDATE title=VALUES(title),base_likes=VALUES(base_likes)
            """);
        //判断是否相同用哈希先sha2(coalesce(nullif（trim（字段），‘’），‘未知’）)
    }
}
