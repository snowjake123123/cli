package com.huake.erp.pm.service.change;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Sets;
import com.huake.erp.pm.dao.PmOutsourcingOutboundMapper;
import com.huake.erp.pm.entity.PmOutsourcingOutbound;
import com.huake.erp.wms.service.cancel.WmsSettlementCancelService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;

/**
 * 委外出库单变更服务类
 *
 * @author heyangyang
 * @since 2026-03-17
 */

@Slf4j
@Service
public class PmOutsourcingOutboundChangeService extends ServiceImpl<PmOutsourcingOutboundMapper, PmOutsourcingOutbound> {

    @Resource
    private WmsSettlementCancelService settlementCancelService;

    /**
     * 委外出库单冻结
     *
     * @param sourceOrderIds 源单id集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void freezeDownstream(List<Long> sourceOrderIds) {
        log.info("PmOutsourcingOutboundCancelService::updateEntryFreeze: {}", sourceOrderIds);
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return;
        }
        List<PmOutsourcingOutbound> outboundList = list(new LambdaQueryWrapper<PmOutsourcingOutbound>()
                .in(PmOutsourcingOutbound::getSourceOrderId, sourceOrderIds));
        if (CollUtil.isEmpty(outboundList)) {
            return;
        }

        List<Long> outboundIdList = outboundList.stream().map(PmOutsourcingOutbound::getOutboundId).toList();

        //入库单冻结
        update(new LambdaUpdateWrapper<PmOutsourcingOutbound>()
                .set(PmOutsourcingOutbound::getOrderFreezeStatus, Boolean.TRUE)
                .in(PmOutsourcingOutbound::getOutboundId, outboundIdList));

        // 冻结下游单据
        log.error("委外出库单冻结->下游单据 orderIds = {}", outboundIdList);
        settlementCancelService.freezeOrderWithBackward(Sets.newHashSet(outboundIdList));
    }

    /**
     * 委外出库单解冻
     *
     * @param sourceOrderIds 采购、生产订单ids
     */
    @Transactional(rollbackFor = Exception.class)
    public void unFreezeOrder(List<Long> sourceOrderIds) {
        log.info("PmOutsourcingOutboundCancelService::unFreezeOrderWithBackward: {}", sourceOrderIds);
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return;
        }
        List<PmOutsourcingOutbound> outboundList = list(new LambdaQueryWrapper<PmOutsourcingOutbound>()
                .in(PmOutsourcingOutbound::getSourceOrderId, sourceOrderIds));
        if (CollUtil.isEmpty(outboundList)) {
            return;
        }

        List<Long> outboundIdList = outboundList.stream().map(PmOutsourcingOutbound::getOutboundId).toList();

        //入库单解除冻结
        update(new LambdaUpdateWrapper<PmOutsourcingOutbound>()
                .set(PmOutsourcingOutbound::getOrderFreezeStatus, Boolean.FALSE)
                .in(PmOutsourcingOutbound::getOutboundId, outboundIdList));

        log.error("委外出库单解冻->下游单据 orderIds = {}", outboundIdList);
        settlementCancelService.unFreezeOrderWithBackward(Sets.newHashSet(outboundIdList));
    }


}
