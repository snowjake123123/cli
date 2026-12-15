package com.huake.erp.edm.dao.umail;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaignGroupMember;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailCampaignCustomerGroupPageReq;
import com.huake.erp.model.edm.vo.umail.resp.EdmUmailCustomerGroupDownListVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * UMail活动客群快照 Mapper接口
 *
 * @author lwk
 * @since 2025-03-16
 */
@Mapper
public interface EdmUmailCampaignGroupMemberMapper extends BaseMapper<EdmUmailCampaignGroupMember> {

    @DataScope(tableAlias = "eucg", tableColumn = "create_by", isSubLastQuota = true)
    Page<EdmUmailCustomerGroupDownListVo> getCustomerGroupPage(Page<EdmUmailCustomerGroupDownListVo> edmUmailCustomerGroupPage, @Param("req") EdmUmailCampaignCustomerGroupPageReq req);

    /**
     * 按活动ID物理删除（绕过 @TableLogic）
     */
    void physicalDeleteByCampaignIds(@Param("campaignIds") List<Long> campaignIds);

    void physicalDeleteByCondition(@Param("campaignId") Long campaignId,
                                   @Param("sources") java.util.List<Integer> sources);

    Page<EdmUmailCampaignGroupMember> getRecipientMemberPage(Page<EdmUmailCampaignGroupMember> edmUmailCustomerGroupPage,
                                                             @Param("req") EdmUmailCampaignCustomerGroupPageReq req);

    void insertAllBatch(@Param("list") List<EdmUmailCampaignGroupMember> list);

    List<EdmUmailCampaignGroupMember> getRecipientMemberPage(@Param("req") EdmUmailCampaignCustomerGroupPageReq req);

    List<String> getCustomerGroupName(@Param("campaignId") Long campaignId);
}
