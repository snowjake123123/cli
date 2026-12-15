package com.huake.erp.edm.service.umail;

import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.edm.dao.umail.EdmUmailCampaignMapper;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaign;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailCampaignPageReq;
import com.huake.erp.user.service.IPanoramaService;
import org.springframework.stereotype.Service;

import java.util.Collections;

/**
 * 邮件营销活动查询服务类
 *
 * @author heyangyang
 * @since 2026-07-28
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.EDM_UMAIL_CAMPAIGN)
@Service
public class EdmUmailCampaignPermissionQueryService extends AbstractOrderQueryService<EdmUmailCampaignMapper, EdmUmailCampaign>
        implements IPanoramaService {

    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        EdmUmailCampaignPageReq req = new EdmUmailCampaignPageReq();
        req.setOrgId(permissionVo.getOrgId());
        req.setUserId(permissionVo.getUserId());
        req.setUserType(2);
        req.setIdList(Collections.singletonList(permissionVo.getOrderId()));
        return baseMapper.isPanoramaPermission(req);
    }
}
