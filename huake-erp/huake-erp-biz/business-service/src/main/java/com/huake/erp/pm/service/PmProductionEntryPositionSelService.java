package com.huake.erp.pm.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.pm.dao.PmProductionEntryPositionSelMapper;
import com.huake.erp.pm.entity.PmProductionEntryPositionSel;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 入库单仓位选择表(PmProductionEntryPositionSel)表服务实现类
 *
 * @author kimi
 * @since 2025-07-10
 */
@Service
public class PmProductionEntryPositionSelService extends ServiceImpl<PmProductionEntryPositionSelMapper, PmProductionEntryPositionSel>
        implements IService<PmProductionEntryPositionSel> {

    public List<PmProductionEntryPositionSel> getProductPos(Long pdRelatedId) {
        return baseMapper.getProductPos(pdRelatedId);
    }
    public List<PmProductionEntryPositionSel> getProductPosByOrderId(Long orderId) {
        return baseMapper.getProductPosByOrderId(orderId);
    }

    public List<PmProductionEntryPositionSel> getProductPosByProductIds(List<Long> productIds) {
        return baseMapper.getProductPosByProductIds(productIds);
    }
}
