package com.huake.erp.common.entity;

import lombok.Data;

import java.util.Date;

@Data
public class ChatRecordQueryDTO {
    // 档案联系人相关
    private Long contactId;           // 联系人ID
    private String contactName;       // 联系人姓名（模糊查询）

    // 账号类型相关
    private String accountType;       // 账号类型：whatsapp、wechat等

    // WhatsApp账号相关
    private String whatsappNumber;    // WhatsApp号码（精确匹配）
    private String accountNo;         // 账号（模糊查询）

    // 客户档案相关
    private Long customerId;          // 客户ID
    private String customerName;      // 客户名称（模糊查询）

    // 时间范围
    private Date startTime;           // 开始时间
    private Date endTime;             // 结束时间

    // 消息内容相关
    private String messageKeyword;    // 消息内容关键词

    // 消息类型
    private String messageType;       // 消息类型：text、image、audio等

    // 分页参数
    private Integer pageNum = 1;      // 当前页码
    private Integer pageSize = 20;    // 每页条数

    // 排序参数
    private String sortField = "timestamp"; // 排序字段
    private String sortOrder = "desc";      // 排序方向

    // 租户和组织
    private Long tenantId;            // 租户ID
    private Long orgId;               // 组织ID

    // 是否包含关联信息
    private Boolean includeRelationInfo = true; // 是否包含关联信息

    // 状态过滤
    private Integer relationStatus;   // 关联状态
    private Boolean isActive = true;  // 是否有效
}
