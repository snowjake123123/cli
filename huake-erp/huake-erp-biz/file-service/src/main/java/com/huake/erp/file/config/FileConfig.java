package com.huake.erp.file.config;

/**
 * 文件配置
 *
 * @author xiaokang
 * @since 2025-09-12
 */
public class FileConfig {

    public static String FILE_TYPE;

    public static String MINIO_URL;
    public static String MINIO_BUCKET_NAME;
    public static String MINIO_ACCESS_KEY;
    public static String MINIO_SECRET_KEY;

    public static String OSS_ACCESS_KEY_ID;
    public static String OSS_ACCESS_KEY_SECRET;
    public static String OSS_STS_ENDPOINT;
    public static String OSS_ENDPOINT;
    public static String OSS_DEFAULT_BUCKET_NAME;
    public static String OSS_ROLE_ARN;
    public static String OSS_ROLE_SESSION_NAME;
    public static String OSS_INTERNAL;
    public static String OSS_REGION;
    public static String OSS_POLICY;
    public static String OSS_EXTERNAL_NET;

    public static long DEFAULT_FILE_SIZE;
    public static long LARGE_FILE_SIZE;

    public static int DEFAULT_DAYS;


    private FileConfig() {
    }

}
