package com.cw.hx.mapper;

import com.cw.hx.pojo.artist_image;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface findmapper {
    List<artist_image> find(String category, String sort, Integer page);
}
