package com.huake.erp.wecom.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.wecom.entity.WecomResignationHandoverArchive;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 企微离职交接ERP客户子项数据访问层。
 *
 * @author sunxk
 * @since 2026-08-18
 */
@Mapper
public interface WecomResignationHandoverArchiveMapper
        extends JhBaseMapper<WecomResignationHandoverArchive> {

    int insertArchive(@Param("archive") WecomResignationHandoverArchive archive);

    /**
     * 批量插入离职交接ERP档案快照。
     */
    int insertArchiveBatch(@Param("archives") List<WecomResignationHandoverArchive> archives);

    @InterceptorIgnore(tenantLine = "true")
    List<WecomResignationHandoverArchive> selectByDetail(
            @Param("handoverDetailId") Long handoverDetailId,
            @Param("tenantId") Long tenantId);

    @InterceptorIgnore(tenantLine = "true")
    List<WecomResignationHandoverArchive> selectByTask(
            @Param("handoverTaskId") Long handoverTaskId,
            @Param("tenantId") Long tenantId);

    @InterceptorIgnore(tenantLine = "true")
    int updateArchive(@Param("archive") WecomResignationHandoverArchive archive);

    /**
     * 重试已完成企微交接的历史任务时，将关联ERP客户重新置为待处理。
     */
    @InterceptorIgnore(tenantLine = "true")
    int resetOwnerStatusForRetry(@Param("handoverDetailId") Long handoverDetailId,
                                 @Param("tenantId") Long tenantId,
                                 @Param("pendingStatus") Integer pendingStatus,
                                 @Param("updateBy") Long updateBy,
                                 @Param("updateTime") java.util.Date updateTime);
}
