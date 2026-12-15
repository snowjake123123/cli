package com.huake.erp.common.tools.util;


import cn.hutool.core.io.FileUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.tika.Tika;

import java.util.Map;

/**
 * 根据文件名称获取文件contentType
 *
 * @author xiaokang
 * @since 2024-10-21
 */
@Slf4j
public final class ContentTypeUtils {
    /**
     * 浏览器播放器认的音频类型：Tika 对这几种给的是 audio/vnd.wave、audio/vorbis、audio/x-aac，部分浏览器不按它们播放
     */
    private static final Map<String, String> PLAYABLE_AUDIO = Map.of("wav", "audio/wav", "ogg", "audio/ogg", "aac", "audio/aac");


    /**
     * 根据文件名称获取文件contentType
     *
     * @param filePath 文件路径
     * @return contentType
     */
    public static String getContentType(String filePath) {
        String contentType = PLAYABLE_AUDIO.get(FileUtil.extName(filePath).toLowerCase());
        if (contentType != null) {
            return contentType;
        }
        contentType = "application/octet-stream";
        String fileName = FileUtil.getName(filePath);
        try {
            contentType = new Tika().detect(fileName);
        } catch (Exception e) {
            log.error("Tika().detect failed, objectName = {}", fileName);
        }
        return contentType;
    }

}
