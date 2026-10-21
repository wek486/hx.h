package com.cw.hx.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;
import java.util.Map;

@Mapper
public interface SocialMapper {
    Map<String, Object> findImage(@Param("imageId") long imageId);
    long countUser(@Param("userId") long userId);
    String findUsername(@Param("userId") long userId);

    List<Map<String, Object>> findFollows(@Param("userId") long userId,
            @Param("limit") int limit, @Param("offset") int offset);
    Map<String, Object> findAuthor(@Param("authorId") long authorId);
    int insertFollow(@Param("userId") long userId, @Param("authorId") long authorId);
    int deleteFollow(@Param("userId") long userId, @Param("authorId") long authorId);

    List<Map<String, Object>> findLikes(@Param("userId") long userId,
            @Param("limit") int limit, @Param("offset") int offset);
    int insertLike(@Param("userId") long userId, @Param("imageId") long imageId);
    int deleteLike(@Param("userId") long userId, @Param("imageId") long imageId);

    List<Map<String, Object>> findComments(@Param("userId") Long userId,
            @Param("imageId") long imageId, @Param("limit") int limit,
            @Param("offset") int offset, @Param("sort") String sort);
    long countComments(@Param("userId") Long userId, @Param("imageId") long imageId);
    Long lockUser(@Param("userId") long userId);
    long countRecentComments(@Param("userId") long userId);
    int insertComment(@Param("userId") long userId, @Param("imageId") long imageId,
            @Param("content") String content, @Param("flag") String flag);
    int deleteOwnComment(@Param("userId") long userId, @Param("commentId") long commentId);
    List<Map<String, Object>> findPendingComments(@Param("limit") int limit, @Param("offset") int offset);
    int reviewComment(@Param("reviewerId") long reviewerId,
            @Param("commentId") long commentId, @Param("status") String status);
}
