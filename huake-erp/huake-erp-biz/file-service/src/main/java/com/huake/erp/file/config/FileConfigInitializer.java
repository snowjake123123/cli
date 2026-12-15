package com.huake.erp.file.config;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;

/**
 * 文件配置初始化器
 *
 * @author xiaokang
 * @since 2025-11-26
 */
@Component
@RequiredArgsConstructor
public class FileConfigInitializer {

    private final FileProperties properties;

    @PostConstruct
    public void init() {
        FileConfig.FILE_TYPE = properties.getFileType();

        FileConfig.MINIO_URL = properties.getMinioUrl();
        FileConfig.MINIO_BUCKET_NAME = properties.getMinioBucketName();
        FileConfig.MINIO_ACCESS_KEY = properties.getMinioAccessKey();
        FileConfig.MINIO_SECRET_KEY = properties.getMinioSecretKey();

        FileConfig.OSS_ACCESS_KEY_ID = properties.getOssAccessKeyId();
        FileConfig.OSS_ACCESS_KEY_SECRET = properties.getOssAccessKeySecret();
        FileConfig.OSS_STS_ENDPOINT = properties.getOssStsEndpoint();
        FileConfig.OSS_ENDPOINT = properties.getOssEndpoint();
        FileConfig.OSS_DEFAULT_BUCKET_NAME = properties.getOssDefaultBucketName();
        FileConfig.OSS_ROLE_ARN = properties.getOssRoleArn();
        FileConfig.OSS_ROLE_SESSION_NAME = properties.getOssRoleSessionName();
        FileConfig.OSS_INTERNAL = properties.getOssInternal();
        FileConfig.OSS_REGION = properties.getOssRegion();
        FileConfig.OSS_POLICY = properties.getOssPolicy();
        FileConfig.OSS_EXTERNAL_NET = properties.getOssExternalNet();

        FileConfig.DEFAULT_FILE_SIZE = properties.getDefaultFileSize();
        FileConfig.LARGE_FILE_SIZE = properties.getLargeFileSize();

        FileConfig.DEFAULT_DAYS = properties.getDefaultDays();
    }
}

