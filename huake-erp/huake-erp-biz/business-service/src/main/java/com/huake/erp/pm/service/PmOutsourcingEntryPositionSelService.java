package com.huake.erp.pm.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.pm.dao.PmOutsourcingEntryPositionSelMapper;
import com.huake.erp.pm.entity.PmOutsourcingEntryPositionSel;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 委外入库单仓位选择表(PmOutsourcingEntryPositionSel)表服务实现类
 *
 * @author kimi
 * @since 2025-07-10
 */
@Service
public class PmOutsourcingEntryPositionSelService extends ServiceImpl<PmOutsourcingEntryPositionSelMapper, PmOutsourcingEntryPositionSel>
        implements IService<PmOutsourcingEntryPositionSel> {

    public List<PmOutsourcingEntryPositionSel> getProductPos(Long pdRelatedId) {
        return baseMapper.getProductPos(pdRelatedId);
    }

    public List<PmOutsourcingEntryPositionSel> getProductPosByOrderId(Long orderId) {
        return baseMapper.getProductPosByOrderId(orderId);
    }

    public List<PmOutsourcingEntryPositionSel> getProductPosByProductIds(List<Long> productIds) {
        return baseMapper.getProductPosByProductIds(productIds);
    }
}
