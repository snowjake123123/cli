package com.huake.erp.pm.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.pm.dao.PmProductionReturnEntryPositionSelMapper;
import com.huake.erp.pm.entity.PmProductionReturnEntryPositionSel;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 退料入库单仓位服务实现类
 *
 * @author xiaokang
 * @since 2025-07-21
 */
@Service
public class PmProductionReturnEntryPositionSelService extends ServiceImpl<PmProductionReturnEntryPositionSelMapper, PmProductionReturnEntryPositionSel> {

    public List<PmProductionReturnEntryPositionSel> getProductPos(Long pdRelatedId) {
        return baseMapper.getProductPos(pdRelatedId);
    }

    public List<PmProductionReturnEntryPositionSel> getProductPosByOrderId(Long orderId) {
        return baseMapper.getProductPosByOrderId(orderId);
    }
}
