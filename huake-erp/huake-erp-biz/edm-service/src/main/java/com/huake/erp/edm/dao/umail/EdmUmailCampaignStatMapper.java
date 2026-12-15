package com.huake.erp.edm.dao.umail;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaignStat;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * UMail活动统计 Mapper接口
 *
 * @author lwk
 * @since 2025-03-16
 */
@Mapper
public interface EdmUmailCampaignStatMapper extends BaseMapper<EdmUmailCampaignStat> {

    /**
     * 根据ID查询（忽略租户）
     * 供xxl-job定时任务调用
     *
     * @param id 主键ID
     * @return 实体
     */
    @InterceptorIgnore(tenantLine = "true")
    EdmUmailCampaignStat getByIdWithoutTenant(@Param("id") Long id);

    /**
     * 插入或更新（忽略租户）
     * 供xxl-job定时任务调用
     *
     * @param entity 实体
     * @return 影响行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int insertOrUpdateWithoutTenant(EdmUmailCampaignStat entity);

    /**
     * 按活动ID物理删除（绕过 @TableLogic）
     */
    void physicalDeleteByCampaignIds(@Param("campaignIds") List<Long> campaignIds);
}
