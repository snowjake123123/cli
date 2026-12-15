package com.huake.erp.fms.service;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.fms.entity.FmsApplyBillRelationOrder;
import com.huake.erp.fms.entity.FmsPaymentRelationBill;
import com.huake.erp.fms.entity.FmsRefundApplyBillBase;
import com.huake.erp.fms.vo.req.FmsGeneratePaymentBillVo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.wms.service.WmsOrderRemarkService;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;

/**
 * 退款申请单审核流程触发业务
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-07-01
 */
@Service
public class FmsRefundApplyBillApproveService {

    /**
     * 退款申请单服务
     */
    @Resource
    private FmsRefundApplyBillService refundApplyBillService;
    /**
     * 付款单服务
     */
    @Resource
    private FmsPaymentBillBaseService paymentBillBaseService;
    /**
     * 单据备注传递服务
     */
    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;
    @Resource
    private FmsApplyBillRelationOrderService fmsApplyBillRelationOrderService;


    /**
     * 退款申请单审核通过触发任务
     *
     * @param formId 退款申请单id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult approvePass(Long formId) {
        FmsRefundApplyBillBase refundApplyBillBase = refundApplyBillService.getById(formId);
        // 变更单据状态和审核状态
        refundApplyBillService.update(new LambdaUpdateWrapper<FmsRefundApplyBillBase>()
                .set(FmsRefundApplyBillBase::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue())
                .set(FmsRefundApplyBillBase::getFlowStatus, PcsFlowStateEnum.AGREED.getCode())
                .eq(FmsRefundApplyBillBase::getBillId, formId));
        // 按退款申请单ID回写关联明细；relationId为源订单ID，使用它会漏更并使红冲明细实付金额显示0。
        fmsApplyBillRelationOrderService.update(new LambdaUpdateWrapper<FmsApplyBillRelationOrder>()
                .set(FmsApplyBillRelationOrder::getActualPaymentStatus, 1)
                .eq(FmsApplyBillRelationOrder::getBillId, formId));
        // 生成付款单
        long id = IdWorker.getId();
        FmsGeneratePaymentBillVo generatePaymentBillVo = new FmsGeneratePaymentBillVo();
        BeanUtils.copyProperties(refundApplyBillBase, generatePaymentBillVo);
        generatePaymentBillVo.setBillId(id);
        generatePaymentBillVo.setDeptId(refundApplyBillBase.getDeptId().toString());
        generatePaymentBillVo.setApplicant(refundApplyBillBase.getCreateName());
        generatePaymentBillVo.setActuallyAmount(refundApplyBillBase.getRefundAmount());
        generatePaymentBillVo.setPayableAmount(refundApplyBillBase.getRefundAmount());
        generatePaymentBillVo.setSourceBillId(formId.toString());
        generatePaymentBillVo.setSourceId(formId);
        generatePaymentBillVo.setSourceBillCode(refundApplyBillBase.getBillCode());
        generatePaymentBillVo.setSourceBillType(BizSourceBillTypeEnum.REFUND_APPLY_BILL.getValue());


        FmsPaymentRelationBill paymentRelationBill = new FmsPaymentRelationBill();
        paymentRelationBill.setBillId(id);
        paymentRelationBill.setRelationId(formId);
        paymentRelationBill.setRelationCode(refundApplyBillBase.getBillCode());
        paymentRelationBill.setRelationBy(refundApplyBillBase.getCreateBy());
        paymentRelationBill.setRelationByName(refundApplyBillBase.getCreateName());
        paymentRelationBill.setRelationAmount(refundApplyBillBase.getRefundAmount());
        generatePaymentBillVo.setRelationBill(paymentRelationBill);

        paymentBillBaseService.generate(generatePaymentBillVo);

        return PcsBizEventResult.success();
    }

    /**
     * 审核驳回触发业务
     *
     * @param formId 退款申请单id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult reject(Long formId) {
        // 修改审核状态
        refundApplyBillService.update(new LambdaUpdateWrapper<FmsRefundApplyBillBase>()
                .set(FmsRefundApplyBillBase::getFlowStatus, PcsFlowStateEnum.REJECTED.getCode())
                .set(FmsRefundApplyBillBase::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .eq(FmsRefundApplyBillBase::getBillId, formId));
        refundApplyBillService.clearSubmitDate(formId);
        return PcsBizEventResult.success();
    }

}
