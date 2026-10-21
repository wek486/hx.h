package com.cw.hx.mapper;

import com.cw.hx.pojo.artist_image;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface searchmapper {
    List<artist_image> search(@Param("content") String content,@Param("category") String category,@Param("sort") String sort);
}
