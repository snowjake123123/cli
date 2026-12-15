package com.huake.erp.edm.dao;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.edm.entity.EdmEmailCampaignRecipient;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 邮件营销活动收件人表(EdmEmailCampaignRecipient)表数据库访问层
 *
 * @author makejava
 * @since 2024-07-03
 */
@Mapper
public interface EdmEmailCampaignRecipientMapper extends BaseMapper<EdmEmailCampaignRecipient> {

    /**
     * 通过ID查询单条数据
     *
     * @param id 主键
     * @return 实例对象
     */
    EdmEmailCampaignRecipient getEdmEmailCampaignRecipientById(@Param("id") Long id);

    /**
     * 查询指定行数据
     *
     * @param edmEmailCampaignRecipient 查询条件
     * @return 对象列表
     */
    List<EdmEmailCampaignRecipient> getEdmEmailCampaignRecipientList(@Param("edmEmailCampaignRecipient") EdmEmailCampaignRecipient edmEmailCampaignRecipient);

}

