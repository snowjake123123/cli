package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.BizChatMessageReceipt;
import com.huake.erp.business.vo.resp.BizChatMessageReceiptSummaryVo;
import com.huake.erp.business.vo.resp.BizChatMessageReceiptUserVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface BizChatMessageReceiptMapper extends BaseMapper<BizChatMessageReceipt> {

    @InterceptorIgnore(tenantLine = "true")
    int batchInsert(@Param("list") List<BizChatMessageReceipt> list);

    @InterceptorIgnore(tenantLine = "true")
    int markAllRead(@Param("tenantId") Long tenantId,
                    @Param("orgId") Long orgId,
                    @Param("groupId") Long groupId,
                    @Param("userId") Long userId);

    @InterceptorIgnore(tenantLine = "true")
    List<BizChatMessageReceiptSummaryVo> summaries(@Param("tenantId") Long tenantId,
                                                   @Param("orgId") Long orgId,
                                                   @Param("senderId") Long senderId,
                                                   @Param("messageIds") List<Long> messageIds);

    @InterceptorIgnore(tenantLine = "true")
    List<BizChatMessageReceiptUserVo> users(@Param("tenantId") Long tenantId,
                                            @Param("orgId") Long orgId,
                                            @Param("messageId") Long messageId,
                                            @Param("senderId") Long senderId);

    @InterceptorIgnore(tenantLine = "true")
    List<Long> recipientUserIds(@Param("tenantId") Long tenantId,
                                @Param("orgId") Long orgId,
                                @Param("messageId") Long messageId,
                                @Param("senderId") Long senderId);
}
