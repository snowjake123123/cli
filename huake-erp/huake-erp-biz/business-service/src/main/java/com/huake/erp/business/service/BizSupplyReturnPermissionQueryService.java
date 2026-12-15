package com.huake.erp.business.service;

import com.huake.erp.business.dao.BizSupplyReturnMapper;
import com.huake.erp.business.entity.BizSupplyReturn;
import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.service.IPanoramaService;
import org.springframework.stereotype.Service;

/**
 * 采购退货查询服务类
 *
 * @author heyangyang
 * @since 2025-10-13
 */

@PanoramaTemplateData(billTypes = {
        BizSourceBillTypeEnum.PURCHASE_RETURN_ORDER,
        BizSourceBillTypeEnum.PRODUCTION_RETURN_ORDER
})
@Service
public class BizSupplyReturnPermissionQueryService
        extends AbstractOrderQueryService<BizSupplyReturnMapper, BizSupplyReturn>
        implements IPanoramaService {

    /**
     * 按采购或生产退货单列表数据范围校验详情查看权限。
     *
     * @param permissionVo 单据及用户权限范围
     * @return 是否具有详情查看权限
     */
    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        return baseMapper.isPanoramaPermission(permissionVo);
    }
}
