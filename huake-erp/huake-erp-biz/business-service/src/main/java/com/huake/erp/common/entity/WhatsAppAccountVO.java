package com.huake.erp.common.entity;


import lombok.Data;

import java.util.Date;

@Data
public class WhatsAppAccountVO {
    private Long accountId;           // 账号ID
    private String accountNo;         // 账号
    private String accountType;       // 账号类型
    private String displayName;       // 显示名称
    private String number;            // 电话号码
    private Integer accountStatus;    // 账号状态
    private String loginStatus;       // 登录状态
    private Date lastLoginTime;       // 最后登录时间
}
