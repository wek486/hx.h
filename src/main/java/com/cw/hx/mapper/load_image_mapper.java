package com.cw.hx.mapper;

import com.cw.hx.pojo.artist_image;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface load_image_mapper {
     void updateImage(artist_image artistImage);
}
