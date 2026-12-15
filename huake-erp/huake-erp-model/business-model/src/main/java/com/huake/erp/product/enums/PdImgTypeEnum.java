package com.huake.erp.product.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 产品指导价枚举
 *
 * @author heyangyang
 * @since 2024-04-23
 **/
@Getter
@AllArgsConstructor
public enum PdImgTypeEnum {

    AUTOMATICALLY_UPLOAD_MAIN_IMAGE(0, "自动上传主图"),
    PICTURE_DETAIL_MAP(1, "图片细节图"),
    SINGLE_PRODUCT_PACKAGE_DRAWING(2, "单品包装图");

    private final Integer imgType;

    private final String desc;

}
