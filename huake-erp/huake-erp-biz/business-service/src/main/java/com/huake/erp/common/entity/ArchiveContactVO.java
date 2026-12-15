package com.huake.erp.common.entity;


import lombok.Data;

@Data
public class ArchiveContactVO {
    private Long contactId;           // 联系人ID
    private String contactName;       // 联系人姓名
    private String duty;              // 职务
    private String customerName;      // 所属客户名称
    private Long customerId;          // 所属客户ID
    private Integer contactStatus;    // 联系人状态
    private Boolean isDefault;        // 是否默认联系人
}
