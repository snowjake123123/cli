package com.huake.erp.fms.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bp.entity.BpCarrierArchivesBase;
import com.huake.erp.bp.entity.BpDealingsArchivesBase;
import com.huake.erp.bp.entity.BpSupplierArchivesBase;
import com.huake.erp.bp.service.BpCarrierArchivesService;
import com.huake.erp.bp.service.BpDealingsArchivesService;
import com.huake.erp.bp.service.BpSupplierArchivesService;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.print.PrintSignatureConstants;
import com.huake.erp.business.util.CurrencyRateConvertUtil;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.common.tools.annotation.CancelOrderOperateCheck;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.service.CrmCustomerBaseService;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.fms.dao.FmsExpenseApplyMapper;
import com.huake.erp.fms.entity.FmsBorrowMoneyBillBase;
import com.huake.erp.fms.entity.FmsExpenseApply;
import com.huake.erp.fms.entity.FmsExpenseApplyTravel;
import com.huake.erp.fms.entity.FmsExpenseApplyTravelBusiness;
import com.huake.erp.fms.entity.FmsExpenseApplyTravelCompanion;
import com.huake.erp.fms.entity.FmsExpenseApplyTravelItem;
import com.huake.erp.fms.entity.FmsLoanRepaymentRecord;
import com.huake.erp.fms.entity.FmsPaymentRelationBill;
import com.huake.erp.fms.enums.FmsBorrowDeductionTypeEnum;
import com.huake.erp.fms.enums.FmsPaymentStatusEnum;
import com.huake.erp.fms.vo.redflush.FmsPaymentRedFlushPopDetailVO;
import com.huake.erp.fms.vo.req.FmsExpenseApplySearchVo;
import com.huake.erp.fms.vo.req.FmsGeneratePaymentBillVo;
import com.huake.erp.fms.vo.req.FmsLoanRepaymentRecordVo;
import com.huake.erp.fms.vo.req.FmsTravelExpenseApplyVo;
import com.huake.erp.fms.vo.resp.FmsTravelExpenseApplyDetailVo;
import com.huake.erp.hr.service.attendance.HrAttTravelExpenseLinkService;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DeptIdName;
import com.huake.erp.model.base.vo.UserIdName;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.model.workflow.vo.resp.PcsAppRecordDetailResp;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.annotation.PrintTemplateData;
import com.huake.erp.user.service.IBizPrintService;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.fms.vo.resp.FmsTravelExpenseApprovePrintVo;
import com.huake.erp.hr.util.ApprovePrintUtil;
import com.huake.erp.workflow.service.PcsHiExecutionService;
import com.huake.erp.model.system.entity.SysAuxiliary;
import com.huake.erp.system.service.SysAuxiliaryService;
import com.huake.erp.wms.entity.WmsOrderTrace;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * 差旅报销申请单(FmsExpenseApply)表服务实现类
 *
 * @author sunxk
 * @since 2023-06-10
 */
@Slf4j
@Service
@PrintTemplateData(billType = SysRuleBillCodeEnum.TRAVEL_EXPENSE_APPLY_ORDER, dataCode = "travelExpenseApply")
public class FmsTravelExpenseApplyService implements IBizPrintService {

    @Resource
    private FmsExpenseApplyService expenseApplyService;

    @Resource
    private FmsExpenseApplyTravelService expenseApplyTravelService;

    @Resource
    private FmsExpenseApplyTravelItemService expenseApplyTravelItemService;

    @Resource
    private FmsExpenseApplyTravelCompanionService expenseApplyTravelCompanionService;

    @Resource
    private FmsExpenseApplyTravelBusinessService expenseApplyTravelBusinessService;

    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;

    @Resource
    private BpCarrierArchivesService carrierArchivesService;

    @Resource
    private BpSupplierArchivesService supplierArchivesService;

    @Resource
    private BpDealingsArchivesService dealingsArchivesService;

    @Resource
    private FmsLoanRepaymentRecordService loanRepaymentRecordService;

    @Resource
    private FmsBorrowMoneyBillService borrowMoneyBillService;

    @Resource
    private ProcessOperation processOperation;

    @Resource
    private FmsPaymentBillBaseService paymentBillBaseService;

    @Resource
    private FmsExpenseApplyMapper expenseApplyMapper;

    @Resource
    private SysFileService sysFileService;

    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;

    @Resource
    private WmsOrderTraceService orderTraceService;

    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;

    /**
     * 审批记录查询服务（打印-审批人字段取值用）
     */
    @Resource
    private PcsHiExecutionService hiExecutionService;

    @Resource
    private SysUserService sysUserService;

    /**
     * 辅助资料服务（打印-费用类型名称取值用）
     */
    @Resource
    private SysAuxiliaryService sysAuxiliaryService;

    @Resource
    private FmsInvoiceStubService fmsInvoiceStubService;
    @Resource
    private FmsInputInvoiceService fmsInputInvoiceService;

    @Resource
    private HrAttTravelExpenseLinkService hrAttTravelExpenseLinkService;

    /**
     * 查询差旅费用报销申请单详情
     *
     * @param applyId 差旅费用报销申请单id
     * @return 单条数据
     */
    public BaseResult<FmsTravelExpenseApplyDetailVo> queryDetailById(Long applyId) {
        FmsTravelExpenseApplyDetailVo vo = new FmsTravelExpenseApplyDetailVo();
        FmsExpenseApply expenseApply = expenseApplyService.queryById(applyId);
        // 单据属于其它组织时按无数据处理，避免用其它组织的单号查看单据
        if (!Objects.equals(expenseApply.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }
        vo.setBase(expenseApply);

        List<FmsExpenseApplyTravel> travelList = expenseApplyTravelService.queryTravelsByApplyId(applyId);
        fillTravelDetails(travelList);
        vo.setTravelList(travelList);
        vo.setExpenseApplyLoanList(fillLoanDetails(applyId));
        if (expenseApply != null
                && Objects.equals(BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getValue(), expenseApply.getBillType())
                && Objects.equals(BizOrderStatusEnum.COMPLETED.getValue(), expenseApply.getApplyStatus())) {
            vo.setFileResps(paymentBillBaseService.getBankReceiptFileRespList(applyId));
        }
        return BaseResult.ofSuccess(vo);
    }


    /**
     * 提交差旅费用报销申请单（入参与新增保持一致）
     *
     * @param applyId        费用报销申请单id
     * @param expenseApplyVo 差旅费用报销申请单入参
     * @return 提交结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> submit(Long applyId, FmsTravelExpenseApplyVo expenseApplyVo) {
        FmsExpenseApply expenseApply = expenseApplyVo.getBase();
        expenseApply.setApplyStatus(BizOrderStatusEnum.EXECUTE.getValue());
        expenseApply.setApprovalStatus(PcsFlowStateEnum.PENDING.getCode());
        expenseApply.setSubmitDate(new Date());
        FmsExpenseApply expense = expenseApplyMapper.queryById(applyId);
        BaseResult<Object> baseResult;

        if (Objects.isNull(expense) && NumberUtil.equals(applyId, NumberConstants.LONG_ZERO)) {
            baseResult = saveTravelExpenseApply(expenseApplyVo);
            if (baseResult.isSuccess()) {
                applyId = ((FmsTravelExpenseApplyVo) baseResult.getData()).getBase().getApplyId();
            }
        } else {
            baseResult = editTravel(true, applyId, expenseApplyVo);
        }

        if (!baseResult.isSuccess()) {
            return baseResult;
        }

        processOperation.createProcess(getPcsSubmitParam(applyId))
                .addTrigger(PcsHiTriggerEnum.AGREE, this::approvedAfter)
                .addTrigger(PcsHiTriggerEnum.REJECT, this::rejectAfter)
                .setStateColumn(FmsExpenseApply::getApprovalStatus)
                .start();
        return BaseResult.ofSuccess();
    }


    /**
     * 费用报销申请单审核通过之后逻辑
     *
     * @return #{@link PcsBizEventResult}
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult approvedAfter(Long applyId) {
        log.info("FmsTravelExpenseApply approved after {}", applyId);
        BaseResult<FmsTravelExpenseApplyDetailVo> baseResult = this.queryDetailById(applyId);
        if (!baseResult.isSuccess()) {
            return PcsBizEventResult.fail(baseResult.errorCode());
        }
        FmsTravelExpenseApplyDetailVo expenseApplyVo = baseResult.getData();
        // 更新差旅费用报销申请单状态 & 生成付款单
        dealExpenseApply(expenseApplyVo);
        List<BizFileResp> invoiceFiles = new ArrayList<>();
        List<FmsExpenseApplyTravel> travelList = expenseApplyVo.getTravelList();
        if (CollUtil.isNotEmpty(travelList)) {
            for (FmsExpenseApplyTravel travel : travelList) {
                // 1. 先判集合不为null且非空
                List<FmsExpenseApplyTravelItem> itemList = travel.getTravelItemList();
                if (CollUtil.isNotEmpty(itemList)) {
                    List<BizFileResp> fileList = itemList.stream()
                            .map(FmsExpenseApplyTravelItem::getFileResps)
                            .filter(CollUtil::isNotEmpty)
                            .flatMap(List::stream)
                            .filter(f ->
                                    Objects.nonNull(f)
                                            && Objects.equals(f.getObjType().intValue(), FileObjTypeEnum.TRAVEL_EXPENSE_APPLY_INVOICE.getObjType())
                            )
                            .collect(Collectors.toList());
                    invoiceFiles.addAll(fileList);
                }
            }
        }
        //同步发票存根
        FmsExpenseApply base = expenseApplyVo.getBase();
        fmsInvoiceStubService.syncStub(invoiceFiles, base.getApplyId(),
                base.getApplyCode(), base.getBillType(), base.getCreateBy());
        return PcsBizEventResult.success();
    }


    /**
     * 费用报销申请单审核拒绝之后逻辑
     *
     * @return #{@link PcsBizEventResult}
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult rejectAfter(Long applyId) {
        log.info("TRAVEL FmsExpenseApply reject after {}", applyId);
        BaseResult<FmsTravelExpenseApplyDetailVo> baseResult = this.queryDetailById(applyId);
        if (!baseResult.isSuccess()) {
            return PcsBizEventResult.fail(baseResult.errorCode());
        }
        FmsTravelExpenseApplyDetailVo expenseApplyVo = baseResult.getData();
        FmsExpenseApply expenseApply = expenseApplyVo.getBase();
        expenseApply.setApplyStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        expenseApply.setApprovalStatus(PcsFlowStateEnum.REJECTED.getCode());
        expenseApply.setSubmitDate(null);
        expenseApplyMapper.updateById(expenseApply);
        return PcsBizEventResult.success();
    }


    /**
     * 差旅费用报销申请单审核通过
     *
     * @param expenseApplyVo 费用报销申请单提交入参
     */
    private void dealExpenseApply(FmsTravelExpenseApplyDetailVo expenseApplyVo) {
        // 变更扣减状态
        FmsExpenseApply base = expenseApplyVo.getBase();
        List<FmsLoanRepaymentRecordVo> repaymentRecordVoList =
                loanRepaymentRecordService.queryLoanRepaymentRecordList(base.getApplyId(), BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getValue());
        if (CollUtil.isNotEmpty(repaymentRecordVoList)) {
            for (FmsLoanRepaymentRecordVo repaymentRecordVo : repaymentRecordVoList) {
                repaymentRecordVo.setIsDeduction(true);
            }
            loanRepaymentRecordService.updateBatchById(BeanUtil.copyToList(repaymentRecordVoList, FmsLoanRepaymentRecord.class));
            // 更新借款单余额
            borrowMoneyBillService.loanBalanceCompute(base.getApplyId(), FmsBorrowDeductionTypeEnum.DEDUCTION);
        }
        // 待付金额 > 0 如果大于说明需要生成付款单 付款状态由生成的付款单审核后更新
        // 待付金额 < 0 说明不需要生成付款单 并且修改费用报销单付款状态为已付款
        boolean boo = base.getApplyAmount().compareTo(BigDecimal.ZERO) <= 0;
        if (boo) {
            base.setPaymentStatus(FmsPaymentStatusEnum.PAID.getVal());
        }
        base.setApplyStatus(BizOrderStatusEnum.COMPLETED.getValue());
        base.setApprovalStatus(PcsFlowStateEnum.AGREED.getCode());
        expenseApplyMapper.updateById(base);
        // 差旅报销单完成 生成进项发票逻辑（该差旅报销单已存在进项发票时跳过生成）
        fmsInputInvoiceService.generateInputInvoiceFromTravelApply(base.getApplyId());
        // 审核通过后 如果待付金额大于0 生成付款单
        if (boo) {
            log.warn("travel dealExpenseApply applyAmount less 0");
            return;
        }
        FmsGeneratePaymentBillVo paymentBillVo = new FmsGeneratePaymentBillVo();
        paymentBillVo.setDeptId(base.getDeptId().toString());
        paymentBillVo.setDeptName(base.getDeptName());
        paymentBillVo.setApplicant(base.getCreateName());
        paymentBillVo.setPayableAmount(base.getApplyAmount());
        paymentBillVo.setActuallyAmount(BigDecimal.ZERO);
        paymentBillVo.setCurrencyId(base.getCurrencyId());
        paymentBillVo.setCurrencyName(base.getCurrencyName());
        paymentBillVo.setAccountId(null);
        paymentBillVo.setAccountName(base.getBankAccountName());
        paymentBillVo.setBankAccount(base.getBankAccountNo());
        paymentBillVo.setBankOfDeposit(base.getBankOfDeposit());
        paymentBillVo.setSourceBillId(String.valueOf(base.getApplyId()));
        paymentBillVo.setSourceId(base.getApplyId());
        paymentBillVo.setSourceBillCode(base.getApplyCode());
        paymentBillVo.setSourceBillType(BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getValue());

        // 付款单关联订单信息表
        FmsPaymentRelationBill relationBill = new FmsPaymentRelationBill();
        relationBill.setRelationId(base.getApplyId());
        relationBill.setRelationCode(base.getApplyCode());
        relationBill.setRelationBy(base.getCreateBy());
        relationBill.setRelationByName(base.getCreateName());
        relationBill.setRelationAmount(base.getApplyAmount());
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
        FmsExpenseApply expenseApply = expenseApplyService.queryById(applyId);
        // 设置费用报销申请单 未完成 状态
        expenseApply.setApplyStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        expenseApply.setApprovalStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        expenseApplyMapper.updateById(expenseApply);
        // 取消提交审核流程
        processOperation.cancel(applyId);
        return BaseResult.ofSuccess();
    }


    /**
     * 新增费用报销申请单
     *
     * @param expenseApplyVo 差旅费用报销申请单
     * @return 新增结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> saveTravelExpenseApply(FmsTravelExpenseApplyVo expenseApplyVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long applyId = IdWorker.getId();
        FmsExpenseApply expenseApply = expenseApplyVo.getBase();

        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.TRAVEL_EXPENSE_APPLY_ORDER,
                BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER,
                applyId, expenseApply.getApplyCode(), user.getOrgId(), user.getTenantId());
        expenseApply.setApplyCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));

        List<FmsLoanRepaymentRecordVo> expenseApplyLoanList = expenseApplyVo.getExpenseApplyLoanList();
        if (CollUtil.isNotEmpty(expenseApplyLoanList)) {
            expenseApplyService.checkBorrowMoneyIsEnough(expenseApply.getCurrencyName(), expenseApplyLoanList);
            checkLoanCurrency(expenseApply.getCurrencyName(), expenseApplyLoanList);
        }
        expenseApplyService.loanManage(applyId, expenseApply.getApplyCode(), expenseApplyLoanList, BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER);

        expenseApply.setBillType(BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getValue());
        expenseApply.setOrgId(user.getOrgId());
        expenseApply.setApplyId(applyId);
        if (Objects.isNull(expenseApply.getApplyStatus())) {
            expenseApply.setApplyStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        }
        if (Objects.isNull(expenseApply.getApprovalStatus())) {
            expenseApply.setApprovalStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        }
        expenseApply.setPaymentStatus(FmsPaymentStatusEnum.UNPAID.getVal());

        saveTravelAssociations(applyId, user.getOrgId(), user.getTenantId(), expenseApplyVo.getTravelList(), false);
        expenseApply.setBaseCurrencyAmount(CurrencyRateConvertUtil.convert(expenseApply.getCurrencyName(), expenseApply.getApplyAmount()));
        expenseApply.setTotalBaseCurrencyAmount(CurrencyRateConvertUtil.convert(expenseApply.getCurrencyName(), expenseApply.getTotalReimbursement()));
        expenseApply.setTotalLoanWriteOffCurrencyAmount(CurrencyRateConvertUtil.convert(expenseApply.getCurrencyName(), expenseApply.getTotalLoanWriteOffAmount()));

        expenseApplyMapper.insert(expenseApply);
        handleOrderTrace(applyId, expenseApply, expenseApplyLoanList);

        return BaseResult.ofSuccess(expenseApplyVo);
    }


    /**
     * 编辑差旅费用报销申请单（入参与新增保持一致，全量替换行程+费用明细）
     *
     * @param isSubmit       是否提交
     * @param applyId        差旅费用报销申请单id
     * @param expenseApplyVo 差旅费用报销申请单入参（与新增一致）
     * @return 编辑结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> editTravel(Boolean isSubmit, Long applyId, FmsTravelExpenseApplyVo expenseApplyVo) {
        FmsExpenseApply expenseApply = expenseApplyService.queryById(applyId);
        FmsExpenseApply voExpenseApply = expenseApplyVo.getBase();
        BeanUtil.copyProperties(voExpenseApply, expenseApply);

        List<FmsLoanRepaymentRecordVo> applyLoanList = expenseApplyVo.getExpenseApplyLoanList();
        if (CollUtil.isNotEmpty(applyLoanList)) {
            expenseApplyService.checkBorrowMoneyIsEnough(voExpenseApply.getCurrencyName(), applyLoanList);
            checkLoanCurrency(voExpenseApply.getCurrencyName(), applyLoanList);
        }

        SecurityUserInfo user = SecurityUtil.getUser();
        saveTravelAssociations(applyId, user.getOrgId(), user.getTenantId(), expenseApplyVo.getTravelList(), true);

        expenseApplyService.loanManage(applyId, expenseApply.getApplyCode(), applyLoanList, BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER);

        expenseApply.setBaseCurrencyAmount(CurrencyRateConvertUtil.convert(voExpenseApply.getCurrencyName(), expenseApply.getApplyAmount()));
        expenseApply.setTotalBaseCurrencyAmount(CurrencyRateConvertUtil.convert(voExpenseApply.getCurrencyName(), expenseApply.getTotalReimbursement()));
        expenseApply.setTotalLoanWriteOffCurrencyAmount(CurrencyRateConvertUtil.convert(voExpenseApply.getCurrencyName(), expenseApply.getTotalLoanWriteOffAmount()));

        if (Objects.equals(expenseApply.getApprovalStatus(), PcsFlowStateEnum.REJECTED.getCode())) {
            processOperation.disable(applyId);
        }
        if (Objects.equals(isSubmit, Boolean.TRUE)) {
            expenseApply.setApplyStatus(BizOrderStatusEnum.EXECUTE.getValue());
        }

        expenseApplyMapper.updateById(expenseApply);
        handleOrderTrace(applyId, expenseApply, applyLoanList);

        return BaseResult.ofSuccess();
    }


    @Override
    public PrintModel getPrintData(Long orderId) {
        BaseResult<FmsTravelExpenseApplyDetailVo> baseResult = this.queryDetailById(orderId);
        if (baseResult.isSuccess()) {
            FmsTravelExpenseApplyDetailVo detailData = baseResult.getData();
            SecurityUserInfo user = SecurityUtil.getUser();
            detailData.setPrintOrgId(user.getOrgId());
            detailData.setPrintUserId(detailData.getCreateBy());
            detailData.setOrderFlowStatus(detailData.getBase().getApprovalStatus());
            detailData.setIsEnableApproval(BizCommonCheckUtils.isEnableApproval(detailData.getBase().getInstanceId()));
            // 审批人信息：取最新审批实例下的通过记录，每行 3 个（供打印模板审批人字段取值）
            detailData.setApproveList(ApprovePrintUtil.buildApproveList(
                    hiExecutionService, orderId, FmsTravelExpenseApprovePrintVo.class));
            // 报销合计大写（打印用）：与报价单等单据保持一致，使用 hutool 财务大写（如 145690.00 → 壹拾肆万伍仟陆佰玖拾元整）
            if (detailData.getBase() != null && detailData.getBase().getTotalReimbursement() != null) {
                detailData.getBase().setTotalReimbursementUpper(Convert.digitToChinese(
                        detailData.getBase().getTotalReimbursement()));
            }
            // 费用类型名称（打印用）：itemType → sys_auxiliary.cn_name
            this.fillTravelItemTypeName(detailData);
            // 行程信息拍平到单头（表头区域取值用）
            this.fillTravelHeadInfo(detailData);
            return detailData;
        }
        return null;
    }

    /**
     * 获取打印签名信息（审批人电子签名图片）
     * <p>
     * 与打印审批人列表同源（{@link ApprovePrintUtil#getLastApproveRecords}），保证 SG_x 下标与
     * 模板审批人签名占位符一一对应；PDF 转换阶段按 SG_x 标记坐标插入签名图片。
     * 若不覆盖接口默认实现（返回空 Map），会出现审批节点名正常、签名图片缺失的问题。
     *
     * @param orderIds 单据id集合
     * @return 签名信息（key=SG_x，value=签名图片路径）
     */
    @Override
    public Map<String, String> getSignatureMap(List<Long> orderIds) {
        Map<String, String> result = new HashMap<>();
        if (CollUtil.isEmpty(orderIds)) {
            return result;
        }
        Set<Long> userIds = new HashSet<>();
        Map<String, Long> signatureUserMap = new HashMap<>();
        for (Long orderId : orderIds) {
            List<PcsAppRecordDetailResp> approveRecords = ApprovePrintUtil.getLastApproveRecords(hiExecutionService, orderId);
            for (int i = 0; i < approveRecords.size(); i++) {
                Long userId = approveRecords.get(i).getAppUserId();
                if (Objects.isNull(userId)) {
                    continue;
                }
                userIds.add(userId);
                signatureUserMap.put(PrintSignatureConstants.CUSTOM_SIGNATURE + (i + 1) + StrUtil.UNDERLINE, userId);
            }
        }
        if (CollUtil.isEmpty(userIds)) {
            return result;
        }
        Map<Long, String> userSignatureMap = sysUserService.batchGetElectronicSignatureByUserIds(new ArrayList<>(userIds));
        signatureUserMap.forEach((signatureKey, userId) -> {
            String signaturePath = userSignatureMap.get(userId);
            if (StrUtil.isNotBlank(signaturePath)) {
                result.put(signatureKey, signaturePath);
            }
        });
        return result;
    }

    /**
     * 多段行程打印：第1段行程的「起讫地点/出差天数/行程日期」由模板表头区展示，
     * 第2段起在每段行程的费用明细前合成 [行程信息行, 表头行]，
     * 使打印顺序为 表头起讫地点 → 表头 → 第1段明细 → 第2段起讫地点 → 表头 → 第2段明细 → ...
     * <p>
     * 合成行程信息行按模板表头「起讫地点/出差天数/行程日期」的样式，借用明细行4列展示：
     * 序号列=起讫地点标签、日期列=出发→到达、名称列=出差天数、金额列=行程日期。
     * <p>
     * 该钩子在插行计数之前被调用，合成行会计入插行数，不会导致明细溢出覆盖表尾
     */
    @Override
    public void specialDealProcessingFields(JSONObject obj, long orderId) {
        if (obj == null || !obj.containsKey("本单数据源-行程明细")) {
            return;
        }
        JSONArray travelList = obj.getJSONArray("本单数据源-行程明细");
        if (travelList == null || travelList.size() <= 1) {
            return;
        }
        for (int t = 0; t < travelList.size(); t++) {
            // 第1段行程信息由模板表头区展示，明细前不插行
            if (t == 0) {
                continue;
            }
            JSONObject travel = travelList.getJSONObject(t);
            JSONArray items = travel == null ? null : travel.getJSONArray("本单数据源-行程明细-费用明细");
            if (items == null || items.isEmpty()) {
                continue;
            }
            String fromCity = StrUtil.nullToEmpty(travel.getString("本单数据源-行程明细-出发城市"));
            String toCity = StrUtil.nullToEmpty(travel.getString("本单数据源-行程明细-到达城市"));
            String days = StrUtil.nullToEmpty(travel.getString("本单数据源-行程明细-出差天数")).replaceAll("\\.0+$", "");
            JSONArray newArray = new JSONArray();
            // 行程信息行：按模板表头「起讫地点/出差天数/行程日期」样式（借用明细行4列展示）
            JSONObject infoRow = new JSONObject();
            infoRow.put("本单数据源-行程明细-费用明细-费用序号", "起讫地点：");
            infoRow.put("本单数据源-行程明细-费用明细-费用产生日期", StrUtil.format("{} → {}", fromCity, toCity));
            infoRow.put("本单数据源-行程明细-费用明细-费用类型名称", StrUtil.format("出差天数：{}", days));
            String start = StrUtil.nullToEmpty(travel.getString("本单数据源-行程明细-出差开始时间"));
            String end = StrUtil.nullToEmpty(travel.getString("本单数据源-行程明细-出差结束时间"));
            infoRow.put("本单数据源-行程明细-费用明细-费用金额",
                    "行程日期：" + (StrUtil.isBlank(end) ? start : start + "至" + end));
            newArray.add(infoRow);
            // 重复列表表头行，便于区分行程块
            JSONObject headerRow = new JSONObject();
            headerRow.put("本单数据源-行程明细-费用明细-费用序号", "序号");
            headerRow.put("本单数据源-行程明细-费用明细-费用产生日期", "费用日期");
            headerRow.put("本单数据源-行程明细-费用明细-费用类型名称", "费用名称");
            headerRow.put("本单数据源-行程明细-费用明细-费用金额", "费用金额");
            newArray.add(headerRow);
            newArray.addAll(items);
            travel.put("本单数据源-行程明细-费用明细", newArray);
        }
    }

    /**
     * 去掉金额字符串多余的小数位（如 246.0000000 → 246），空值返回空串，非数字原样返回
     *
     * @param amount 金额字符串
     * @return 规整后的金额字符串
     */
    private String trimAmount(String amount) {
        if (StrUtil.isBlank(amount)) {
            return StrUtil.EMPTY;
        }
        try {
            return new BigDecimal(amount).stripTrailingZeros().toPlainString();
        } catch (NumberFormatException e) {
            return amount;
        }
    }

    /**
     * 把第一个行程的关键信息拍平到单头，供打印模板表头区域取值
     * <p>
     * {@code travelList} 是数组，表头不在循环内，无法直接取数组内字段，
     * 故复制一份到 {@code FmsExpenseApply} 的临时字段（{@code @TableField(exist = false)}）。
     *
     * @param detailData 差旅报销单详情
     */
    private void fillTravelHeadInfo(FmsTravelExpenseApplyDetailVo detailData) {
        if (detailData == null || detailData.getBase() == null
                || CollUtil.isEmpty(detailData.getTravelList())) {
            return;
        }
        FmsExpenseApplyTravel first = detailData.getTravelList().get(0);
        FmsExpenseApply base = detailData.getBase();
        base.setTravelFromCity(first.getFromCity());
        base.setTravelToCity(first.getToCity());
        base.setTravelCycleForPrint(first.getTravelCycle());
        if (first.getTravelStartTime() != null && first.getTravelEndTime() != null) {
            base.setTravelDateRange(DateUtil.format(first.getTravelStartTime(), "yyyy-MM-dd")
                    + "至" + DateUtil.format(first.getTravelEndTime(), "yyyy-MM-dd"));
        }
    }

    /**
     * 填充费用明细的「费用类型名称」
     * <p>
     * {@code FmsExpenseApplyTravelItem.itemTypeName} 标注为 {@code @TableField(exist = false)}，
     * 不落库，需按 itemType 关联 {@code sys_auxiliary.cn_name} 得到。
     *
     * @param detailData 差旅报销单详情
     */
    private void fillTravelItemTypeName(FmsTravelExpenseApplyDetailVo detailData) {
        if (detailData == null || CollUtil.isEmpty(detailData.getTravelList())) {
            return;
        }
        List<FmsExpenseApplyTravelItem> items = detailData.getTravelList().stream()
                .map(FmsExpenseApplyTravel::getTravelItemList)
                .filter(Objects::nonNull)
                .flatMap(Collection::stream)
                .toList();
        if (CollUtil.isEmpty(items)) {
            return;
        }
        Set<Long> itemTypeIds = items.stream()
                .map(FmsExpenseApplyTravelItem::getItemType)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (CollUtil.isEmpty(itemTypeIds)) {
            return;
        }
        List<SysAuxiliary> auxiliaries = sysAuxiliaryService.selectListByIds(itemTypeIds);
        if (CollUtil.isEmpty(auxiliaries)) {
            return;
        }
        Map<Long, String> nameMap = auxiliaries.stream()
                .collect(Collectors.toMap(SysAuxiliary::getId, SysAuxiliary::getCnName, (v1, v2) -> v1));
        items.forEach(item -> item.setItemTypeName(nameMap.get(item.getItemType())));
    }

    /**
     * 获取流程提交参数
     *
     * @param applyId 主键id
     * @return 流程提交参数
     */
    private PcsSubmitParam getPcsSubmitParam(Long applyId) {
        FmsExpenseApply fmsExpenseApply = expenseApplyService.queryById(applyId);
        PcsSubmitParam p = new PcsSubmitParam();
        p.setModelId(fmsExpenseApply.getInstanceId());
        p.setFormId(applyId);
        p.setFormCode(fmsExpenseApply.getApplyCode());
        p.setPreparedBy(fmsExpenseApply.getCreateBy());
        p.setPreparedName(fmsExpenseApply.getCreateName());
        p.setDeptId(fmsExpenseApply.getDeptId());
        p.setDeptName(fmsExpenseApply.getDeptName());
        // 单据日期：差旅报销单无独立单据日期字段，统一取单据创建时间
        p.setBillDate(fmsExpenseApply.getCreateTime());
        p.setBillType(BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getValue());
        p.setBizFormData(fmsExpenseApply);
        return p;
    }

    private void checkLoanCurrency(String currencyName, List<FmsLoanRepaymentRecordVo> expenseApplyLoanList) {
        if (CollUtil.isEmpty(expenseApplyLoanList) || Objects.isNull(currencyName)) {
            return;
        }
        List<Long> loanIds = expenseApplyLoanList.stream().map(FmsLoanRepaymentRecordVo::getLoanId).collect(Collectors.toList());
        List<FmsBorrowMoneyBillBase> moneyBills = borrowMoneyBillService.getBaseMapper().selectByIds(loanIds);
        for (FmsLoanRepaymentRecordVo expenseApplyLoan : expenseApplyLoanList) {
            FmsBorrowMoneyBillBase moneyBill = moneyBills.stream().filter(m -> m.getBillId().equals(expenseApplyLoan.getLoanId()))
                    .findFirst().orElse(null);
            if (Objects.nonNull(moneyBill) && !Objects.equals(currencyName, moneyBill.getCurrencyName())) {
                throw new ServiceException(FmsErrorCode.E70880);
            }
        }
    }


    private void collectCompanions(FmsExpenseApplyTravel travel, Long orgId, Long tenantId,
                                   List<FmsExpenseApplyTravelCompanion> companions) {
        List<FmsExpenseApplyTravelCompanion> companionList = travel.getCompanionList();
        if (CollUtil.isNotEmpty(companionList)) {
            companionList.forEach(companion -> {
                companion.setCompanionId(IdWorker.getId());
                companion.setTenantId(tenantId);
                companion.setTravelId(travel.getTravelId());
                companion.setOrgId(orgId);
            });
            companions.addAll(companionList);
        }
    }

    private void collectBusinesses(FmsExpenseApplyTravel travel, Long orgId, Long tenantId,
                                   List<FmsExpenseApplyTravelBusiness> businesses) {
        List<FmsExpenseApplyTravelBusiness> businessList = travel.getBusinessList();
        if (CollUtil.isNotEmpty(businessList)) {
            Map<Long, String> billIdMap = new HashMap<>();
            Integer billType = businessList.get(0).getBillType();
            List<Long> billIds = businessList.stream().map(FmsExpenseApplyTravelBusiness::getBillId).collect(Collectors.toList());
            if (Objects.equals(billType, BizSourceBillTypeEnum.CUSTOMER.getValue())) {
                List<CrmCustomerBase> crmCustomerBases = crmCustomerBaseService.listByIds(billIds);
                billIdMap = crmCustomerBases.stream().collect(Collectors.toMap(CrmCustomerBase::getCustomerId, CrmCustomerBase::getCustomerName));
            } else if (Objects.equals(billType, BizSourceBillTypeEnum.SUPPLIER.getValue())) {
                List<BpSupplierArchivesBase> supplierArchivesBases = supplierArchivesService.listByIds(billIds);
                billIdMap = supplierArchivesBases.stream().collect(Collectors.toMap(BpSupplierArchivesBase::getSupplierId, BpSupplierArchivesBase::getSupplierName));
            } else if (Objects.equals(billType, BizSourceBillTypeEnum.CARRIER.getValue())) {
                List<BpCarrierArchivesBase> carrierArchivesBases = carrierArchivesService.listByIds(billIds);
                billIdMap = carrierArchivesBases.stream().collect(Collectors.toMap(BpCarrierArchivesBase::getCarrierId, BpCarrierArchivesBase::getCarrierName));
            } else if (Objects.equals(billType, BizSourceBillTypeEnum.CORRESPONDENT.getValue())) {
                List<BpDealingsArchivesBase> dealingsArchivesBases = dealingsArchivesService.listByIds(billIds);
                billIdMap = dealingsArchivesBases.stream().collect(Collectors.toMap(BpDealingsArchivesBase::getDealingsId, BpDealingsArchivesBase::getDealingsName));
            }
            AtomicInteger bIndex = new AtomicInteger(1);
            Map<Long, String> finalBillIdMap = billIdMap;
            businessList.forEach(business -> {
                business.setTravelBusinessId(IdWorker.getId());
                business.setTenantId(tenantId);
                business.setTravelId(travel.getTravelId());
                business.setOrgId(orgId);
                if (finalBillIdMap.get(business.getBillId()) != null) {
                    business.setBillName(finalBillIdMap.get(business.getBillId()));
                }
                business.setBusinessSort(bIndex.getAndIncrement());
            });
            businesses.addAll(businessList);
        }
    }

    public BaseResult<List<FmsExpenseApply>> getLastUseBankAccount() {
        SecurityUserInfo user = SecurityUtil.getUser();
        return BaseResult.ofSuccess(expenseApplyMapper.listLastUseBankAccounts(user.getUserId(), user.getOrgId()));
    }

    /**
     * 差旅报销单列表-报销人漏斗
     *
     * @param searchVo
     * @return
     */
    public BaseResult<Page<UserIdName>> funnelApplicant(FmsExpenseApplySearchVo searchVo) {
        if (searchVo.getEndTime() != null) {
            searchVo.setEndTime(DateUtil.offsetDay(searchVo.getEndTime(), 1));
        }
        searchVo.setBillType(BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getValue());
        Page<UserIdName> page = new Page<>(searchVo.getPageNum(), searchVo.getPageSize());
        return BaseResult.ofSuccess(expenseApplyMapper.listTravelApplicant(page, searchVo));
    }

    private void fillTravelDetails(List<FmsExpenseApplyTravel> travelList) {
        if (CollUtil.isEmpty(travelList)) {
            return;
        }
        List<Long> travelIds = travelList.stream().map(FmsExpenseApplyTravel::getTravelId).collect(Collectors.toList());
        List<FmsExpenseApplyTravelItem> allItems = expenseApplyTravelItemService.queryItemsByTravelIds(travelIds);
        if (CollUtil.isNotEmpty(allItems)) {
            List<Long> itemIds = allItems.stream().map(FmsExpenseApplyTravelItem::getItemId).toList();
            Map<Long, List<BizFileResp>> filesMap = fileRelatedSearchService.getFullFileMapByObjId(itemIds, null);
            allItems.forEach(item -> item.setFileResps(filesMap.get(item.getItemId())));
            Map<Long, List<FmsExpenseApplyTravelItem>> itemMap = allItems.stream().collect(Collectors.groupingBy(FmsExpenseApplyTravelItem::getTravelId));
            travelList.forEach(travel -> travel.setTravelItemList(itemMap.get(travel.getTravelId())));
        }
        List<FmsExpenseApplyTravelCompanion> allCompanions = expenseApplyTravelCompanionService.queryCompanionsByTravelIds(travelIds);
        if (CollUtil.isNotEmpty(allCompanions)) {
            Map<Long, List<FmsExpenseApplyTravelCompanion>> companionMap = allCompanions.stream()
                    .collect(Collectors.groupingBy(FmsExpenseApplyTravelCompanion::getTravelId));
            travelList.forEach(travel -> travel.setCompanionList(companionMap.get(travel.getTravelId())));
        }
        List<FmsExpenseApplyTravelBusiness> allBusinesses = expenseApplyTravelBusinessService.queryBusinessesByTravelIds(travelIds);
        if (CollUtil.isNotEmpty(allBusinesses)) {
            Map<Long, List<FmsExpenseApplyTravelBusiness>> businessMap = allBusinesses.stream()
                    .collect(Collectors.groupingBy(FmsExpenseApplyTravelBusiness::getTravelId));
            travelList.forEach(travel -> travel.setBusinessList(businessMap.get(travel.getTravelId())));
        }
    }

    private List<FmsLoanRepaymentRecordVo> fillLoanDetails(Long applyId) {
        List<FmsLoanRepaymentRecordVo> list = loanRepaymentRecordService.queryLoanRepaymentRecordList(applyId);
        if (CollUtil.isNotEmpty(list)) {
            for (FmsLoanRepaymentRecordVo loan : list) {
                FmsBorrowMoneyBillBase bill = borrowMoneyBillService.getBaseMapper().selectById(loan.getLoanId());
                if (Objects.nonNull(bill)) {
                    loan.setLoanAmount(bill.getBorrowAmount());
                    loan.setLoanDate(bill.getBillDate());
                    loan.setLoanCode(bill.getBillCode());
                    loan.setLoanRemainAmount(bill.getBorrowBalance());
                    loan.setCurrencyId(bill.getCurrencyId());
                    loan.setCurrencyName(bill.getCurrencyName());
                }
            }
        }
        return list;
    }

    private void handleOrderTrace(Long applyId, FmsExpenseApply expenseApply, List<FmsLoanRepaymentRecordVo> applyLoanList) {
        orderTraceService.delete(applyId);
        List<WmsOrderTrace> traces = new ArrayList<>();
        if (Objects.nonNull(expenseApply.getSourceBillId()) && Objects.nonNull(expenseApply.getSourceBillType())) {
            WmsOrderTrace trace = new WmsOrderTrace();
            trace.setOrderId(applyId);
            trace.setOrderCode(expenseApply.getApplyCode());
            trace.setPreOrderId(expenseApply.getSourceBillId());
            trace.setOrderType(BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getValue());
            traces.add(trace);
        }
        if (CollUtil.isNotEmpty(applyLoanList)) {
            applyLoanList.forEach(loan -> {
                WmsOrderTrace trace = new WmsOrderTrace();
                trace.setOrderId(applyId);
                trace.setOrderCode(expenseApply.getApplyCode());
                trace.setPreOrderId(loan.getLoanId());
                trace.setOrderType(BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getValue());
                traces.add(trace);
            });
        }
        if (CollUtil.isNotEmpty(traces)) {
            orderTraceService.insertBatch(traces);
        } else {
            orderTraceService.insert(BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER, applyId, expenseApply.getApplyCode(), null);
        }
    }


    private void saveTravelAssociations(Long applyId, Long orgId, Long tenantId, List<FmsExpenseApplyTravel> travelList, boolean isUpdate) {
        if (isUpdate) {
            // 1. 查询旧行程
            List<FmsExpenseApplyTravel> oldTravels = expenseApplyTravelService.queryTravelsByApplyId(applyId);
            if (CollUtil.isNotEmpty(oldTravels)) {
                List<Long> oldTravelIds = oldTravels.stream().map(FmsExpenseApplyTravel::getTravelId).collect(Collectors.toList());
                // 2. 查询旧明细
                List<FmsExpenseApplyTravelItem> allItems = expenseApplyTravelItemService.queryItemsByTravelIds(oldTravelIds);
                List<Long> oldItemIds = allItems.stream().map(FmsExpenseApplyTravelItem::getItemId).toList();
                // 3. 新明细ID（前端传过来的）
                Set<Long> newItemIds = CollUtil.emptyIfNull(travelList).stream()
                        .filter(t -> CollUtil.isNotEmpty(t.getTravelItemList()))
                        .flatMap(t -> t.getTravelItemList().stream())
                        .map(FmsExpenseApplyTravelItem::getItemId)
                        .filter(Objects::nonNull)
                        .collect(Collectors.toSet());
                // 4. 真正要删除的：旧有但新的没带过来 → 删附件
                List<Long> needDeleteItemIds = oldItemIds.stream()
                        .filter(id -> !newItemIds.contains(id))
                        .toList();
                if (CollUtil.isNotEmpty(needDeleteItemIds)) {
                    sysFileService.deleteFileByObjIds(needDeleteItemIds);
                }
                expenseApplyTravelItemService.removeItemsByTravelIds(oldTravelIds);
                expenseApplyTravelCompanionService.removeCompanionsByTravelIds(oldTravelIds);
                expenseApplyTravelBusinessService.removeBusinessesByTravelIds(oldTravelIds);
                expenseApplyTravelService.removeBatchByIds(oldTravelIds);
            }
        }

        List<FmsExpenseApplyTravelItem> allItems = new ArrayList<>();
        List<FmsExpenseApplyTravelCompanion> allCompanions = new ArrayList<>();
        List<FmsExpenseApplyTravelBusiness> allBusinesses = new ArrayList<>();
        List<BizFileReq> fileReqList = new ArrayList<>();

        if (CollUtil.isNotEmpty(travelList)) {
            AtomicInteger tIndex = new AtomicInteger(1);
            for (FmsExpenseApplyTravel travel : travelList) {
                travel.setTravelId(IdWorker.getId());
                travel.setApplyId(applyId);
                travel.setOrgId(orgId);
                travel.setTravelSort(tIndex.getAndIncrement());

                List<FmsExpenseApplyTravelItem> items = travel.getTravelItemList();
                if (CollUtil.isNotEmpty(items)) {
                    AtomicInteger iIndex = new AtomicInteger(1);
                    items.forEach(item -> {
                        if (Objects.isNull(item.getItemId())) {
                            item.setItemId(IdWorker.getId());
                        }
                        item.setApplyId(applyId);
                        item.setTravelId(travel.getTravelId());
                        item.setOrgId(orgId);
                        item.setItemSort(iIndex.getAndIncrement());
                        if (CollUtil.isNotEmpty(item.getFileReq())) {
                            item.getFileReq().forEach(f -> f.setObjId(item.getItemId()));
                            fileReqList.addAll(item.getFileReq());
                        }
                    });
                    allItems.addAll(items);
                }
                collectCompanions(travel, orgId, tenantId, allCompanions);
                collectBusinesses(travel, orgId, tenantId, allBusinesses);
            }
            expenseApplyTravelService.saveBatch(travelList);
        }

        if (CollUtil.isNotEmpty(allItems)) {
            expenseApplyTravelItemService.saveBatch(allItems);
        }
        if (CollUtil.isNotEmpty(allCompanions)) {
            expenseApplyTravelCompanionService.saveBatch(allCompanions);
        }
        if (CollUtil.isNotEmpty(allBusinesses)) {
            expenseApplyTravelBusinessService.saveBatch(allBusinesses);
        }
        if (CollUtil.isNotEmpty(fileReqList)) {
            sysFileService.updateFileRelated(fileReqList);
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
        FmsExpenseApply expenseApply = expenseApplyService.queryById(applyId);
        if (!BizOrderStatusEnum.UN_COMPLETED.getValue().equals(expenseApply.getApplyStatus())) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_CANNOT_DELETE);
        }
        List<FmsExpenseApplyTravel> travelList = expenseApplyTravelService.queryTravelsByApplyId(applyId);
        List<Long> travelIds = travelList.stream().map(FmsExpenseApplyTravel::getTravelId).collect(Collectors.toList());
        List<FmsExpenseApplyTravelItem> allItems = expenseApplyTravelItemService.queryItemsByTravelIds(travelIds);
        List<Long> itemIds = allItems.stream().map(FmsExpenseApplyTravelItem::getItemId).collect(Collectors.toList());
        expenseApplyTravelService.removeBatchByApplyId(applyId);
        expenseApplyTravelCompanionService.removeCompanionsByTravelIds(travelIds);
        expenseApplyTravelBusinessService.removeBusinessesByTravelIds(travelIds);
        expenseApplyTravelItemService.removeBatchByIds(itemIds);
        // 删除文件
        sysFileService.deleteFileByObjIds(itemIds);
        orderTraceService.delete(applyId);
        // 同步删除出差申请关联（hr_att_travel_expense），与单据删除同事务
        hrAttTravelExpenseLinkService.unbindByExpenseId(applyId);
        return BaseResult.ofSuccess(expenseApplyService.getBaseMapper().deleteById(applyId));
    }

    /**
     * 差旅报销单列表-报销部门漏斗
     *
     * @param searchVo 搜索条件
     * @return 报销部门列表
     */
    public BaseResult<Page<DeptIdName>> funnelDept(FmsExpenseApplySearchVo searchVo) {
        if (searchVo.getEndTime() != null) {
            searchVo.setEndTime(DateUtil.offsetDay(searchVo.getEndTime(), 1));
        }
        searchVo.setBillType(BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getValue());
        Page<DeptIdName> page = new Page<>(searchVo.getPageNum(), searchVo.getPageSize());
        return BaseResult.ofSuccess(expenseApplyMapper.travelFunnelDept(page, searchVo));
    }

    public void queryTravelExpenseApplyDetail(Long sourceOrderId,
                                              FmsPaymentRedFlushPopDetailVO result) {
        FmsExpenseApply fmsExpenseApply = expenseApplyMapper.queryById(sourceOrderId);
        if (Objects.isNull(fmsExpenseApply)) {
            return;
        }
        result.setPayableAmount(fmsExpenseApply.getApplyAmount());
        result.setSourceOrderPreparedName(fmsExpenseApply.getCreateName());
        result.setOrderInfo(new ArrayList<>());
    }
}
