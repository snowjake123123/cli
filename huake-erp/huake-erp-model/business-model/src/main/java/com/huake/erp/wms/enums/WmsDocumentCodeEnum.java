package com.huake.erp.wms.enums;

import lombok.Getter;

/**
 * 单证类型枚举
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-12-01
 */
@Getter
public enum WmsDocumentCodeEnum {

    /**
     * 单证类型枚举
     */
    CIQ(0, "(A)检验检疫"),
    EL(1, "(B)电子底账"),
    ESEPC(2, "(E)濒危物种允许出口证明书"),
    ELFDIAT(3, "(3)两用物项和技术出口许可证"),
    EP(4, "(4)出口许可证");

    private final Integer code;

    private final String desc;

    WmsDocumentCodeEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

}
