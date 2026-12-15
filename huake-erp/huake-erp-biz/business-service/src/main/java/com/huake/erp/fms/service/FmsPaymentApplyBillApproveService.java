package com.huake.erp.fms.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.fms.entity.FmsApplyBillRelationOrder;
import com.huake.erp.fms.entity.FmsPaymentApplyBillBase;
import com.huake.erp.fms.entity.FmsPaymentRelationBill;
import com.huake.erp.fms.enums.FmsPaymentStatusEnum;
import com.huake.erp.fms.vo.req.FmsGeneratePaymentBillVo;
import com.huake.erp.fms.vo.resp.cancel.FmsBillCheckCancelVo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.system.dao.SysParamSettingMapper;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * 付款申请单审核触发服务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-29
 */
@Service
public class FmsPaymentApplyBillApproveService {

    /**
     * 付款申请单服务
     */
    @Resource
    private FmsPaymentApplyBillService applyBillService;
    /**
     * 付款单服务
     */
    @Resource
    private FmsPaymentBillBaseService paymentBillBaseService;
    @Resource
    private FmsApplyBillRelationOrderService relationOrderService;
    @Resource
    private FmsInputInvoiceService fmsInputInvoiceService;
    @Resource
    private SysParamSettingMapper sysParamSettingMapper;

    /**
     * 审核通过触发业务（生成付款单）
     *
     * @param formId 付款申请单id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult approvePass(Long formId) {
        FmsPaymentApplyBillBase applyBillBase = applyBillService.getById(formId);
        // 修改付款申请单审核状态
        applyBillBase.setBillStatus(BizOrderStatusEnum.COMPLETED.getValue());
        applyBillBase.setFlowState(PcsFlowStateEnum.AGREED.getCode());
        // 更新付款申请单关联订单实付款状态为已付款
        relationOrderService.update(new LambdaUpdateWrapper<FmsApplyBillRelationOrder>()
                .set(FmsApplyBillRelationOrder::getActualPaymentStatus, 1)
                .eq(FmsApplyBillRelationOrder::getBillId, applyBillBase.getBillId()));
        // 如果关联单据中存在了已作废的订单，则需要自动扣减作废金额
        FmsBillCheckCancelVo checkCancelVo = applyBillService
                .getCancelledParentBills(Collections.singletonList(applyBillBase.getBillId()), null);
        if (Objects.nonNull(checkCancelVo)) {
            BigDecimal unCancelAmount = applyBillBase.getTotalAmount().subtract(checkCancelVo.getTotalAmount());
            applyBillBase.setTotalAmount(unCancelAmount);
            applyBillBase.setBaseCurrencyAmount(unCancelAmount);
//            CurrencyRateConvertUtil.batchConvertCurrency(Lists.newArrayList(applyBillBase), FmsPaymentApplyBillBase::getCurrencyName,
//                    FmsPaymentApplyBillBase::getTotalAmount, FmsPaymentApplyBillBase::getSubmitDate,
//                    FmsPaymentApplyBillBase::getCurrencyNameDate, FmsPaymentApplyBillBase::setBaseCurrencyAmount);
            //存在已扣除，则更新付款申请单已扣除关联订单实付款状态为已扣除
            relationOrderService.update(new LambdaUpdateWrapper<FmsApplyBillRelationOrder>()
                    .set(FmsApplyBillRelationOrder::getActualPaymentStatus, 2)
                    .in(FmsApplyBillRelationOrder::getId, checkCancelVo.getDeductionPayApplyRelationInfos().stream().map(FmsApplyBillRelationOrder::getId).toList()));
        }
        applyBillService.updateById(applyBillBase);
        // 付款申请单完成 生成进项发票逻辑：
        if (ObjectUtil.equals(applyBillBase.getSourceBillType(), BizSourceBillTypeEnum.PURCHASE_ORDER.getValue())) {
            // 获取对应的关联单据（采购订单id，正常业务逻辑下只有一条，此处暂时不做限制）
            List<FmsApplyBillRelationOrder> relationOrders = relationOrderService.getBaseMapper().selectList(new LambdaQueryWrapper<FmsApplyBillRelationOrder>()
                    .eq(FmsApplyBillRelationOrder::getBillId, applyBillBase.getBillId()));
            List<Long> purchaseIds = relationOrders.stream().map(FmsApplyBillRelationOrder::getRelationId).toList();
            // 生成采购订单对应的进项发票（该采购订单已存在进项发票时跳过生成）
            SysParamSetting autoStartParamSetting = sysParamSettingMapper.getByParamKeyAndOrgId(
                    SysParamKeyEnum.PURCHASE_PAYMENT_APPLY_COMPLETED.getParamKey(), applyBillBase.getOrgId());
            if (ObjectUtil.isNotNull(autoStartParamSetting) && Boolean.TRUE.equals(Boolean.valueOf(autoStartParamSetting.getParamValue()))) {
                for (Long purchaseId : purchaseIds) {
                    fmsInputInvoiceService.generateInputInvoiceFromPurchase(purchaseId, applyBillBase.getBillId(),
                            BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue(), applyBillBase.getBillCode());
                }
            }
        } else if (ObjectUtil.equals(applyBillBase.getSourceBillType(), BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue())) {
            // 获取对应的关联单据（物流结算单id，正常业务逻辑下只有一条，此处暂时不做限制）
            List<FmsApplyBillRelationOrder> relationOrders = relationOrderService.getBaseMapper().selectList(new LambdaQueryWrapper<FmsApplyBillRelationOrder>()
                    .eq(FmsApplyBillRelationOrder::getBillId, applyBillBase.getBillId()));
            List<Long> wmsSettlementIds = relationOrders.stream().map(FmsApplyBillRelationOrder::getRelationId).toList();
            // 生成物流结算单对应的进项发票（该物流结算单已存在进项发票时跳过生成）
            for (Long wmsSettlementId : wmsSettlementIds) {
                fmsInputInvoiceService.generateInputInvoiceFromWmsSettlement(wmsSettlementId, applyBillBase.getBillId(),
                        BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue(), applyBillBase.getBillCode());
            }
        } else if (ObjectUtil.equals(applyBillBase.getSourceBillType(), BizSourceBillTypeEnum.NONE.getValue())) {
            // 新增的付款申请单单，生成对应的进项发票（该付款申请单已存在进项发票时跳过生成）
            fmsInputInvoiceService.generateInputInvoiceFromPaymentApply(formId);
        }
        // 应付金额为0（含作废扣减后为负）时不生成付款单，付款申请单直接标记已付款
        if (applyBillBase.getTotalAmount().compareTo(BigDecimal.ZERO) <= 0) {
            applyBillBase.setPaymentStatus(FmsPaymentStatusEnum.PAID.getVal());
            applyBillService.updateById(applyBillBase);
            return PcsBizEventResult.success();
        }
        // 构建付款单对象
        FmsGeneratePaymentBillVo paymentBillVo = new FmsGeneratePaymentBillVo();
        BeanUtil.copyProperties(applyBillBase, paymentBillVo);
        paymentBillVo.setBillId(IdWorker.getId());
        paymentBillVo.setDeptId(applyBillBase.getDeptId().toString());
        paymentBillVo.setApplicant(applyBillBase.getCreateName());
        paymentBillVo.setActuallyAmount(applyBillBase.getTotalAmount());
        paymentBillVo.setPayableAmount(applyBillBase.getTotalAmount());
        paymentBillVo.setSourceBillId(formId.toString());
        paymentBillVo.setSourceId(formId);
        paymentBillVo.setSourceBillCode(applyBillBase.getBillCode());
        paymentBillVo.setSourceBillType(BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue());

        // 构建关联订单对象
        FmsPaymentRelationBill relationBill = getFmsPaymentRelationBill(paymentBillVo, applyBillBase);

        paymentBillVo.setRelationBill(relationBill);

        paymentBillBaseService.generate(paymentBillVo);

        return PcsBizEventResult.success();
    }

    /**
     * 付款申请单审核驳回触发业务
     *
     * @param formId 付款申请单id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult reject(Long formId) {
        applyBillService.update(new LambdaUpdateWrapper<FmsPaymentApplyBillBase>()
                .set(FmsPaymentApplyBillBase::getFlowState, PcsFlowStateEnum.REJECTED.getCode())
                .set(FmsPaymentApplyBillBase::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .eq(FmsPaymentApplyBillBase::getBillId, formId));
        applyBillService.clearSubmitDate(formId);
        return PcsBizEventResult.success();
    }

    /**
     * 构建关联订单对象
     *
     * @param paymentBillVo 付款单生成参数对象
     * @param applyBillBase 付款申请单对象
     * @return 付款单关联订单对象
     */
    @NotNull
    private static FmsPaymentRelationBill getFmsPaymentRelationBill(FmsGeneratePaymentBillVo paymentBillVo,
                                                                    FmsPaymentApplyBillBase applyBillBase) {
        FmsPaymentRelationBill relationBill = new FmsPaymentRelationBill();
        relationBill.setBillId(paymentBillVo.getBillId());
        relationBill.setRelationId(applyBillBase.getBillId());
        relationBill.setRelationCode(applyBillBase.getBillCode());
        relationBill.setRelationAmount(applyBillBase.getTotalAmount());
        relationBill.setRelationBaseCurrencyAmount(applyBillBase.getBaseCurrencyAmount());
        relationBill.setRelationBy(applyBillBase.getCreateBy());
        relationBill.setRelationByName(applyBillBase.getCreateName());
        relationBill.setTax(applyBillBase.getTax());
        return relationBill;
    }

}
