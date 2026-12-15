package com.huake.erp.business.service.sale;

import com.huake.erp.business.dao.sale.BizSaleOrderChangeMapper;
import com.huake.erp.business.entity.sale.BizSaleOrderChange;
import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.service.IPanoramaService;
import org.springframework.stereotype.Service;

/**
 * 查询销售变更单数据权限校验
 *
 * @author heyangyang
 * @since 2026-04-01
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.SALE_CHANGE_ORDER)
@Service
public class BizSaleOrderChangePermissionQueryService extends AbstractOrderQueryService<BizSaleOrderChangeMapper, BizSaleOrderChange>
        implements IPanoramaService {


    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        return baseMapper.isPanoramaPermission(permissionVo);
    }
}
