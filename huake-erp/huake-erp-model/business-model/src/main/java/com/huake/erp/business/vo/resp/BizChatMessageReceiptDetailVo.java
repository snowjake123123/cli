package com.huake.erp.business.vo.resp;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 单条聊天消息阅读详情。
 */
@Getter
@Setter
public class BizChatMessageReceiptDetailVo {

    private Boolean receiptTracked = false;

    private Integer recipientCount = 0;

    private Integer readCount = 0;

    private Integer unreadCount = 0;

    private Boolean allRead = false;

    private List<BizChatMessageReceiptUserVo> readUsers = new ArrayList<>();

    private List<BizChatMessageReceiptUserVo> unreadUsers = new ArrayList<>();
}
