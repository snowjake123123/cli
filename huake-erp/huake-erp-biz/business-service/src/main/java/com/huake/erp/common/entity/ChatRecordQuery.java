package com.huake.erp.common.entity;

import java.util.Date;

public class ChatRecordQuery {
    private Long contactId; // 档案联系人ID
    private String accountType; // 账号类型，如WhatsApp
    private String accountNo; // 账号，如Yinuechanpin_001
    private String whatsappNumber; // WhatsApp号码
    private Long customerId; // 客户ID（可选）
    private Long tenantId;
    private Long orgId;
    // 分页参数
    private Integer pageNum = 1;
    private Integer pageSize = 20;
    // 时间范围
    private Date startTime;
    private Date endTime;
    // 省略getter和setter
}
