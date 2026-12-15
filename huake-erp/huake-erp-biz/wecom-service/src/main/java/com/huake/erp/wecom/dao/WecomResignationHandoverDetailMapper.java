package com.huake.erp.wecom.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.wecom.entity.WecomResignationHandoverDetail;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;


/**
 * 企微离职客户继承明细数据访问层。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Mapper
public interface WecomResignationHandoverDetailMapper
        extends JhBaseMapper<WecomResignationHandoverDetail> {

    /**
     * 写入客户接替明细快照。
     */
    int insertDetail(@Param("detail") WecomResignationHandoverDetail detail);

    /**
     * 批量插入离职交接客户明细。
     */
    int insertDetailBatch(@Param("details") List<WecomResignationHandoverDetail> details);

    /**
     * 查询任务全部客户明细。
     */
    @InterceptorIgnore(tenantLine = "true")
    List<WecomResignationHandoverDetail> selectByTask(
            @Param("handoverTaskId") Long handoverTaskId,
            @Param("tenantId") Long tenantId);

    /**
     * 查询任务内尚待提交的客户明细。
     */
    @InterceptorIgnore(tenantLine = "true")
    List<WecomResignationHandoverDetail> selectPendingByTask(
            @Param("handoverTaskId") Long handoverTaskId,
            @Param("tenantId") Long tenantId,
            @Param("pendingStatus") Integer pendingStatus);

    /**
     * 查询任务内已提交或等待接替的客户明细。
     */
    @InterceptorIgnore(tenantLine = "true")
    List<WecomResignationHandoverDetail> selectPollingByTask(
            @Param("handoverTaskId") Long handoverTaskId,
            @Param("tenantId") Long tenantId,
            @Param("submittedStatus") Integer submittedStatus,
            @Param("waitingStatus") Integer waitingStatus);

    /**
     * 查询允许管理员重试的失败明细。
     */
    List<WecomResignationHandoverDetail> selectRetryableByTask(
            @Param("handoverTaskId") Long handoverTaskId,
            @Param("tenantId") Long tenantId);

    /**
     * 按明细主键、任务和租户读取客户明细。
     */
    @InterceptorIgnore(tenantLine = "true")
    WecomResignationHandoverDetail selectByIdAndTask(
            @Param("handoverDetailId") Long handoverDetailId,
            @Param("handoverTaskId") Long handoverTaskId,
            @Param("tenantId") Long tenantId);

    /**
     * 按企微external_userid定位任务明细。
     */
    @InterceptorIgnore(tenantLine = "true")
    WecomResignationHandoverDetail selectByExternalUserId(
            @Param("handoverTaskId") Long handoverTaskId,
            @Param("externalUserId") String externalUserId,
            @Param("tenantId") Long tenantId);

    /**
     * 更新单条客户接替与ERP分管人处理状态。
     */
    @InterceptorIgnore(tenantLine = "true")
    int updateDetail(@Param("detail") WecomResignationHandoverDetail detail);
}
