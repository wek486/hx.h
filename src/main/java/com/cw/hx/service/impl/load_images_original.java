package com.cw.hx.service.impl;

import com.cw.hx.mapper.load_image_mapper;
import com.cw.hx.pojo.Resultful;
import com.cw.hx.pojo.artist_image;
import com.cw.hx.service.interf.original_load_images;
import com.cw.hx.utils.oss;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

@Slf4j
@Service
public class load_images_original implements original_load_images {
    private final Set<String> filetypes=Set.of("jpg", "jpeg", "png", "webp", "gif", "bmp");


    @Autowired
    private oss Oss;
    @Autowired
    private load_image_mapper Image_mp;
    Integer datanumber=0;
    @Override
    public Integer update_original_images(String path)throws Exception {
        Path path1=Path.of(path);
        try {
            if (!Files.isDirectory((path1))) {
                throw new IllegalArgumentException("文件路径不存在");

            }
        }catch (IllegalArgumentException e){
            System.out.println(e);
            return 0;
        }
//        Files的静态方法适合用Path对象，与文件有关的异常适配的可以用，IllegaArgumentException,FileNotFoundException,IoException等

        List<Path> paths=Files.list(path1).toList();

        for (Path item : paths) {
            try {
                List<Path> pathlist = Files.list(item).toList();
                for (Path item1 : pathlist) {
                    artist_image artistImage = new artist_image();
                    //对拿到的路径处理，才能得到作者名字，对字符串处理
                    Integer position= item.toString().lastIndexOf("\\");
                    String author=item.toString().substring(position+1);
                    artistImage.setAuthor(author);

                    artistImage.setTime(new Date());//new Date()获取时间
                    artistImage.setCategory("cosplay");
                    artistImage.setLikes(0);
//                    看情况的title设置
                    Integer index=item.toString().lastIndexOf("\\");
                    String title=item.toString().substring(index+1);
                    artistImage.setTitle(title);
                    try {
                        artistImage.setHeight(ImageIO.read(item1.toFile()).getHeight());
                        //item1才是现在的处理对象
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }
                    try {
                        String objectKey = "image/" + item1.getFileName().toString();//加上image/保存到一个目录下好管理
                        artistImage.setUrl(Oss.upload(item1,objectKey));
//                        MultipartFile 通常表示前端通过 HTTP 上传的文件；而你现在导入的是本机图片，Files.newInputStream(item1) 得到的是 InputStream。它们不是同一种类型，强制转换不会把输入流变成 MultipartFile。
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }
                    Image_mp.updateImage(artistImage);
                    datanumber++;
                }

                } catch(IOException e){
                    throw new RuntimeException(e);
                }

            //要先声明对象，@Data没用静态修饰符static
        }

//        Files.newInputStream(path)
//        newoutput和newinput是由Files对象提供的,才打开文件，创建读取通道。创建流也不等于已经读完整张图片；后续 read() 或 OSS SDK 使用这个流时才读取内容。流文件可以直接（Mutilpartfile）转换

      return datanumber;
    }


}

