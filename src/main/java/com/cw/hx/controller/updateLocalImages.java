package com.cw.hx.controller;
import com.cw.hx.pojo.Resultful;
import com.cw.hx.service.impl.load_images_original;
import com.cw.hx.utils.oss;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/updateOriginalImages")
//不用service和mapper层
//接口就是对应到网页的，想初始化本地的图片到oss，然后又保存到mysql只能另外程序实现
public class updateLocalImages {
    @Autowired
    private com.cw.hx.social.SocialSchema socialSchema;
    @Autowired
    private load_images_original load_ser;
    @Value("${aliyun.oss.readPath}")
    private  String path;
    @Autowired
    private com.cw.hx.social.SocialService socialService;

    @GetMapping
    public Resultful  update_image(@RequestAttribute("userId") long userId) throws Exception{
        socialService.requireAdmin(userId);
        //path设置保存文件的后缀名等价于 objectKey 是 OSS 中的完整文件名，例如 images/abc123.jpg,还有是重请求头获取不是路径占位获取的

        Integer datanumber=load_ser.update_original_images(path);
          socialSchema.syncCatalog();
          return Resultful.success("加载了"+datanumber+"张图片");
//        return Resultful.success("加载了{}张图片",datanumber);不能这样写，只有slef4支持占位符的写法
//        .formatted()（Java 15+）
//        return Resultful.success("加载了%d张图片".formatted(datanumber));可以这样用占位符加String的formatterd函数实现
    }



}
