package com.huake.erp.file.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

/**
 * @author xiaokang
 * @since 2023-01-12
 */
@Configuration
@Getter
@Setter
public class OssClientConfig {

    @Value("${oss.accessKeyId}")
    private String accessKeyId;

    @Value("${oss.accessKeySecret}")
    private String accessKeySecret;

    @Value("${oss.endpoint}")
    private String endpoint;

    @Value("${oss.stsEndpoint}")
    private String stsEndpoint;

    @Value("${oss.default.bucket.name}")
    private String bucket;

    @Value("${oss.roleArn}")
    private String roleArn;

    @Value("${oss.roleSessionName}")
    private String roleSessionName;

    @Value("${oss.internal}")
    private String internal;

    @Value("${oss.region}")
    private String region;

    @Value("${oss.policy}")
    private String policy;

    @Value("${oss.externalNet}")
    private String externalNet;

}



