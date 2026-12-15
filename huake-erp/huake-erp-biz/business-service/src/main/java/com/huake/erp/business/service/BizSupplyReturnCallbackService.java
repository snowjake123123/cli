package com.huake.erp.business.service;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizSupplyReturnMapper;
import com.huake.erp.business.entity.BizSupplyReturn;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.wms.enums.WmsOutboundStatusEnum;
import org.springframework.stereotype.Service;

/**
 * 采购/生产-退货单 回调
 *
 * @author wangkai
 * @since 2023-06-10
 */
@Service("bizSupplyReturnCallbackService")
public class BizSupplyReturnCallbackService extends ServiceImpl<BizSupplyReturnMapper, BizSupplyReturn> {

    /**
     * 更新出库状态
     *
     * @param formId 退货单ID
     */
    public void updateOutboundStatus(Long formId) {
        this.baseMapper.update(new LambdaUpdateWrapper<BizSupplyReturn>()
                .eq(BizSupplyReturn::getId, formId)
                .set(BizSupplyReturn::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue())
                .set(BizSupplyReturn::getOutboundStatus, WmsOutboundStatusEnum.ALL_OUTBOUND.getValue()));
    }
}
