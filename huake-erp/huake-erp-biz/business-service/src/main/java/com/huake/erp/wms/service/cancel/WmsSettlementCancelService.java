package com.huake.erp.wms.service.cancel;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.fms.filing.enums.FilingMaterialTypeEnum;
import com.huake.erp.fms.service.filing.FmsTaxRefundFilingMaterialTriggerService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.vo.req.cancel.BizOrderCreatorVO;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.fms.service.cancel.FmsExpenseApplyCancelService;
import com.huake.erp.fms.service.cancel.FmsInputInvoiceCancelService;
import com.huake.erp.fms.service.cancel.FmsPaymentApplyBillCancelService;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.wms.dao.WmsSettlementBaseMapper;
import com.huake.erp.wms.entity.WmsSettlementBase;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 物流结算单作废服务类
 *
 * @author mcf
 * @since 2024-11-13
 */
@Service
@Slf4j
public class WmsSettlementCancelService extends ServiceImpl<WmsSettlementBaseMapper, WmsSettlementBase> {

    @Resource
    private FmsTaxRefundFilingMaterialTriggerService filingMaterialTriggerService;
    @Resource
    private FmsExpenseApplyCancelService fmsExpenseApplyCancelService;
    @Resource
    private FmsPaymentApplyBillCancelService fmsPaymentApplyBillCancelService;
    @Resource
    private FmsInputInvoiceCancelService inputInvoiceCancelService;

    /**
     * 订单作废-根据上游订单获取制单人数据集合
     *
     * @param parentOrderIds 上游订单id集合
     * @return 制单人数据集合
     */
    public List<BizOrderCreatorVO> getOrderCreatorList(Set<Long> parentOrderIds) {
        log.info("WmsSettlementCancelService::getOrderCreatorList: {}", parentOrderIds);
        if (CollUtil.isEmpty(parentOrderIds)) {
            return CollUtil.newArrayList();
        }
        LambdaQueryWrapper<WmsSettlementBase> wrapper = new LambdaQueryWrapper<WmsSettlementBase>()
                .in(WmsSettlementBase::getSourceBillId, parentOrderIds)
                .ne(WmsSettlementBase::getCreateBy, CommonConstants.SYSTEM_BY);
        List<WmsSettlementBase> settlementBases = list(wrapper);
        if (CollUtil.isEmpty(settlementBases)) {
            return CollUtil.newArrayList();
        }
        List<BizOrderCreatorVO> creatorVos = settlementBases.stream().map(e -> {
            BizOrderCreatorVO bizOrderCreatorVo = new BizOrderCreatorVO();
            bizOrderCreatorVo.setOrderId(e.getSettlementId());
            bizOrderCreatorVo.setOrderType(BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue());
            bizOrderCreatorVo.setOrderCode(e.getBillCode());
            bizOrderCreatorVo.setCreateBy(e.getCreateBy());
            bizOrderCreatorVo.setCreateName(e.getCreateName());
            return bizOrderCreatorVo;
        }).collect(Collectors.toList());
        Set<Long> entryIds = settlementBases.stream().map(WmsSettlementBase::getSettlementId).collect(Collectors.toSet());
        creatorVos.addAll(fmsExpenseApplyCancelService.getOrderCreatorList(entryIds, false));
        creatorVos.addAll(fmsPaymentApplyBillCancelService.getOrderCreatorList(entryIds, false));
        return creatorVos;
    }


    /**
     * 订单关闭-根据上游订单获取制单人数据集合
     *
     * @param parentOrderIds 上游订单id集合
     * @return 制单人数据集合
     */
    public List<BizOrderCreatorVO> getOrderCreatorByClose(Set<Long> parentOrderIds) {
        log.info("WmsSettlementCancelService::getOrderCreatorByClose: {}", parentOrderIds);
        if (CollUtil.isEmpty(parentOrderIds)) {
            return CollUtil.newArrayList();
        }
        LambdaQueryWrapper<WmsSettlementBase> wrapper = new LambdaQueryWrapper<WmsSettlementBase>()
                .in(WmsSettlementBase::getSourceBillId, parentOrderIds)
                .ne(WmsSettlementBase::getCreateBy, CommonConstants.SYSTEM_BY);
        List<WmsSettlementBase> settlementBases = list(wrapper);
        if (CollUtil.isEmpty(settlementBases)) {
            return CollUtil.newArrayList();
        }
        List<BizOrderCreatorVO> creatorVos = settlementBases.stream().filter(v -> !BizOrderStatusEnum.COMPLETED.getValue().equals(v.getBillStatus())).map(e -> {
            // 关闭 需要过滤掉已完成出运计划单
            BizOrderCreatorVO bizOrderCreatorVo = new BizOrderCreatorVO();
            bizOrderCreatorVo.setOrderId(e.getSettlementId());
            bizOrderCreatorVo.setOrderType(BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue());
            bizOrderCreatorVo.setOrderCode(e.getBillCode());
            bizOrderCreatorVo.setCreateBy(e.getCreateBy());
            bizOrderCreatorVo.setCreateName(e.getCreateName());
            return bizOrderCreatorVo;
        }).collect(Collectors.toList());
        Set<Long> entryIds = settlementBases.stream().map(WmsSettlementBase::getSettlementId).collect(Collectors.toSet());
        creatorVos.addAll(fmsExpenseApplyCancelService.getOrderCreatorList(entryIds, true));
        creatorVos.addAll(fmsPaymentApplyBillCancelService.getOrderCreatorList(entryIds, true));
        return creatorVos;
    }


    public void checkOrderCancel(Set<Long> sourceOrderIds, Integer sourceOrderType, BizOrderOperateTypeEnum operateTypeEnum) throws ServiceException {
        log.info("WmsSettlementCancelService::checkOrderCancel: {},type:{}", sourceOrderIds, sourceOrderType);
        List<WmsSettlementBase> settlementBases = list(new LambdaQueryWrapper<WmsSettlementBase>()
                .in(WmsSettlementBase::getSourceBillId, sourceOrderIds)
                .eq(WmsSettlementBase::getSourceBillType, sourceOrderType));
        if (CollUtil.isEmpty(settlementBases)) {
            return;
        }
        Set<Long> settlementIds = settlementBases.stream().map(WmsSettlementBase::getSettlementId).collect(Collectors.toSet());
        fmsPaymentApplyBillCancelService.checkOrderCancel(settlementIds, sourceOrderType, operateTypeEnum);
        fmsExpenseApplyCancelService.checkOrderCancel(settlementIds, sourceOrderType, operateTypeEnum);
    }

    @Transactional(rollbackFor = Exception.class)
    public void freezeOrderWithBackward(Set<Long> parentOrderIds) {
        log.info("WmsSettlementCancelService::freezeOrderWithBackward: {}", parentOrderIds);
        if (CollUtil.isEmpty(parentOrderIds)) {
            return;
        }
        List<WmsSettlementBase> settlementBases = list(new LambdaQueryWrapper<WmsSettlementBase>()
                .in(WmsSettlementBase::getSourceBillId, parentOrderIds));
        if (CollUtil.isEmpty(settlementBases)) {
            return;
        }
        // 物流结算单冻结
        update(new LambdaUpdateWrapper<WmsSettlementBase>()
                .set(WmsSettlementBase::getOrderFreezeStatus, Boolean.TRUE)
                .in(WmsSettlementBase::getSourceBillId, parentOrderIds));
        // 将物流结算单的关联单据标记为冻结状态  费用报销 付款申请  以及更下游的付款  进项发票
        Set<Long> settlementIds = settlementBases.stream().map(WmsSettlementBase::getSettlementId).collect(Collectors.toSet());
        fmsExpenseApplyCancelService.freezeOrderWithBackward(settlementIds);
        fmsPaymentApplyBillCancelService.freezeOrderWithBackward(settlementIds);
        inputInvoiceCancelService.freezeOrder(settlementIds, BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue());
    }

    @Transactional(rollbackFor = Exception.class)
    public void unFreezeOrderWithBackward(Set<Long> parentOrderIds) {
        log.info("WmsSettlementCancelService::unFreezeOrderWithBackward: {}", parentOrderIds);
        if (CollUtil.isEmpty(parentOrderIds)) {
            return;
        }
        List<WmsSettlementBase> settlementBases = list(new LambdaQueryWrapper<WmsSettlementBase>()
                .in(WmsSettlementBase::getSourceBillId, parentOrderIds));
        if (CollUtil.isEmpty(settlementBases)) {
            return;
        }
        // 物流结算单解除冻结
        update(new LambdaUpdateWrapper<WmsSettlementBase>()
                .set(WmsSettlementBase::getOrderFreezeStatus, Boolean.FALSE)
                .in(WmsSettlementBase::getSourceBillId, parentOrderIds));
        // 将物流结算单的关联单据标记为未冻结状态  费用报销 付款申请  以及更下游的付款  进项发票
        Set<Long> entryIds = settlementBases.stream().map(WmsSettlementBase::getSettlementId).collect(Collectors.toSet());
        fmsExpenseApplyCancelService.unFreezeOrderWithBackward(entryIds);
        fmsPaymentApplyBillCancelService.unFreezeOrderWithBackward(entryIds);
        inputInvoiceCancelService.unFreezeOrder(entryIds, BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue());
    }


    @Transactional(rollbackFor = Exception.class)
    public void cancelOrder(Set<Long> parentOrderIds, BizOrderOperateTypeEnum operateTypeEnum, String operateName) {
        log.info("WmsSettlementCancelService::cancelOrder: {} operateTypeEnum: {}", parentOrderIds, operateTypeEnum);
        if (CollUtil.isEmpty(parentOrderIds)) {
            return;
        }
        List<WmsSettlementBase> settlementBases = list(new LambdaQueryWrapper<WmsSettlementBase>()
                .in(WmsSettlementBase::getSourceBillId, parentOrderIds));
        if (CollUtil.isEmpty(settlementBases)) {
            return;
        }
        //入库单作废
        LambdaUpdateWrapper<WmsSettlementBase> updateWrapper = new LambdaUpdateWrapper<WmsSettlementBase>()
                .set(WmsSettlementBase::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .in(WmsSettlementBase::getSourceBillId, parentOrderIds);
        if (operateTypeEnum.isClose()) {
            updateWrapper.ne(WmsSettlementBase::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue());
        }
        update(updateWrapper);
        // 将物流结算单的关联单据标记为作废  费用报销 付款申请  以及更下游的付款  进项发票
        Set<Long> entryIds = settlementBases.stream().map(WmsSettlementBase::getSettlementId).collect(Collectors.toSet());
        // 财务相关
        fmsExpenseApplyCancelService.cancelOrder(entryIds, operateTypeEnum);
        fmsPaymentApplyBillCancelService.cancelOrder(entryIds, operateTypeEnum);
        if (BizOrderOperateTypeEnum.CANCEL.equals(operateTypeEnum)) {
            inputInvoiceCancelService.cancelOrder(entryIds, BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue(), operateName, null);
        }
        settlementBases.stream().collect(Collectors.groupingBy(WmsSettlementBase::getOrgId,
                        Collectors.mapping(WmsSettlementBase::getSettlementId, Collectors.toList())))
                .forEach((orgId, ids) -> filingMaterialTriggerService.syncDocuments(FilingMaterialTypeEnum.WAYBILL, ids, orgId));
        // 采购订单关闭，和物流结算单没有关系，所以进项发票不需要处理
//        if (BizOrderOperateTypeEnum.CLOSED.equals(operateTypeEnum)) {
//            inputInvoiceCancelService.doCloseRelationOrder(entryIds, BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue(), operateName, null);
//        }
    }

    public boolean checkRevoke(Set<Long> sourceOrderIds, BizOrderOperateTypeEnum operateTypeEnum) {
        List<WmsSettlementBase> settlementBases = list(new LambdaQueryWrapper<WmsSettlementBase>()
                .in(WmsSettlementBase::getSourceBillId, sourceOrderIds));
        if (CollUtil.isEmpty(settlementBases)) {
            return false;
        }
        boolean completed = settlementBases.stream().anyMatch(settlementBase -> BizOrderStatusEnum.COMPLETED.getValue().equals(settlementBase.getBillStatus()));
        if (completed && !operateTypeEnum.isClose()) {
            return completed;
        }
        List<Long> settlementIds = settlementBases.stream().map(WmsSettlementBase::getSettlementId).collect(Collectors.toList());
        boolean paymentApplyCompleted = fmsPaymentApplyBillCancelService.checkCompletedRevoke(settlementIds);
        if (paymentApplyCompleted) {
            return true;
        }
        return fmsExpenseApplyCancelService.checkRevoke(settlementIds);
    }


}
