package com.huake.erp.common.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.entity.ArchiveContactVO;
import com.huake.erp.common.entity.ChatRecordQueryDTO;
import com.huake.erp.common.entity.ChatRecordVO;
import com.huake.erp.common.entity.WhatsAppAccountVO;

import java.util.List;
import java.util.Map;

public interface ChatRelationService {

    /**
     * 查询聊天记录分页列表
     */
    Page<ChatRecordVO> getChatRecordsPage(ChatRecordQueryDTO query);

    /**
     * 查询聊天记录列表（不分页）
     */
    List<ChatRecordVO> getChatRecordsList(ChatRecordQueryDTO query);

    /**
     * 获取档案联系人列表
     */
    List<ArchiveContactVO> getArchiveContacts(String customerName, String contactName);

    /**
     * 获取WhatsApp账号列表
     */
    List<WhatsAppAccountVO> getWhatsAppAccounts(String accountNo, String accountType);


    /**
     * 清空聊天记录查询条件
     */
    ChatRecordQueryDTO clearQueryConditions();

    Map<String, Object> getMessageDetail(Long messageId, Long accountId);
}
