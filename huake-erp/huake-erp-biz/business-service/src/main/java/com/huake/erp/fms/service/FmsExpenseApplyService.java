package com.huake.erp.fms.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.NumberUtil;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.annotation.BizOrderStatusChange;
import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.BizAfterSalesOrderService;
import com.huake.erp.business.service.BizDomesticOrderBaseService;
import com.huake.erp.business.service.BizExportOrderBaseService;
import com.huake.erp.business.service.BizPurchaseOrderService;
import com.huake.erp.business.service.BizSaleReturnOrderService;
import com.huake.erp.business.service.BizSupplyReturnService;
import com.huake.erp.business.service.cancel.IOrderRevokeService;
import com.huake.erp.business.service.printutils.HtmlToPdfUtils;
import com.huake.erp.business.util.CurrencyRateConvertUtil;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.business.vo.resp.BizExcelPrintCodeAccountVo;
import com.huake.erp.business.vo.resp.BizRefundApplyInfosForSaleProfitDTO;
import com.huake.erp.common.annotation.RevokeHandler;
import com.huake.erp.common.tools.annotation.CancelOrderOperateCheck;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.fms.dao.FmsExpenseApplyMapper;
import com.huake.erp.fms.entity.FmsBorrowMoneyBillBase;
import com.huake.erp.fms.entity.FmsExpenseApply;
import com.huake.erp.fms.entity.FmsExpenseApplyItem;
import com.huake.erp.fms.entity.FmsLoanRepaymentRecord;
import com.huake.erp.fms.entity.FmsPaymentRelationBill;
import com.huake.erp.fms.enums.FmsBorrowDeductionTypeEnum;
import com.huake.erp.fms.enums.FmsPaymentStatusEnum;
import com.huake.erp.fms.service.change.FmsInputInvoiceChangeService;
import com.huake.erp.fms.vo.redflush.FmsPaymentRedFlushPopDetailVO;
import com.huake.erp.fms.vo.req.FmsExpenseApplyEditVo;
import com.huake.erp.fms.vo.req.FmsExpenseApplySearchVo;
import com.huake.erp.fms.vo.req.FmsExpenseApplyVo;
import com.huake.erp.fms.vo.req.FmsGeneratePaymentBillVo;
import com.huake.erp.fms.vo.req.FmsInputRelOrderPageVo;
import com.huake.erp.fms.vo.req.FmsLoanRepaymentRecordVo;
import com.huake.erp.fms.vo.resp.FmsAccountInfoRespVo;
import com.huake.erp.fms.vo.resp.FmsExpenseApplyDetailVo;
import com.huake.erp.fms.vo.resp.FmsExpenseApplySourceRespVo;
import com.huake.erp.fms.vo.resp.FmsExpenseToBorrowRespVo;
import com.huake.erp.fms.vo.resp.FmsInputRelOrderPageRespVo;
import com.huake.erp.fms.vo.resp.SourceBillVo;
import com.huake.erp.fms.vo.resp.cancel.FmsBillCheckCancelVo;
import com.huake.erp.fms.vo.resp.cancel.FmsExpenseApplyCheckCancelVo;
import com.huake.erp.fms.vo.resp.cancel.FmsPaymentBillCancelAmountVo;
import com.huake.erp.i18n.util.CommonI18nParamUtil;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizOrderIsCancelEnum;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.base.msg.OrderCancelErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ResultCode;
import com.huake.erp.model.system.enums.AttachmentTypeEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.enums.BizOrderSourceMappingEnum;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.system.util.DecimalFormatUtil;
import com.huake.erp.system.util.SystemConfigCache;
import com.huake.erp.user.annotation.PrintTemplateData;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.entity.SysUserBankAccount;
import com.huake.erp.user.service.IBizPrintService;
import com.huake.erp.user.service.SysUserBankAccountService;
import com.huake.erp.user.vo.resp.SysDecimalRespVo;
import com.huake.erp.wms.entity.WmsOrderTrace;
import com.huake.erp.wms.entity.WmsSettlementBase;
import com.huake.erp.wms.enums.WmsSettlmentGenerateEnum;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.wms.service.WmsSettlementBaseService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 费用报销申请单(FmsExpenseApply)表服务实现类
 *
 * @author sunxk
 * @since 2023-06-10
 */
@Slf4j
@Service
@RevokeHandler(billType = BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER)
@PrintTemplateData(billType = SysRuleBillCodeEnum.EXPENSE_APPLY_ORDER, dataCode = "expenseApply")
@FileObjTypeData(objType = {FileObjTypeEnum.TRAVEL_EXPENSE_APPLY, FileObjTypeEnum.EXPENSE_APPLY})
public class FmsExpenseApplyService extends ServiceImpl<FmsExpenseApplyMapper, FmsExpenseApply> implements IBizPrintService, IFileObjService, IOrderRevokeService {


    @Resource
    private FmsExpenseApplyItemService expenseApplyItemService;

    @Resource
    private FmsLoanRepaymentRecordService loanRepaymentRecordService;

    @Resource
    private FmsBorrowMoneyBillService borrowMoneyBillService;

    @Resource
    private ProcessOperation processOperation;

    @Resource
    private BizAfterSalesOrderService afterSalesOrderService;

    @Resource
    private BizSaleReturnOrderService saleReturnOrderService;

    @Resource
    private WmsOrderTraceService orderTraceService;

    @Resource
    private BizSupplyReturnService supplyReturnService;

    @Resource
    private FmsPaymentBillBaseService paymentBillBaseService;

    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;

    @Resource
    private FmsExpenseApplyMapper expenseApplyMapper;

    @Resource
    private SysFileService sysFileService;

    @Resource
    private SysUserBankAccountService userBankAccountService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;

    @Resource
    private WmsSettlementBaseService settlementBaseService;
    @Resource
    private FmsPaymentRelationBillService paymentRelationBillService;
    @Resource
    private BizPurchaseOrderService purchaseOrderService;
    @Resource
    private BizDomesticOrderBaseService domesticOrderBaseService;
    @Resource
    private BizExportOrderBaseService exportOrderBaseService;

    @Resource
    private FmsPaymentBillBaseService fmsPaymentBillBaseService;
    @Resource
    private FmsInputInvoiceService fmsInputInvoiceService;
    @Resource
    private FmsInputInvoiceChangeService fmsInputInvoiceChangeService;

    /**
     * 通过ID查询单条数据
     *
     * @param applyId 主键
     * @return 实例对象
     */
    public BaseResult<FmsExpenseApplyDetailVo> queryDetailById(Long applyId) {
        FmsExpenseApply expenseApply = this.queryById(applyId);
        // 单据属于其它组织时按无数据处理，避免用其它组织的单号查看单据
        if (!Objects.equals(expenseApply.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }
        FmsExpenseApplyDetailVo vo = new FmsExpenseApplyDetailVo();
        vo.setBase(expenseApply);
        List<FmsExpenseApplyItem> expenseApplyItems = expenseApplyItemService.queryItemsByApplyId(applyId);
        List<Long> itemIds = expenseApplyItems.stream().map(FmsExpenseApplyItem::getItemId).collect(Collectors.toList());
        // 获取明细附件信息
        Map<Long, List<BizFileResp>> fullFiles = fileRelatedSearchService.getFullFileMapByObjId(itemIds, FileObjTypeEnum.EXPENSE_APPLY.getObjType());
        expenseApplyItems.forEach(item -> {
            item.setFileResps(fullFiles.get(item.getItemId()));
            if (item.getActualPaymentStatus() == 3) {
                item.setIsRedFlush(true);
            }
        });
        vo.setExpenseApplyItems(expenseApplyItems);
        // 查询借款单
        FmsLoanRepaymentRecordVo repaymentRecordVo = loanRepaymentRecordService.queryLoanRepaymentRecord(applyId);
        if (Objects.nonNull(repaymentRecordVo)) {
            FmsBorrowMoneyBillBase moneyBill = borrowMoneyBillService.getBaseMapper().selectById(repaymentRecordVo.getLoanId());
            if (Objects.nonNull(moneyBill)) {
                repaymentRecordVo.setLoanAmount(moneyBill.getBorrowAmount());
                repaymentRecordVo.setLoanDate(moneyBill.getBillDate());
                repaymentRecordVo.setLoanCode(moneyBill.getBillCode());
                repaymentRecordVo.setLoanRemainAmount(moneyBill.getBorrowBalance());
                repaymentRecordVo.setCurrencyId(moneyBill.getCurrencyId());
                repaymentRecordVo.setCurrencyName(moneyBill.getCurrencyName());
            }
        }
        vo.setExpenseApplyLoan(repaymentRecordVo);

        // 获取生成的付款单(审批通过已完成) 对应的水单信息
        if (expenseApply != null && BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue().equals(expenseApply.getBillType())
                && Objects.equals(BizOrderStatusEnum.COMPLETED.getValue(), expenseApply.getApplyStatus())) {
            List<BizFileResp> bizFileRespList = fmsPaymentBillBaseService.getBizFileRespList(applyId);
            vo.setFileResps(bizFileRespList);
        }

        return BaseResult.ofSuccess(vo);
    }

    /**
     * 通过ID查询单条数据
     *
     * @param applyId 主键
     * @return 实例对象
     */
    public FmsExpenseApply queryById(Long applyId) {
        FmsExpenseApply expenseApply = expenseApplyMapper.queryById(applyId);
        if (Objects.isNull(expenseApply)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_BASE_ORDER_NOT_EXIST);
        }
        return expenseApply;
    }

    /**
     * 分页查询费用报销单
     *
     * @param searchVo 筛选条件
     * @return 查询结果
     */
    public BaseResult<Page<FmsExpenseApply>> getPage(FmsExpenseApplySearchVo searchVo) {
        if (searchVo.getEndTime() != null) {
            searchVo.setEndTime(DateUtil.offsetDay(searchVo.getEndTime(), 1));
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();
        searchVo.setOrgId(orgId);
        // 查询分费用报销单
        Page<FmsExpenseApply> page = new Page<>(searchVo.getPageNum(), searchVo.getPageSize());
        Page<FmsExpenseApply> expenseApplyPage = expenseApplyMapper.getExpenseApplyList(page, searchVo);
        List<FmsExpenseApply> records = expenseApplyPage.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            // 设置源单编号
            setApplySourceBill(records);
            // 计算应付总金额
            setApplyAmount(records, orgId);
        }
        return BaseResult.ofSuccess(expenseApplyPage);
    }

    /**
     * 新增费用报销申请单
     *
     * @param expenseApplyVo 实例对象
     * @return 实例对象
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> saveExpenseApply(FmsExpenseApplyVo expenseApplyVo) {
        Integer applySource = expenseApplyVo.getApplySource();
        // 如果是物流结算单生成费用报销单
        List<WmsSettlementBase> wmsSettlementBases = new ArrayList<>();
        if (applySource == 2) {
            List<Long> settlementIds = expenseApplyVo.getExpenseApplyItems().stream().map(FmsExpenseApplyItem::getSourceBillId).collect(Collectors.toList());
            wmsSettlementBases = settlementBaseService.validSettlementToExpenseApply(settlementIds);
        }
        // 保存费用报销申请单
        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();
        Long applyId = IdWorker.getId();
        // 生成编码并校验
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.EXPENSE_APPLY_ORDER, BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER,
                applyId, expenseApplyVo.getApplyCode(), user.getOrgId(), user.getTenantId());
        expenseApplyVo.setApplyCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        // 如果费用报销单存在借款单抵扣费用
        FmsLoanRepaymentRecordVo expenseApplyLoanVo = expenseApplyVo.getExpenseApplyLoan();
        if (Objects.nonNull(expenseApplyLoanVo)) {
            // 判断币别是否一直
            if (!expenseApplyVo.getCurrencyName().equals(expenseApplyLoanVo.getCurrencyName())) {
                throw new ServiceException(FmsErrorCode.E70880);
            }
            // 判断所选借款单剩余还款额 是否可以被抵扣
            checkBorrowMoneyIsEnough(expenseApplyLoanVo);
            expenseApplyLoanVo.setObjId(applyId);
            expenseApplyLoanVo.setObjType(BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue());
            expenseApplyLoanVo.setObjCode(expenseApplyVo.getApplyCode());
            expenseApplyLoanVo.setOrgId(orgId);
            expenseApplyLoanVo.setCreateName(user.getRealName());
            loanRepaymentRecordService.save(expenseApplyLoanVo);
        }
        // 默认未完成
        if (Objects.isNull(expenseApplyVo.getApplyStatus())) {
            expenseApplyVo.setApplyStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        }
        if (Objects.isNull(expenseApplyVo.getApprovalStatus())) {
            expenseApplyVo.setApprovalStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        }
        expenseApplyVo.setBillType(BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue());
        expenseApplyVo.setOrgId(orgId);
        expenseApplyVo.setApplyId(applyId);
        expenseApplyVo.setPaymentStatus(FmsPaymentStatusEnum.UNPAID.getVal());
        // 对费用报销项累加求和
        List<FmsExpenseApplyItem> expenseApplyItems = expenseApplyVo.getExpenseApplyItems();
        expenseApplyItems.forEach(applyItem -> {
            applyItem.setApplyId(applyId);
            applyItem.setOrgId(orgId);
            BigDecimal baseCurrencyAmount = CurrencyRateConvertUtil.convert(expenseApplyVo.getCurrencyName(), applyItem.getCostAmount());
            applyItem.setBaseCurrencyAmount(baseCurrencyAmount);
        });
        // 本位币计算
        expenseApplyVo.setBaseCurrencyAmount(CurrencyRateConvertUtil.convert(expenseApplyVo.getCurrencyName(), expenseApplyVo.getApplyAmount()));
        expenseApplyVo.setTotalBaseCurrencyAmount(CurrencyRateConvertUtil.convert(expenseApplyVo.getCurrencyName(), expenseApplyVo.getTotalReimbursement()));
        expenseApplyVo.setTotalLoanWriteOffCurrencyAmount(CurrencyRateConvertUtil.convert(expenseApplyVo.getCurrencyName(), expenseApplyVo.getTotalLoanWriteOffAmount()));
        // 保存费用报销单
        expenseApplyMapper.insert(expenseApplyVo);
        // 保存费用报销明细
        expenseApplyItemService.saveBatch(expenseApplyItems);
        if (applySource == 2) {
            // 如果是从物流结算单生成的费用报销单，则需要保存用户银行账号信息
            SysUserBankAccount sysUserBankAccount = BeanUtil.copyProperties(expenseApplyVo, SysUserBankAccount.class);
            // 保存用户银行账号信息
            userBankAccountService.saveUserBankAccount(sysUserBankAccount);
            // 更新物流结算单付款申请单状态
            settlementBaseService.updatePaymentApply2Generated(wmsSettlementBases, WmsSettlmentGenerateEnum.GENERATED_EXPENSE_APPLY);
        }
        // 手工新增和物流结算生成均需保存来源单据及借款单溯源。
        saveOrderTrace(expenseApplyVo, expenseApplyItems);
        // 关联订单附件处理
        handleRelationFile(expenseApplyItems);
        return BaseResult.ofSuccess(expenseApplyVo);
    }


    /**
     * 批量生成费用报销申请单
     *
     * @param expenseApplyVos 实例对象
     */
    @Transactional(rollbackFor = Exception.class)
    public void generateExpenseApply(List<FmsExpenseApplyVo> expenseApplyVos) {
        // 批量生成费用报销申请单
        if (CollUtil.isEmpty(expenseApplyVos)) {
            BaseResult.ofFail(ResultCode.PARAM_MISS);
            return;
        }
        log.info("generateExpenseApply param = {}", expenseApplyVos);
        expenseApplyVos.forEach(this::saveExpenseApply);
    }


    /**
     * 判断所选借款单剩余还款额
     *
     * @param loanRepaymentRecord 借款单抵扣还款明细
     */
    public void checkBorrowMoneyIsEnough(FmsLoanRepaymentRecord loanRepaymentRecord) {
        if (Objects.nonNull(loanRepaymentRecord)) {
            BigDecimal deductionAmount = loanRepaymentRecord.getDeductionAmount();
            if (Objects.isNull(deductionAmount)) {
                throw new ServiceException(FmsErrorCode.E70860);
            }
            // 借款单id
            Long loanId = loanRepaymentRecord.getLoanId();
            FmsBorrowMoneyBillBase borrowMoneyBillBase = borrowMoneyBillService.getBaseMapper().selectById(loanId);
            if (Objects.isNull(borrowMoneyBillBase)) {
                throw new ServiceException(FmsErrorCode.E70861);
            }
            if (borrowMoneyBillBase.getBorrowBalance().compareTo(deductionAmount) < 0) {
                throw new ServiceException(FmsErrorCode.BORROW_DEDUCTION_MONEY_FAILURE_PARAM, borrowMoneyBillBase.getBillCode(), borrowMoneyBillBase.getBorrowBalance(), deductionAmount);
            }
        }
    }

    /**
     * 判断所选借款单剩余还款额（多借款单）
     *
     * @param currencyName 币别英文名
     * @param loanRepaymentRecordList 借款单抵扣还款明细列表
     */
    public void checkBorrowMoneyIsEnough(String currencyName, List<? extends FmsLoanRepaymentRecord> loanRepaymentRecordList) {
        if (CollUtil.isNotEmpty(loanRepaymentRecordList)) {
            List<Long> loanIdList = loanRepaymentRecordList.stream().map(FmsLoanRepaymentRecord::getLoanId).collect(Collectors.toList());
            List<FmsBorrowMoneyBillBase> borrowMoneyBillBases = borrowMoneyBillService.getBaseMapper().selectByIds(loanIdList);
            // 校验借款单币别是否与本单据币别一致！
            borrowMoneyBillBases.forEach(v -> {
                if (!Objects.equals(currencyName, v.getCurrencyName())) {
                    throw new ServiceException(FmsErrorCode.BORROW_DEDUCTION_CURRENCY_ERROR);
                }
            });
            loanRepaymentRecordList.forEach(this::checkBorrowMoneyIsEnough);
        }
    }

    /**
     * 修改数据
     *
     * @param isSubmit           是否提交
     * @param applyId            费用报销申请单id
     * @param expenseApplyEditVo 费用报销申请单修改入参
     * @return 实例对象
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = FmsExpenseApply.class, ids = "#applyId", statusColumn = "apply_status")
    public BaseResult<Object> editExpenseApply(Boolean isSubmit, Long applyId, FmsExpenseApplyEditVo expenseApplyEditVo) {
        FmsExpenseApply expenseApply = queryById(applyId);
        FmsExpenseApply voExpenseApply = expenseApplyEditVo.getExpenseApply();
        BeanUtil.copyProperties(voExpenseApply, expenseApply);

        // 判断所选借款单剩余还款额 是否可以被抵扣
        this.checkBorrowMoneyIsEnough(expenseApplyEditVo.getExpenseApplyLoan());
        // 报销费用报销明细维护
        itemManage(applyId, expenseApplyEditVo);
        // 报销费用借款单抵扣费用
        FmsLoanRepaymentRecord applyLoan = expenseApplyEditVo.getExpenseApplyLoan();
        loanManage(applyId, expenseApply.getApplyCode(), applyLoan, BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER);
        // 本位币计算
        expenseApply.setBaseCurrencyAmount(CurrencyRateConvertUtil.convert(voExpenseApply.getCurrencyName(), expenseApply.getApplyAmount()));
        expenseApply.setTotalBaseCurrencyAmount(CurrencyRateConvertUtil.convert(voExpenseApply.getCurrencyName(), expenseApply.getTotalReimbursement()));
        expenseApply.setTotalLoanWriteOffCurrencyAmount(CurrencyRateConvertUtil.convert(voExpenseApply.getCurrencyName(), expenseApply.getTotalLoanWriteOffAmount()));
        if (Objects.equals(expenseApply.getApprovalStatus(), PcsFlowStateEnum.REJECTED.getCode())) {
            processOperation.disable(applyId);
        }
        if (Objects.equals(isSubmit, Boolean.TRUE)) {
            // 提交时更新单据状态为执行中
            expenseApply.setApplyStatus(BizOrderStatusEnum.EXECUTE.getValue());
        }
        // 更新费用报销申请单
        expenseApplyMapper.updateById(expenseApply);
        // 修改时订单溯源处理
        updateOrderTrace(expenseApply);
        return BaseResult.ofSuccess(expenseApply);
    }

    private void updateOrderTrace(FmsExpenseApply expenseApply) {
        Long applyId = expenseApply.getApplyId();
        // 删除订单溯源
        orderTraceService.delete(applyId);
        // 保存订单溯源
        List<FmsExpenseApplyItem> expenseApplyItems = expenseApplyItemService.queryItemsByApplyId(applyId);
        saveOrderTrace(expenseApply, expenseApplyItems);
    }

    /**
     * 根据费用来源及已保存的借款抵扣记录，批量保存费用报销单溯源。
     *
     * 修订记录（2026-10-18）：原逻辑仅记录费用明细来源，遗漏借款单，导致关联单据弹窗无法溯源借款。
     * 新增（含物流结算生成）和编辑统一合并费用来源与借款关联，去重后批量写入；编辑先删除旧关系再重建。
     *
     * @param expenseApply 费用报销单
     * @param expenseApplyItems 费用报销明细
     */
    public void saveOrderTrace(FmsExpenseApply expenseApply, List<FmsExpenseApplyItem> expenseApplyItems) {
        log.debug("开始保存费用报销单溯源，applyId={}", expenseApply.getApplyId());
        // 1. 汇总前置单据，借款关联不依赖是否已审批扣款。
        Set<Long> sourceBillIds = expenseApplyItems.stream().map(FmsExpenseApplyItem::getSourceBillId)
                .filter(JHLongUtil::isNotNullOrZero).collect(Collectors.toSet());
        List<FmsLoanRepaymentRecordVo> loans = loanRepaymentRecordService.queryLoanRepaymentRecordList(
                expenseApply.getApplyId(), BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue());
        loans.stream().map(FmsLoanRepaymentRecord::getLoanId).filter(JHLongUtil::isNotNullOrZero).forEach(sourceBillIds::add);
        // 无前置单据时保留根节点，确保单据仍可参与后续溯源。
        if (CollUtil.isEmpty(sourceBillIds)) {
            sourceBillIds.add(NumberConstants.LONG_ZERO);
        }
        // 2. 来源关系去重后一次性写入，编辑时由调用方先删除旧关系。
        List<WmsOrderTrace> traces = new ArrayList<>();
        for (Long sourceBillId : sourceBillIds) {
            WmsOrderTrace trace = new WmsOrderTrace();
            trace.setOrderType(BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue());
            trace.setOrderId(expenseApply.getApplyId());
            trace.setOrderCode(expenseApply.getApplyCode());
            trace.setPreOrderId(sourceBillId);
            traces.add(trace);
        }
        orderTraceService.insertBatch(traces);
        log.debug("保存费用报销单溯源，applyId={}，关联数={}", expenseApply.getApplyId(), traces.size());
    }

    /**
     * 报销费用借款单抵扣费用
     *
     * @param applyId               费用报销申请单id
     * @param expenseCode           费用报销申请单编号
     * @param expenseApplyLoan      费用报销明细
     * @param bizSourceBillTypeEnum 单据类型
     */
    public void loanManage(Long applyId, String expenseCode, FmsLoanRepaymentRecord expenseApplyLoan, BizSourceBillTypeEnum bizSourceBillTypeEnum) {
        // 先取消原借款单抵扣费用 需要更新对接借款单剩余额度
        loanRepaymentRecordService.deleteExpenseApplyLoan(applyId);
        // 如果费用报销单存在借款单抵扣费用
        if (Objects.nonNull(expenseApplyLoan)) {
            // 后保存新借款单抵扣费用
            SecurityUserInfo user = SecurityUtil.getUser();
            expenseApplyLoan.setObjId(applyId);
            expenseApplyLoan.setObjType(bizSourceBillTypeEnum.getValue());
            expenseApplyLoan.setObjCode(expenseCode);
            expenseApplyLoan.setOrgId(user.getOrgId());
            expenseApplyLoan.setCreateName(user.getRealName());
            loanRepaymentRecordService.save(expenseApplyLoan);
        }
    }

    /**
     * 报销费用多借款单抵扣费用
     *
     * @param applyId               费用报销申请单id
     * @param expenseCode           费用报销申请单编号
     * @param expenseApplyLoanList  费用报销明细列表
     * @param bizSourceBillTypeEnum 单据类型
     */
    public void loanManage(Long applyId, String expenseCode, List<? extends FmsLoanRepaymentRecord> expenseApplyLoanList, BizSourceBillTypeEnum bizSourceBillTypeEnum) {
        // 先取消原借款单抵扣费用 需要更新对接借款单剩余额度
        loanRepaymentRecordService.deleteExpenseApplyLoan(applyId);
        // 如果费用报销单存在借款单抵扣费用
        if (CollUtil.isNotEmpty(expenseApplyLoanList)) {
            SecurityUserInfo user = SecurityUtil.getUser();
            List<FmsLoanRepaymentRecord> saveList = new ArrayList<>();
            for (FmsLoanRepaymentRecord expenseApplyLoan : expenseApplyLoanList) {
                expenseApplyLoan.setObjId(applyId);
                expenseApplyLoan.setObjType(bizSourceBillTypeEnum.getValue());
                expenseApplyLoan.setObjCode(expenseCode);
                expenseApplyLoan.setOrgId(user.getOrgId());
                expenseApplyLoan.setCreateName(user.getRealName());
                saveList.add(expenseApplyLoan);
            }
            loanRepaymentRecordService.saveBatch(saveList);
        }
    }


    /**
     * 费用报销明细维护
     *
     * @param applyId            费用报销申请单id
     * @param expenseApplyEditVo 费用报销明细
     */
    @Transactional(rollbackFor = Exception.class)
    public void itemManage(Long applyId, FmsExpenseApplyEditVo expenseApplyEditVo) {
        FmsExpenseApply expenseApply = expenseApplyEditVo.getExpenseApply();
        List<FmsExpenseApplyItem> addItems = expenseApplyEditVo.getAddItems();
        List<FmsExpenseApplyItem> editItems = expenseApplyEditVo.getEditItems();
        List<Long> deleteItems = expenseApplyEditVo.getDeleteItems();
        if (CollUtil.isNotEmpty(addItems)) {
            SecurityUserInfo user = SecurityUtil.getUser();
            addItems.forEach(applyItem -> {
                applyItem.setApplyId(applyId);
                applyItem.setOrgId(user.getOrgId());
                // 本位币计算
                BigDecimal baseCurrencyAmount = CurrencyRateConvertUtil.convert(expenseApply.getCurrencyName(), applyItem.getCostAmount());
                applyItem.setBaseCurrencyAmount(baseCurrencyAmount);
            });
            expenseApplyItemService.saveBatch(addItems);
            // 附件处理
            handleRelationFile(addItems);
        }
        if (CollUtil.isNotEmpty(editItems)) {
            editItems.forEach(applyItem -> {
                // 本位币计算
                BigDecimal baseCurrencyAmount = CurrencyRateConvertUtil.convert(expenseApply.getCurrencyName(), applyItem.getCostAmount());
                applyItem.setBaseCurrencyAmount(baseCurrencyAmount);
            });
            expenseApplyItemService.saveOrUpdateBatch(editItems);
            // 附件处理
            handleRelationFile(editItems);
        }
        if (CollUtil.isNotEmpty(deleteItems)) {
            expenseApplyItemService.removeBatchByIds(deleteItems);
            sysFileService.deleteFileByObjIds(deleteItems);
        }
    }


    /**
     * 删除费用报销申请单
     *
     * @param applyId 费用报销申请单id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = FmsExpenseApply.class, ids = "#applyId", statusColumn = "apply_status")
    public BaseResult<Object> delete(Long applyId) {
        FmsExpenseApply expenseApply = this.queryById(applyId);
        if (BizOrderStatusEnum.EXECUTE.getValue().equals(expenseApply.getApplyStatus())) {
            return BaseResult.ofFail(FmsErrorCode.DOCUMENTS_IN_EXECUTION_CANNOT_BE_DELETED);
        }
        List<FmsExpenseApplyItem> itemList = expenseApplyItemService.queryItemsByApplyId(applyId);
        if (BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue().equals(expenseApply.getSourceBillType())) {
            // 如果有部分作废无法删除
            if (itemList.stream().filter(r -> r.getIsCancel().equals(BizOrderIsCancelEnum.CANCEL.getValue())).count() > NumberConstants.LONG_ZERO) {
                return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_CANNOT_DELETE);
            }
            // 删除费用报销单后 需要更新物流结算单状态字段
            List<Long> settlementIds = Lists.newArrayList();
            if (expenseApply.getSourceBillId() != null) {
                settlementIds.add(expenseApply.getSourceBillId());
            }
            itemList.forEach(item -> {
                if (item.getSourceBillId() != null && BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue().equals(item.getSourceBillType())) {
                    settlementIds.add(item.getSourceBillId());
                }
            });
            settlementBaseService.updatePaymentApplyOrder2UnGenerated(settlementIds);
        }
        // 删除文件
        List<Long> itemIds = itemList.stream().map(FmsExpenseApplyItem::getItemId).collect(Collectors.toList());
        sysFileService.deleteFileByObjIds(itemIds);
        orderTraceService.delete(applyId);
        return BaseResult.ofSuccess(baseMapper.deleteById(expenseApply));
    }

    /**
     * 提交费用报销申请单
     *
     * @param applyId            费用报销申请单id
     * @param expenseApplyEditVo 费用报销申请单提交入参
     * @return 提交结果
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = FmsExpenseApply.class, ids = "#applyId", statusColumn = "apply_status")
    public BaseResult<Object> submit(Long applyId, FmsExpenseApplyEditVo expenseApplyEditVo) {
        FmsExpenseApply expense = expenseApplyMapper.queryById(applyId);
        // 提交后费用报销申请单 状态变更为执行中
        expenseApplyEditVo.getExpenseApply().setApplyStatus(BizOrderStatusEnum.EXECUTE.getValue());
        expenseApplyEditVo.getExpenseApply().setApprovalStatus(PcsFlowStateEnum.PENDING.getCode());
        FmsExpenseApply expenseApplyReq = expenseApplyEditVo.getExpenseApply();
        BaseResult<Object> baseResult;
        // 提交时若不存在 先保存再提交流程
        if (Objects.isNull(expense) && NumberUtil.equals(applyId, NumberConstants.LONG_ZERO)) {
            FmsExpenseApplyVo expenseApplyVo = new FmsExpenseApplyVo();
            BeanUtil.copyProperties(expenseApplyReq, expenseApplyVo);
            expenseApplyVo.setExpenseApplyItems(expenseApplyEditVo.getAddItems());
            expenseApplyVo.setExpenseApplyLoan(expenseApplyEditVo.getExpenseApplyLoan());
            baseResult = this.saveExpenseApply(expenseApplyVo);
            if (baseResult.isSuccess()) {
                expenseApplyVo = (FmsExpenseApplyVo) baseResult.getData();
                applyId = expenseApplyVo.getApplyId();
            }
        } else {
            // 提交时 若存在 则编辑后再提交
            baseResult = this.editExpenseApply(true, applyId, expenseApplyEditVo);
        }
        // 保存或编辑结果
        if (!baseResult.isSuccess()) {
            return baseResult;
        }
        // 提交审核流程
        processOperation.createProcess(getPcsSubmitParam(applyId))
                .addTrigger(PcsHiTriggerEnum.AGREE, this::approvedAfter)
                .addTrigger(PcsHiTriggerEnum.REJECT, this::rejectAfter)
                .setStateColumn(FmsExpenseApply::getApprovalStatus).start();
        return BaseResult.ofSuccess();
    }


    /**
     * 费用报销申请单审核通过之后逻辑
     *
     * @return #{@link PcsBizEventResult}
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult approvedAfter(Long transId) {
        log.info("FmsExpenseApply approved after {}", transId);
        BaseResult<FmsExpenseApplyDetailVo> baseResult = this.queryDetailById(transId);
        if (!baseResult.isSuccess()) {
            return PcsBizEventResult.fail(baseResult.errorCode());
        }
        FmsExpenseApplyDetailVo expenseApplyVo = baseResult.getData();
        // 更新费用报销申请单状态 & 生成付款单
        dealExpenseApply(expenseApplyVo);
        return PcsBizEventResult.success();
    }


    /**
     * 费用报销申请单审核拒绝之后逻辑
     *
     * @return #{@link PcsBizEventResult}
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult rejectAfter(Long transId) {
        log.info("FmsExpenseApply reject after {}", transId);
        BaseResult<FmsExpenseApplyDetailVo> baseResult = this.queryDetailById(transId);
        if (!baseResult.isSuccess()) {
            return PcsBizEventResult.fail(baseResult.errorCode());
        }
        FmsExpenseApplyDetailVo expenseApplyVo = baseResult.getData();
        FmsExpenseApply expenseApply = expenseApplyVo.getBase();
        expenseApply.setApplyStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        expenseApply.setApprovalStatus(PcsFlowStateEnum.REJECTED.getCode());
        baseMapper.updateById(expenseApply);
        return PcsBizEventResult.success();
    }

    /**
     * 费用报销申请单审核通过
     *
     * @param expenseApplyVo 费用报销申请单提交入参
     */
    private void dealExpenseApply(FmsExpenseApplyDetailVo expenseApplyVo) {
        // 变更扣减状态
        FmsExpenseApply expenseApply = expenseApplyVo.getBase();
        // 本位币计算
        expenseApply.setBaseCurrencyAmount(CurrencyRateConvertUtil.convert(expenseApply.getCurrencyName(), expenseApply.getApplyAmount()));
        expenseApply.setTotalBaseCurrencyAmount(CurrencyRateConvertUtil.convert(expenseApply.getCurrencyName(), expenseApply.getTotalReimbursement()));
        FmsLoanRepaymentRecordVo repaymentRecordVo = loanRepaymentRecordService.queryLoanRepaymentRecord(expenseApply.getApplyId());
        if (Objects.nonNull(repaymentRecordVo)) {
            // 如果费用报销单关联了借款单抵扣
            repaymentRecordVo.setIsDeduction(true);
            loanRepaymentRecordService.updateById(repaymentRecordVo);
            // 更新借款单余额
            borrowMoneyBillService.loanBalanceCompute(repaymentRecordVo.getObjId(), FmsBorrowDeductionTypeEnum.DEDUCTION);
        }
        // 待付金额 > 0 如果大于说明需要生成付款单 付款状态由生成的付款单审核后更新
        // 待付金额 < 0 说明不需要生成付款单 并且修改费用报销单付款状态为已付款
        boolean boo = expenseApply.getApplyAmount().compareTo(BigDecimal.ZERO) <= 0;
        if (boo) {
            expenseApply.setPaymentStatus(FmsPaymentStatusEnum.PAID.getVal());
        }
        expenseApply.setApplyStatus(BizOrderStatusEnum.COMPLETED.getValue());
        expenseApply.setApprovalStatus(PcsFlowStateEnum.AGREED.getCode());
        expenseApply.setSubmitDate(new Date());
        baseMapper.updateById(expenseApply);
        // 重新计算报销明细本位币金额
        List<FmsExpenseApplyItem> expenseItems = expenseApplyVo.getExpenseApplyItems().stream()
                .peek(item -> {
                    item.setBaseCurrencyAmount(CurrencyRateConvertUtil.convert(expenseApply.getCurrencyName(), item.getCostAmount()));
                    item.setActualPaymentStatus(1);
                })
                .collect(Collectors.toList());
        expenseApplyItemService.updateBatchById(expenseItems);
        // 费用报销单完成 生成进项发票逻辑：
        // 物流结算单生成的单据：
        if (BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue().equals(expenseApply.getSourceBillType()) && expenseApply.getApplySource().equals(2)) {
            // 获取关联的物流结算单（源单 + 报销明细行上的结算单，去重后按结算单逐张触发）
            Set<Long> wmsSettlementIds = new HashSet<>();
            if (expenseApply.getSourceBillId() != null) {
                wmsSettlementIds.add(expenseApply.getSourceBillId());
            }
            expenseApplyVo.getExpenseApplyItems().forEach(item -> {
                if (item.getSourceBillId() != null && BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue().equals(item.getSourceBillType())) {
                    wmsSettlementIds.add(item.getSourceBillId());
                }
            });
            // 生成物流结算单对应的进项发票（该物流结算单已存在进项发票时跳过生成）
            wmsSettlementIds.forEach(settlementId -> fmsInputInvoiceService.generateInputInvoiceFromWmsSettlement(settlementId, expenseApply.getApplyId(),
                    BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue(), expenseApply.getApplyCode()));
        }

        // 新增的单据:
        if (expenseApply.getApplySource().equals(1)) {
            fmsInputInvoiceService.generateInputInvoiceFromExpenseApply(expenseApply.getApplyId());
        }

        // 审核通过后 如果待付金额大于0 生成付款单
        if (boo) {
            log.info("dealExpenseApply applyAmount less 0");
            return;
        }
        FmsGeneratePaymentBillVo paymentBillVo = new FmsGeneratePaymentBillVo();
        paymentBillVo.setDeptId(expenseApply.getDeptId().toString());
        paymentBillVo.setDeptName(expenseApply.getDeptName());
        paymentBillVo.setApplicant(expenseApply.getCreateName());
        paymentBillVo.setPayableAmount(expenseApply.getApplyAmount());
        paymentBillVo.setActuallyAmount(BigDecimal.ZERO);
        paymentBillVo.setCurrencyId(expenseApply.getCurrencyId());
        paymentBillVo.setCurrencyName(expenseApply.getCurrencyName());
        paymentBillVo.setAccountId(null);
        paymentBillVo.setAccountName(expenseApply.getBankAccountName());
        paymentBillVo.setBankAccount(expenseApply.getBankAccountNo());
        paymentBillVo.setBankOfDeposit(expenseApply.getBankOfDeposit());
        paymentBillVo.setSourceBillId(String.valueOf(expenseApply.getApplyId()));
        paymentBillVo.setSourceId(expenseApply.getApplyId());
        paymentBillVo.setSourceBillType(BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue());
        paymentBillVo.setSourceBillCode(expenseApply.getApplyCode());
        // 付款单关联订单信息表
        FmsPaymentRelationBill relationBill = new FmsPaymentRelationBill();
        relationBill.setRelationId(expenseApply.getApplyId());
        relationBill.setRelationCode(expenseApply.getApplyCode());
        relationBill.setRelationBy(expenseApply.getCreateBy());
        relationBill.setRelationByName(expenseApply.getCreateName());
        relationBill.setRelationAmount(expenseApply.getApplyAmount());
        relationBill.setRelationBaseCurrencyAmount(expenseApply.getTotalBaseCurrencyAmount());
        paymentBillVo.setRelationBill(relationBill);
        paymentBillBaseService.generate(paymentBillVo);
    }


    /**
     * 费用报销申请单取消提交(只能单个取消)
     *
     * @param applyId 快递运输单id
     * @return 取消提交结果
     */
    public BaseResult<Object> cancelSubmit(Long applyId) {
        FmsExpenseApply expenseApply = this.queryById(applyId);
        // 设置费用报销申请单 未完成 状态
        expenseApply.setApplyStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        expenseApply.setApprovalStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        baseMapper.updateById(expenseApply);
        // 取消提交审核流程
        processOperation.cancel(applyId);
        return BaseResult.ofSuccess();
    }


    /**
     * 获取已完成下拉源单数据
     *
     * @param sourceBillType 主键
     * @return Object
     */
    public BaseResult<List<SourceBillVo>> getSourceBill(Integer sourceBillType) {
        if (Objects.equals(BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue(), sourceBillType)) {
            // 售后服务单
            return BaseResult.ofSuccess(afterSalesOrderService.getCompletedAfterSalesOrders());
        }
        if (Objects.equals(BizSourceBillTypeEnum.SALES_RETURN_ORDER.getValue(), sourceBillType)) {
            return BaseResult.ofSuccess(saleReturnOrderService.getCompletedSaleReturnOrders());
        }
        if (Objects.equals(BizSourceBillTypeEnum.PURCHASE_RETURN_ORDER.getValue(), sourceBillType)) {
            // 采购退货单
            return BaseResult.ofSuccess(supplyReturnService.getCompletedSupplyReturns(sourceBillType));
        }
        if (Objects.equals(BizSourceBillTypeEnum.PRODUCTION_RETURN_ORDER.getValue(), sourceBillType)) {
            // 生产退货单
            return BaseResult.ofSuccess(supplyReturnService.getCompletedSupplyReturns(sourceBillType));
        }
        return BaseResult.ofSuccess(Lists.newArrayList());
    }


    @Override
    public List<BizFileResp> getAttachment(Long orderId, AttachmentTypeEnum attachmentTypeEnum) {
        // 订单不存在
        BaseResult<FmsExpenseApplyDetailVo> baseResult = this.queryDetailById(orderId);
        List<BizFileResp> result = Lists.newArrayList();
        if (Objects.isNull(baseResult)) {
            return result;
        }
        switch (attachmentTypeEnum) {
            case DOCUMENT_ATTACHMENT, PRODUCT_ASSOCIATION_FILE -> result.addAll(getOrderAttachment(orderId));
            case ALL -> {
                result.addAll(getOrderAttachment(orderId));
            }
            default -> log.info("数据错误");
        }
        return result;
    }

    /**
     * 获取订单附件
     *
     * @param orderId 订单id
     * @return 订单附件
     */
    private List<BizFileResp> getOrderAttachment(Long orderId) {
        return fileRelatedSearchService.getFullFileByObjId(orderId);
    }

    /**
     * 提交时检查是否有作废/关闭的关联订单
     *
     * @param billId 单据ID
     * @return {@link FmsBillCheckCancelVo }
     */
    public BaseResult<FmsExpenseApplyCheckCancelVo> checkCancelRelationBill(Long billId, List<FmsExpenseApplyItem> items) {
        if (BizCommonCheckUtils.isNewOrder(billId)) {
            return BaseResult.ofSuccess();
        }
        FmsExpenseApply expenseApply = getOne(new LambdaQueryWrapper<FmsExpenseApply>()
                .eq(FmsExpenseApply::getApplyId, billId));
        if (Objects.isNull(expenseApply)) {
            throw new ServiceException(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }
        FmsExpenseApplyCheckCancelVo fmsBillCheckCancelVo = new FmsExpenseApplyCheckCancelVo();
        // 现有最新的报销明细
        if (CollUtil.isEmpty(items)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        List<FmsPaymentBillCancelAmountVo> cancelRelationBills = new ArrayList<>();
        List<FmsPaymentBillCancelAmountVo> toCancelRelationBills = new ArrayList<>();
        List<FmsPaymentBillCancelAmountVo> unCompletedRelationBills = new ArrayList<>();
        List<Long> sourceBillIds = items.stream().map(FmsExpenseApplyItem::getSourceBillId).filter(Objects::nonNull).distinct().collect(Collectors.toList());
        // 如果是无源单，直接返回
        if (CollUtil.isEmpty(sourceBillIds)) {
            return BaseResult.ofSuccess(fmsBillCheckCancelVo);
        }
        // 查询源单
        List<WmsOrderTrace> sourceOrders = orderTraceService.queryTracesForwardsAndPriority(sourceBillIds);
        if (CollUtil.isEmpty(sourceOrders)) {
            return BaseResult.ofSuccess(fmsBillCheckCancelVo);
        }
        for (WmsOrderTrace sourceOrder : sourceOrders) {
            // 判断源单状态
            Integer sourceOrderStatus = null;
            FmsPaymentBillCancelAmountVo cancelAmountVo = new FmsPaymentBillCancelAmountVo();
            cancelAmountVo.setOrderId(sourceOrder.getOrderId());
            cancelAmountVo.setOrderType(sourceOrder.getOrderType());
            cancelAmountVo.setOrderCode(sourceOrder.getOrderCode());
            if (BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(sourceOrder.getOrderType())) {
                BizPurchaseOrderBase purchaseOrderBase = purchaseOrderService.checkAndGetOrder(sourceOrder.getOrderId());
                sourceOrderStatus = purchaseOrderBase.getOrderStatus();
            } else if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(sourceOrder.getOrderType())) {
                BizDomesticOrderBase domesticOrderBase = domesticOrderBaseService.checkAndGetOrder(sourceOrder.getOrderId());
                sourceOrderStatus = domesticOrderBase.getOrderStatus();
            } else if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(sourceOrder.getOrderType())) {
                BizExportOrderBase exportOrderBase = exportOrderBaseService.checkAndGetOrder(sourceOrder.getOrderId());
                sourceOrderStatus = exportOrderBase.getDocumentStatus();
            }
            if (Objects.isNull(sourceOrderStatus)) {
                continue;
            }
            if (sourceOrderStatus.equals(BizOrderStatusEnum.UN_COMPLETED.getValue())) {
                unCompletedRelationBills.add(cancelAmountVo);
            } else if (sourceOrderStatus.equals(BizOrderStatusEnum.TO_CANCEL.getValue())) {
                toCancelRelationBills.add(cancelAmountVo);
            } else if (sourceOrderStatus.equals(BizOrderStatusEnum.CANCELLED.getValue())) {
                cancelRelationBills.add(cancelAmountVo);
            }
        }
        fmsBillCheckCancelVo.setCancelRelationBills(cancelRelationBills);
        fmsBillCheckCancelVo.setToCancelRelationBills(toCancelRelationBills);
        fmsBillCheckCancelVo.setUnCompletedRelationBills(unCompletedRelationBills);
        return BaseResult.ofSuccess(fmsBillCheckCancelVo);
    }

    /**
     * 获取已作废费用报销单明显
     *
     * @param billIds 费用报销单据id
     */
    public FmsBillCheckCancelVo getCancelledParentBills(List<Long> billIds, Date orderDate) {
        // 费用报销明细
        LambdaQueryWrapper<FmsExpenseApplyItem> relationWrapper = new LambdaQueryWrapper<FmsExpenseApplyItem>()
                .in(FmsExpenseApplyItem::getApplyId, billIds)
                .ne(FmsExpenseApplyItem::getIsCancel, BizOrderIsCancelEnum.NORMAL.getValue());
        if (Objects.nonNull(orderDate)) {
            relationWrapper.gt(FmsExpenseApplyItem::getCancelTime, orderDate);
        }
        List<FmsExpenseApplyItem> relationExpenseApplyItems = expenseApplyItemService.list(relationWrapper);
        if (CollUtil.isEmpty(relationExpenseApplyItems)) {
            return null;
        }
        FmsBillCheckCancelVo checkCancelVo = new FmsBillCheckCancelVo();
        List<FmsPaymentBillCancelAmountVo> cancelBills = new ArrayList<>();
        List<FmsPaymentBillCancelAmountVo> closeBills = new ArrayList<>();
        List<FmsExpenseApplyItem> deductionExpenseItemInfos = new ArrayList<>();
        BigDecimal totalDeductionAmount = BigDecimal.ZERO;
        for (FmsExpenseApplyItem relationExpenseApplyItem : relationExpenseApplyItems) {
            if (relationExpenseApplyItem.getIsCancel().equals(BizOrderIsCancelEnum.CANCEL.getValue())) {
                cancelBills.add(buildCancelAmountVo(relationExpenseApplyItem));
            } else if (relationExpenseApplyItem.getIsCancel().equals(BizOrderIsCancelEnum.CLOSE.getValue())) {
                closeBills.add(buildCancelAmountVo(relationExpenseApplyItem));
            }
            totalDeductionAmount = totalDeductionAmount.add(relationExpenseApplyItem.getCostAmount());
            deductionExpenseItemInfos.add(relationExpenseApplyItem);
        }
        if (totalDeductionAmount.compareTo(BigDecimal.ZERO) == 0 && CollUtil.isEmpty(cancelBills) && CollUtil.isEmpty(closeBills)) {
            return null;
        }
        checkCancelVo.setTotalAmount(totalDeductionAmount);
        checkCancelVo.setCancelRelationBills(cancelBills);
        checkCancelVo.setCloseRelationBills(closeBills);
        checkCancelVo.setDeductionExpenseItemInfos(deductionExpenseItemInfos);
        return checkCancelVo;
    }

    private FmsPaymentBillCancelAmountVo buildCancelAmountVo(FmsExpenseApplyItem relationExpenseApplyItem) {
        FmsPaymentBillCancelAmountVo cancelAmountVo = new FmsPaymentBillCancelAmountVo();
        cancelAmountVo.setOrderId(relationExpenseApplyItem.getSourceBillId());
        cancelAmountVo.setOrderCode(relationExpenseApplyItem.getSourceBillCode());
        cancelAmountVo.setOrderType(relationExpenseApplyItem.getSourceBillType());
        cancelAmountVo.setDeductionAmount(relationExpenseApplyItem.getCostAmount());
        return cancelAmountVo;
    }

    @Override
    public BizExcelPrintCodeAccountVo loadOrderCodeAndAccountId(Long orderId) {
        FmsExpenseApply orderBase = baseMapper.selectById(orderId);
        if (Objects.isNull(orderBase)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_BASE_ORDER_NOT_EXIST);
        }
        BizExcelPrintCodeAccountVo vo = new BizExcelPrintCodeAccountVo();
        vo.setOrderCode(orderBase.getApplyCode());
        return vo;
    }

    @Override
    public PrintModel getPrintData(Long orderId) {
        BaseResult<FmsExpenseApplyDetailVo> baseResult = this.queryDetailById(orderId);
        if (baseResult.isSuccess()) {
            FmsExpenseApplyDetailVo detailData = baseResult.getData();
            SecurityUserInfo user = SecurityUtil.getUser();
            detailData.setPrintOrgId(user.getOrgId());
            detailData.setFormId(orderId);
            detailData.setPrintUserId(detailData.getCreateBy());
            detailData.setFormId(orderId);
            detailData.setOrderFlowStatus(detailData.getBase().getApprovalStatus());
            detailData.setIsEnableApproval(BizCommonCheckUtils.isEnableApproval(detailData.getBase().getInstanceId()));
            return detailData;
        }
        return null;
    }

    /**
     * 根据主键查询编码信息
     *
     * @param ids 业务主键集合
     * @return 编码信息
     */
    @Override
    public Set<FileTypeModel> getObjCode(List<Long> ids) {
        Set<FileTypeModel> codes = new HashSet<>();
        List<FmsExpenseApply> manages = this.list(new LambdaQueryWrapper<FmsExpenseApply>()
                .in(FmsExpenseApply::getApplyId, ids));
        for (FmsExpenseApply info : manages) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(info.getApplyCode());
            model.setObjId(info.getApplyId());
            codes.add(model);
        }
        return codes;
    }

    @Override
    public List<String> specialFields() {
        return Lists.newArrayList("本单数据源-费用基本信息-应付金额"/*, "本单数据源-费用基本信息-审批状态"*/);
    }

    @Override
    public void specialDealProcessingFields(JSONObject obj, long orderId) {
        JSONObject tradeObj = obj.getJSONObject("本单数据源-费用基本信息");
        if (tradeObj != null) {
            FmsExpenseApply expenseApply = getById(orderId);
            BigDecimal totalReimbursement = expenseApply.getTotalReimbursement();
            if (Objects.isNull(totalReimbursement)) {
                FmsExpenseApplyDetailVo vo = new FmsExpenseApplyDetailVo();
                vo.setExpenseApplyItems(expenseApplyItemService.queryItemsByApplyId(orderId));
                BigDecimal expenseTotal = BigDecimal.ZERO;
                for (FmsExpenseApplyItem e : vo.getExpenseApplyItems()) {
                    BigDecimal costAmount = e.getCostAmount();
                    expenseTotal = expenseTotal.add(costAmount);
                }
                totalReimbursement = expenseTotal;
            }
            // 获取系统配置
            SysDecimalRespVo config = SystemConfigCache.getConfig(DecimalFormatUtil.AMOUNT_SETTING_KEY);
            Boolean zeroSwitch = config.getZeroSwitch();
            Integer decimalDigit = config.getDecimalDigit();
            if (Boolean.TRUE.equals(zeroSwitch)) {
                BigDecimal stripped = totalReimbursement.stripTrailingZeros();
                int currentScale = stripped.scale();
                if (currentScale < decimalDigit) {
                    stripped = stripped.setScale(decimalDigit, RoundingMode.UNNECESSARY);
                }
                tradeObj.put("本单数据源-费用基本信息-报销金额", stripped.toPlainString());
            } else {
                tradeObj.put("本单数据源-费用基本信息-报销金额", totalReimbursement.stripTrailingZeros().toPlainString());
            }
//            BigDecimal decimal = BigDecimal.valueOf(expenseTotal);
            tradeObj.put("本单数据源-费用基本信息-大写报销金额", HtmlToPdfUtils.convertToChinese(totalReimbursement));
        }
    }

    @Override
    public String specialProcessingFields(JSONObject obj, String printKey) {
        JSONObject tradeObj = obj.getJSONObject("本单数据源-费用基本信息");
        if (tradeObj != null) {
            BigDecimal price = tradeObj.getBigDecimal("本单数据源-费用基本信息-应付金额");
            tradeObj.put("本单数据源-费用基本信息-大写应付金额", HtmlToPdfUtils.convertToChineseCurrency(price));
        }
        if (StringUtils.equals(printKey, "本单数据源-费用基本信息-应付金额")) {
            BigDecimal price = tradeObj.getBigDecimal("本单数据源-费用基本信息-应付金额");
            return String.valueOf(price);
        } else {
            return obj.getString(printKey);
        }
    }

    /**
     * 获取费用报销申请单提交参数
     *
     * @param applyId 主键id
     * @return 流程参数
     */
    private PcsSubmitParam getPcsSubmitParam(Long applyId) {
        FmsExpenseApply expense = getById(applyId);
        PcsSubmitParam p = new PcsSubmitParam();
        p.setModelId(expense.getInstanceId());
        p.setFormId(applyId);
        p.setFormCode(expense.getApplyCode());
        p.setPreparedBy(expense.getCreateBy());
        p.setPreparedName(expense.getCreateName());
        p.setDeptId(expense.getDeptId());
        p.setDeptName(expense.getDeptName());
        // 单据日期：费用报销单无独立单据日期字段，统一取单据创建时间
        p.setBillDate(expense.getCreateTime());
        p.setBillType(BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue());
        p.setBizFormData(expense);
        return p;
    }

    /**
     * 校验费用报销单是否可撤回
     *
     * @param sourceOrderId   费用报销单ID
     * @param sourceOrderType 费用报销单类型
     */
    @Override
    public BaseResult<Object> doCheckRevoke(Long sourceOrderId, Integer sourceOrderType) {
        log.info("FmsExpenseApply doCheckRevoke sourceOrderId = {} sourceOrderType = {}", sourceOrderId, sourceOrderType);
        FmsExpenseApply expenseApply = getById(sourceOrderId);
        // 基础条件验证
        BaseResult<Object> baseResult = baseCheck(expenseApply);
        if (Objects.nonNull(baseResult)) {
            return baseResult;
        }

        // 校验下游单据付款单是否已完成或待审核
        paymentBillBaseService.doCheckRevokeByApplyId(sourceOrderId);

        // 校验 进项发票
        fmsInputInvoiceChangeService.doCheckRevokeBySourceOrderIdAndType(Collections.singletonList(sourceOrderId), BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue(), Boolean.TRUE);

        //

        return BaseResult.ofSuccess();
    }

    private BaseResult<Object> baseCheck(FmsExpenseApply expenseApply) {
        if (expenseApply == null) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        Integer applyStatus = expenseApply.getApplyStatus();
        // 非已完成的费用报销单不能发起撤回
        if (!BizOrderStatusEnum.COMPLETED.getValue().equals(applyStatus)) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_NOT_ALLOW_REVOKE);
        }
        // 冻结中的供货计划单不能发起撤回
        if (expenseApply.getOrderFreezeStatus()) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_NOT_ALLOW_REVOKE);
        }

        if (BizOrderStatusEnum.UN_COMPLETED.getValue().equals(applyStatus)) {
            return BaseResult.ofFail(OrderCancelErrorCode.DOCUMENTS_IN_UNFINISHED_STATUS_CANNOT_BE_WITHDRAWN);
        }
        return null;
    }

    /**
     * 费用报销单撤回逻辑
     *
     * @param sourceOrderId 费用报销单ID
     * @return 是否成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.EXPENSE_APPLY_ORDER, operateType = BizOrderOperateTypeEnum.REVOKE, ids = "#sourceOrderId")
    public BaseResult<Object> doRevoke(Long sourceOrderId, Integer sourceOrderType) {
        FmsExpenseApply expenseApply = getById(sourceOrderId);
        if (Objects.isNull(expenseApply)) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }

        SecurityUserInfo user = SecurityUtil.getUser();
        // 撤回 物理删除下游生成单据
        paymentBillBaseService.physicalDeleteByUpstreamOrderId(sourceOrderId, user.getOrgId());
        // 恢复借款余额
        restoreLoanBalance(expenseApply.getApplyId());

        // 撤回 撤回单据状态回归为未完成
        processOperation.disable(sourceOrderId);
        update(new LambdaUpdateWrapper<FmsExpenseApply>()
                .set(FmsExpenseApply::getApplyStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .set(FmsExpenseApply::getApprovalStatus, PcsFlowStateEnum.NONE_COMMIT.getCode())
                .set(FmsExpenseApply::getPaymentStatus, FmsPaymentStatusEnum.UNPAID.getVal())
                .eq(FmsExpenseApply::getApplyId, sourceOrderId));
        // 删除关联的进项发票
        fmsInputInvoiceChangeService.revokeOrder(Collections.singleton(sourceOrderId), sourceOrderType);

        return BaseResult.ofSuccess();
    }

    public boolean hasLoan(Long applyId) {
        // 查询借款单还款记录
        List<FmsLoanRepaymentRecordVo> repaymentRecordVos = loanRepaymentRecordService
                .getBaseMapper().queryLoanRepaymentRecordList(applyId, BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue());
        return CollUtil.isNotEmpty(repaymentRecordVos);
    }

    /**
     * 恢复借款余额
     *
     * @param applyId 还款id
     */
    @Transactional(rollbackFor = Exception.class)
    public void restoreLoanBalance(Long applyId) {
        // 查询借款单还款记录
        List<FmsLoanRepaymentRecordVo> repaymentRecordVos = loanRepaymentRecordService.queryLoanRepaymentRecordList(applyId);
        if (CollUtil.isNotEmpty(repaymentRecordVos)) {
            // 如果费用报销单关联了借款单抵扣
            // 更新借款单余额
            borrowMoneyBillService.loanBalanceCompute(applyId, FmsBorrowDeductionTypeEnum.REVERSAL);
            // 回滚还款记录
            List<Long> repaymentRecordIds = repaymentRecordVos.stream().map(FmsLoanRepaymentRecordVo::getId).toList();
            loanRepaymentRecordService.update(new LambdaUpdateWrapper<FmsLoanRepaymentRecord>()
                    .set(FmsLoanRepaymentRecord::getIsDeduction, Boolean.FALSE)
                    .in(FmsLoanRepaymentRecord::getId, repaymentRecordIds));
        }
    }

    /**
     * 付款单红冲处理逻辑
     *
     * @param sourceBillId 费用报销单ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void paymentBillWriteOffProcessLogic(Long sourceBillId) {
        FmsExpenseApply expenseApply = getById(sourceBillId);

        // 校验：如果没查到，直接返回，
        // 如果查到了，但是被冻结，则不能红冲
        // 如果查到了，但是已被作废，则不做任何处理
        if (Objects.isNull(expenseApply)) {
            return;
        }

        if (BizOrderStatusEnum.CANCELLED.getValue().equals(expenseApply.getApplyStatus())) {
            return;
        }

        if (Boolean.TRUE.equals(expenseApply.getOrderFreezeStatus())) {
            throw new ServiceException(FmsErrorCode.E70877, expenseApply.getApplyCode());
        }

        // 单据状态更新为未完成，审批状态更新为未提交，作废原审批流程
        update(new LambdaUpdateWrapper<FmsExpenseApply>()
                .set(FmsExpenseApply::getApplyStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .set(FmsExpenseApply::getApprovalStatus, PcsFlowStateEnum.NONE_COMMIT.getCode())
                .set(FmsExpenseApply::getPaymentStatus, FmsPaymentStatusEnum.UNPAID.getVal())
                .eq(FmsExpenseApply::getApplyId, sourceBillId));

        // 作废原审批流程
        BaseResult<Object> disable = processOperation.disable(sourceBillId);
        if (!disable.isSuccess()) {
            log.warn(">>> 费用报销单 method: paymentBillWriteOffProcessLogic，作废原审批流程异常，{}", disable.getMsg());
        }

        // 发送消息
        MessagePushParam messagePushParam = new MessagePushParam();
        messagePushParam.setToIds(Collections.singleton(expenseApply.getCreateBy()));
        messagePushParam.setOrgId(expenseApply.getOrgId());
        messagePushParam.setTenantId(expenseApply.getTenantId());
        // 消息模板
        MessageBodyParam bodyParam = new MessageBodyParam(new Object[]{
                CommonI18nParamUtil.getCurlyBracesParam(BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue()), expenseApply.getApplyCode()});
        messagePushParam.setBodyParam(bodyParam);
        messagePushParam.setMessageJumpParamVos(messagePushParam.addMessageJump(expenseApply.getApplyId(),
                BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER,
                expenseApply.getApplyCode(),
                expenseApply.getCreateBy()));
        MessagePushUtil.asyncPushMessage(MessageKeyEnum.PAYMENT_BILL_RED_RESERVES_EXPENSE_APPLY_BILL_MSG, messagePushParam);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> handleHistoryExpenseApplyItem() {
        // 查询所有的历史报销单
        List<FmsExpenseApply> expenseApplies = baseMapper.selectAllExpenseApplyNoTenant();
        if (CollUtil.isEmpty(expenseApplies)) {
            return BaseResult.ofSuccess("暂无费用报销单");
        }
        // 查询所有的历史费用报销单明细
        List<FmsExpenseApplyItem> expenseApplyItems = expenseApplyItemService.selectItemsByApplyIdsNoTenant();
        if (CollUtil.isEmpty(expenseApplyItems)) {
            return BaseResult.ofSuccess("暂无费用报销单明细");
        }
        Map<Long, List<FmsExpenseApplyItem>> itemMap = expenseApplyItems.stream().collect(Collectors.groupingBy(FmsExpenseApplyItem::getApplyId));
        for (FmsExpenseApply expenseApply : expenseApplies) {
            if (!itemMap.containsKey(expenseApply.getApplyId())) {
                continue;
            }
            List<FmsExpenseApplyItem> items = itemMap.get(expenseApply.getApplyId());
            if (Objects.isNull(expenseApply.getTotalReimbursement())) {
                BigDecimal totalAmount = items.stream().map(FmsExpenseApplyItem::getCostAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
                expenseApply.setTotalReimbursement(totalAmount);
            }
            BigDecimal rate = BigDecimal.ZERO;
            if (expenseApply.getApplyAmount().compareTo(BigDecimal.ZERO) == 0) {
                expenseApply.setTotalBaseCurrencyAmount(BigDecimal.ZERO);
            } else {
                rate = expenseApply.getBaseCurrencyAmount().divide(expenseApply.getApplyAmount(), 7, RoundingMode.HALF_UP);
                if (expenseApply.getTotalReimbursement().compareTo(expenseApply.getApplyAmount()) == 0) {
                    expenseApply.setTotalBaseCurrencyAmount(expenseApply.getBaseCurrencyAmount());
                } else {
                    expenseApply.setTotalBaseCurrencyAmount((expenseApply.getTotalReimbursement().multiply(rate)).setScale(expenseApply.getBaseCurrencyAmount().scale(), RoundingMode.HALF_UP));
                }
            }
            if (!expenseApply.getApplyStatus().equals(BizOrderStatusEnum.UN_COMPLETED.getValue()) &&
                    !expenseApply.getApplyStatus().equals(BizOrderStatusEnum.EXECUTE.getValue())) {
                expenseApply.setSubmitDate(expenseApply.getUpdateTime());
            }
            for (FmsExpenseApplyItem item : items) {
                if (Objects.nonNull(expenseApply.getSourceBillId())) {
                    item.setSourcePreparedBy(expenseApply.getSourceBillCreatorId());
                    item.setSourcePreparedName(expenseApply.getSourceBillCreatorName());
                    if (item.getCostAmount().compareTo(BigDecimal.ZERO) == 0) {
                        item.setBaseCurrencyAmount(BigDecimal.ZERO);
                    } else {
                        // 本位币计算
                        if (rate.compareTo(BigDecimal.ZERO) == 0) {
                            BigDecimal baseCurrencyAmount = CurrencyRateConvertUtil.convert(expenseApply.getCurrencyName(), item.getCostAmount());
                            item.setBaseCurrencyAmount(baseCurrencyAmount.setScale(item.getCostAmount().scale(), RoundingMode.HALF_UP));
                        } else {
                            item.setBaseCurrencyAmount(item.getCostAmount().multiply(rate).setScale(item.getCostAmount().scale(), RoundingMode.HALF_UP));
                        }
                    }
                }
            }
            expenseApplyItemService.updateBatchNoTenant(items);
        }
        baseMapper.updateBatchNoTenant(expenseApplies);
        return BaseResult.ofSuccess("处理历史费用报销单明细成功");
    }

    public List<BizRefundApplyInfosForSaleProfitDTO> selectSaleSourceBySaleId(List<Long> saleIds) {
        return baseMapper.selectSaleSourceBySaleId(saleIds);
    }

    public void handleRelationFile(List<FmsExpenseApplyItem> expenseApplyItems) {
        List<BizFileReq> fileReqList = new ArrayList<>();
        for (FmsExpenseApplyItem expenseApplyItem : expenseApplyItems) {
            List<BizFileReq> fileReq = expenseApplyItem.getFileReq();
            if (CollUtil.isEmpty(fileReq)) {
                continue;
            }
            fileReq.forEach(f -> f.setObjId(expenseApplyItem.getItemId()));
            fileReqList.addAll(fileReq);
        }
        sysFileService.updateFileRelated(fileReqList);
    }

    public BaseResult<Object> handleHistoryFile() {
        // 查询所有的历史报销单
        List<FmsExpenseApply> expenseApplies = baseMapper.selectAllExpenseApplyNoTenant();
        if (CollUtil.isEmpty(expenseApplies)) {
            return BaseResult.ofSuccess("暂无费用报销单");
        }
        // 查询所有的历史费用报销单明细
        List<FmsExpenseApplyItem> expenseApplyItems = expenseApplyItemService.selectItemsByApplyIdsNoTenant();
        if (CollUtil.isEmpty(expenseApplyItems)) {
            return BaseResult.ofSuccess("暂无费用报销单明细");
        }
        // 查询所有的历史报销单关联的附件
        List<Long> applyIds = expenseApplies.stream().map(FmsExpenseApply::getApplyId).collect(Collectors.toList());
        Map<Long, List<BizFileResp>> fileMap = fileRelatedSearchService.getFullFileMapByObjId(applyIds, FileObjTypeEnum.EXPENSE_APPLY.getObjType());
        if (CollUtil.isEmpty(fileMap)) {
            return BaseResult.ofSuccess("暂无附件");
        }
        Map<Long, List<FmsExpenseApplyItem>> itemMap = expenseApplyItems.stream().collect(Collectors.groupingBy(FmsExpenseApplyItem::getApplyId));
        List<Long> deleteRelationIds = new ArrayList<>();
        for (FmsExpenseApply expenseApply : expenseApplies) {
            if (!fileMap.containsKey(expenseApply.getApplyId())) {
                continue;
            }
            // 关联的附件
            List<BizFileResp> files = fileMap.get(expenseApply.getApplyId());
            if (CollUtil.isEmpty(files)) {
                continue;
            }
            if (!itemMap.containsKey(expenseApply.getApplyId())) {
                continue;
            }
            List<FmsExpenseApplyItem> items = itemMap.get(expenseApply.getApplyId());
            for (FmsExpenseApplyItem item : items) {
                BizFileReq bizFileReq = new BizFileReq();
                bizFileReq.setObjId(item.getItemId());
                bizFileReq.setObjType(FileObjTypeEnum.EXPENSE_APPLY.getObjType());
                bizFileReq.copyFileRelated(files, FileObjTypeEnum.EXPENSE_APPLY.getObjType(), item.getItemId(), files.get(0).getCreateBy());
                sysFileService.updateFileRelated(bizFileReq);
            }
            deleteRelationIds.add(expenseApply.getApplyId());
        }
        if (CollUtil.isNotEmpty(deleteRelationIds)) {
            sysFileService.deleteFileByObjIds(deleteRelationIds);
        }
        return BaseResult.ofSuccess("处理成功");
    }

    /**
     * 计算应付总金额
     *
     * @param records 费用报销申请单列表
     */
    public void setApplyAmount(List<FmsExpenseApply> records, Long orgId) {
        List<FmsExpenseApply> setApplyAmountRecords = records.stream()
                .filter(r -> r.getApplyStatus().equals(BizOrderStatusEnum.UN_COMPLETED.getValue()) ||
                        r.getApplyStatus().equals(BizOrderStatusEnum.EXECUTE.getValue()))
                .collect(Collectors.toList());
        List<Long> applyIds = setApplyAmountRecords.stream().map(FmsExpenseApply::getApplyId).collect(Collectors.toList());
        // 查询借款单
        List<FmsExpenseToBorrowRespVo> fmsExpenseToBorrowRespVos = loanRepaymentRecordService.listBorrowMoneyBillByObjIds(applyIds, null, orgId);
        if (CollUtil.isEmpty(fmsExpenseToBorrowRespVos)) {
            return;
        }
        Map<Long, BigDecimal> borrowMoneyBillMap = fmsExpenseToBorrowRespVos.stream()
                .collect(Collectors.toMap(FmsExpenseToBorrowRespVo::getApplyId, FmsExpenseToBorrowRespVo::getBorrowBalance, (a, b) -> a));
        for (FmsExpenseApply record : setApplyAmountRecords) {
            if (Objects.isNull(record.getTotalReimbursement())) {
                continue;
            }
            if (!borrowMoneyBillMap.containsKey(record.getApplyId())) {
                continue;
            }
            BigDecimal borrowBalance = borrowMoneyBillMap.get(record.getApplyId());
            // 计算应付总金额
            BigDecimal applyAmount = BigDecimal.ZERO;
            if (record.getTotalReimbursement().compareTo(borrowBalance) > 0) {
                applyAmount = record.getTotalReimbursement().subtract(borrowBalance);
            }
            record.setApplyAmount(applyAmount);
        }
    }

    /**
     * 设置源单编号列表
     *
     * @param records 费用报销单
     */
    public void setApplySourceBill(List<FmsExpenseApply> records) {
        List<Long> applyIds = records.stream().map(FmsExpenseApply::getApplyId).collect(Collectors.toList());
        List<FmsExpenseApplyItem> expenseApplyItems = expenseApplyItemService.queryItemsByApplyIds(applyIds);
        Map<Long, List<FmsExpenseApplyItem>> expenseApplyItemMap = new HashMap<>();
        if (CollUtil.isNotEmpty(expenseApplyItems)) {
            expenseApplyItemMap = expenseApplyItems.stream().collect(Collectors.groupingBy(FmsExpenseApplyItem::getApplyId));
        }
        for (FmsExpenseApply expenseApply : records) {
            Long applyId = expenseApply.getApplyId();
            if (!expenseApplyItemMap.containsKey(applyId)) {
                continue;
            }
            List<FmsExpenseApplyItem> items = expenseApplyItemMap.get(applyId);
            Map<String, FmsExpenseApplySourceRespVo> sourceBillCodeMap = new LinkedHashMap<>();
            for (FmsExpenseApplyItem item : items) {
                FmsExpenseApplySourceRespVo sourceRespVo = new FmsExpenseApplySourceRespVo();
                sourceRespVo.setSourceBillId(item.getSourceBillId());
                sourceRespVo.setSourceBillCode(item.getSourceBillCode());
                sourceRespVo.setSourceBillType(item.getSourceBillType());
                sourceRespVo.setSourcePreparedBy(item.getSourcePreparedBy());
                sourceRespVo.setSourcePreparedName(item.getSourcePreparedName());
                sourceBillCodeMap.putIfAbsent(item.getSourceBillCode(), sourceRespVo);
            }
            List<FmsExpenseApplySourceRespVo> sourceBillCodeList = new ArrayList<>(sourceBillCodeMap.values());
            expenseApply.setSourceBillCodeList(sourceBillCodeList);
        }
    }

    public void queryExpenseApplyDetail(Long applyId,
                                        String currencyName,
                                        FmsPaymentRedFlushPopDetailVO result) {
        FmsExpenseApply expenseApply = baseMapper.selectById(applyId);
        if (expenseApply == null) {
            return;
        }
        result.setSourceOrderPreparedName(expenseApply.getCreateName());
        result.setPayableAmount(expenseApply.getApplyAmount());


//        List<FmsExpenseApplyItem> expenseApplyItems = expenseApplyItemService.queryItemsByApplyId(applyId);
//        if (CollUtil.isEmpty(expenseApplyItems)) {
//            return;
//        }
//        List<FmsPaymentRedFlushPopDetailVO.PaymentOrderItemVO> itemVOList = expenseApplyItems.stream().map(item -> {
//            FmsPaymentRedFlushPopDetailVO.PaymentOrderItemVO orderItemVO = new FmsPaymentRedFlushPopDetailVO.PaymentOrderItemVO();
//            orderItemVO.setSourceOrderId(item.getSourceBillId());
//            orderItemVO.setSourceOrderCode(item.getSourceBillCode());
//            orderItemVO.setSourceOrderType(item.getSourceBillType());
//            orderItemVO.setSourceOrderTypeName(BizSourceBillTypeEnum.getDescByValue(item.getSourceBillType()));
//            orderItemVO.setSourceOrderPreparedName(item.getSourcePreparedName());
//            orderItemVO.setPayableAmount(item.getCostAmount());
//            orderItemVO.setPayableCurrencyName(expenseApply.getCurrencyName());
//            orderItemVO.setActuallyAmount(item.getCostAmount());
//            orderItemVO.setActuallyCurrencyName(currencyName);
//            orderItemVO.setCanFlush(item.getActualPaymentStatus() == 1);
//            if (item.getActualPaymentStatus() == 3) {
//                orderItemVO.setRedFlushAmount(item.getCostAmount());
//            }
//            return orderItemVO;
//        }).collect(Collectors.toList());
        result.setOrderInfo(new ArrayList<>());
    }


    public BaseResult<List<FmsAccountInfoRespVo>> queryRecentByUserId(Long userId) {
        //根据userid作为制单人查询最近五个已完成的费用报销单中的收款账户（账户名称）、收款账号（银行账号）、开户行，根据三个字段去重
        return BaseResult.ofSuccess(baseMapper.queryRecentByUserId(userId));
    }

    public Page<FmsInputRelOrderPageRespVo> selectExpenseApplyForInputInvoice(FmsInputRelOrderPageVo pageVo) {
        Page<FmsInputRelOrderPageRespVo> page = new Page<>(pageVo.getPageNum(), pageVo.getPageSize());
        return baseMapper.selectExpenseApplyForInputInvoice(page, pageVo);
    }

    public Page<SysUser> selectExpenseApplyCreatorForInputInvoice(Page<SysUser> page, FmsInputRelOrderPageVo pageVo) {
        return baseMapper.selectExpenseApplyCreatorForInputInvoice(page, pageVo);
    }
}
