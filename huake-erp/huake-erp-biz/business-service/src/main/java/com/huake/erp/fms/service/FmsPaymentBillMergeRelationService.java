package com.huake.erp.fms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.fms.dao.FmsPaymentBillMergeRelationMapper;
import com.huake.erp.fms.entity.FmsPaymentBillBase;
import com.huake.erp.fms.entity.FmsPaymentBillMergeRelation;
import com.huake.erp.fms.vo.redflush.FmsPaymentSubOrderVO;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 付款单合并付款关联信息业务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-31
 */
@Service
public class FmsPaymentBillMergeRelationService extends ServiceImpl<FmsPaymentBillMergeRelationMapper,
        FmsPaymentBillMergeRelation> {
    public void deleteRelationByMasterOrderIds(List<Long> masterOrderIds) {
        baseMapper.delete(new LambdaQueryWrapper<FmsPaymentBillMergeRelation>().in(FmsPaymentBillMergeRelation::getMergeBillId, masterOrderIds));
    }

    public List<FmsPaymentSubOrderVO> getSubOrderListByPaymentId(Long paymentBillId) {
        return baseMapper.getSubOrderListByPaymentId(paymentBillId);
    }

    public FmsPaymentBillBase queryMasterOrder(Long paymentBillId) {
        return baseMapper.queryMasterOrder(paymentBillId);
    }
}
