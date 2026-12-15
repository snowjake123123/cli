package com.huake.erp.file.config;

import lombok.Data;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;


/**
 * 文件配置属性
 *
 * @author xiaokang
 * @since 2025-11-26
 */
@Data
@Configuration
public class FileProperties {

    @Value("${file.type}")
    private String fileType;

    @Value("${minio.url}")
    private String minioUrl;

    @Value("${minio.bucketName}")
    private String minioBucketName;

    @Value("${minio.accessKey}")
    private String minioAccessKey;

    @Value("${minio.secretKey}")
    private String minioSecretKey;


    @Value("${oss.accessKeyId}")
    private String ossAccessKeyId;

    @Value("${oss.accessKeySecret}")
    private String ossAccessKeySecret;

    @Value("${oss.stsEndpoint}")
    private String ossStsEndpoint;

    @Value("${oss.endpoint}")
    private String ossEndpoint;

    @Value("${oss.default.bucket.name}")
    private String ossDefaultBucketName;

    @Value("${oss.roleArn}")
    private String ossRoleArn;

    @Value("${oss.roleSessionName}")
    private String ossRoleSessionName;

    @Value("${oss.internal}")
    private String ossInternal;

    @Value("${oss.region}")
    private String ossRegion;

    @Value("${oss.policy}")
    private String ossPolicy;

    @Value("${oss.externalNet}")
    private String ossExternalNet;


    @Value("${file.default.size}")
    private long defaultFileSize;

    @Value("${file.large.size}")
    private long largeFileSize;

    @Value("${file.delete.day:90}")
    private int defaultDays;

}




