package com.huake.erp.pm.service.change;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.pm.dao.PmProductionRequisitionMapper;
import com.huake.erp.pm.entity.PmProductionRequisition;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

/**
 * 生产退料单变更处理服务类
 *
 * @author heyangyang
 * @since 2026-03-17
 */

@Service
@Slf4j
public class PmProductionRequisitionChangeService extends ServiceImpl<PmProductionRequisitionMapper, PmProductionRequisition> {

    /**
     * 生产领料单冻结
     *
     * @param sourceOrderIds 源单id集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void freezeDownstream(Set<Long> sourceOrderIds) {
        log.info("PmProductionRequisitionCancelService::updateEntryFreeze: {}", sourceOrderIds);
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return;
        }
        List<PmProductionRequisition> entryBases = list(new LambdaQueryWrapper<PmProductionRequisition>()
                .in(PmProductionRequisition::getSourceOrderId, sourceOrderIds));
        if (CollUtil.isEmpty(entryBases)) {
            return;
        }
        //入库单冻结
        update(new LambdaUpdateWrapper<PmProductionRequisition>()
                .set(PmProductionRequisition::getOrderFreezeStatus, Boolean.TRUE)
                .in(PmProductionRequisition::getSourceOrderId, sourceOrderIds));
    }

    /**
     * 生产领料单解冻
     *
     * @param sourceOrderIds 源单id集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void unfreezeDownstream(Set<Long> sourceOrderIds) {
        log.info("PmProductionRequisitionCancelService::unFreezeOrderWithBackward: {}", sourceOrderIds);
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return;
        }
        List<PmProductionRequisition> entryBases = list(new LambdaQueryWrapper<PmProductionRequisition>()
                .in(PmProductionRequisition::getSourceOrderId, sourceOrderIds));
        if (CollUtil.isEmpty(entryBases)) {
            return;
        }
        //入库单解除冻结
        update(new LambdaUpdateWrapper<PmProductionRequisition>()
                .set(PmProductionRequisition::getOrderFreezeStatus, Boolean.FALSE)
                .in(PmProductionRequisition::getSourceOrderId, sourceOrderIds));
    }
}
