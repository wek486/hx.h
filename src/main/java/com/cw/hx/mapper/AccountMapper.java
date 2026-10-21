package com.cw.hx.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;
import java.util.Map;

@Mapper
public interface AccountMapper {
    int ensureProfile(@Param("userId") long userId);
    Long findTokenVersion(@Param("userId") long userId);
    Map<String, Object> findProfile(@Param("userId") long userId);
    long countFollows(@Param("userId") long userId);
    long countLikes(@Param("userId") long userId);
    long countComments(@Param("userId") long userId);
    int updateProfile(@Param("userId") long userId,
            @Param("nickname") String nickname, @Param("bio") String bio);
    String findPasswordForUpdate(@Param("userId") long userId);
    int updatePassword(@Param("userId") long userId, @Param("password") String password);
    int incrementTokenVersion(@Param("userId") long userId);
    int updateAvatar(@Param("userId") long userId, @Param("avatar") byte[] avatar);
    Map<String, Object> findAvatar(@Param("userId") long userId);
    List<Map<String, Object>> findRecentComments(@Param("userId") long userId);
}
