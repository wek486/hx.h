package com.cw.hx.utils;

import com.aliyun.sdk.service.oss2.OSSClient;
import com.aliyun.sdk.service.oss2.credentials.EnvironmentVariableCredentialsProvider;
import com.aliyun.sdk.service.oss2.models.DeleteObjectRequest;
import com.aliyun.sdk.service.oss2.models.PutObjectRequest;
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
        if (path == null || !Files.isRegularFile(path) || Files.size(path) == 0 ||
                objectKey == null || objectKey.isBlank()) {
            throw new IllegalArgumentException("图片文件上传路径有问题");
        }
        try (InputStream input = Files.newInputStream(path)) {
            return put(input, Files.size(path), objectKey, null);
        }
    }

    public String upload(MultipartFile file, String objectKey, String contentType) throws Exception {
        try (InputStream input = file.getInputStream()) {
            return put(input, file.getSize(), objectKey, contentType);
        }
    }

    private String put(InputStream input, long length, String objectKey, String contentType) throws Exception {
        try (OSSClient client = client()) {
            var request = PutObjectRequest.newBuilder()
                    .bucket(bucket)
                    .key(objectKey)
                    .body(BinaryData.fromStream(input, length));
            if (contentType != null) request.contentType(contentType);
            client.putObject(request.build());
            return "https://" + bucket + ".oss-" + region + ".aliyuncs.com/" + objectKey;
        }
    }

    public void delete(String objectKey) throws Exception {
        try (OSSClient client = client()) {
            client.deleteObject(DeleteObjectRequest.newBuilder().bucket(bucket).key(objectKey).build());
        }
    }

    private OSSClient client() throws Exception {
        return OSSClient.newBuilder()
                .credentialsProvider(new EnvironmentVariableCredentialsProvider())
                .region(region)
                .build();
    }
}
