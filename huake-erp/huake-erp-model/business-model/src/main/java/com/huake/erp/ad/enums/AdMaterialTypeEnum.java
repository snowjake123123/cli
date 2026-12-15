package com.huake.erp.ad.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 广告素材类型枚举
 *
 * @author 苗朝府
 * @since 2026-07-24
 */
@Getter
@AllArgsConstructor
public enum AdMaterialTypeEnum {

    IMAGE("image", "图片"),
    VIDEO("video", "视频"),
    TEXT("text", "文本"),
    LINK("link", "链接");

    private final String code;
    private final String desc;
}
