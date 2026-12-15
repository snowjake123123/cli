package com.huake.erp.business.service.supply;

import com.huake.erp.business.dao.BizSupplyPlanMapper;
import com.huake.erp.business.entity.supply.BizSupplyPlanBase;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.common.service.IOrderQueryService;
import com.huake.erp.user.service.IPanoramaService;
import org.springframework.stereotype.Service;

/**
 * 供货计划单查询类
 *
 * @author heyangyang
 * @since 2025-09-05
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.SUPPLY_PLAN)
@Service
public class BizSupplyPlanPermissionQueryService extends AbstractOrderQueryService<BizSupplyPlanMapper, BizSupplyPlanBase>
        implements IPanoramaService, IOrderQueryService {
    /**
     * 全景图权限校验
     *
     * @param permissionVo 查询参数
     * @return true/false
     */
    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        return baseMapper.isPanoramaPermission(permissionVo);
    }
}
