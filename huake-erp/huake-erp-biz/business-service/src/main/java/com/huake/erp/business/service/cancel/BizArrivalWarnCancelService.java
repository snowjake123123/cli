package com.huake.erp.business.service.cancel;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizArrivalWarnMapper;
import com.huake.erp.business.entity.BizArrivalWarnBase;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

/**
 * 入库通知单作废服务类
 *
 * @author mcf
 * @since 2024-11-13
 */
@Service
@Slf4j
public class BizArrivalWarnCancelService extends ServiceImpl<BizArrivalWarnMapper, BizArrivalWarnBase> {

    @Transactional(rollbackFor = Exception.class)
    public void freezeOrder(Set<Long> parentOrderIds) {
        log.info("BizArrivalWarnCancelService::freezeOrder: {}", parentOrderIds);
        if (CollUtil.isEmpty(parentOrderIds)) {
            return;
        }
        List<BizArrivalWarnBase> arrivalWarnBases = list(new LambdaQueryWrapper<BizArrivalWarnBase>()
                .in(BizArrivalWarnBase::getEntryOrderId, parentOrderIds));
        if (CollUtil.isEmpty(arrivalWarnBases)) {
            return;
        }
        update(new LambdaUpdateWrapper<BizArrivalWarnBase>()
                .set(BizArrivalWarnBase::getOrderFreezeStatus, Boolean.TRUE)
                .in(BizArrivalWarnBase::getEntryOrderId, parentOrderIds));
    }

    @Transactional(rollbackFor = Exception.class)
    public void unFreezeOrder(Set<Long> parentOrderIds) {
        log.info("BizArrivalWarnCancelService::unFreezeOrder: {}", parentOrderIds);
        if (CollUtil.isEmpty(parentOrderIds)) {
            return;
        }
        update(new LambdaUpdateWrapper<BizArrivalWarnBase>()
                .set(BizArrivalWarnBase::getOrderFreezeStatus, Boolean.FALSE)
                .in(BizArrivalWarnBase::getEntryOrderId, parentOrderIds));
    }


    @Transactional(rollbackFor = Exception.class)
    public void cancelOrder(Set<Long> parentOrderIds, BizOrderOperateTypeEnum operateTypeEnum) {
        log.info("BizArrivalWarnCancelService::cancelOrder: {} operateTypeEnum: {}", parentOrderIds, operateTypeEnum);
        if (CollUtil.isEmpty(parentOrderIds)) {
            return;
        }
        LambdaUpdateWrapper<BizArrivalWarnBase> updateWrapper = new LambdaUpdateWrapper<BizArrivalWarnBase>()
                .set(BizArrivalWarnBase::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .in(BizArrivalWarnBase::getEntryOrderId, parentOrderIds);
        if (operateTypeEnum.isClose()) {
            updateWrapper.ne(BizArrivalWarnBase::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue());
        }
        update(updateWrapper);
    }


}
