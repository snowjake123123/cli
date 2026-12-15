package com.huake.erp.mail.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.mail.entity.MailSingleShowDetail;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 群发单显发送明细表(MailSingleShowDetail)表数据库访问层
 *
 * @author xiaokang
 * @since 2026-07-03
 */
@Mapper
public interface MailSingleShowDetailMapper extends BaseMapper<MailSingleShowDetail> {

    /**
     * 根据主邮件id查询全部发送明细(按创建时间升序)
     *
     * @param mailId 主邮件id
     * @return 明细列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<MailSingleShowDetail> listByMailId(@Param("mailId") Long mailId);

    /**
     * 根据主邮件id统计某发送状态的数量
     *
     * @param mailId     主邮件id
     * @param sendStatus 发送状态
     * @return 数量
     */
    @InterceptorIgnore(tenantLine = "true")
    int countByMailIdAndStatus(@Param("mailId") Long mailId, @Param("sendStatus") Integer sendStatus);

    @InterceptorIgnore(tenantLine = "true")
    List<Long> selectDueDetailIds(@Param("limit") int limit);

    @InterceptorIgnore(tenantLine = "true")
    MailSingleShowDetail selectByIdIgnoreTenant(@Param("id") Long id);

    @InterceptorIgnore(tenantLine = "true")
    int claim(@Param("id") Long id, @Param("claimToken") String claimToken,
              @Param("leaseOwner") String leaseOwner, @Param("leaseSeconds") int leaseSeconds);

    @InterceptorIgnore(tenantLine = "true")
    MailSingleShowDetail selectClaimed(@Param("id") Long id, @Param("claimToken") String claimToken);

    @InterceptorIgnore(tenantLine = "true")
    int markSending(@Param("id") Long id, @Param("claimToken") String claimToken,
                    @Param("fenceVersion") Long fenceVersion);

    @InterceptorIgnore(tenantLine = "true")
    int renewLease(@Param("id") Long id, @Param("claimToken") String claimToken,
                   @Param("fenceVersion") Long fenceVersion,
                   @Param("leaseSeconds") int leaseSeconds);

    @InterceptorIgnore(tenantLine = "true")
    int complete(@Param("id") Long id, @Param("claimToken") String claimToken,
                 @Param("fenceVersion") Long fenceVersion, @Param("state") String state,
                 @Param("sendStatus") Integer sendStatus, @Param("messageId") String messageId,
                 @Param("errorMsg") String errorMsg, @Param("retryCount") Integer retryCount);

    @InterceptorIgnore(tenantLine = "true")
    int releaseClaim(@Param("id") Long id, @Param("claimToken") String claimToken);

    @InterceptorIgnore(tenantLine = "true")
    int deferForLoad(@Param("id") Long id, @Param("claimToken") String claimToken,
                     @Param("delaySeconds") Integer delaySeconds, @Param("reason") String reason);

    @InterceptorIgnore(tenantLine = "true")
    int makeFirstDue(@Param("taskId") Long taskId, @Param("revisionNo") Integer revisionNo);

    @InterceptorIgnore(tenantLine = "true")
    int makeNextDue(@Param("taskId") Long taskId, @Param("revisionNo") Integer revisionNo,
                    @Param("afterSequence") Integer afterSequence, @Param("delaySeconds") Integer delaySeconds);

    @InterceptorIgnore(tenantLine = "true")
    int replaceRevision(@Param("taskId") Long taskId, @Param("revisionNo") Integer revisionNo,
                        @Param("state") String state);

    @InterceptorIgnore(tenantLine = "true")
    List<MailSingleShowDetail> listCurrentByTask(@Param("taskId") Long taskId,
                                                @Param("revisionNo") Integer revisionNo);

    @InterceptorIgnore(tenantLine = "true")
    int countTaskState(@Param("taskId") Long taskId, @Param("revisionNo") Integer revisionNo,
                       @Param("state") String state);

    @InterceptorIgnore(tenantLine = "true")
    int recoverStaleClaimed();

    @InterceptorIgnore(tenantLine = "true")
    int markStaleSendingUnknown();

    @InterceptorIgnore(tenantLine = "true")
    List<MailSingleShowDetail> selectStaleSending();

    @InterceptorIgnore(tenantLine = "true")
    int markStaleSendingUnknownOne(@Param("id") Long id, @Param("fenceVersion") Long fenceVersion);
}
