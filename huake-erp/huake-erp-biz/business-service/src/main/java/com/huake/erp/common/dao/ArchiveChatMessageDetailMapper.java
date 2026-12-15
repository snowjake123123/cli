package com.huake.erp.common.dao;


import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.common.entity.ArchiveChatMessageDetail;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ArchiveChatMessageDetailMapper extends BaseMapper<ArchiveChatMessageDetail> {
    /**
     * 批量插入消息明细（忽略重复，避免唯一索引冲突）
     *
     * @param list 消息明细列表
     */
    @InterceptorIgnore(tenantLine = "true")
    void batchInsertIgnore(@Param("list") List<ArchiveChatMessageDetail> list);

    /**
     * 查询主表关联的未同步消息明细
     *
     * @param mainId     主表ID
     * @param serialized 会话id
     * @param accountId  账号ID
     * @param tenantId   租户ID
     * @param orgId      组织ID
     * @return 未同步的消息明细
     */
    @InterceptorIgnore(tenantLine = "true")
    List<ArchiveChatMessageDetail> selectUnSyncMessageDetail(
            @Param("mainId") Long mainId,
            @Param("serialized") String serialized,
            @Param("accountId") Long accountId,
            @Param("tenantId") Long tenantId,
            @Param("orgId") Long orgId
    );
}
