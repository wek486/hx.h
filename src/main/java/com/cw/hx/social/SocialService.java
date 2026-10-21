package com.cw.hx.social;

import org.springframework.beans.factory.annotation.Value;
import com.cw.hx.mapper.SocialMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.text.Normalizer;
import java.util.*;

@Service
public class SocialService {
    private final SocialMapper mapper;
    private final Set<Long> admins = new HashSet<>();
    private final List<String> words;
    private final Set<String> adminNames;
    public SocialService(SocialMapper mapper, @Value("${social.admin-user-ids:}") String adminIds,
                         @Value("${social.sensitive-words:}") String sensitiveWords, @Value("${social.admin-usernames:}") String adminNames) {
//        ${social.admin-user-ids:} 末尾的冒号表示：配置不存在时，默认使用空字符串。
        this.mapper = mapper;
        this.adminNames = new HashSet<>(Arrays.stream(adminNames.split(",")).map(String::trim).filter(v -> !v.isBlank()).toList());
        for (String id : adminIds.split(",")) if (!id.isBlank()) admins.add(Long.parseLong(id.trim()));
        words = Arrays.stream(sensitiveWords.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
//        sensitiveWords.split(",")
//        返回的是 String[] 数组，数组没有 .stream() 方法，需要通过 Arrays.stream() 转成流。
    }
    public Map<String,Object> image(long id) {
        var row = mapper.findImage(id);
        if(row == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"作品不存在");
        row.putIfAbsent("title", null);
        row.putIfAbsent("authorUserId", null);
        return row;
    }
    //检查账号
    public void requireUser(long uid) {
        if (mapper.countUser(uid)==0)
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"账号不存在，请重新登录");
    }
    //判断是不是管理员
    public boolean isAdmin(long uid) {
        return admins.contains(uid) || adminNames.contains(mapper.findUsername(uid));
    }
    //检查管理员
    public void requireAdmin(long uid) {
        requireUser(uid);
        if(!isAdmin(uid)) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"需要管理员权限");
    }
    public static int size(int size) { return Math.min(Math.max(size,1),100); }
    public static int offset(int page,int size) {
        if(page<1 || page>1000000) throw new IllegalArgumentException("页码不正确");
        return (page-1)*size(size);
    }
    public List<Map<String,Object>> follows(long uid,int page,int size)
//    follows是实现查找用户的关注列表数据
    {
        var rows = mapper.findFollows(uid, size(size), offset(page,size));
        for(var row:rows) {
            row.put("key","id:"+row.get("id"));
            row.putIfAbsent("userId", null);
            Object cover=row.remove("coverId");
            var img=cover==null?null:image(((Number)cover).longValue());
            row.put("image",img); row.put("coverUrl",img==null?"":img.get("url"));
        }
        return rows;
    }
//    follow实现用户的关注功能
    public void follow(long uid,long authorId,boolean on) {
        //这里的按钮可以同时实现关注和取消关注的操作
        var author=mapper.findAuthor(authorId);
        if(author == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"作者不存在");
        Object owner=author.get("userId");

        //适配作者可能也是用户的
        if(owner instanceof Number && ((Number)owner).longValue()==uid) throw new IllegalArgumentException("不能关注自己");
        if(on) mapper.insertFollow(uid,authorId);
        else mapper.deleteFollow(uid,authorId);
    }
    public List<Map<String,Object>> likes(long uid,int page,int size) {
        var rows=mapper.findLikes(uid,size(size),offset(page,size));
//        map里面的 value 类型是 Object。
//        而 Object 没有 longValue() 方法。
        for(var row:rows) { long id=((Number)row.remove("imageId")).longValue(); row.put("key","id:"+id); row.put("image",image(id)); }
        return rows;
    }
//    开启数据库的事务操作，要么都成功，要么有失败回滚事务
    @Transactional
    public Map<String,Object> like(long uid,long imageId,boolean on) {
        image(imageId);
        if(on) mapper.insertLike(uid,imageId);
        else mapper.deleteLike(uid,imageId);
        return Map.of("liked",on,"likes",image(imageId).get("likes"));
    }
    public Map<String,Object> comments(Long uid,long imageId,int page,int size,String sort) {
        image(imageId);
        var rows=mapper.findComments(uid,imageId,size(size),offset(page,size),sort);
        long total=mapper.countComments(uid,imageId);
        return Map.of("records",rows,"total",total);
    }
//    如果只传 imageId，当然能查到两条评论。
//    但是，如果前端还需要显示：
//            - 当前用户有没有点赞这条评论。
//            - 当前用户是否有删除这条评论的权限。
//            - 当前用户是否关注评论发布者。就需要加上uid
    @Transactional
    public void comment(long uid,long imageId,String content) {
        image(imageId);
        if(content==null || content.isBlank() || content.trim().length()>500) throw new IllegalArgumentException("评论须为1～500字");
        // Serialize posting per user, including requests handled by different server instances.
        mapper.lockUser(uid);//最后的for update实现锁操作，加上transaction事务，事务提交或者回滚后释放锁，锁解决的就是同时发生同一件事的并发问题
        if(mapper.countRecentComments(uid)>0)
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"评论太频繁，请10秒后再试");
        String normalized=Normalizer.normalize(content,Normalizer.Form.NFKC).replaceAll("[\\p{Z}\\p{C}\\p{P}]", "").toLowerCase(Locale.ROOT);
//        anyMatch() 找到第一个匹配的元素后，就可以停止继续检查。
        boolean flagged=words.stream().anyMatch(word -> normalized.contains(Normalizer.normalize(word,Normalizer.Form.NFKC).toLowerCase(Locale.ROOT)));
        mapper.insertComment(uid,imageId,content.trim(),flagged?"命中词库，需人工复核":"待人工审核");
    }
    public void deleteComment(long uid,long id) {
        if(mapper.deleteOwnComment(uid,id)==0)
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,"评论不存在或无权删除");
    }
    public List<Map<String,Object>> pending(long uid,int page,int size) {
        requireAdmin(uid);
        return mapper.findPendingComments(size(size),offset(page,size));
    }
    public void review(long uid,long id,String status) {
        requireAdmin(uid);
        if(!Set.of("APPROVED","REJECTED").contains(status==null?"":status)) throw new IllegalArgumentException("审核状态不正确");
        if(mapper.reviewComment(uid,id,status)==0)
            throw new ResponseStatusException(HttpStatus.CONFLICT,"评论不存在或已被审核");
    }
}
