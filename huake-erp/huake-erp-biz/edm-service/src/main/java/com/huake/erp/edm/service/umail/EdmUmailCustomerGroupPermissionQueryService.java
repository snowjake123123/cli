package com.huake.erp.edm.service.umail;

import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.edm.dao.umail.EdmUmailCustomerGroupMapper;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.edm.entity.umail.EdmUmailCustomerGroup;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailCustomerGroupPageReq;
import com.huake.erp.user.service.IPanoramaService;
import org.springframework.stereotype.Service;

import java.util.Collections;

/**
 * 客群管理查询服务类
 *
 * @author heyangyang
 * @since 2026-07-28
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.EDM_UMAIL_CUSTOMER_GROUP)
@Service
public class EdmUmailCustomerGroupPermissionQueryService extends AbstractOrderQueryService<EdmUmailCustomerGroupMapper, EdmUmailCustomerGroup>
        implements IPanoramaService {

    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {

        EdmUmailCustomerGroupPageReq req = new EdmUmailCustomerGroupPageReq();
        req.setOrgId(permissionVo.getOrgId());
        req.setUserId(permissionVo.getUserId());
        req.setIdList(Collections.singletonList(permissionVo.getOrderId()));
        req.setUserType(2);
        return baseMapper.isPanoramaPermission(req);
    }
}
