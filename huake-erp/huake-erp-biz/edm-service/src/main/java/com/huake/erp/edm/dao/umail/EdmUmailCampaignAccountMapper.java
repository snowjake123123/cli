package com.huake.erp.edm.dao.umail;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaignAccount;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 邮件营销-活动发件账号 Mapper
 *
 * @author 杨海生
 * @since 2026-03-23
 */
@Mapper
public interface EdmUmailCampaignAccountMapper extends BaseMapper<EdmUmailCampaignAccount> {

    /**
     * 按活动ID物理删除（绕过 @TableLogic）
     */
    void physicalDeleteByCampaignIds(@Param("campaignIds") List<Long> campaignIds);
}
