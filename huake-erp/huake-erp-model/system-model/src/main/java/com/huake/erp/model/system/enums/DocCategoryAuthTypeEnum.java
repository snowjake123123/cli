package com.huake.erp.model.system.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 仓库类型
 *
 * @author wangkai
 * @since 2023-09-15
 */
@Getter
@AllArgsConstructor
public enum DocCategoryAuthTypeEnum {
    PRODUCT_CATEGORY(4, "产品分类"),
    PUBLIC_DOC_CATEGORY(1, "公共文档分类"),

    PUBLIC_DOC(2, "公共文档"),

    PRODUCT_HANDBOOK(3, "产品手册"),
    ASSET_CATEGORY(5, "资产分类");

    private final int type;
    private final String description;
}
