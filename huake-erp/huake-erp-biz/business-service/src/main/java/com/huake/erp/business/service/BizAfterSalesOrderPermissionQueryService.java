package com.huake.erp.business.service;

import com.huake.erp.business.dao.BizAfterSalesOrderMapper;
import com.huake.erp.business.entity.BizAfterSalesOrder;
import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.service.IPanoramaService;
import org.springframework.stereotype.Service;

/**
 * 售后服务单查询服务类
 *
 * @author heyangyang
 * @since 2025-10-13
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.AFTER_SALES_ORDER)
@Service
public class BizAfterSalesOrderPermissionQueryService extends AbstractOrderQueryService<BizAfterSalesOrderMapper, BizAfterSalesOrder>
        implements IPanoramaService {
    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        return baseMapper.isPanoramaPermission(permissionVo);
    }
}
