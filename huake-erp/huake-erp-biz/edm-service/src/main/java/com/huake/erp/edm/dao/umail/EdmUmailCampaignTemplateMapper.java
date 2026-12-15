package com.huake.erp.edm.dao.umail;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaignTemplate;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * UMail活动关联模板 Mapper接口
 *
 * @author lwk
 * @since 2025-03-16
 */
@Mapper
public interface EdmUmailCampaignTemplateMapper extends BaseMapper<EdmUmailCampaignTemplate> {

    /**
     * 按活动ID物理删除（绕过 @TableLogic）
     */
    void physicalDeleteByCampaignIds(@Param("campaignIds") List<Long> campaignIds);
}
