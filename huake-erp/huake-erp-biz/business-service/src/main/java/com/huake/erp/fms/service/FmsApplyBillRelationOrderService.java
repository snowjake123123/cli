package com.huake.erp.fms.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.fms.dao.FmsApplyBillRelationOrderMapper;
import com.huake.erp.fms.entity.FmsApplyBillRelationOrder;
import com.huake.erp.fms.entity.FmsPaymentApplyBillBase;
import com.huake.erp.fms.entity.FmsRefundApplyBillBase;
import com.huake.erp.fms.enums.FmsPaymentStatusEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 付款申请单关联订单业务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-26
 */
@Service
public class FmsApplyBillRelationOrderService extends ServiceImpl<FmsApplyBillRelationOrderMapper,
        FmsApplyBillRelationOrder> {

    /**
     * 付款申请单关联订单费用信息服务
     */
    @Resource
    private FmsApplyBillRelationExpenseService paymentApplyRelationExpenseService;
    @Resource
    private FmsRefundApplyBillService refundApplyBillService;
    @Resource
    private FmsPaymentApplyBillService paymentApplyBillService;

    /**
     * 根据付款申请单id查询关联订单列表
     *
     * @param billId 付款申请单id
     * @return 关联订单列表
     */
    public BaseResult<List<FmsApplyBillRelationOrder>> findByBillId(Long billId) {
        Long orgId = SecurityUtil.getUser().getOrgId();
        FmsRefundApplyBillBase refundApplyBillBase = refundApplyBillService.getBaseMapper().selectById(billId);
        // 单据属于其它组织时按无数据处理
        if (refundApplyBillBase != null && !Objects.equals(refundApplyBillBase.getOrgId(), orgId)) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }
        boolean isShowActualAmount = false;
        if (refundApplyBillBase == null) {
            FmsPaymentApplyBillBase fmsPaymentApplyBillBase = paymentApplyBillService.getBaseMapper().selectById(billId);
            if (fmsPaymentApplyBillBase == null || !Objects.equals(fmsPaymentApplyBillBase.getOrgId(), orgId)) {
                return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
            }
            if (FmsPaymentStatusEnum.PAID.getVal().equals(fmsPaymentApplyBillBase.getPaymentStatus())) {
                isShowActualAmount = true;
            }
            refundApplyBillBase = new FmsRefundApplyBillBase();
            // TODO 选单暂时更改获取源单类型方式：从关联订单获取，目前关联订单只能同一种类型，后续变更
            Integer sourceBillTypes = getSourceBillTypeByApplyBillId(billId);
            refundApplyBillBase.setSourceOrderType(sourceBillTypes);
        }
        List<FmsApplyBillRelationOrder> result =
                refundApplyBillService.getFmsApplyBillRelationOrders(billId, refundApplyBillBase);
        if (isShowActualAmount) {
            result.forEach(i -> i.setActualAmount(i.getApplyAmount()));
        }

        return BaseResult.ofSuccess(result);
    }

    public Integer getSourceBillTypeByApplyBillId(Long billId) {
        List<Integer> sourceBillTypes = baseMapper.getSourceBillTypeByApplyBillId(billId);
        if (CollUtil.isEmpty(sourceBillTypes)) {
            throw new ServiceException(FmsErrorCode.E70852, billId);
        }
        return sourceBillTypes.get(0);
    }

    /**
     * 根据付款申请单id删除所有关联订单及费用信息
     *
     * @param ids 付款申请单id
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteBatch(List<Long> ids) {
        baseMapper.deleteByApplyBillIds(ids);
        paymentApplyRelationExpenseService.getBaseMapper()
                .deleteByApplyIds(ids, SecurityUtil.getUser().getOrgId());
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteBatchById(List<Long> ids) {
        baseMapper.deleteByIds(ids);
        paymentApplyRelationExpenseService.getBaseMapper()
                .deleteByRelationBillIds(ids, SecurityUtil.getUser().getOrgId());
    }

    /**
     * 批量修改关联订单作废状态
     *
     * @param ids        关联订单id集合
     * @param isCancel   作废状态
     * @param cancelDate 作废时间
     */
    public void updateIsCancel(List<Long> ids, Integer isCancel, Date cancelDate) {
        update(new LambdaUpdateWrapper<FmsApplyBillRelationOrder>()
                .set(FmsApplyBillRelationOrder::getIsCancel, isCancel)
                .set(FmsApplyBillRelationOrder::getCancelTime, cancelDate)
                .in(FmsApplyBillRelationOrder::getId, ids));
    }

    public List<FmsApplyBillRelationOrder> getRelationBillsByRelationOrderIds(Set<Long> relationOrderIds, Integer relationOrderType) {
        LambdaQueryWrapper<FmsApplyBillRelationOrder> eq = new LambdaQueryWrapper<FmsApplyBillRelationOrder>()
                .in(FmsApplyBillRelationOrder::getRelationId, relationOrderIds)
                .eq(FmsApplyBillRelationOrder::getRelationBillType, relationOrderType)
                .eq(FmsApplyBillRelationOrder::getDeleteFlag, NormalDeleteEnum.NORMAL.getValue())
                .eq(FmsApplyBillRelationOrder::getBillType, BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue());
        return baseMapper.selectList(eq);
    }

    public List<FmsApplyBillRelationOrder> selectRelationOrderNoTenant() {
        return baseMapper.selectRelationOrderNoTenant();
    }

    public void updateBatchNoTenant(List<FmsApplyBillRelationOrder> items) {
        baseMapper.updateBatchNoTenant(items);
    }

    public void deleteRelationsByBillIds(List<Long> needDeleteIds) {
        baseMapper.delete(new LambdaQueryWrapper<FmsApplyBillRelationOrder>()
                .in(FmsApplyBillRelationOrder::getBillId, needDeleteIds)
                .eq(FmsApplyBillRelationOrder::getBillType, BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue())
                .eq(FmsApplyBillRelationOrder::getRelationBillType, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue()));
    }
}
