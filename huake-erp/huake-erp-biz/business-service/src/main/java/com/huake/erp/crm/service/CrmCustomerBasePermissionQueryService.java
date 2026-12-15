package com.huake.erp.crm.service;

import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.crm.dao.CrmCustomerBaseMapper;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.service.IPanoramaService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Objects;

/**
 * 客户查询服务类
 *
 * @author heyangyang
 * @since 2026-07-28
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.CUSTOMER)
@Service
public class CrmCustomerBasePermissionQueryService extends AbstractOrderQueryService<CrmCustomerBaseMapper, CrmCustomerBase>
        implements IPanoramaService {

    @Resource
    private CrmCustomerDetailAuthorityService crmCustomerDetailAuthorityService;

    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        return Objects.isNull(crmCustomerDetailAuthorityService.checkAuthority(getById(permissionVo.getOrderId())));
    }
}
