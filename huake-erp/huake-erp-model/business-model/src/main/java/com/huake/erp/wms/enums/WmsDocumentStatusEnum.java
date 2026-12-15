package com.huake.erp.wms.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 拣配包装单 检验状态枚举
 *
 * @author jiangzc
 * @since 2023-05-04
 */
@Getter
@AllArgsConstructor
public enum WmsDocumentStatusEnum {


    UN_DOCUMENT(0, "未制单"),
    DOCUMENTED(1, "已制单");


    private final Integer value;

    private final String desc;
}
