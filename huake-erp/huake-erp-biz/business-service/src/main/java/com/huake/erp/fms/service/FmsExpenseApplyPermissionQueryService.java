package com.huake.erp.fms.service;

import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.fms.dao.FmsExpenseApplyMapper;
import com.huake.erp.fms.entity.FmsExpenseApply;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.service.IPanoramaService;
import org.springframework.stereotype.Service;

/**
 * 费用报销查询服务类
 *
 * @author heyangyang
 * @since 2025-10-13
 */

@PanoramaTemplateData(billTypes = {BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER, BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER})
@Service
public class FmsExpenseApplyPermissionQueryService extends AbstractOrderQueryService<FmsExpenseApplyMapper, FmsExpenseApply>
        implements IPanoramaService {

    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        return baseMapper.isPanoramaPermission(permissionVo);
    }
}
