package com.huake.erp.edm.dao.umail;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaignVariableConfig;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * UMail活动关联变量 Mapper接口
 *
 * @author lwk
 * @since 2025-03-16
 */
@Mapper
public interface EdmUmailCampaignVariableConfigMapper extends BaseMapper<EdmUmailCampaignVariableConfig> {

    /**
     * 按模板ID列表物理删除（绕过 @TableLogic）
     */
    void physicalDeleteByTemplateIds(@Param("templateIds") List<Long> templateIds);
}
