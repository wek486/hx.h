package com.cw.hx.utils;

import com.aliyun.sdk.service.oss2.OSSClient;
import com.aliyun.sdk.service.oss2.credentials.EnvironmentVariableCredentialsProvider;
import com.aliyun.sdk.service.oss2.models.PutObjectRequest;
import com.aliyun.sdk.service.oss2.models.PutObjectResult;
import com.aliyun.sdk.service.oss2.transport.BinaryData;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

@Component
public class oss {

    @Value("${aliyun.oss.region}")
    private String region;

    @Value("${aliyun.oss.bucket}")
    private String bucket;

    public String upload(Path path, String objectKey) throws Exception {

        //       对于前端的mutilpartfiles才能用下面这个
//        if (file == null || file.isEmpty()) {
//            throw new IllegalArgumentException("上传图片不能为空");
//        }
        // 原来
       try {
           if (path == null || !Files.isRegularFile(path) || Files.size(path) == 0) {
               throw new IllegalArgumentException("上传文件不存在或为空");
           }


           if (objectKey == null || objectKey.isBlank()) {
               throw new IllegalArgumentException("OSS 文件名不能为空");
           }
       }catch (IllegalArgumentException e){
           throw new RuntimeException("图片文件上传路径有问题");

       }
        try (
                OSSClient client = OSSClient.newBuilder()
                        .credentialsProvider(
                                new EnvironmentVariableCredentialsProvider()
                        )
                        .region(region)
                        .build();

                InputStream inputStream = Files.newInputStream(path)
        ) {

            PutObjectResult result = client.putObject(
                    PutObjectRequest.newBuilder()
                            .bucket(bucket)
                            .key(objectKey)
                            .body(BinaryData.fromStream(inputStream))
                            .build()
            );

            return "https://" + bucket + ".oss-" + region + ".aliyuncs.com/" + objectKey;//记得看标准的oss存储图片的url，不要少东西
        }
    }
}
