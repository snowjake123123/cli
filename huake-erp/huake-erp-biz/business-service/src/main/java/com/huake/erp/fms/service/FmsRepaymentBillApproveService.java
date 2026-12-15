package com.huake.erp.fms.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.fms.entity.FmsLoanRepaymentRecord;
import com.huake.erp.fms.entity.FmsRepaymentBillBase;
import com.huake.erp.fms.enums.FmsBorrowDeductionTypeEnum;
import com.huake.erp.fms.vo.req.FmsOtherPaymentReceiptVo;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.BaseDataTypeConstants;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.ModuleConstants;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.buildin.MBaseData;
import com.huake.erp.model.system.vo.req.SysBankAccountReqVo;
import com.huake.erp.model.system.vo.resp.SysBankAccountPageVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.system.service.SysBankAccountService;
import com.huake.erp.system.service.SysBaseDataService;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;

/**
 * 还款单审核流程业务
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-06-15
 */
@Service
public class FmsRepaymentBillApproveService {
    @Resource
    private I18nConverter i18nConverter;
    /**
     * 还款记录服务
     */
    @Resource
    private FmsLoanRepaymentRecordService loanRepaymentRecordService;
    /**
     * 借款单服务
     */
    @Resource
    private FmsBorrowMoneyBillService borrowMoneyBillService;
    /**
     * 还款单服务
     */
    @Resource
    private FmsRepaymentBillService repaymentBillService;

    @Resource
    private FmsOtherPaymentReceiptService fmsOtherPaymentReceiptService;

    @Resource
    private SysBaseDataService sysBaseDataService;

    @Resource
    private SysBankAccountService sysBankAccountService;

    /**
     * 审核通过触发业务
     *
     * @param formId 还款单id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult approvePass(Long formId) {
        // 审核通过更改抵消状态
        loanRepaymentRecordService.update(new LambdaUpdateWrapper<FmsLoanRepaymentRecord>()
                .set(FmsLoanRepaymentRecord::getIsDeduction, true)
                .eq(FmsLoanRepaymentRecord::getObjId, formId));
        // 更新借款余额
        borrowMoneyBillService.loanBalanceCompute(formId, FmsBorrowDeductionTypeEnum.DEDUCTION);
        // 变更还款单单据状态
        repaymentBillService.update(new LambdaUpdateWrapper<FmsRepaymentBillBase>()
                .set(FmsRepaymentBillBase::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue())
                .set(FmsRepaymentBillBase::getFlowState, PcsFlowStateEnum.AGREED.getCode())
                .eq(FmsRepaymentBillBase::getBillId, formId));
        // 生成其他收款单
//        generateOtherPaymentReceipt(formId);
        return PcsBizEventResult.success();
    }

    /**
     * 生成其他收款单
     * 收款账户： 默认取基础设置-银行账户第一个
     * 收款账户： 收款账户必须是启用的
     * 收款账户： 没有银行账户 收款失败
     * 收支项目： 取基础资料中 内置还款收入的信息 : 还款收入
     * 制单人：  系统制单
     * 人民币：  默认人民币
     *
     * @param formId 还款单id
     */
    private void generateOtherPaymentReceipt(Long formId) {
        FmsRepaymentBillBase repaymentBillBase = repaymentBillService.getById(formId);
        if (Objects.isNull(repaymentBillBase)) {
            return;
        }

        FmsOtherPaymentReceiptVo fmsOtherPaymentReceiptVo = new FmsOtherPaymentReceiptVo();
        fmsOtherPaymentReceiptVo.setDeptId(repaymentBillBase.getDeptId());
        fmsOtherPaymentReceiptVo.setDeptName(repaymentBillBase.getDeptName());
        fmsOtherPaymentReceiptVo.setHeadId(repaymentBillBase.getCreateBy());
        fmsOtherPaymentReceiptVo.setHeadName(repaymentBillBase.getCreateName());
        fmsOtherPaymentReceiptVo.setAmount(repaymentBillBase.getTotalRepayment());
        fmsOtherPaymentReceiptVo.setSettlementMethodId(repaymentBillBase.getSettlementModeId());
        fmsOtherPaymentReceiptVo.setSettlementMethodName(repaymentBillBase.getSettlementMode());
        fmsOtherPaymentReceiptVo.setCreateBy(CommonConstants.SYSTEM_BY);
        fmsOtherPaymentReceiptVo.setCreateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_PREPARED, UserLocaleContextHolder.getLocale()));
        fmsOtherPaymentReceiptVo.setOrgId(repaymentBillBase.getOrgId());
        fmsOtherPaymentReceiptVo.setTenantId(repaymentBillBase.getTenantId());

        // 获取收款账户 启用的 内置的 第一个数据
        setBasicAccount(repaymentBillBase.getOrgId(), fmsOtherPaymentReceiptVo);
        // 收支项目
        setRevenueExpenditureItem(fmsOtherPaymentReceiptVo);
        // 设置默认币别
        setCurrency(fmsOtherPaymentReceiptVo);
        fmsOtherPaymentReceiptService.generateOtherPaymentReceipt(fmsOtherPaymentReceiptVo);
    }

    /**
     * 设置币别
     *
     * @param fmsOtherPaymentReceiptVo 其他收款单
     */
    private void setCurrency(FmsOtherPaymentReceiptVo fmsOtherPaymentReceiptVo) {
        List<MBaseData> baseDataList = sysBaseDataService.getBuildInInformation(
                BaseDataTypeConstants.CURRENCY,
                EnableDisableEnum.ENABLE.getValue());
        MBaseData baseData = baseDataList.stream().filter(base -> StringUtils.equals(base.getCnName(), "人民币"))
                .findFirst()
                .orElseThrow(() -> new ServiceException(FmsErrorCode.REPAYMENT_CURRENCY_ERROR));
        fmsOtherPaymentReceiptVo.setCurrencyId(baseData.getBaseDataId());
        fmsOtherPaymentReceiptVo.setCurrencyName(baseData.getEnName());
    }

    /**
     * 设置收支项目
     *
     * @param fmsOtherPaymentReceiptVo 其他收款单
     */
    private void setRevenueExpenditureItem(FmsOtherPaymentReceiptVo fmsOtherPaymentReceiptVo) {
        List<MBaseData> baseDataList = sysBaseDataService.getBuildInInformation(
                BaseDataTypeConstants.REVENUE_INCOME_ITEM,
                EnableDisableEnum.ENABLE.getValue());
        MBaseData baseData = baseDataList.stream().filter(base -> StringUtils.equals(base.getCnName(), "还款收入"))
                .findFirst()
                .orElseThrow(() -> new ServiceException(FmsErrorCode.REPAYMENT_REVENUE_EXPENDITURE_ITEM));
        fmsOtherPaymentReceiptVo.setIncomeId(baseData.getBaseDataId());
        fmsOtherPaymentReceiptVo.setIncomeName(baseData.getCnName());
    }

    /**
     * 设置基础账号信息
     *
     * @param orgId                    组织id
     * @param fmsOtherPaymentReceiptVo 其他收款单数据设置
     */
    private void setBasicAccount(Long orgId, FmsOtherPaymentReceiptVo fmsOtherPaymentReceiptVo) {
        SysBankAccountReqVo bankAccountReqVo = new SysBankAccountReqVo();
        bankAccountReqVo.setModuleId(orgId);
        bankAccountReqVo.setModuleName(ModuleConstants.SYSTEM);
        bankAccountReqVo.setAccountStatus(EnableDisableEnum.ENABLE.getValue());
        BaseResult<List<SysBankAccountPageVo>> baseResult = sysBankAccountService.queryList(bankAccountReqVo);
        if (!baseResult.isSuccess()) {
            throw new ServiceException(baseResult.errorCode());
        }
        List<SysBankAccountPageVo> dataList = baseResult.getData();
        if (CollUtil.isEmpty(dataList)) {
            throw new ServiceException(FmsErrorCode.REPAYMENT_BANK_ACCOUNT_ERROR);
        }
        SysBankAccountPageVo sysBankAccount = dataList.get(0);
        fmsOtherPaymentReceiptVo.setBasicAccountId(sysBankAccount.getAccountId());
        fmsOtherPaymentReceiptVo.setBasicAccount(sysBankAccount.getBankName());
        fmsOtherPaymentReceiptVo.setBasicAccountName(sysBankAccount.getAccountName());
        fmsOtherPaymentReceiptVo.setBasicAccountNumber(sysBankAccount.getBankAccount());
    }

    /**
     * 审核驳回
     *
     * @param formId 还款单id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult reject(Long formId) {
        repaymentBillService.update(new LambdaUpdateWrapper<FmsRepaymentBillBase>()
                .set(FmsRepaymentBillBase::getFlowState, PcsFlowStateEnum.REJECTED.getCode())
                .set(FmsRepaymentBillBase::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .eq(FmsRepaymentBillBase::getBillId, formId));

        return PcsBizEventResult.success();
    }

}
