package com.huake.erp.common.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.entity.ArchiveContactVO;
import com.huake.erp.common.entity.ChatRecordQueryDTO;
import com.huake.erp.common.entity.ChatRecordVO;
import com.huake.erp.common.entity.WhatsAppAccountVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ChatRelationMapper {

    // 查询聊天记录（分页）
    List<ChatRecordVO> selectChatRecords(@Param("page") Page<ChatRecordVO> page,
                                         @Param("query") ChatRecordQueryDTO query);

    // 统计聊天记录数量
    Long countChatRecords(@Param("query") ChatRecordQueryDTO query);


    // 查询档案联系人列表
    List<ArchiveContactVO> selectArchiveContacts(
            @Param("customerName") String customerName,
            @Param("contactName") String contactName,
            @Param("tenantId") Long tenantId,
            @Param("orgId") Long orgId);

    // 查询WhatsApp账号列表
    List<WhatsAppAccountVO> selectWhatsAppAccounts(
            @Param("accountNo") String accountNo,
            @Param("accountType") String accountType,
            @Param("tenantId") Long tenantId);
}
