package com.cw.hx.social;

import com.cw.hx.utils.oss;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
public class WorkService {
    private static final long MB = 1024 * 1024;
    private static final int MAX_TITLE = 120;
    private static final Map<String, Format> FORMATS = Map.of(
        "jpg", new Format("image", "image/jpeg", 10),
        "jpeg", new Format("image", "image/jpeg", 10),
        "png", new Format("image", "image/png", 10),
        "gif", new Format("image", "image/gif", 10),
        "webp", new Format("image", "image/webp", 10),
        "mp4", new Format("video", "video/mp4", 200),
        "webm", new Format("video", "video/webm", 200)
    );
    private final JdbcTemplate db;
    private final TransactionTemplate transaction;
    private final SocialService social;
    private final oss storage;

    public WorkService(JdbcTemplate db, TransactionTemplate transaction, SocialService social, oss storage) {
        this.db = db;
        this.transaction = transaction;
        this.social = social;
        this.storage = storage;
    }

    public record UploadResult(String filename, boolean ok, Map<String, Object> work, String error) {}
    private record Format(String mediaType, String contentType, int limitMb) {}

    public List<UploadResult> batch(long user, List<MultipartFile> files, String category) {
        if (files.isEmpty() || files.size() > 20) throw new IllegalArgumentException("每次请求请选择 1–20 个文件");
        String group = category(category);
        var results = new ArrayList<UploadResult>(files.size());
        for (MultipartFile file : files) {
            String name = filename(file);
            int dot = name.lastIndexOf('.');
            String title = dot > 0 ? name.substring(0, dot).strip() : name;
            int length = title.codePointCount(0, title.length());
            if (length > MAX_TITLE) title = title.substring(0, title.offsetByCodePoints(0, MAX_TITLE));
            try {
                results.add(new UploadResult(name, true, publish(user, file, title, group), null));
            } catch (IllegalArgumentException ex) {
                results.add(new UploadResult(name, false, null, ex.getMessage()));
            } catch (Exception ex) {
                log.error("批量发布作品失败，用户 {}", user, ex);
                results.add(new UploadResult(name, false, null, "上传失败，请重试此文件"));
            }
        }
        return results;
    }

    public Map<String, Object> publish(long user, MultipartFile file, String title, String category) throws Exception {
        String name = filename(file);
        int dot = name.lastIndexOf('.');
        String extension = dot < 0 ? "" : name.substring(dot + 1).toLowerCase(java.util.Locale.ROOT);
        Format format = FORMATS.get(extension);
        String group = category(category);
        String actualTitle = title.strip();
        if (actualTitle.isEmpty() || actualTitle.codePointCount(0, actualTitle.length()) > MAX_TITLE)
            throw new IllegalArgumentException("作品标题须为 1–120 字");
        if (format == null || file.isEmpty()) throw new IllegalArgumentException("请选择有效的 JPG、PNG、GIF、WebP、MP4 或 WebM 文件");
        if (file.getSize() > format.limitMb() * MB)
            throw new IllegalArgumentException("该文件超过 " + format.limitMb() + " MB");
        checkSignature(file, extension);

        String key = "works/" + user + "/" + UUID.randomUUID() + "." + extension;
        String url;
        try {
            url = storage.upload(file, key, format.contentType());
        } catch (Exception ex) {
            log.error("OSS 上传失败，作品对象 {}", key, ex);
            throw new IOException("OSS 上传失败", ex);
        }
        Long id = transaction.execute(status -> {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int outcome) {
                    if (outcome == STATUS_ROLLED_BACK) removeUnpublishedObject(key);
                }
            });
            return save(user, actualTitle, group, url, format.mediaType());
        });
        return social.image(id);
    }

    private void removeUnpublishedObject(String key) {
        try {
            storage.delete(key);
        } catch (Exception ex) {
            log.warn("无法清理未发布作品的 OSS 对象 {}", key, ex);
        }
    }

    private long save(long user, String title, String category, String url, String mediaType) {
        String name = db.queryForObject("""
            SELECT COALESCE(NULLIF(p.nickname,''),u.username)
            FROM `user` u LEFT JOIN hx_profile p ON p.user_id=u.id WHERE u.id=?
            """, String.class, user);
        String authorKey = "hx-user:" + user;
        db.update("""
            INSERT INTO hx_author(name,name_hash,user_id) VALUES(?,SHA2(?,256),?)
            ON DUPLICATE KEY UPDATE name=?
            """, name, authorKey, user, name);
        db.update("""
            INSERT INTO hx_image(author_id,url,url_hash,title)
            SELECT id,?,SHA2(?,256),? FROM hx_author WHERE name_hash=SHA2(?,256)
            """, url, url, title, authorKey);
        long id = db.queryForObject("SELECT id FROM hx_image WHERE url_hash=SHA2(?,256)", Long.class, url);
        db.update("INSERT INTO hx_work_media(image_id,media_type) VALUES(?,?)", id, mediaType);
        db.update("""
            INSERT INTO acg(author,time,url,likes,category,height,title) VALUES(?,NOW(),?,0,?,0,?)
            """, name, url, category, title);
        return id;
    }

    private static String category(String value) {
        return switch (value) {
            case "", "二次元", "cosplay" -> value;
            default -> throw new IllegalArgumentException("请选择有效的作品分类");
        };
    }

    private static String filename(MultipartFile file) {
        String original = file.getOriginalFilename();
        if (original == null || original.isBlank()) return "未命名";
        String normalized = original.replace('\\', '/');
        return normalized.substring(normalized.lastIndexOf('/') + 1);
    }

    private static void checkSignature(MultipartFile file, String extension) throws IOException {
        byte[] header;
        try (var stream = file.getInputStream()) {
            header = stream.readNBytes(12);
        }
        String marker = new String(header, StandardCharsets.ISO_8859_1);
        boolean valid = switch (extension) {
            case "jpg", "jpeg" -> marker.startsWith("\u00ff\u00d8\u00ff");
            case "png" -> marker.startsWith("\u0089PNG\r\n\u001a\n");
            case "gif" -> marker.startsWith("GIF87a") || marker.startsWith("GIF89a");
            case "webp" -> marker.startsWith("RIFF") && marker.startsWith("WEBP", 8);
            case "mp4" -> marker.startsWith("ftyp", 4);
            case "webm" -> marker.startsWith("\u001a\u0045\u00df\u00a3");
            default -> false;
        };
        if (!valid) throw new IllegalArgumentException("文件内容与扩展名不匹配");
    }
}
