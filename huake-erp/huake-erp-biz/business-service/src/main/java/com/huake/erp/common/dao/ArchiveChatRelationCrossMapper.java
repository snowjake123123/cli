package com.huake.erp.common.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.common.entity.ArchiveMainChatRelation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

/**
 * 跨库查询档案主关联沟通数据
 */
@Mapper
public interface ArchiveChatRelationCrossMapper {

    /**
     * 跨库查询主关联WhatsApp沟通数据（支持指定同步日期）
     *
     * @param tenantId   租户ID
     * @param orgId      组织ID
     * @param targetDate 目标日期（未传时为当天，统计该日期前一天的数据）
     * @return 待同步数据列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<ArchiveMainChatRelation> selectMainChatData(
            @Param("tenantId") Long tenantId,
            @Param("orgId") Long orgId,
            @Param("chatContactId") Long chatContactId,
            @Param("targetDate") LocalDate targetDate // 新增：目标日期参数
    );

    @InterceptorIgnore(tenantLine = "true")
    List<Long> selectPrimaryChatContactIds(@Param("tenantId") Long tenantId, @Param("orgId") Long orgId);

    @InterceptorIgnore(tenantLine = "true")
    LocalDate selectEarliestMessageDateByChatContactId(@Param("tenantId") Long tenantId, @Param("orgId") Long orgId, @Param("chatContactId") Long chatContactId);
}
