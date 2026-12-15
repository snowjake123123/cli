package com.huake.erp.business.vo.resp;

import lombok.Getter;
import lombok.Setter;

/**
 * 单条聊天消息阅读汇总。
 */
@Getter
@Setter
public class BizChatMessageReceiptSummaryVo {

    private Long messageId;

    private Integer receiptCount;

    private Integer recipientCount;

    private Integer readCount;

    private Integer unreadCount;
}
