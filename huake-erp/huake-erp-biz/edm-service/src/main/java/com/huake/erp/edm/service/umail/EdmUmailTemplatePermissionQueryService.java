package com.huake.erp.edm.service.umail;

import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.edm.dao.umail.EdmUmailTemplateMapper;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.edm.entity.umail.EdmUmailTemplate;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailTemplatePageReq;
import com.huake.erp.user.service.IPanoramaService;
import org.springframework.stereotype.Service;

import java.util.Collections;

/**
 * 邮件模板管理查询服务类
 *
 * @author heyangyang
 * @since 2026-07-28
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.EDM_UMAIL_TEMPLATE)
@Service
public class EdmUmailTemplatePermissionQueryService extends AbstractOrderQueryService<EdmUmailTemplateMapper, EdmUmailTemplate>
        implements IPanoramaService {

    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        EdmUmailTemplatePageReq req = new EdmUmailTemplatePageReq();
        req.setOrgId(permissionVo.getOrgId());
        req.setUserId(permissionVo.getUserId());
        req.setUserIdsPermission(permissionVo.getUserIdsPermission());
        req.setIdList(Collections.singletonList(permissionVo.getOrderId()));
        req.setQueryType(2);
        return baseMapper.isPanoramaPermission(req);
    }
}
