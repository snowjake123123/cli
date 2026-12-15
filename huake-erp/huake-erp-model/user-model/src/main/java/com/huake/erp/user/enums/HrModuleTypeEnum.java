package com.huake.erp.user.enums;

import lombok.Getter;

/**
 * HR 模块业务分类枚举
 *
 * @author lwk
 * @since 2026-06-05
 */
@Getter
public enum HrModuleTypeEnum {

    CHANNEL("CHANNEL", "职级通道"),
    LEVEL("LEVEL", "职级"),
    POST_SEQ("POST_SEQ", "岗位序列"),
    POST("POST", "岗位");

    /**
     * 业务分类代码
     */
    private final String code;

    /**
     * 业务分类描述
     */
    private final String name;

    HrModuleTypeEnum(String code, String name) {
        this.code = code;
        this.name = name;
    }

}
