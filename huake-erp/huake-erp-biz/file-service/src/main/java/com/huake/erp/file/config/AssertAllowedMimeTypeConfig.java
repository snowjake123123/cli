package com.huake.erp.file.config;

import cn.hutool.core.text.CharSequenceUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * 允许上传的多媒体类型配置文件
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-05-13
 */
@Configuration
public class AssertAllowedMimeTypeConfig {

    @Value("${file.assert.allowed.mime.type.images}")
    private String images;

    @Value("${file.assert.allowed.mime.type.doc}")
    private String doc;

    @Value("${file.assert.allowed.mime.type.compression}")
    private String compression;

    @Value("${file.assert.allowed.mime.type.video}")
    private String video;

    @Value("${file.assert.allowed.mime.type.additional}")
    private String additional;

    @Value("${file.assert.allowed.mime.type.audio}")
    private String audio;

    @Bean
    public String[] getDefaultAllowedExtension() {
        Set<String> extensions = new HashSet<>();
        addExtensionsIfNotBlank(extensions, images);
        addExtensionsIfNotBlank(extensions, doc);
        addExtensionsIfNotBlank(extensions, compression);
        addExtensionsIfNotBlank(extensions, additional);
        addExtensionsIfNotBlank(extensions, audio);
        addExtensionsIfNotBlank(extensions, video);
        return extensions.toArray(String[]::new);
    }

    private static void addExtensionsIfNotBlank(Set<String> extensions, String extensionsStr) {
        if (CharSequenceUtil.isNotBlank(extensionsStr)) {
            extensions.addAll(Arrays.asList(extensionsStr.split(",")));
        }
    }

}

