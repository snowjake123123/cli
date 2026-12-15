package com.huake.erp.fms.service;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.fms.entity.FmsBorrowMoneyBillBase;
import com.huake.erp.fms.entity.FmsPaymentRelationBill;
import com.huake.erp.fms.vo.req.FmsGeneratePaymentBillVo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;

/**
 * 借款单审核触发服务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-06-13
 */
@Service
public class FmsBorrowMoneyBillApproveService {

    /**
     * 借款单服务
     */
    @Resource
    FmsBorrowMoneyBillService borrowMoneyBillService;
    /**
     * 付款单服务
     */
    @Resource
    private FmsPaymentBillBaseService paymentBillBaseService;
    /**
     * 编码规则生成服务 SysRuleBillCodeEnum
     */
    @Resource
    private SysCodeRuleBillService codeRuleBillService;

    /**
     * 审核通过触发业务
     *
     * @param formId 借款单id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult approvePass(Long formId) {
        FmsBorrowMoneyBillBase borrowMoneyBillBase = borrowMoneyBillService.getById(formId);
        // 审核通过修改单据状态为已完成
        borrowMoneyBillService.update(new LambdaUpdateWrapper<FmsBorrowMoneyBillBase>()
                .set(FmsBorrowMoneyBillBase::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue())
                .set(FmsBorrowMoneyBillBase::getFlowState, PcsFlowStateEnum.AGREED.getCode())
                .eq(FmsBorrowMoneyBillBase::getBillId, formId));
        // 审核通过自动生成付款单
        SecurityUserInfo user = SecurityUtil.getUser();
        FmsGeneratePaymentBillVo paymentBillVo = new FmsGeneratePaymentBillVo();
        long id = IdWorker.getId();
        paymentBillVo.setBillId(id);
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.PAYMENT_BILL,
                BizSourceBillTypeEnum.PAYMENT_BILL, id, "", user.getOrgId(), user.getTenantId());
        paymentBillVo.setBillCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));
        paymentBillVo.setDeptId(borrowMoneyBillBase.getDeptId().toString());
        paymentBillVo.setDeptName(borrowMoneyBillBase.getDeptName());
        paymentBillVo.setApplicant(borrowMoneyBillBase.getCreateName());
        paymentBillVo.setPayableAmount(borrowMoneyBillBase.getBorrowAmount());
        paymentBillVo.setActuallyAmount(borrowMoneyBillBase.getBorrowAmount());
        paymentBillVo.setCurrencyId(borrowMoneyBillBase.getCurrencyId());
        paymentBillVo.setCurrencyName(borrowMoneyBillBase.getCurrencyName());
        paymentBillVo.setAccountName(borrowMoneyBillBase.getCreateName());
        paymentBillVo.setBankAccount(borrowMoneyBillBase.getBankAccount());
        paymentBillVo.setBankOfDeposit(borrowMoneyBillBase.getAccountName());
        paymentBillVo.setSourceBillId(formId.toString());
        paymentBillVo.setSourceId(formId);
        paymentBillVo.setSourceBillCode(borrowMoneyBillBase.getBillCode());
        paymentBillVo.setSourceBillType(BizSourceBillTypeEnum.BORROW_MONEY_BILL.getValue());

        // 构建关联订单对象
        FmsPaymentRelationBill relationBill = getFmsPaymentRelationBill(paymentBillVo, borrowMoneyBillBase);
        paymentBillVo.setRelationBill(relationBill);
        // 生成付款单
        paymentBillBaseService.generate(paymentBillVo);

        return PcsBizEventResult.success();

    }

    @NotNull
    private static FmsPaymentRelationBill getFmsPaymentRelationBill(FmsGeneratePaymentBillVo paymentBillVo,
                                                                    FmsBorrowMoneyBillBase borrowMoneyBillBase) {
        FmsPaymentRelationBill relationBill = new FmsPaymentRelationBill();
        relationBill.setBillId(paymentBillVo.getBillId());
        relationBill.setRelationId(borrowMoneyBillBase.getBillId());
        relationBill.setRelationCode(borrowMoneyBillBase.getBillCode());
        relationBill.setRelationAmount(borrowMoneyBillBase.getBorrowAmount());
        relationBill.setRelationBy(borrowMoneyBillBase.getCreateBy());
        relationBill.setRelationByName(borrowMoneyBillBase.getCreateName());
        relationBill.setTax(borrowMoneyBillBase.getTax());
        return relationBill;
    }

    /**
     * 借款单审核驳回触发业务
     *
     * @param formId 借款单id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult reject(Long formId) {
        // 更新审核状态
        borrowMoneyBillService.update(new LambdaUpdateWrapper<FmsBorrowMoneyBillBase>()
                .set(FmsBorrowMoneyBillBase::getFlowState, PcsFlowStateEnum.REJECTED.getCode())
                .set(FmsBorrowMoneyBillBase::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .eq(FmsBorrowMoneyBillBase::getBillId, formId));
        return PcsBizEventResult.success();
    }

}
