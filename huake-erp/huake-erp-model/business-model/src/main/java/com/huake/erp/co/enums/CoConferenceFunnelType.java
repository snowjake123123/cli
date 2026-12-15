package com.huake.erp.co.enums;

import lombok.Getter;

/**
 * 会议管理漏斗数据类型枚举类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-05-21
 */
@Getter
public enum CoConferenceFunnelType {

    MEETING_TYPE(0, "会议类型"),
    HOST(1, "主持人"),
    DEPT(2, "部门"),
    SIGNER(3, "签发人"),
    CREATOR(4, "创建人");

    private final Integer code;

    private final String desc;

    CoConferenceFunnelType(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

}
