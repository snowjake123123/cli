package com.huake.erp.mail.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.mail.api.vo.MailVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

/**
 * 邮件跟进来源查询及同事务通知标志维护。
 *
 * @author 杨海生
 * @since 2026-10-29
 */
@Mapper
public interface MailFollowupMapper {

    /**
     * 原始邮件被永久删除时，批量收集依赖其正文的分发和线索来源。
     */
    List<MailVo> selectDerivedSources(@Param("mailIds") List<Long> mailIds, @Param("orgId") Long orgId);

    /**
     * 原子领取尚未登记的通知，同事务失败时回滚，避免重复生成 Outbox。
     */
    @InterceptorIgnore(tenantLine = "true")
    int markNotified(@Param("mailId") Long mailId, @Param("orgId") Long orgId, @Param("tenantId") Long tenantId);

    /**
     * 仅在转发实际成功后更新原信处理状态，重试不产生新的跟进事实。
     */
    @InterceptorIgnore(tenantLine = "true")
    int markForwardedOrigin(@Param("mailId") Long mailId, @Param("dispenseType") Integer dispenseType,
                            @Param("orgId") Long orgId, @Param("tenantId") Long tenantId);
}
