package com.huake.erp.common.entity;

import com.huake.erp.model.base.vo.PageVO;
import lombok.Data;

import java.util.List;

/**
 * 主关联沟通记录查询条件
 */
@Data
public class ArchiveMainChatSearchVo extends PageVO {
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
    // 消息内容搜索关键词
    private String messageContent;
    // 账号集合
    private List<String> numberList;
}
