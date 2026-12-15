package com.huake.erp.business.service.purchase;

import com.huake.erp.business.dao.BizPurchaseOrderChangeMapper;
import com.huake.erp.business.entity.purchase.BizPurchaseOrderChange;
import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.service.IPanoramaService;
import org.springframework.stereotype.Service;


/**
 * 采购订单变更 Service 服务类
 *
 * @author 杨海生
 * @since 2026-2-27
 */
@PanoramaTemplateData(billType = BizSourceBillTypeEnum.PURCHASE_CHANGE_ORDER)
@Service
public class BizPurchaseOrderChangePermissionQueryService extends AbstractOrderQueryService<BizPurchaseOrderChangeMapper, BizPurchaseOrderChange>
        implements IPanoramaService {


    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        return baseMapper.isPanoramaPermission(permissionVo);
    }
}
