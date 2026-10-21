package com.cw.hx.mapper;

import com.cw.hx.pojo.UserAccount;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface loginmapper {
    UserAccount findByUsername(@Param("username") String username);
    int regist(@Param("user") UserAccount user);
}
