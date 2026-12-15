package com.huake.erp.hr.enums.scheme;

import lombok.Getter;

/**
 * 绩效方案分发类型枚举类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-08-06
 */
@Getter
public enum PerfSchemeDistributeTypeEnum {

    IMMEDIATELY(0, "立即分发"),
    USER_DEFINED(1, "自定义");

    private final Integer val;

    private final String desc;

    PerfSchemeDistributeTypeEnum(Integer val, String desc) {
        this.val = val;
        this.desc = desc;
    }

}
