package com.huake.erp.edm.service.umail;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.edm.dao.umail.EdmUmailCampaignGroupMemberMapper;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.EdmUmailErrorCode;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaign;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaignGroupMember;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailCampaignCustomerGroupPageReq;
import com.huake.erp.model.edm.vo.umail.resp.EdmUmailCustomerGroupDownListVo;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * UMail营销活动收件人支撑服务
 *
 * @author lwk
 * @since 2026-03-27
 */
@Slf4j
@Service
public class EdmUmailCampaignGroupMemberService extends ServiceImpl<EdmUmailCampaignGroupMemberMapper, EdmUmailCampaignGroupMember> {

    @Resource
    private EdmUmailCampaignService campaignService;

    public Page<EdmUmailCustomerGroupDownListVo> getCustomerGroupPage(EdmUmailCampaignCustomerGroupPageReq req) {
        EdmUmailCampaign edmUmailCampaign = validateAndEnrichRequest(req);
        Page<EdmUmailCustomerGroupDownListVo> edmUmailCustomerGroupPage = new Page<>(req.getPageNum(), req.getPageSize());
        return baseMapper.getCustomerGroupPage(edmUmailCustomerGroupPage, req);
    }

    public Page<EdmUmailCampaignGroupMember> getCampaignCustomRecipients(EdmUmailCampaignCustomerGroupPageReq req) {
        EdmUmailCampaign edmUmailCampaign = validateAndEnrichRequest(req);
        Page<EdmUmailCampaignGroupMember> edmUmailCustomerGroupPage = new Page<>(req.getPageNum(), req.getPageSize());
        if (edmUmailCampaign.getRecipientType() == 1) {
            return edmUmailCustomerGroupPage;
        }
        return baseMapper.getRecipientMemberPage(edmUmailCustomerGroupPage, req);
    }

    public List<EdmUmailCampaignGroupMember> getCampaignImportRecipients(EdmUmailCampaignCustomerGroupPageReq req) {
        EdmUmailCampaign edmUmailCampaign = validateAndEnrichRequest(req);
        if (edmUmailCampaign.getRecipientType() == 1) {
            return Collections.emptyList();
        }
        return baseMapper.getRecipientMemberPage(req);
    }

    private EdmUmailCampaign validateAndEnrichRequest(EdmUmailCampaignCustomerGroupPageReq req) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (Objects.isNull(req.getCampaignId())) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        EdmUmailCampaign campaign = campaignService.getById(req.getCampaignId());
        if (Objects.isNull(campaign)) {
            throw new ServiceException(EdmUmailErrorCode.CAMPAIGN_NOT_EXIST);
        }
        req.setOrgId(user.getOrgId());
        req.setUserId(user.getUserId());
        return campaign;
    }
}
