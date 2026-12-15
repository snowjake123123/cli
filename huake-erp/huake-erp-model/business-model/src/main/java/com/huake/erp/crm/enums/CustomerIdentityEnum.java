package com.huake.erp.crm.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum CustomerIdentityEnum {

    //0：新客户，1:老客户
    NEW_CUSTOMER(0, "新客户"),
    OLD_CUSTOMER(1, "老客户");

    private Integer code;

    private String desc;
}
