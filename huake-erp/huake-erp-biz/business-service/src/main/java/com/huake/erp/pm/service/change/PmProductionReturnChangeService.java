package com.huake.erp.pm.service.change;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.pm.dao.PmProductionReturnEntryMapper;
import com.huake.erp.pm.entity.PmProductionReturnEntry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

/**
 * 退料入库单变更服务类
 *
 * @author heyangyang
 * @since 2026-03-17
 */

@Slf4j
@Service
public class PmProductionReturnChangeService extends ServiceImpl<PmProductionReturnEntryMapper, PmProductionReturnEntry>
        implements IService<PmProductionReturnEntry> {

    /**
     * 入库单冻结
     *
     * @param sourceOrderIds 采购、生产订单ids
     */
    @Transactional(rollbackFor = Exception.class)
    public void freezeDownstream(Set<Long> sourceOrderIds) {
        log.info("PmProductionReturnEntryCancelService::updateEntryFreeze: {}", sourceOrderIds);
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return;
        }
        List<PmProductionReturnEntry> entryBases = list(new LambdaQueryWrapper<PmProductionReturnEntry>()
                .in(PmProductionReturnEntry::getSourceBillId, sourceOrderIds));
        if (CollUtil.isEmpty(entryBases)) {
            return;
        }
        //入库单冻结
        update(new LambdaUpdateWrapper<PmProductionReturnEntry>()
                .set(PmProductionReturnEntry::getOrderFreezeStatus, Boolean.TRUE)
                .in(PmProductionReturnEntry::getSourceBillId, sourceOrderIds));
    }

    /**
     * 入库单解冻
     *
     * @param sourceOrderIds 采购、生产订单ids
     */
    @Transactional(rollbackFor = Exception.class)
    public void unfreezeDownstream(Set<Long> sourceOrderIds) {
        log.info("PmProductionReturnEntryCancelService::unFreezeOrderWithBackward: {}", sourceOrderIds);
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return;
        }
        List<PmProductionReturnEntry> entryBases = list(new LambdaQueryWrapper<PmProductionReturnEntry>()
                .in(PmProductionReturnEntry::getSourceBillId, sourceOrderIds));
        if (CollUtil.isEmpty(entryBases)) {
            return;
        }
        //入库单解除冻结
        update(new LambdaUpdateWrapper<PmProductionReturnEntry>()
                .set(PmProductionReturnEntry::getOrderFreezeStatus, Boolean.FALSE)
                .in(PmProductionReturnEntry::getSourceBillId, sourceOrderIds));
    }

}
