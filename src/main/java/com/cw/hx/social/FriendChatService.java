package com.cw.hx.social;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@Service
public class FriendChatService {
    private static final String PROFILE = """
        u.id, u.username, COALESCE(NULLIF(p.nickname,''),u.username) AS nickname,

        CASE WHEN p.avatar_version > 0 THEN CONCAT('/api/account/avatars/',u.id,'?v=',p.avatar_version)
             ELSE '' END AS avatarUrl
        """;
    private final JdbcTemplate db;
    private final SocialService social;

    public FriendChatService(JdbcTemplate db, SocialService social) {
        this.db = db;
        this.social = social;
    }

    public List<Map<String, Object>> friends(long user) {
        return db.queryForList("SELECT " + PROFILE + """
            , COALESCE(p.bio,'') AS bio, f.status, f.requested_by AS requestedBy,
              IF(f.user_low=?,f.block_low,f.block_high) AS blocked
            FROM hx_friend f JOIN `user` u ON u.id=IF(f.user_low=?,f.user_high,f.user_low)
            LEFT JOIN hx_profile p ON p.user_id=u.id
            WHERE (f.user_low=? OR f.user_high=?)
              AND ((NOT f.block_low AND NOT f.block_high AND f.status IN ('PENDING','ACCEPTED'))
                   OR IF(f.user_low=?,f.block_low,f.block_high))
            ORDER BY nickname, u.id
            """, user, user, user, user, user);
    }

    public List<Map<String, Object>> search(long user, String keyword) {
        String term = keyword.strip();
        if (term.isEmpty() || term.length() > 32) throw new IllegalArgumentException("请输入 1–32 字的用户名或昵称");
        return db.queryForList("SELECT " + PROFILE + """
            FROM `user` u LEFT JOIN hx_profile p ON p.user_id=u.id
            LEFT JOIN hx_friend f ON f.user_low=LEAST(u.id,?) AND f.user_high=GREATEST(u.id,?)
            WHERE u.id<>? AND (LOCATE(?,u.username)>0 OR LOCATE(?,p.nickname)>0)
              AND (f.status IS NULL OR (f.status='REJECTED' AND NOT f.block_low AND NOT f.block_high))
            ORDER BY nickname, u.id LIMIT 30
            """, user, user, user, term, term);
    }

    private record Pair(long low, long high) {
        static Pair of(long user, long peer) {
            if (user == peer || peer <= 0) throw new IllegalArgumentException("请选择其他用户");
            return new Pair(Math.min(user, peer), Math.max(user, peer));
        }
    }

    private record Relation(String status, long requester, boolean blockLow, boolean blockHigh) {
        boolean blocked() { return blockLow || blockHigh; }
        boolean canSend() { return !blocked() && status.equals("ACCEPTED"); }
    }

    private Relation relation(Pair pair) {
        return db.query("""
            SELECT status, requested_by, block_low, block_high FROM hx_friend
            WHERE user_low=? AND user_high=? FOR UPDATE
            """, (rs, row) -> new Relation(rs.getString(1), rs.getLong(2), rs.getBoolean(3), rs.getBoolean(4)),
            pair.low(), pair.high()).stream().findFirst().orElse(null);
    }

    private void ensurePair(Pair pair, long user) {
        db.update("""
            INSERT INTO hx_friend(user_low,user_high,requested_by,status) VALUES(?,?,?,'REJECTED')
            ON DUPLICATE KEY UPDATE status=hx_friend.status
            """, pair.low(), pair.high(), user);
    }

    @Transactional
    public void request(long user, long peer) {
        Pair pair = Pair.of(user, peer);
        social.requireUser(peer);
        ensurePair(pair, user);
        Relation current = relation(pair);
        if (current.blocked()) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "暂时无法发送好友申请");
        if (!current.status().equals("REJECTED")) return;
        db.update("UPDATE hx_friend SET status='PENDING', requested_by=? WHERE user_low=? AND user_high=?",
            user, pair.low(), pair.high());
    }

    @Transactional
    public void decide(long user, long peer, boolean accept) {
        Pair pair = Pair.of(user, peer);
        Relation current = relation(pair);
        if (current == null || current.blocked() || !current.status().equals("PENDING") || current.requester() != peer)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "这条好友申请已处理或已失效");
        db.update("UPDATE hx_friend SET status=? WHERE user_low=? AND user_high=?",
            accept ? "ACCEPTED" : "REJECTED", pair.low(), pair.high());
    }

    @Transactional
    public void block(long user, long peer, boolean blocked) {
        Pair pair = Pair.of(user, peer);
        social.requireUser(peer);
        ensurePair(pair, user);
        String column = user == pair.low() ? "block_low" : "block_high";
        String reset = blocked ? ", status='REJECTED'" : "";
        db.update("UPDATE hx_friend SET " + column + "=?" + reset + " WHERE user_low=? AND user_high=?",
            blocked, pair.low(), pair.high());
    }

    public List<Map<String, Object>> inbox(long user) {
        return db.queryForList("SELECT " + PROFILE + """
            , m.id AS lastId, m.content, m.work_id AS workId, m.created_at AS createdAt, pending.unread
            FROM (
              SELECT c.sender_id, MAX(c.id) AS last_id, SUM(c.id>COALESCE(s.read_through,0)) AS unread
              FROM hx_chat_message c LEFT JOIN hx_chat_state s ON s.user_id=c.recipient_id AND s.peer_id=c.sender_id
              WHERE c.recipient_id=? AND c.id>COALESCE(s.dismissed_through,0)
              GROUP BY c.sender_id
            ) pending JOIN hx_chat_message m ON m.id=pending.last_id
            JOIN `user` u ON u.id=m.sender_id LEFT JOIN hx_profile p ON p.user_id=u.id
            ORDER BY (pending.unread>0) DESC, m.id DESC
            """, user);
    }

    @Transactional
    public Map<String, Object> chat(long user, long peer, Long before, Long after) {
        Pair pair = Pair.of(user, peer);
        Relation current = relation(pair);
        if (current == null || (!current.canSend() && !Boolean.TRUE.equals(db.queryForObject("""
            SELECT EXISTS(SELECT 1 FROM hx_chat_message
            WHERE (sender_id=? AND recipient_id=?) OR (sender_id=? AND recipient_id=?))
            """, Boolean.class, user, peer, peer, user)))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "只有好友之间可以开始聊天");
        }
        if (before != null && after != null) throw new IllegalArgumentException("只能指定一个消息游标");
        boolean forward = after != null;
        long cursor = forward ? after : before == null ? Long.MAX_VALUE : before;
        List<Map<String, Object>> messages = db.queryForList("""
            SELECT m.id, m.sender_id AS senderId, m.content, m.work_id AS workId,
                   w.title AS workTitle, m.created_at AS createdAt
            FROM hx_chat_message m LEFT JOIN hx_image w ON w.id=m.work_id
            WHERE ((m.sender_id=? AND m.recipient_id=?) OR (m.sender_id=? AND m.recipient_id=?))
              AND m.id """ + (forward ? "> ? ORDER BY m.id ASC" : "< ? ORDER BY m.id DESC") + " LIMIT 50",
            user, peer, peer, user, cursor);
        if (!forward) Collections.reverse(messages);
        var profile = db.queryForMap("SELECT " + PROFILE +
            " FROM `user` u LEFT JOIN hx_profile p ON p.user_id=u.id WHERE u.id=?", peer);
        return Map.of("peer", profile, "messages", messages, "canSend", current.canSend());
    }

    @Transactional
    public void send(long user, long peer, String content, Long workId) {
        Relation current = relation(Pair.of(user, peer));
        if (current == null || !current.canSend())
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "只有好友之间可以发送私信");
        String text = content == null ? "" : content.strip();
        if (text.length() > 1000 || (text.isEmpty() && workId == null))
            throw new IllegalArgumentException("请输入 1–1000 字或选择一个站内作品");
        if (workId != null) social.image(workId);
        db.update("INSERT INTO hx_chat_message(sender_id,recipient_id,content,work_id) VALUES(?,?,?,?)",
            user, peer, text, workId);
    }

    @Transactional
    public void updateState(long user, long peer, long through, boolean dismiss) {
        relation(Pair.of(user, peer));
        if (!Boolean.TRUE.equals(db.queryForObject("""
            SELECT EXISTS(SELECT 1 FROM hx_chat_message WHERE id=? AND sender_id=? AND recipient_id=?)
            """, Boolean.class, through, peer, user))) throw new IllegalArgumentException("消息不存在");
        if (dismiss) {
            int changed = db.update("""
                UPDATE hx_chat_state SET dismissed_through=GREATEST(dismissed_through,?)
                WHERE user_id=? AND peer_id=? AND read_through>=?
                """, through, user, peer, through);
            if (changed == 0) throw new ResponseStatusException(HttpStatus.CONFLICT, "请先阅读该消息");
        } else {
            db.update("""
                INSERT INTO hx_chat_state(user_id,peer_id,read_through) VALUES(?,?,?)
                ON DUPLICATE KEY UPDATE read_through=GREATEST(read_through,?)
                """, user, peer, through, through);
        }
    }
}
