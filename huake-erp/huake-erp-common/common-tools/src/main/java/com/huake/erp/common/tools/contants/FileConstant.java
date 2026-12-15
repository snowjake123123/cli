package com.huake.erp.common.tools.contants;

import com.huake.erp.common.tools.util.RedisKeyCacheUtil;

/**
 * @author xiaokang
 * @since 2023-01-13
 */
public final class FileConstant {

    public static final String FILE_OSS = "OSS";
    public static final String FILE_MINIO = "MINIO";

    /**
     * 默认的文件名最大长度 100
     */
    public static final int DEFAULT_FILE_NAME_LENGTH = 200;

    public static final int HTTP_READ_TIMEOUT = 5000;

    public static final int DOWNLOAD_BYTE_SIZE_2048 = 2048;

    public static final String FILE_TEMP = "temp:preview:";

    private static final String PREVIEW_FILE_TEMP = RedisKeyCacheUtil.PREFIX + FILE_TEMP + "%s";

    public static final String UPLOAD_STS_PREFIX = "upload:sts:";

    /**
     * 临时文件根目录：上传后还要加工的原始文件、处理中间文件、一次性生成文件都放在 temp/{用途}/ 下，
     * 不登记 sys_file、不计租户空间，超过 {@link #TEMP_RETENTION_DAYS} 天由定时任务删除（见《文件存储标准》）
     */
    public static final String TEMP_ROOT = "temp/";

    /**
     * 临时文件最长保留天数
     */
    public static final int TEMP_RETENTION_DAYS = 7;

    /**
     * 预览副本目录：每轮定时任务整目录清空
     */
    public static final String FILE_UPLOAD_TMP = TEMP_ROOT + "preview/";


    /**
     * 预览文件临时目录key
     *
     * @param md5Code 文件md5Code
     * @return 文件临时目录key
     */
    public static String getPreviewFileTempKey(String md5Code) {
        return String.format(PREVIEW_FILE_TEMP, md5Code);
    }

    private FileConstant() {
    }
}
