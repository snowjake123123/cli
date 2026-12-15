package com.huake.erp.crm.vo.req;

import io.swagger.annotations.ApiModel;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

@Getter
@Setter
@ApiModel(value = "CrmChatRecordReqVo", description = "客户沟通记录入参实体类")
public class CrmChatRecordReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1566457410510361968L;

    // 档案联系人名称
    private String contactName;
    // 档案联系人ID
    private Long contactId;
    // 账号类型
    private String accountType;
    // WhatsApp账号
    private String chatNumber;
    // 单据类型（58/59/60/61）
    private Long billType;
    private Long billId;
    // 租户ID（上下文自动填充）
    private Long tenantId;
    // 组织ID（上下文自动填充）
    private Long orgId;
}
