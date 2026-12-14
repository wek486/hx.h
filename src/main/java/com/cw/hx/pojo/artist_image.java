package com.cw.hx.pojo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.web.multipart.MultipartFile;
//查找到的图片返回承载
import java.util.Date;
@Data
@AllArgsConstructor
@NoArgsConstructor
public class artist_image
{
    private Long id;
    private Long authorId;
    private Long authorUserId;
    private String avatarUrl;
    private String author;
    private Date time;
    private String url;
    private Integer likes;
    private String category;
    private Integer height;
    private String title;
    private String mediaType;
}

