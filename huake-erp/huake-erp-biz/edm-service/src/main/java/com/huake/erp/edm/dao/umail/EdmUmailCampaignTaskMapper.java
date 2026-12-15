package com.huake.erp.edm.dao.umail;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaignTask;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * UMail活动任务 Mapper接口
 *
 * @author lwk
 * @since 2025-03-16
 */
@Mapper
public interface EdmUmailCampaignTaskMapper extends BaseMapper<EdmUmailCampaignTask> {


    /**
     * 查询待统计任务列表
     *
     * @return 列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<EdmUmailCampaignTask> selectTaskStat();

    /**
     * 查询列表（忽略租户）
     * 供xxl-job定时任务调用
     *
     * @param wrapper 查询条件
     * @return 列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<EdmUmailCampaignTask> selectListWithoutTenant(@Param("ew") Wrapper<EdmUmailCampaignTask> wrapper);

    /**
     * 根据ID更新（忽略租户）
     * 供xxl-job定时任务调用
     *
     * @param entity 实体
     * @return 影响行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int updateByIdWithoutTenant(@Param("et") EdmUmailCampaignTask entity);

    /**
     * 批量插入活动任务
     *
     * @param list 任务列表
     * @return 影响行数
     */
    int insertBatch(@Param("list") List<EdmUmailCampaignTask> list);

    /**
     * 显式记录最近一次分发异常信息，确保异常次数与错误信息同时落库
     *
     * @param taskId 任务ID
     * @param dispatchExceptionCount 异常次数
     * @param dispatchErrorMsg 异常信息
     * @param updateTime 更新时间
     * @return 影响行数
     */
    int recordDispatchException(@Param("taskId") Long taskId,
                                @Param("dispatchExceptionCount") Integer dispatchExceptionCount,
                                @Param("dispatchErrorMsg") String dispatchErrorMsg,
                                @Param("updateTime") Date updateTime);

    /**
     * 显式清空分发异常信息，避免 updateById 忽略 null 导致旧错误残留
     *
     * @param taskId 任务ID
     * @param updateTime 更新时间
     * @return 影响行数
     */
    int clearDispatchExceptionInfo(@Param("taskId") Long taskId, @Param("updateTime") Date updateTime);

    /**
     * 按活动ID物理删除（绕过 @TableLogic）
     */
    void physicalDeleteByCampaignIds(@Param("campaignIds") List<Long> campaignIds);
}
