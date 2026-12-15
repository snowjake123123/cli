package com.huake.erp.fms.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.huake.erp.business.annotation.BizOrderStatusChange;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.print.BizAttachmentVo;
import com.huake.erp.business.service.BizAfterSalesOrderService;
import com.huake.erp.business.service.BizDomesticOrderBaseService;
import com.huake.erp.business.service.BizExportOrderBaseService;
import com.huake.erp.business.service.BizProductionOrderBaseService;
import com.huake.erp.business.service.BizPurchaseOrderProductService;
import com.huake.erp.business.service.BizPurchaseOrderService;
import com.huake.erp.business.service.BizSupplyReturnService;
import com.huake.erp.business.service.BizSaleReturnOrderService;
import com.huake.erp.business.service.cancel.IOrderRevokeService;
import com.huake.erp.business.service.print.PrintConstants;
import com.huake.erp.business.service.print.PrintSignatureConstants;
import com.huake.erp.business.service.printutils.HtmlToPdfUtils;
import com.huake.erp.business.util.CurrencyRateConvertUtil;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.business.vo.req.cancel.BizOrderCreatorVO;
import com.huake.erp.business.vo.resp.BizExcelPrintCodeAccountVo;
import com.huake.erp.business.vo.resp.BizPurchasePaymentListVo;
import com.huake.erp.business.vo.resp.BizRefundApplyInfosForSaleProfitDTO;
import com.huake.erp.common.annotation.RevokeHandler;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.annotation.CancelOrderOperateCheck;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.fms.dao.FmsPaymentApplyBillMapper;
import com.huake.erp.fms.entity.FmsApplyBillRelationExpense;
import com.huake.erp.fms.entity.FmsApplyBillRelationOrder;
import com.huake.erp.fms.entity.FmsPaymentApplyBillBase;
import com.huake.erp.fms.entity.FmsPaymentApplyBillExt;
import com.huake.erp.fms.enums.FmsPaymentApplyBillSortEnum;
import com.huake.erp.fms.enums.FmsPaymentStatusEnum;
import com.huake.erp.fms.service.change.FmsInputInvoiceChangeService;
import com.huake.erp.fms.vo.redflush.FmsPaymentRedFlushPopDetailVO;
import com.huake.erp.fms.vo.req.FmsApplyBillSelectBillReqVO;
import com.huake.erp.fms.vo.req.FmsGeneratePaymentApplyBillVo;
import com.huake.erp.fms.vo.req.FmsInputRelOrderPageVo;
import com.huake.erp.fms.vo.req.FmsPaymentApplyBillReqVo;
import com.huake.erp.fms.vo.req.FmsPaymentApplyBillVo;
import com.huake.erp.fms.vo.resp.FmsApplyBillRelationProductVo;
import com.huake.erp.fms.vo.resp.FmsApplyBillSelectBillPageVO;
import com.huake.erp.fms.vo.resp.FmsInputRelOrderPageRespVo;
import com.huake.erp.fms.vo.resp.FmsPaymentApplyBillApproveVo;
import com.huake.erp.fms.vo.resp.FmsPaymentApplyBillBaseVo;
import com.huake.erp.fms.vo.resp.FmsPaymentApplyBillDetailVo;
import com.huake.erp.fms.vo.resp.FmsPaymentApplyBillPageVo;
import com.huake.erp.fms.vo.resp.FmsPaymentApplyRelationVo;
import com.huake.erp.fms.vo.resp.cancel.FmsBillCheckCancelVo;
import com.huake.erp.fms.vo.resp.cancel.FmsPaymentBillCancelAmountVo;
import com.huake.erp.i18n.util.CommonI18nParamUtil;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.ModuleConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizOrderIsCancelEnum;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.enums.RedisDataKeyEnum;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.base.msg.OrderCancelErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ResultCode;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.model.system.entity.SysBankAccount;
import com.huake.erp.model.system.entity.buildin.MBaseData;
import com.huake.erp.model.system.enums.AttachmentTypeEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.req.SysBankAccountVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.model.workflow.enums.PcsApproveResultEnum;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.model.workflow.vo.resp.PcsAppRecordDetailResp;
import com.huake.erp.pm.service.PmOutsourcingOrderService;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.enums.BizOrderSourceMappingEnum;
import com.huake.erp.system.service.OrgBaseCurrencyService;
import com.huake.erp.system.service.SysBankAccountService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.annotation.PrintTemplateData;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.IBizPrintService;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.wms.entity.WmsEntryBase;
import com.huake.erp.wms.entity.WmsOrderRemark;
import com.huake.erp.wms.entity.WmsOrderTrace;
import com.huake.erp.wms.entity.WmsOutboundDeliveryBase;
import com.huake.erp.wms.entity.WmsSettlementBase;
import com.huake.erp.wms.service.WmsEntryBaseService;
import com.huake.erp.wms.service.WmsOrderRemarkService;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.wms.service.WmsOutboundDeliveryBaseService;
import com.huake.erp.wms.service.WmsSettlementBaseService;
import com.huake.erp.workflow.service.PcsHiExecutionService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;
import static java.util.stream.Collectors.toSet;

/**
 * 付款申请单业务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-25
 */
@Slf4j
@Service
@RevokeHandler(billType = BizSourceBillTypeEnum.PAYMENT_APPLY_BILL)
@FileObjTypeData(objType = {FileObjTypeEnum.PAYMENT_APPLY_BILL_FILE})
@PrintTemplateData(billType = SysRuleBillCodeEnum.PAYMENT_APPLY_BILL, dataCode = "paymentApply")
public class FmsPaymentApplyBillService extends ServiceImpl<FmsPaymentApplyBillMapper, FmsPaymentApplyBillBase>
        implements IFileObjService, IBizPrintService, IOrderRevokeService {

    public static final int REQUEST_STATUS_NOT_GENERATED = 1;
    public static final int REQUEST_STATUS_ALL_GENERATED = 3;
    public static final int REQUEST_STATUS_SOME_GENERATED = 2;
    @Resource
    private BizSaleReturnOrderService saleReturnOrderService;
    @Resource
    private BizSupplyReturnService supplyReturnService;
    @Resource
    private FmsPaymentApplyBillService applyBillService;
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private FmsApplyBillRelationOrderService relationBillService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private FmsApplyBillRelationExpenseService paymentApplyRelationExpenseService;
    @Resource
    private BizAfterSalesOrderService afterSalesOrderService;
    @Resource
    private FmsPaymentApplyBillApproveService paymentApplyBillApproveService;
    @Resource
    private WmsOrderTraceService wmsOrderTraceService;
    @Resource
    private FmsPaymentBillBaseService fmsPaymentBillBaseService;
    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;
    @Resource
    private WmsOrderTraceService orderTraceService;
    @Resource
    private PcsHiExecutionService hiExecutionService;
    @Resource
    private SysUserService sysUserService;
    @Resource
    private BizPurchaseOrderProductService bizPurchaseOrderProductService;
    @Resource
    private WmsSettlementBaseService settlementBaseService;
    @Resource
    private BizPurchaseOrderService purchaseOrderService;
    @Resource
    private PmOutsourcingOrderService outsourcingOrderService;
    @Resource
    private BizProductionOrderBaseService productionOrderService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private SysBankAccountService bankAccountService;
    @Resource
    private BizExportOrderBaseService bizExportOrderBaseService;
    @Resource
    private BizDomesticOrderBaseService bizDomesticOrderBaseService;
    @Resource
    private OrgBaseCurrencyService orgBaseCurrencyService;
    @Resource
    private WmsOutboundDeliveryBaseService outboundDeliveryBaseService;
    @Resource
    private WmsEntryBaseService entryBaseService;
    @Resource
    private FmsInputInvoiceChangeService fmsInputInvoiceChangeService;


    /**
     * 获取生成的付款申请单基础信息
     *
     * @param applyBillInfo 生成付款申请单参数信息实体类
     * @return 付款申请单基础信息
     */
    public FmsPaymentApplyBillExt getGenerateBillBase(FmsGeneratePaymentApplyBillVo applyBillInfo) {
        FmsPaymentApplyBillExt billExt = new FmsPaymentApplyBillExt();
        FmsPaymentApplyBillBase applyBillBase = getFmsPaymentApplyBillBase(applyBillInfo, false);
        billExt.setBase(applyBillBase);
        billExt.setRelationBillList(applyBillInfo.getRelationBillList());
        return billExt;
    }

    /**
     * 采购订单生成付款申请单业务
     *
     * @param applyBillExt 生成付款申请单参数信息实体类
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> purchaseGenerate(FmsPaymentApplyBillExt applyBillExt) {
        FmsPaymentApplyBillBase applyBillBase = applyBillExt.getBase();
        // 前端生成付款申请单（如广告申请单跳转）可能不携带 billId，此处兜底生成，避免编码参数缺失
        if (applyBillBase.getBillId() == null) {
            applyBillBase.setBillId(IdWorker.getId());
        }
        FmsPaymentApplyBillBase isExist = baseMapper.selectById(applyBillBase.getBillId());
        if (ObjectUtil.isNotNull(isExist)) {
            return BaseResult.ofFail(FmsErrorCode.PAYMENT_APPLY_IS_EXIST);
        }
        if (Boolean.TRUE.equals(applyBillExt.getIsSubmit())) {
            applyBillBase.setBillStatus(BizOrderStatusEnum.EXECUTE.getValue());
            applyBillBase.setFlowState(PcsFlowStateEnum.PENDING.getCode());
            applyBillBase.setSubmitDate(new Date());
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        // 生成编码并校验
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.PAYMENT_APPLY_BILL, BizSourceBillTypeEnum.PAYMENT_APPLY_BILL,
                applyBillBase.getBillId(), applyBillBase.getBillCode(), user.getOrgId(), user.getTenantId());
        applyBillBase.setBillCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        // 补全组织/租户/创建人等必填字段：前端跳转生成场景 base 未携带这些字段，
        // 若缺失则付款申请单列表按数据权限(org_id/tenant_id)过滤时该单据不可见，且后续溯源/消息推送会取到空组织
        applyBillBase.setOrgId(user.getOrgId());
        applyBillBase.setTenantId(user.getTenantId());
        applyBillBase.setCreateBy(user.getUserId());
        applyBillBase.setCreateName(user.getRealName());
        if (applyBillBase.getBillDate() == null) {
            applyBillBase.setBillDate(new Date());
        }
        if (applyBillBase.getPaymentStatus() == null) {
            applyBillBase.setPaymentStatus(FmsPaymentStatusEnum.UNPAID.getVal());
        }
        if (applyBillBase.getBaseCurrencyAmount() == null && applyBillBase.getCurrencyName() != null) {
            applyBillBase.setBaseCurrencyAmount(
                    CurrencyRateConvertUtil.convert(applyBillBase.getCurrencyName(), applyBillBase.getTotalAmount()));
        }
        // 持久化基本信息
        save(applyBillBase);
        // 持久化关联订单信息（确保关联行的 bill_id/org_id/tenant_id 与付款申请单一致，否则关联订单/详情页按 bill_id、org_id 过滤时看不到）
        List<FmsApplyBillRelationOrder> relationBillList = applyBillExt.getRelationBillList();
        for (FmsApplyBillRelationOrder e : relationBillList) {
            e.setBillId(applyBillBase.getBillId());
            if (e.getOrgId() == null) {
                e.setOrgId(applyBillBase.getOrgId());
            }
            if (e.getTenantId() == null) {
                e.setTenantId(applyBillBase.getTenantId());
            }
            if (ObjectUtil.isNull(e.getBaseCurrencyAmount())) {
                // 计算关联订单本位币金额
                e.setBaseCurrencyAmount(CurrencyRateConvertUtil.convert(applyBillBase.getCurrencyName(), e.getRelationAmount()));
            }
        }
        relationBillService.saveBatch(relationBillList);

        queryRequestStatus(relationBillList);
        // 订单溯源：付款申请单 -> 关联单据（广告申请单等）
        List<WmsOrderTrace> traceList = new ArrayList<>();
        for (FmsApplyBillRelationOrder r : relationBillList) {
            WmsOrderTrace t = new WmsOrderTrace();
            t.setOrderType(BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue());
            t.setOrderId(applyBillBase.getBillId());
            t.setOrderCode(applyBillBase.getBillCode());
            t.setOrderName(BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getDesc());
            t.setPreOrderId(r.getRelationId());
            t.setOrgId(applyBillBase.getOrgId());
            t.setTraceTime(System.currentTimeMillis());
            traceList.add(t);
            // 关联单据为广告申请单时，补建溯源根节点（pre_order_id=0），使关联单据弹窗能向上追溯展示广告申请单
            if (BizSourceBillTypeEnum.AD_APPLY.getValue().equals(r.getRelationBillType())
                    && !wmsOrderTraceService.lambdaQuery()
                    .eq(WmsOrderTrace::getOrderId, r.getRelationId())
                    .eq(WmsOrderTrace::getOrderType, BizSourceBillTypeEnum.AD_APPLY.getValue())
                    .eq(WmsOrderTrace::getPreOrderId, 0L)
                    .exists()) {
                WmsOrderTrace root = new WmsOrderTrace();
                root.setOrderType(BizSourceBillTypeEnum.AD_APPLY.getValue());
                root.setOrderId(r.getRelationId());
                root.setOrderCode(r.getRelationCode());
                root.setOrderName(BizSourceBillTypeEnum.AD_APPLY.getDesc());
                root.setPreOrderId(0L);
                root.setOrgId(applyBillBase.getOrgId());
                root.setTraceTime(System.currentTimeMillis());
                traceList.add(root);
            }
        }
        // 附件处理
        sysFileService.updateFileRelated(applyBillExt.getFileReq(), applyBillBase.getBillId());
        wmsOrderTraceService.insertBatch(traceList);
        if (Boolean.TRUE.equals(applyBillExt.getIsSubmit())) {
            approval(applyBillBase);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 查询申请单状态并更新采购订单请求状态
     * 该方法主要用于根据关联单据列表查询申请单的生成状态，并更新相关采购订单的请求状态
     *
     * @param relationBillList 关联单据列表，包含关联ID及申请金额等信息
     */
    private void queryRequestStatus(List<FmsApplyBillRelationOrder> relationBillList) {
        // 提取关联单据ID，作为查询条件
        List<Long> orderIds = relationBillList.stream()
                .map(FmsApplyBillRelationOrder::getRelationId)
                .filter(Objects::nonNull)
                .toList();

        if (CollUtil.isEmpty(orderIds)) {
            return;
        }
        // 根据关联ID列表查询申请单详情
        List<FmsApplyBillRelationOrder> list = getPaymentApplyBillByRelation(orderIds);

        // 根据关联ID列表查询相关采购订单基础信息
        List<BizPurchaseOrderBase> records = purchaseOrderService
                .list(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                        .in(BizPurchaseOrderBase::getOrderId, orderIds));

        // 遍历采购订单，更新请求状态
        for (BizPurchaseOrderBase e : records) {
            // 计算每个订单对应的申请总金额
            BigDecimal applyAmount = list.stream()
                    .filter(i -> e.getOrderId().equals(i.getRelationId()) && Boolean.TRUE.equals(i.getIsPurExpense()))
                    .map(FmsApplyBillRelationOrder::getApplyAmount).filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            // 根据申请金额设置订单请求状态
            if (applyAmount.equals(BigDecimal.ZERO)) {
                // 未生成申请单
                e.setRequestStatus(REQUEST_STATUS_NOT_GENERATED);
            } else if (e.getBaseCurrencyAmount().compareTo(applyAmount) <= NumberConstants.INTEGER_ZERO) {
                // 已全部生成申请单
                e.setRequestStatus(REQUEST_STATUS_ALL_GENERATED);
            } else {
                // 部分生成申请单
                e.setRequestStatus(REQUEST_STATUS_SOME_GENERATED);
            }

            // 更新采购订单请求状态
            purchaseOrderService.update(new LambdaUpdateWrapper<BizPurchaseOrderBase>()
                    .set(BizPurchaseOrderBase::getRequestStatus, e.getRequestStatus()).eq(BizPurchaseOrderBase::getOrderId, e.getOrderId()));

            if (ObjectUtil.isNotEmpty(e.getMasterOrderId()) && !NumberConstants.LONG_ZERO.equals(e.getMasterOrderId())) {
                // 查询主订单下的所有子单
                List<BizPurchaseOrderBase> bizPurchaseOrderBases = purchaseOrderService.getBaseMapper()
                        .selectList(new LambdaQueryWrapper<BizPurchaseOrderBase>().eq(BizPurchaseOrderBase::getMasterOrderId, e.getMasterOrderId()));

                // 获取所有子单的 request_status 值集合
                Set<Integer> requestStatuses = bizPurchaseOrderBases.stream()
                        .map(BizPurchaseOrderBase::getRequestStatus)
                        .collect(Collectors.toSet());

                Integer newRequestStatus;
                // 判断子单的状态来决定主订单的新状态
                if (requestStatuses.contains(REQUEST_STATUS_SOME_GENERATED)) { // 如果有任意子单状态为 2
                    newRequestStatus = REQUEST_STATUS_SOME_GENERATED;
                } else if (requestStatuses.stream().allMatch(status -> status == REQUEST_STATUS_NOT_GENERATED)) { // 所有子单状态均为 1
                    newRequestStatus = REQUEST_STATUS_NOT_GENERATED;
                } else if (requestStatuses.stream().allMatch(status -> status == REQUEST_STATUS_ALL_GENERATED)) { // 所有子单状态均为 3
                    newRequestStatus = REQUEST_STATUS_ALL_GENERATED;
                } else {
                    // 如果状态不一致或者有其他状态，则不改变主订单的状态
                    newRequestStatus = REQUEST_STATUS_SOME_GENERATED;
                }

                // 更新主订单的状态
                purchaseOrderService.update(new LambdaUpdateWrapper<BizPurchaseOrderBase>()
                        .set(BizPurchaseOrderBase::getRequestStatus, newRequestStatus)
                        .eq(BizPurchaseOrderBase::getOrderId, e.getMasterOrderId()));
            }

        }
    }

    /**
     * 物流结算单生成付款申请单业务（批量生成）
     *
     * @param applyBillInfos 生成付款申请单参数信息实体类（多个）
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> settlementGenerate(List<FmsGeneratePaymentApplyBillVo> applyBillInfos) {
        if (CollUtil.isEmpty(applyBillInfos)) {
            return BaseResult.ofSuccess();
        }
        try {
            List<FmsPaymentApplyBillBase> mergeApplyBillBases = new ArrayList<>();
            List<FmsApplyBillRelationOrder> mergeRelationBills = new ArrayList<>();
            // 订单溯源
            List<WmsOrderTrace> traceList = new ArrayList<>();
            for (FmsGeneratePaymentApplyBillVo e : applyBillInfos) {
                FmsPaymentApplyBillBase applyBillBase = getFmsPaymentApplyBillBase(e, true);
                mergeApplyBillBases.add(applyBillBase);
                mergeRelationBills.addAll(e.getRelationBillList());
                traceList.addAll(e.getRelationBillList().stream().map(r -> {
                    WmsOrderTrace t = new WmsOrderTrace();
                    t.setOrderType(BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue());
                    t.setOrderId(applyBillBase.getBillId());
                    t.setOrderCode(applyBillBase.getBillCode());
                    t.setOrderName(BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getDesc());
                    t.setPreOrderId(r.getRelationId());
                    return t;
                }).toList());
            }
            // 批量持久化基本信息
            applyBillService.saveBatch(mergeApplyBillBases);
            // 批量持久化关联订单信息
            relationBillService.saveBatch(mergeRelationBills);
            wmsOrderTraceService.insertBatch(traceList);
        } catch (Exception e) {
            log.error("FmsPaymentApplyBillService.generate error", e);
            // 保留原始业务异常的 code/message，避免一律被包装成"服务异常"而丢失根因
            if (e instanceof ServiceException) {
                throw (ServiceException) e;
            }
            throw new ServiceException(ResultCode.INTERNAL_SERVER_ERROR);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 获取付款申请单基本信息
     *
     * @param e              生成付款申请单参数信息实体类
     * @param isGenerateCode 是否生成编码
     * @return {@link FmsPaymentApplyBillBase }
     */
    private FmsPaymentApplyBillBase getFmsPaymentApplyBillBase(FmsGeneratePaymentApplyBillVo e, boolean isGenerateCode) {
        FmsPaymentApplyBillBase applyBillBase = new FmsPaymentApplyBillBase();
        BeanUtils.copyProperties(e, applyBillBase);
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        if (isGenerateCode) {
            // 生成编码并校验
            GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.PAYMENT_APPLY_BILL, BizSourceBillTypeEnum.PAYMENT_APPLY_BILL,
                    applyBillBase.getBillId(), "", user.getOrgId(), user.getTenantId());
            applyBillBase.setBillCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        }
        applyBillBase.setBillDate(new Date());
        applyBillBase.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        applyBillBase.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
        applyBillBase.setPaymentStatus(FmsPaymentStatusEnum.UNPAID.getVal());
        applyBillBase.setCreateBy(user.getUserId());
        applyBillBase.setCreateName(user.getRealName());
        applyBillBase.setCreateTime(new Date());
        applyBillBase.setOrgId(user.getOrgId());
        if (applyBillBase.getSourceBillType().equals(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue())) {
            // 采购订单逻辑：填充本位币币别（组织本位币，GGXM-2285）
            MBaseData baseCurrency = orgBaseCurrencyService.getBaseCurrencyData(user.getOrgId(), user.getTenantId());
            if (Objects.nonNull(baseCurrency)) {
                applyBillBase.setCurrencyId(baseCurrency.getBaseDataId());
                applyBillBase.setCurrencyName(baseCurrency.getEnName());
            }
            // 设置本位币
            applyBillBase.setBaseCurrencyAmount(settingAmountFormat(e.getTotalAmount()));
        } else {
            // 设置本位币
            BigDecimal baseCurrency = CurrencyRateConvertUtil.convert(applyBillBase.getCurrencyName(), applyBillBase.getTotalAmount());
            applyBillBase.setBaseCurrencyAmount(settingAmountFormat(baseCurrency));
        }
        return applyBillBase;
    }

    /**
     * 删除付款申请单(允许批量)
     *
     * @param ids 付款申请单ids
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = FmsPaymentApplyBillBase.class, ids = "#ids", statusColumn = "bill_status")
    public BaseResult<String> delete(List<Long> ids) {
        List<FmsPaymentApplyBillBase> applyBillList = baseMapper.selectByIds(ids);
        // 只有单据状态为未完成的订单可删除
        if (CollUtil.isEmpty(applyBillList) || applyBillList.stream()
                .filter(e -> !BizOrderStatusEnum.UN_COMPLETED.getValue().equals(e.getBillStatus()))
                .count() > NumberConstants.LONG_ZERO) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_CANNOT_DELETE);
        }
        LambdaQueryWrapper<FmsApplyBillRelationOrder> queryWrapper = new LambdaQueryWrapper<FmsApplyBillRelationOrder>()
                .in(FmsApplyBillRelationOrder::getBillId, ids);
        List<FmsApplyBillRelationOrder> billRelationOrders = relationBillService.getBaseMapper().selectList(queryWrapper);
        // 如果有部分作废无法删除
        if (billRelationOrders.stream().filter(r -> r.getIsCancel().equals(Boolean.TRUE)).count() > NumberConstants.LONG_ZERO) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_CANNOT_DELETE);
        }
        // 删除付款申请单后 需要更新物流结算单申请单状态字段
        List<Long> settlementIds = billRelationOrders.stream()
                .filter(v -> v.getRelationBillType().equals(BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue()))
                .map(FmsApplyBillRelationOrder::getRelationId).toList();
        settlementBaseService.updatePaymentApplyOrder2UnGenerated(settlementIds);
        baseMapper.deleteByIds(ids);
        relationBillService.remove(queryWrapper);
        // 删除关联订单费用信息
        paymentApplyRelationExpenseService.remove(new LambdaQueryWrapper<FmsApplyBillRelationExpense>()
                .in(FmsApplyBillRelationExpense::getApplyBillId, ids));
        //删除付款申请单后， 需要更新采购订单申请单状态字段
        queryRequestStatus(billRelationOrders);
        //删除溯源记录
        orderTraceService.delete(ids);
        wmsOrderRemarkService.batchDeleteRemarkAfterOrderRemove(ids, BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue());
        // 删除文件
        sysFileService.deleteFileByObjIds(ids);
        return BaseResult.ofSuccess();
    }

    /**
     * 修改付款申请单
     *
     * @param id          付款申请单id
     * @param applyBillVo 付款申请单修改参数
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = FmsPaymentApplyBillBase.class, ids = "#id", statusColumn = "bill_status")
    public FmsPaymentApplyBillBase edit(Long id, FmsPaymentApplyBillVo applyBillVo, Boolean isSubmit) {
        FmsPaymentApplyBillBase applyBillBase = baseMapper.selectById(id);
        verifyLegality(applyBillVo, applyBillBase);
        BeanUtils.copyProperties(applyBillVo, applyBillBase);
        // 审核状态为审核驳回的单据修改后状态变更为未完成、未提交
        if (PcsFlowStateEnum.REJECTED.getCode().equals(applyBillBase.getFlowState())) {
            processOperation.disable(id);
            applyBillBase.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        }
        // 获取该订单关联订单信息
        updateRelationBill(id, applyBillVo, applyBillBase);
        // 设置本位币
        BigDecimal baseCurrency =
                CurrencyRateConvertUtil.convert(applyBillVo.getCurrencyName(), applyBillVo.getTotalAmount());
        applyBillBase.setBaseCurrencyAmount(baseCurrency);
        // 更新付款申请单信息
        if (Boolean.TRUE.equals(isSubmit)) {
            applyBillBase.setBillStatus(BizOrderStatusEnum.EXECUTE.getValue());
            applyBillBase.setFlowState(PcsFlowStateEnum.PENDING.getCode());
            applyBillBase.setSubmitDate(new Date());
        }
        updateById(applyBillBase);
        LambdaQueryWrapper<FmsApplyBillRelationOrder> queryWrapper = new LambdaQueryWrapper<FmsApplyBillRelationOrder>()
                .in(FmsApplyBillRelationOrder::getBillId, id);
        List<FmsApplyBillRelationOrder> billRelationOrders = relationBillService.getBaseMapper().selectList(queryWrapper);
        if (CollUtil.isNotEmpty(billRelationOrders)) {
            //查询关联采购订单  更新状态
            queryRequestStatus(billRelationOrders);
        }
        // 处理附件信息
        sysFileService.updateFileRelated(applyBillVo.getFileReq(), id);
        return applyBillBase;
    }

    /**
     * 校验单据是否合法
     *
     * @param applyBillVo   付款申请单修改参数
     * @param applyBillBase 付款申请单基础信息
     */
    private void verifyLegality(FmsPaymentApplyBillVo applyBillVo, FmsPaymentApplyBillBase applyBillBase) {
        if (ObjectUtil.isNull(applyBillBase) || CollUtil.isEmpty(applyBillVo.getRelationBillList())) {
            throw new ServiceException(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }

        // 审核状态为待审核或审核通过不允许修改
        if (PcsFlowStateEnum.PENDING.getCode().equals(applyBillBase.getFlowState())
                || PcsFlowStateEnum.AGREED.getCode().equals(applyBillBase.getFlowState())
                || PcsFlowStateEnum.EMPTY.getCode().equals(applyBillBase.getFlowState())) {
            throw new ServiceException(FmsErrorCode.FMS_SELECTED_BILL_CANNOT_UPDATE_OR_SUBMIT);
        }
    }

    /**
     * 修改关联订单
     *
     * @param id            付款申请单id
     * @param applyBillVo   修改后的数据
     * @param applyBillBase 修改前的数据
     */
    private void updateRelationBill(Long id, FmsPaymentApplyBillVo applyBillVo,
                                    FmsPaymentApplyBillBase applyBillBase) {
        if (!BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(applyBillBase.getSourceBillType())
                && !BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue().equals(applyBillBase.getSourceBillType())) {
            // 如果源单不是采购订单或物流结算单（说明是新增的单据）
            relationBillHandle(id, applyBillVo.getRelationBillList(), applyBillBase);
        } else {
            // 获取源单id集合
            List<Long> relationIds = applyBillVo.getRelationBillList().stream()
                    .map(FmsApplyBillRelationOrder::getRelationId)
                    .toList();
            // 根据源单id查询所有源单集合
            List<FmsApplyBillRelationOrder> relationBillList = getPaymentApplyBillByRelation(relationIds);
            // 校验关联订单申请金额合法性并更新关联订单信息
            List<FmsApplyBillRelationExpense> needUpdateRelationExpenses = new ArrayList<>();
            for (FmsApplyBillRelationOrder e : applyBillVo.getRelationBillList()) {
                // 计算申请金额的右闭区间
                BigDecimal applyAmount = relationBillList.stream()
                        .filter(i -> e.getRelationId().equals(i.getRelationId())
                                && !i.getBillId().equals(id) && Boolean.TRUE.equals(i.getIsPurExpense()))
                        .map(FmsApplyBillRelationOrder::getApplyAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
                if (BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(applyBillBase.getSourceBillType())) {
                    // 采购订单使用本位币金额申请
                    if (ObjectUtil.isNull(e.getBaseCurrencyAmount())) {
                        e.setBaseCurrencyAmount(CurrencyRateConvertUtil.convert(applyBillVo.getCurrencyName(), e.getApplyAmount()));
                    }
                    if (e.getBaseCurrencyAmount().subtract(applyAmount)
                            .compareTo(e.getApplyAmount()) < NumberConstants.INTEGER_ZERO) {
                        // 金额有误
                        throw new ServiceException(FmsErrorCode.PAYMENT_APPLY_WRONG_AMOUNT_APPLIED);
                    }
                } else if (BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue().equals(applyBillBase.getSourceBillType())) {
                    // 物流结算单暂时使用源单币别申请
                    if (e.getRelationAmount().subtract(applyAmount)
                            .compareTo(e.getApplyAmount()) < NumberConstants.INTEGER_ZERO) {
                        // 金额有误
                        throw new ServiceException(FmsErrorCode.PAYMENT_APPLY_WRONG_AMOUNT_APPLIED);
                    }
                    if (ObjectUtil.isNull(e.getBaseCurrencyAmount())) {
                        e.setBaseCurrencyAmount(CurrencyRateConvertUtil.convert(applyBillVo.getCurrencyName(), e.getApplyAmount()));
                    }
                }
            }
            // 更新数据
            relationBillService.updateBatchById(applyBillVo.getRelationBillList());
            // 更新费用数据
            if (CollUtil.isNotEmpty(needUpdateRelationExpenses)) {
                paymentApplyRelationExpenseService.updateBatchById(needUpdateRelationExpenses);
            }
        }
        //删除溯源关系
        orderTraceService.delete(id);
        insertTrace(applyBillVo.getRelationBillList(), id, applyBillBase);
        //关联单据修改后，备注信息的重新绑定
        wmsOrderRemarkService.updateRemarkAfterOrderUpdateRelationOrders(applyBillBase.getBillId(),
                applyBillBase.getBillCode(), BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue());
    }

    public List<FmsApplyBillRelationOrder> getCompletedFmsApplyRelationBills(List<Long> parentOrderIds) {
        return relationBillService.getBaseMapper().getCompletedFmsApplyRelationBills(parentOrderIds, null);
    }

    private void backFilledPaymentInfoToBp(FmsPaymentApplyBillVo applyBillVo,
                                           Integer sourceBillType,
                                           List<Long> relationIds) {
        // 判断是否重复
        if (Boolean.TRUE.equals(applyBillVo.getRepeatOrNot())) {
            // 重复则更新账户信息
            bankAccountService.update(new LambdaUpdateWrapper<SysBankAccount>()
                    .set(SysBankAccount::getAccountName, applyBillVo.getAccountName())
                    .set(SysBankAccount::getBankOfDeposit, applyBillVo.getBankOfDeposit())
                    .eq(SysBankAccount::getBankAccount, applyBillVo.getBankAccount()));
        } else {
            // 不重复则新增账户信息
            // 构建银行账户对象
            SysBankAccountVo bankAccountVo = new SysBankAccountVo();
            bankAccountVo.setAccountName(applyBillVo.getAccountName());
            bankAccountVo.setBankAccount(applyBillVo.getBankAccount());
            bankAccountVo.setBankOfDeposit(applyBillVo.getBankOfDeposit());
            // 源单是采购订单，反填供货商付款信息
            List<Long> businessPartnerIds = new LinkedList<>();
            if (BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(sourceBillType)) {
                // 查询对应采购订单的供货商id
                businessPartnerIds = purchaseOrderService.listSupplierIdsByPurchaseIds(relationIds);
                bankAccountVo.setModuleName(ModuleConstants.SUPPLIER);
            }
            // 源单是物流结算单，反填承运商付款信息
            if (BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue().equals(sourceBillType)) {
                // 查询对应物流结算单的承运商id
                businessPartnerIds = settlementBaseService.listCarrierIdsBySettlementIds(relationIds);
                bankAccountVo.setModuleName(ModuleConstants.CARRIER);
            }
            Set<Long> supplierSet = new HashSet<>(businessPartnerIds);
            if (supplierSet.size() != NumberConstants.ONE) {
                log.error("付款申请单关联订单对应业务伙伴信息异常，上游订单id，{}", relationIds);
                throw new ServiceException(FmsErrorCode.E70870);
            }
            bankAccountVo.setModuleId(businessPartnerIds.get(0));
            // 保存付款信息到供货商
            bankAccountService.insert(bankAccountVo);
        }
    }

    /**
     * 付款申请单列表
     *
     * @param reqVo 查询参数实体类
     * @return 付款申请单列表
     */
    public BaseResult<Page<FmsPaymentApplyBillPageVo>> listPaymentApplyBill(FmsPaymentApplyBillReqVo reqVo) {
        Page<FmsPaymentApplyBillPageVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        if (ObjectUtil.isNotNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        reqVo.setSortFieldName(FmsPaymentApplyBillSortEnum.getOriginalField(reqVo.getSortField()));
        Page<FmsPaymentApplyBillPageVo> iPage = baseMapper.listPaymentApplyBill(page, reqVo);
        return BaseResult.ofSuccess(iPage);
    }

    /**
     * 根据id查询详情
     *
     * @param id 付款申请单id
     * @return 付款申请单详情
     */
    public BaseResult<FmsPaymentApplyBillDetailVo> getPaymentApplyBill(Long id) {
        FmsPaymentApplyBillBase applyBillBase = baseMapper.selectById(id);
        if (ObjectUtil.isNull(applyBillBase)) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }

        Long createBy = applyBillBase.getCreateBy();
        SysUser creator = sysUserService.getById(createBy);
        applyBillBase.setCreateName(creator.getRealName());

        // 获取关联订单信息
        List<FmsApplyBillRelationOrder> relationBills = relationBillService.getBaseMapper()
                .listApplyRelationBillByBillId(id, SecurityUtil.getUser().getOrgId());
        FmsPaymentApplyBillDetailVo response = new FmsPaymentApplyBillDetailVo();
        BeanUtils.copyProperties(applyBillBase, response);

        // 填充源单类型
        for (FmsApplyBillRelationOrder relationBill : relationBills) {
            relationBill.setRelationBillTypeName(BizSourceBillTypeEnum.getDescByValue(relationBill.getRelationBillType()));
        }

        // 实际付款日期填充
        List<Integer> aggreedStatusList = Arrays.asList(PcsFlowStateEnum.AGREED.getCode(), PcsFlowStateEnum.EMPTY.getCode());
        if (aggreedStatusList.contains(response.getFlowState())) {
            Map<String, Date> paymentTimeMap = fmsPaymentBillBaseService.getPaymentTimeByBillId(Collections.singletonList(response.getBillId()));
            response.setPaymentTime(paymentTimeMap.get(String.valueOf(response.getBillId())));
        }

        // 物流结算单 单独处理关联单据销售订单编号
        if (BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue().equals(applyBillBase.getSourceBillType())) {
            List<Long> settlementIds = relationBills.stream().map(FmsApplyBillRelationOrder::getRelationId).toList();
            if (CollUtil.isNotEmpty(settlementIds)) {
                // 获取对应的物流结算单
                List<WmsSettlementBase> wmsSettlementBases = settlementBaseService.getBaseMapper().selectByIds(settlementIds);
                Map<Integer, List<WmsSettlementBase>> settlementSourceMap = wmsSettlementBases.stream().collect(Collectors.groupingBy(WmsSettlementBase::getSourceBillType));

                // 销售出库单 （销售出库单 关联的销售订单编号）
                if (settlementSourceMap.containsKey(BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue())) {
                    List<WmsSettlementBase> outBoundSettlementBases = settlementSourceMap.get(BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue());
                    // 物流结算单id与销售出库单id对应关系
                    Map<Long, Long> settlementSourceIdMap = outBoundSettlementBases.stream().collect(Collectors.toMap(WmsSettlementBase::getSettlementId, WmsSettlementBase::getSourceBillId));
                    List<Long> outBoundIds = outBoundSettlementBases.stream().map(WmsSettlementBase::getSourceBillId).distinct().toList();
                    // 查询销售出库单基本信息
                    List<WmsOutboundDeliveryBase> wmsOutboundDeliveryBases = outboundDeliveryBaseService.getBaseMapper().selectByIds(outBoundIds);
                    if (CollUtil.isNotEmpty(wmsOutboundDeliveryBases)) {
                        //  销售出库单id与销售出库单销售订单编号对应关系
                        Map<Long, String> outboundSaleCodeMap = wmsOutboundDeliveryBases.stream().collect(Collectors.toMap(WmsOutboundDeliveryBase::getBillId, WmsOutboundDeliveryBase::getSaleCode));
                        for (FmsApplyBillRelationOrder relationBill : relationBills) {
                            if (settlementSourceIdMap.containsKey(relationBill.getRelationId())) {
                                Long outboundId = settlementSourceIdMap.get(relationBill.getRelationId());
                                relationBill.setSaleOrderCode(outboundSaleCodeMap.getOrDefault(outboundId, ""));
                            }
                        }
                    }
                }

                // 采购入库单 （获取 采购入库单关联的采购订单 关联的销售订单编号）
                if (settlementSourceMap.containsKey(BizSourceBillTypeEnum.ENTRY_SHEET.getValue())) {
                    List<WmsSettlementBase> entrySettlementBases = settlementSourceMap.get(BizSourceBillTypeEnum.ENTRY_SHEET.getValue());
                    // 物流结算单id与采购入库单id对应关系
                    // 物流结算单id与采购入库单id对应关系（过滤掉 sourceBillId 为 null 的脏数据）
                    Map<Long, Long> settlementSourceIdMap = entrySettlementBases.stream()
                            .filter(item -> Objects.nonNull(item.getSourceBillId()))
                            .collect(Collectors.toMap(WmsSettlementBase::getSettlementId, WmsSettlementBase::getSourceBillId));
                    List<Long> entryIds = entrySettlementBases.stream()
                            .map(WmsSettlementBase::getSourceBillId)
                            .filter(Objects::nonNull)
                            .distinct()
                            .toList();
                    List<WmsEntryBase> wmsEntryBases = entryBaseService.getBaseMapper().selectByIds(entryIds);
                    if (CollUtil.isNotEmpty(wmsEntryBases)) {
                        //  采购入库单id与销售订单编号对应关系（过滤掉 entryId 为 null 的脏数据；saleOrderCode 为 null 时用空字符串代替）
                        Map<Long, String> entrySaleCodeMap = wmsEntryBases.stream()
                                .filter(item -> Objects.nonNull(item.getEntryId()))
                                .collect(Collectors.toMap(WmsEntryBase::getEntryId,
                                        item -> Objects.toString(item.getSaleOrderCode(), "")));
                        for (FmsApplyBillRelationOrder relationBill : relationBills) {
                            if (settlementSourceIdMap.containsKey(relationBill.getRelationId())) {
                                Long entryId = settlementSourceIdMap.get(relationBill.getRelationId());
                                relationBill.setSaleOrderCode(entrySaleCodeMap.getOrDefault(entryId, ""));
                            }
                        }
                    }
                }
            }
        }

        response.setRelationBillList(relationBills);

        // 设置附件
        List<BizFileResp> fileRespList = fileRelatedSearchService.getFullFileByObjId(id);
        // 判断状态，查询付款单水单
        if (Objects.equals(BizOrderStatusEnum.COMPLETED.getValue(), response.getBillStatus())) {
            List<BizFileResp> bizFileRespList = fmsPaymentBillBaseService.getBizFileRespList(id);
            if (CollUtil.isNotEmpty(bizFileRespList)) {
                fileRespList.addAll(bizFileRespList);
            }
        }
        // 将附件信息和水单信息合一起
        response.setBizFileRespList(fileRespList);
        return BaseResult.ofSuccess(response);
    }

    /**
     * 提交
     *
     * @param id          付款申请单id
     * @param applyBillVo 提交时付款申请单信息
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = FmsPaymentApplyBillBase.class, ids = "#id", statusColumn = "bill_status")
    public BaseResult<Object> submit(Long id, FmsPaymentApplyBillVo applyBillVo) {
        SecurityUserInfo userInfo = SecurityUtil.getUser();
        String lockKey = RedisDataKeyEnum.FMS_PAYMENT_APPLY_IS_OPERATING.getRealKey(userInfo.getTenantId(),
                userInfo.getOrgId(), id);
        // 尝试获取分布式锁
        if (!RedisUtil.strSetIfAbsent(lockKey, "1", RedisDataKeyEnum.FMS_PAYMENT_APPLY_IS_OPERATING.getExpire())) {
            //键不存在：设置键值对，并返回 true 表示设置成功。
            //键已存在：不进行任何操作，并返回 false 表示设置失败
            return BaseResult.ofFail(FmsErrorCode.PAYMENT_APPLY_IS_BEING_OPERATED);
        }
        try {
            FmsPaymentApplyBillBase applyBillBase;
            if (ObjectUtil.isNull(id) || NumberConstants.LONG_ZERO.equals(id)) {
                applyBillBase = applyBillService.insert(applyBillVo, Boolean.TRUE);
            } else {
                applyBillBase = applyBillService.edit(id, applyBillVo, Boolean.TRUE);
            }
            approval(applyBillBase);
        } finally {
            // 释放分布式锁
            RedisUtil.delete(lockKey);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 审批
     *
     * @param applyBillBase 付款申请单基础信息
     */
    private void approval(FmsPaymentApplyBillBase applyBillBase) {
        processOperation.createProcess(getPcsSubmitParam(applyBillBase))
                .addTrigger(PcsHiTriggerEnum.AGREE, paymentApplyBillApproveService::approvePass)
                .addTrigger(PcsHiTriggerEnum.REJECT, paymentApplyBillApproveService::reject)
                .setStateColumn(FmsPaymentApplyBillBase::getFlowState)
                .start();
    }

    /**
     * 取消提交
     *
     * @param id 付款申请单id
     * @return 是否成功
     */
    public BaseResult<Object> cancelSubmit(Long id) {
        FmsPaymentApplyBillBase applyBillBase = baseMapper.selectById(id);
        if (ObjectUtil.isNull(applyBillBase)
                || !PcsFlowStateEnum.PENDING.getCode().equals(applyBillBase.getFlowState())) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_CANNOT_CANCEL_SUBMIT);
        }

        BaseResult<Object> result = processOperation.cancel(id);
        if (result.isSuccess()) {
            update(new LambdaUpdateWrapper<FmsPaymentApplyBillBase>()
                    .set(FmsPaymentApplyBillBase::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                    .set(FmsPaymentApplyBillBase::getFlowState, PcsFlowStateEnum.NONE_COMMIT.getCode())
                    .eq(FmsPaymentApplyBillBase::getBillId, id));
            applyBillService.clearSubmitDate(id);
        }
        return result;
    }

    /**
     * 新增付款申请单
     *
     * @param applyBillVo 付款申请单参数
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public FmsPaymentApplyBillBase insert(FmsPaymentApplyBillVo applyBillVo, Boolean isSubmit) {
        long billId = IdWorker.getId();
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        FmsPaymentApplyBillBase paymentApplyBillBase = new FmsPaymentApplyBillBase();
        BeanUtils.copyProperties(applyBillVo, paymentApplyBillBase);
        paymentApplyBillBase.setBillId(billId);
        // 生成编码并校验
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.PAYMENT_APPLY_BILL, BizSourceBillTypeEnum.PAYMENT_APPLY_BILL,
                paymentApplyBillBase.getBillId(), paymentApplyBillBase.getBillCode(), user.getOrgId(), user.getTenantId());
        paymentApplyBillBase.setBillCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        paymentApplyBillBase.setBillDate(new Date());
        paymentApplyBillBase.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        paymentApplyBillBase.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
        paymentApplyBillBase.setPaymentStatus(FmsPaymentStatusEnum.UNPAID.getVal());
        paymentApplyBillBase.setOrgId(user.getOrgId());
        paymentApplyBillBase.setCreateBy(user.getUserId());
        paymentApplyBillBase.setCreateName(user.getRealName());
        paymentApplyBillBase.setSourceBillType(BizSourceBillTypeEnum.NONE.getValue());
        List<FmsApplyBillRelationOrder> relationBillList = applyBillVo.getRelationBillList();
        // 处理关联订单及费用详情
        relationBillHandle(billId, relationBillList, paymentApplyBillBase);
        if (Boolean.TRUE.equals(isSubmit)) {
            paymentApplyBillBase.setBillStatus(BizOrderStatusEnum.EXECUTE.getValue());
            paymentApplyBillBase.setFlowState(PcsFlowStateEnum.PENDING.getCode());
            paymentApplyBillBase.setSubmitDate(new Date());
        }
        // 设置本位币
        BigDecimal baseCurrency =
                CurrencyRateConvertUtil.convert(applyBillVo.getCurrencyName(), applyBillVo.getTotalAmount());
        paymentApplyBillBase.setBaseCurrencyAmount(baseCurrency);
        save(paymentApplyBillBase);
        insertTrace(relationBillList, billId, paymentApplyBillBase);
        //增加备注传递信息保存
        wmsOrderRemarkService.orderSaveAddRemark(paymentApplyBillBase.getBillId(),
                paymentApplyBillBase.getBillCode(), applyBillVo.getWmsOrderRemark());
        // 附件处理
        sysFileService.updateFileRelated(applyBillVo.getFileReq(), billId);
        return paymentApplyBillBase;
    }

    private void insertTrace(List<FmsApplyBillRelationOrder> relationBillList,
                             long billId, FmsPaymentApplyBillBase paymentApplyBillBase) {
        List<WmsOrderTrace> traces = new ArrayList<>();
        for (FmsApplyBillRelationOrder productListVo : relationBillList) {
            WmsOrderTrace trace = new WmsOrderTrace();
            trace.setOrderId(billId);
            trace.setOrderCode(paymentApplyBillBase.getBillCode());
            trace.setPreOrderId(productListVo.getRelationId());
            trace.setOrderType(BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue());
            trace.setOrgId(paymentApplyBillBase.getOrgId());
            trace.setTraceTime(System.currentTimeMillis());
            traces.add(trace);
            // 关联单据为广告申请单时，补建溯源根节点（pre_order_id=0），使关联单据弹窗能向上追溯展示广告申请单
            if (BizSourceBillTypeEnum.AD_APPLY.getValue().equals(productListVo.getRelationBillType())
                    && !wmsOrderTraceService.lambdaQuery()
                    .eq(WmsOrderTrace::getOrderId, productListVo.getRelationId())
                    .eq(WmsOrderTrace::getOrderType, BizSourceBillTypeEnum.AD_APPLY.getValue())
                    .eq(WmsOrderTrace::getPreOrderId, 0L)
                    .exists()) {
                WmsOrderTrace root = new WmsOrderTrace();
                root.setOrderType(BizSourceBillTypeEnum.AD_APPLY.getValue());
                root.setOrderId(productListVo.getRelationId());
                root.setOrderCode(productListVo.getRelationCode());
                root.setOrderName(BizSourceBillTypeEnum.AD_APPLY.getDesc());
                root.setPreOrderId(0L);
                root.setOrgId(paymentApplyBillBase.getOrgId());
                root.setTraceTime(System.currentTimeMillis());
                traces.add(root);
            }
        }
        orderTraceService.insertBatch(traces);
    }

    /**
     * 处理关联订单及费用详情
     *
     * @param billId           付款申请单id
     * @param relationBillList 关联订单集合
     */
    private void relationBillHandle(Long billId, List<FmsApplyBillRelationOrder> relationBillList,
                                    FmsPaymentApplyBillBase applyBillBase) {
        relationBillService.deleteBatch(Collections.singletonList(billId));
        List<FmsApplyBillRelationExpense> relationExpensesAll = new ArrayList<>();
        Long purchaseOrderId = null;
        BigDecimal purExpense = BigDecimal.ZERO;
        SecurityUserInfo user = SecurityUtil.getUser();
        for (FmsApplyBillRelationOrder e : relationBillList) {
            long id = IdWorker.getId();
            e.setId(id);
            e.setBillId(billId);
            e.setBillType(BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue());
            applyBillBase.setTax(e.getTax());
            e.setOrgId(user.getOrgId());
            BigDecimal applyAmount = BigDecimal.ZERO;
            boolean isPurExpense = false;
            // 是否存在费用明细：有费用明细的关联单据（如采购订单）申请金额=费用明细合计；
            // 直接录入申请金额、无费用明细的关联单据（如广告申请单）需保留前端录入值，避免被覆盖为0
            boolean hasExpense = CollUtil.isNotEmpty(e.getRelationExpenses());
            if (hasExpense) {
                for (FmsApplyBillRelationExpense i : e.getRelationExpenses()) {
                    i.setApplyBillId(billId);
                    i.setApplyBillType(BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue());
                    i.setRelationBillId(id);
                    i.setOrgId(user.getOrgId());
                    applyAmount = applyAmount.add(i.getAmount());
//                    if (BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(e.getRelationBillType())
//                            && "采购费".equals(i.getExpenseTypeName())) {
//                        purchaseOrderId = e.getRelationId();
//                        isPurExpense = true;
//                        purExpense = purExpense.add(i.getAmount());
//                    }
                }
            }
            e.setIsPurExpense(isPurExpense);
            // 仅当存在费用明细时，用费用明细合计回填申请金额
            if (hasExpense) {
                e.setApplyAmount(applyAmount);
            }
            // 计算关联订单本位币金额(保底操作，理论新增选单会回填本位币金额)
            if (ObjectUtil.isNull(e.getBaseCurrencyAmount())) {
                // 无费用明细时申请金额保留前端录入值，本位币按该值计算
                BigDecimal currencyAmount = e.getApplyAmount() != null ? e.getApplyAmount() : applyAmount;
                e.setBaseCurrencyAmount(CurrencyRateConvertUtil.convert(applyBillBase.getCurrencyName(), currencyAmount));
                if (BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(e.getRelationBillType())) {
                    e.setBaseCurrencyAmount(CurrencyRateConvertUtil.convert(applyBillBase.getCurrencyName(), e.getRelationAmount()));
                }
            }
            if (hasExpense) {
                relationExpensesAll.addAll(e.getRelationExpenses());
            }
        }

        // 采购订单源头 需要回填申请单状态
//        if (Objects.nonNull(purchaseOrderId)) {
//            // 校验金额
//            // 根据源单id查询所有源单集合
//            List<FmsApplyBillRelationOrder> completedFmsApplyRelationBills = getPaymentApplyBillByRelation(Collections.singletonList(purchaseOrderId));
//            for (FmsApplyBillRelationOrder e : relationBillList) {
//                // 计算申请金额的右闭区间
//                BigDecimal applyAmount = completedFmsApplyRelationBills.stream()
//                        .filter(i -> e.getRelationId().equals(i.getRelationId())
//                                && !i.getBillId().equals(billId) && Boolean.TRUE.equals(i.getIsPurExpense()))
//                        .map(FmsApplyBillRelationOrder::getApplyAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
//                if (e.getBaseCurrencyAmount().subtract(applyAmount)
//                        .compareTo(e.getApplyAmount()) < NumberConstants.INTEGER_ZERO) {
//                    // 金额有误
//                    throw new ServiceException(FmsErrorCode.PAYMENT_APPLY_WRONG_AMOUNT_APPLIED);
//                }
//            }
//
//            // 根据采购订单ID获取所有对应的采购费的付款申请单金额
//            BigDecimal totalApplyAmount = BigDecimal.ZERO;
//            List<FmsApplyBillRelationOrder> relationOrders = relationBillService.list(new LambdaQueryWrapper<FmsApplyBillRelationOrder>()
//                    .eq(FmsApplyBillRelationOrder::getRelationId, purchaseOrderId)
//                    .eq(FmsApplyBillRelationOrder::getIsPurExpense, true)
//                    .eq(FmsApplyBillRelationOrder::getDeleteFlag, 0)
//                    .eq(FmsApplyBillRelationOrder::getIsCancel, 0));
//            if (CollUtil.isNotEmpty(relationOrders)) {
//                totalApplyAmount = relationOrders.stream().map(FmsApplyBillRelationOrder::getApplyAmount)
//                        .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
//            }
//            purchaseOrderService.updateRequestStatus(purchaseOrderId, totalApplyAmount.add(purExpense));
//        }

        relationBillService.saveBatch(relationBillList);
        paymentApplyRelationExpenseService.saveBatch(relationExpensesAll);
    }


    /**
     * 选单
     *
     * @param reqVO 查询参数
     * @return 选单列表
     */
    public BaseResult<Page<FmsApplyBillSelectBillPageVO>> choiceBill(FmsApplyBillSelectBillReqVO reqVO) {
        Page<FmsApplyBillSelectBillPageVO> page = new Page<>(reqVO.getPageNum(), reqVO.getPageSize());
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVO.setOrgId(user.getOrgId());
        reqVO.setCurrentUserId(user.getUserId());
        Integer billType = reqVO.getBillType();
        // 出口订单/内销订单选单前，先查出当前用户权限范围内采购订单关联的销售订单，扩充选单可见范围
        if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(billType)
                || BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(billType)) {
            reqVO.setPurchaseSourceSaleOrderIds(purchaseOrderService.listPermittedSourceSaleOrderIds(reqVO, billType));
        }
        // 售后服务单
        if (BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue().equals(billType)) {
            page = afterSalesOrderService.choiceBill(page, reqVO);
        }
        // 销售退货单
        if (BizSourceBillTypeEnum.SALES_RETURN_ORDER.getValue().equals(billType)) {
            page = saleReturnOrderService.choiceBill(page, reqVO);
        }
        // 采购退货单
        if (BizSourceBillTypeEnum.PURCHASE_RETURN_ORDER.getValue().equals(billType)) {
            reqVO.setBillType(BizSourceBillTypeEnum.PURCHASE_RETURN_ORDER.getValue());
            page = supplyReturnService.choiceBill(page, reqVO);
        }
        // 生产退货单
        if (BizSourceBillTypeEnum.PRODUCTION_RETURN_ORDER.getValue().equals(billType)) {
            reqVO.setBillType(BizSourceBillTypeEnum.PRODUCTION_RETURN_ORDER.getValue());
            page = supplyReturnService.choiceBill(page, reqVO);
        }
        // 出口订单
        if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(billType)) {
            page = bizExportOrderBaseService.choiceBill(page, reqVO);
            maskCustomerName(page);
        }
        // 内销订单
        if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(billType)) {
            page = bizDomesticOrderBaseService.choiceBill(page, reqVO);
            maskCustomerName(page);
        }
        // 采购订单
        if (BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(billType)) {
            page = purchaseOrderService.choiceBill(page, reqVO);
        }
        // 委外订单
        if (BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue().equals(billType)) {
            page = outsourcingOrderService.choiceBill(page, reqVO);
        }
        // 生产订单
        if (BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue().equals(billType)) {
            page = productionOrderService.choiceBill(page, reqVO);
        }
        // 物流结算单
        if (BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue().equals(billType)) {
            page = settlementBaseService.choiceBill(page, reqVO);
        }
        return BaseResult.ofSuccess(page);
    }

    /**
     * 经采购订单链路可见（不在直接权限范围内）的销售订单，客户名称脱敏：保留首尾字符，其余用*代替
     *
     * @param page 选单列表
     */
    private void maskCustomerName(Page<FmsApplyBillSelectBillPageVO> page) {
        if (CollUtil.isEmpty(page.getRecords())) {
            return;
        }
        for (FmsApplyBillSelectBillPageVO record : page.getRecords()) {
            String commonName = record.getCommonName();
            if (Boolean.TRUE.equals(record.getCustomerNameMasked()) && StrUtil.isNotBlank(commonName) && commonName.length() > 2) {
                record.setCommonName(StrUtil.hide(commonName, 1, commonName.length() - 1));
            }
        }
    }

    @Override
    public List<String> specialFields() {
        return Lists.newArrayList("本单数据源-申请总额", "本单数据源-单据日期", "本单数据源-关联订单集合-源单编号");
    }

    @Override
    public String specialProcessingFields(JSONObject obj, String printKey) {
        BigDecimal tradeObj = obj.getBigDecimal("本单数据源-申请总额");
        if (tradeObj != null) {
            obj.put("本单数据源-大写申请总额", HtmlToPdfUtils.convertToChineseCurrency(tradeObj));
        }
        if (StringUtils.equals(printKey, "本单数据源-申请总额")) {
            BigDecimal price = obj.getBigDecimal("本单数据源-申请总额");
            return String.valueOf(price);
        } else if (StringUtils.equals(printKey, "本单数据源-单据日期")) {
            String date = obj.getString("本单数据源-单据日期");
            if (StringUtils.isNotEmpty(date)) {
                date = date.split(" ")[0];
            }
            return String.valueOf(date);
        } else if (StringUtils.equals(printKey, "本单数据源-关联订单集合-源单编号")) {
            return obj.getString("本单数据源-关联订单集合-所有源单编号");
        } else {
            return obj.getString(printKey);
        }
    }

    @Override
    public List<BizFileResp> getAttachment(Long orderId, AttachmentTypeEnum attachmentTypeEnum) {
        return fmsPaymentBillBaseService.getBizFileRespList(orderId);
    }

    @Override
    public void specialDealProcessingFields(JSONObject obj, long orderId) {
        BaseResult<FmsPaymentApplyBillDetailVo> baseResult = this.getPaymentApplyBill(orderId);
        if (baseResult.isSuccess()) {
            FmsPaymentApplyBillDetailVo detailData = baseResult.getData();
            StringBuffer relationStrBuffer = new StringBuffer();
            detailData.getRelationBillList().forEach(e -> relationStrBuffer.append(e.getRelationCode()).append(" "));
            if (!relationStrBuffer.toString().equals("null ")) {
                obj.put("本单数据源-关联订单集合-所有源单编号", relationStrBuffer.toString());
            }
        }
    }

    /**
     * 打印时特殊处理的字符串信息
     *
     * @param obj 打印的数据
     */
    @Override
    public void specialPrintPreviewFields(JSONObject obj) {
        // 付款事由字数截取到25个
        String remarkKey = "本单数据源-付款事由";
        String remarkValue = obj.getString(remarkKey);
        if (StringUtils.isNotBlank(remarkValue) && remarkValue.length() > NumberConstants.TWENTY_FIVE) {
            obj.put(remarkKey, remarkValue.substring(0, NumberConstants.TWENTY_FIVE + 1));
        }
    }

    @Override
    public PrintModel getPrintData(Long orderId) {
        BaseResult<FmsPaymentApplyBillDetailVo> baseResult = this.getPaymentApplyBill(orderId);
        if (!baseResult.isSuccess()) {
            return null;
        }

        FmsPaymentApplyBillDetailVo detailData = baseResult.getData();
        detailData.setFormId(orderId);
        SecurityUserInfo user = SecurityUtil.getUser();
        detailData.setPrintOrgId(user.getOrgId());
        detailData.setPrintUserId(detailData.getCreateBy());

        // 设置打印审批节点信息
        detailData.setApproveList(getApproveList(orderId, detailData.getFlowState()));
        detailData.setOrderFlowStatus(detailData.getFlowState());
        detailData.setIsEnableApproval(BizCommonCheckUtils.isEnableApproval(detailData.getInstanceId()));
        return detailData;
    }

    /**
     * 获取签名数据
     *
     * @param orderIds 订单id集合
     * @return 签名信息
     */
    @Override
    public Map<String, String> getSignatureMap(List<Long> orderIds) {
        Map<String, String> result = Maps.newHashMap();
        if (CollUtil.isEmpty(orderIds)) {
            return result;
        }
        List<FmsPaymentApplyBillBase> billBaseList = listByIds(orderIds);
        if (CollUtil.isEmpty(billBaseList)) {
            return result;
        }
        Map<Long, Integer> flowStateMap = Maps.newHashMap();
        for (FmsPaymentApplyBillBase billBase : billBaseList) {
            flowStateMap.put(billBase.getBillId(), billBase.getFlowState());
        }
        Set<Long> userIds = new HashSet<>();
        Map<String, Long> signatureUserMap = Maps.newHashMap();
        for (Long orderId : orderIds) {
            List<PcsAppRecordDetailResp> approveRecords = getApproveRecords(orderId, flowStateMap.get(orderId));
            for (int i = NumberConstants.ZERO; i < approveRecords.size(); i++) {
                Long userId = approveRecords.get(i).getAppUserId();
                if (Objects.isNull(userId)) {
                    continue;
                }
                userIds.add(userId);
                signatureUserMap.put(getSignature(i + NumberConstants.ONE), userId);
            }
        }
        if (CollUtil.isEmpty(userIds)) {
            return result;
        }
        Map<Long, String> userSignatureMap = sysUserService.batchGetElectronicSignatureByUserIds(Lists.newArrayList(userIds));
        signatureUserMap.forEach((signatureKey, userId) -> {
            String signaturePath = userSignatureMap.get(userId);
            if (StringUtils.isNotBlank(signaturePath)) {
                result.put(signatureKey, signaturePath);
            }
        });
        return result;
    }

    /**
     * 获取审批信息
     *
     * @param orderId   订单id
     * @param flowState 审批状态
     * @return 审批信息
     */
    private List<FmsPaymentApplyBillApproveVo> getApproveList(Long orderId, Integer flowState) {
        List<PcsAppRecordDetailResp> approveRecords = getApproveRecords(orderId, flowState);
        List<FmsPaymentApplyBillApproveVo> approveList = Lists.newArrayList();
        if (CollUtil.isEmpty(approveRecords)) {
            return approveList;
        }
        FmsPaymentApplyBillApproveVo row = new FmsPaymentApplyBillApproveVo();
        for (int i = NumberConstants.ZERO; i < approveRecords.size(); i++) {
            if (i > NumberConstants.ZERO && i % NumberConstants.THREE == NumberConstants.ZERO) {
                approveList.add(row);
                row = new FmsPaymentApplyBillApproveVo();
            }
            PcsAppRecordDetailResp record = approveRecords.get(i);
            String displayName = StringUtils.defaultIfBlank(record.getDisplayName(),
                    Convert.numberToChinese(i + NumberConstants.ONE, false).concat("级审批"));
            setApproveRowValue(row, i % NumberConstants.THREE, getSignature(i + NumberConstants.ONE), displayName);
        }
        approveList.add(row);
        return approveList;
    }

    private List<PcsAppRecordDetailResp> getApproveRecords(Long orderId, Integer flowState) {
        if (Objects.isNull(orderId)) {
            return Lists.newArrayList();
        }
        if (!Objects.equals(PcsFlowStateEnum.AGREED.getCode(), flowState)
                && !Objects.equals(PcsFlowStateEnum.PENDING.getCode(), flowState)) {
            return Lists.newArrayList();
        }
        List<PcsAppRecordDetailResp> records = hiExecutionService.getAppDataRecordDetails(orderId);
        if (CollUtil.isEmpty(records)) {
            return Lists.newArrayList();
        }
        List<PcsAppRecordDetailResp> latestExecutionRecords = filterLatestExecutionRecords(records);
        return latestExecutionRecords.stream()
                .filter(record -> !Objects.equals(record.getAppUserId(), CommonConstants.SYSTEM_BY))
                .filter(record -> Objects.nonNull(record.getAppTime()))
                .filter(this::isApprovePassedRecord)
                .sorted(Comparator.comparing(this::getApproveSortTime, Comparator.nullsLast(Date::compareTo))
                        .thenComparing(PcsAppRecordDetailResp::getAppTime, Comparator.nullsLast(Date::compareTo)))
                .collect(Collectors.toList());
    }

    private List<PcsAppRecordDetailResp> filterLatestExecutionRecords(List<PcsAppRecordDetailResp> records) {
        Long latestExecutionId = records.stream()
                .filter(record -> Objects.nonNull(record.getExecutionId()))
                .max(Comparator.comparing(this::getApproveSortTime, Comparator.nullsFirst(Date::compareTo)))
                .map(PcsAppRecordDetailResp::getExecutionId)
                .orElse(null);
        if (Objects.isNull(latestExecutionId)) {
            return records;
        }
        return records.stream()
                .filter(record -> Objects.equals(record.getExecutionId(), latestExecutionId))
                .collect(Collectors.toList());
    }

    private boolean isApprovePassedRecord(PcsAppRecordDetailResp record) {
        if (Objects.nonNull(record.getApproveResultCode())) {
            return Objects.equals(record.getApproveResultCode(), PcsApproveResultEnum.AGREED.getCode());
        }
        return !StringUtils.containsAny(record.getAppResult(),
                PcsApproveResultEnum.FORWARD.getDesc(),
                PcsApproveResultEnum.PENDING.getDesc(),
                PcsApproveResultEnum.REJECTED.getDesc(),
                PcsApproveResultEnum.START.getDesc());
    }

    private Date getApproveSortTime(PcsAppRecordDetailResp record) {
        return Objects.nonNull(record.getCreateTime()) ? record.getCreateTime() : record.getAppTime();
    }

    /**
     * 设置打印签名信息
     *
     * @param signatureIndex 签名序号
     * @return 签名占位符
     */
    private String getSignature(Integer signatureIndex) {
        return PrintSignatureConstants.CUSTOM_SIGNATURE
                .concat(String.valueOf(signatureIndex))
                .concat(StrPool.UNDERLINE);
    }

    private void setApproveRowValue(FmsPaymentApplyBillApproveVo row,
                                    int columnIndex,
                                    String signature,
                                    String displayName) {
        if (columnIndex == NumberConstants.ZERO) {
            row.setSignature1(signature);
            row.setDisplayName1(displayName);
            return;
        }
        if (columnIndex == NumberConstants.ONE) {
            row.setSignature2(signature);
            row.setDisplayName2(displayName);
            return;
        }
        row.setSignature3(signature);
        row.setDisplayName3(displayName);
    }

    @Override
    public BizExcelPrintCodeAccountVo loadOrderCodeAndAccountId(Long orderId) {
        FmsPaymentApplyBillBase orderBase = baseMapper.selectById(orderId);
        if (Objects.isNull(orderBase)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_BASE_ORDER_NOT_EXIST);
        }
        BizExcelPrintCodeAccountVo vo = new BizExcelPrintCodeAccountVo();
        vo.setOrderCode(orderBase.getBillCode());
        vo.setCollectionAccountId(null);
        return vo;
    }


    /**
     * 获取动态填充内容信息
     *
     * @param orderIdList 订单id集合
     * @return 动态填充的内容以及信息
     */
    @Override
    public Map<Long, BizAttachmentVo> getFillAttachmentInformation(List<Long> orderIdList) {
        List<FmsPaymentApplyBillBase> billBaseList = listByIds(orderIdList);
        HashMap<Long, BizAttachmentVo> result = Maps.newHashMap();
        if (CollUtil.isEmpty(billBaseList)) {
            return result;
        }

        Map<Long, FmsPaymentApplyBillBase> billMap = billBaseList.stream()
                .collect(Collectors.toMap(FmsPaymentApplyBillBase::getBillId, Function.identity(), (a, b) -> a));

        // 获取订单id
//        List<Long> billIds = billBaseList.stream()
//                .filter(bill -> Objects.equals(bill.getSourceBillType(), BizSourceBillTypeEnum.PURCHASE_ORDER.getValue()))
//                .map(FmsPaymentApplyBillBase::getBillId).toList();
//        if (CollUtil.isEmpty(billIds)) {
//            return result;
//        }
        // 获取关联订单id
        List<FmsApplyBillRelationOrder> allRelationBillList = relationBillService.getBaseMapper().getFmsApplyRelationBills(null, orderIdList);
        List<FmsApplyBillRelationOrder> relationBillList = allRelationBillList.stream()
                .filter(relation -> Objects.nonNull(relation.getRelationBillType())
                        && Objects.equals(relation.getRelationBillType(), BizSourceBillTypeEnum.PURCHASE_ORDER.getValue()))
                .toList();
        // 根据订单id分组
        Map<Long, List<FmsApplyBillRelationOrder>> orderMap = relationBillList
                .stream().collect(Collectors.groupingBy(FmsApplyBillRelationOrder::getBillId));

        for (Map.Entry<Long, List<FmsApplyBillRelationOrder>> entry : orderMap.entrySet()) {
            if (entry.getValue().size() < NumberConstants.FIVE) {
                continue;
            }
            // 获取关联订单id
            List<Long> orderIds = entry.getValue().stream().map(FmsApplyBillRelationOrder::getRelationId).toList();
            Map<Long, String> relationMap = entry.getValue().stream()
                    .collect(Collectors.toMap(FmsApplyBillRelationOrder::getRelationId, FmsApplyBillRelationOrder::getRelationCode));

            FmsPaymentApplyBillDetailVo printData = new FmsPaymentApplyBillDetailVo();
            FmsPaymentApplyBillBase billBase = billMap.get(entry.getKey());
            BeanUtil.copyProperties(billBase, printData);

            // 获取采购订单详细信息
            List<BizPurchaseOrderProduct> purchaseOrderProductList = bizPurchaseOrderProductService.findProductByOrderIds(orderIds);
            Map<Long, List<BizPurchaseOrderProduct>> purchaseProductMap = purchaseOrderProductList.stream()
                    .collect(Collectors.groupingBy(BizPurchaseOrderProduct::getPurchaseId));

            // 循环获取订单产品信息
            List<FmsApplyBillRelationProductVo> productVoList = new ArrayList<>();
            for (Map.Entry<Long, String> purchaseOrderEntry : relationMap.entrySet()) {
                List<BizPurchaseOrderProduct> purchaseOrderProducts = purchaseProductMap.get(purchaseOrderEntry.getKey());
                for (BizPurchaseOrderProduct purchaseOrderProduct : purchaseOrderProducts) {
                    FmsApplyBillRelationProductVo productVo = BeanUtil.copyProperties(purchaseOrderProduct, FmsApplyBillRelationProductVo.class);
                    productVo.setRelationCode(relationMap.get(purchaseOrderEntry.getKey()));
                    productVo.setCurrencyName(billBase.getCurrencyName());
                    productVoList.add(productVo);
                }
            }
            printData.setRelationProductList(productVoList);
            BizAttachmentVo attachmentVo = new BizAttachmentVo();
            attachmentVo.setFileName(PrintConstants.PAYMENT_APPLY_TEMPLATE);
            attachmentVo.setObject(printData);
            result.put(entry.getKey(), attachmentVo);
        }
        return result;
    }

    public List<FmsPaymentApplyBillBaseVo> getPaymentApplySettlementIds(List<Long> settlementIds) {
        return baseMapper.getPaymentApplySettlementIds(settlementIds);
    }


    /**
     * @param id       新增单据id 为0，修改时id为本单id
     * @param relateId
     * @return
     */
    public BaseResult<String> relateApplyAmount(Long id, Long relateId) {
        // 查询当前单据的所有关联申请单
        List<FmsApplyBillRelationOrder> billRelationOrders = relationBillService.getBaseMapper()
                .getFmsApplyRelationBills(null, Lists.newArrayList(id));
        // 提取关联单据ID，作为查询条件
        List<Long> orderIds = billRelationOrders.stream()
                .map(FmsApplyBillRelationOrder::getRelationId)
                .filter(Objects::nonNull)
                .toList();

        // 根据关联ID列表查询申请单详情
        List<FmsApplyBillRelationOrder> list = getPaymentApplyBillByRelation(orderIds);

        // 根据关联ID列表查询相关采购订单基础信息   过滤不是自己的其他单据2025-0702  filter(i -> !id.equals(i.getBillId()))
        BigDecimal applyAmount = list.stream()
                .filter(i -> relateId.equals(i.getRelationId()))
                .filter(i -> !id.equals(i.getBillId()) && Boolean.TRUE.equals(i.getIsPurExpense()))
                .map(FmsApplyBillRelationOrder::getApplyAmount).filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return BaseResult.ofSuccess(applyAmount.toPlainString());
    }

    public BaseResult<Long> tempCheckApplyAmount(Long id, Long purchaseId, BigDecimal applyAmount) {
        // 查询对应采购订单信息
        BizPurchaseOrderBase purchaseOrderBase = purchaseOrderService.getById(purchaseId);
        if (Objects.isNull(purchaseOrderBase)) {
            return BaseResult.ofSuccess();
        }

        BigDecimal totalApplyAmount = BigDecimal.ZERO;
        // 获取采购订单对应的付款申请单
        List<FmsApplyBillRelationOrder> orderRelations = getPaymentApplyBillByRelation(Collections.singletonList(purchaseId));
        List<Long> relationIds = orderRelations.stream().filter(i -> !id.equals(i.getBillId()))
                .map(FmsApplyBillRelationOrder::getId).toList();
        if (CollUtil.isNotEmpty(relationIds)) {
            List<FmsApplyBillRelationExpense> relationExpenses = paymentApplyRelationExpenseService.list(new LambdaQueryWrapper<FmsApplyBillRelationExpense>()
                    .in(FmsApplyBillRelationExpense::getRelationBillId, relationIds));
            Map<Long, List<FmsApplyBillRelationExpense>> relationExpenseMap = relationExpenses.stream()
                    .collect(Collectors.groupingBy(FmsApplyBillRelationExpense::getRelationBillId));
            for (FmsApplyBillRelationOrder i : orderRelations) {
                if (id.equals(i.getBillId())) {
                    continue;
                }
                if (relationExpenseMap.containsKey(i.getId())) {
                    List<FmsApplyBillRelationExpense> expenses = relationExpenseMap.get(i.getId());
                    for (FmsApplyBillRelationExpense expens : expenses) {
                        if (Objects.nonNull(expens.getExpenseTypeId()) && "采购费".equals(expens.getExpenseTypeName())) {
                            totalApplyAmount = totalApplyAmount.add(expens.getAmount());
                        }
                    }
                } else {
                    totalApplyAmount = totalApplyAmount.add(i.getApplyAmount());
                }
            }
        }
        BigDecimal finalAmount = totalApplyAmount.add(applyAmount);
        if (finalAmount.compareTo(purchaseOrderBase.getTotalOrderAmount()) > NumberConstants.INTEGER_ZERO) {
            return BaseResult.ofFail(FmsErrorCode.APPLICATION_AMOUNT_IS_EQUAL_TO_OR_GREATER_THAN_THE_ORDER_AMOUNT);
        }
        return BaseResult.ofSuccess();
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
        List<FmsPaymentApplyBillBase> manages = this.list(new LambdaQueryWrapper<FmsPaymentApplyBillBase>()
                .in(FmsPaymentApplyBillBase::getBillId, ids));
        for (FmsPaymentApplyBillBase info : manages) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(info.getBillCode());
            model.setObjId(info.getBillId());
            codes.add(model);
        }
        return codes;
    }

    public void clearSubmitDate(Long formId) {
        baseMapper.clearSubmitDate(formId);
    }

    public List<BizRefundApplyInfosForSaleProfitDTO> selectPaymentApplyInfosBySaleId(List<Long> saleIds) {
        // 查询销售单对应付款申请单的源单类型是售后服务单的付款金额
        List<BizRefundApplyInfosForSaleProfitDTO> afterSaleSourceBySaleId = baseMapper.selectAfterSaleSourceBySaleId(saleIds);
        // 查询销售单对应付款申请单的源单类型是销售退货单的付款金额
        List<BizRefundApplyInfosForSaleProfitDTO> saleReturnSourceBySaleId = baseMapper.selectSaleReturnSourceBySaleId(saleIds);

        if (CollUtil.isNotEmpty(saleReturnSourceBySaleId)) {
            afterSaleSourceBySaleId.addAll(saleReturnSourceBySaleId);
        }
        return afterSaleSourceBySaleId;
    }


    public List<BizRefundApplyInfosForSaleProfitDTO> selectSaleSourceBySaleId(List<Long> saleIds) {
        List<BizRefundApplyInfosForSaleProfitDTO> saleSourceBySaleId = baseMapper.selectSaleSourceBySaleId(saleIds);
        return saleSourceBySaleId;
    }

    /**
     * 提交时检查是否有作废/关闭的关联订单
     *
     * @param billId      单据ID
     * @param applyBillVo 付款申请单入参（可选，用于传递申请金额）
     * @return {@link FmsBillCheckCancelVo }
     */
    public BaseResult<FmsBillCheckCancelVo> checkCancelRelationBill(Long billId, FmsPaymentApplyBillVo applyBillVo) {
        if (BizCommonCheckUtils.isNewOrder(billId)) {
            return BaseResult.ofSuccess();
        }
        FmsPaymentApplyBillBase applyBillBase = getOne(new LambdaQueryWrapper<FmsPaymentApplyBillBase>()
                .eq(FmsPaymentApplyBillBase::getBillId, billId));
        if (Objects.isNull(applyBillBase)) {
            throw new ServiceException(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }
        FmsBillCheckCancelVo fmsBillCheckCancelVo = getCancelledParentBills(Lists.newArrayList(billId), null);
        if (Objects.isNull(fmsBillCheckCancelVo)) {
            return BaseResult.ofSuccess();
        }
        // 申请金额优先取入参，入参缺失时回退单据自身申请总额，避免提交校验接口因缺少请求体报错
        BigDecimal applyTotal = (applyBillVo != null && applyBillVo.getTotalAmount() != null)
                ? applyBillVo.getTotalAmount() : applyBillBase.getTotalAmount();
        fmsBillCheckCancelVo.setTotalAmount(applyTotal.subtract(fmsBillCheckCancelVo.getTotalAmount()));
        return BaseResult.ofSuccess(fmsBillCheckCancelVo);
    }

    /**
     * 获取已作废/已关闭单据
     *
     * @param billIds 单据ID集合
     */
    public FmsBillCheckCancelVo getCancelledParentBills(List<Long> billIds, Date orderDate) {
        LambdaQueryWrapper<FmsApplyBillRelationOrder> relationWrapper = new LambdaQueryWrapper<FmsApplyBillRelationOrder>()
                .in(FmsApplyBillRelationOrder::getBillId, billIds)
                .ne(FmsApplyBillRelationOrder::getIsCancel, BizOrderIsCancelEnum.NORMAL.getValue());
        if (Objects.nonNull(orderDate)) {
            relationWrapper.gt(FmsApplyBillRelationOrder::getCancelTime, orderDate);
        }
        // 付款申请单关联订单
        List<FmsApplyBillRelationOrder> fmsPaymentRelationBills = relationBillService.list(relationWrapper);
        if (CollUtil.isEmpty(fmsPaymentRelationBills)) {
            return null;
        }
        // 对关联订单进行分组（作废、关闭），并计算总金额
        FmsBillCheckCancelVo checkCancelVo = new FmsBillCheckCancelVo();
        List<FmsPaymentBillCancelAmountVo> cancelBills = new ArrayList<>();
        List<FmsPaymentBillCancelAmountVo> closeBills = new ArrayList<>();
        List<FmsApplyBillRelationOrder> deductions = new ArrayList<>();
        BigDecimal totalDeductionAmount = BigDecimal.ZERO;
        for (FmsApplyBillRelationOrder applyBillRelationOrder : fmsPaymentRelationBills) {
            if (applyBillRelationOrder.getIsCancel().equals(BizOrderIsCancelEnum.CANCEL.getValue())) {
                cancelBills.add(createCancelAmountVo(applyBillRelationOrder));
            } else if (applyBillRelationOrder.getIsCancel().equals(BizOrderIsCancelEnum.CLOSE.getValue())) {
                closeBills.add(createCancelAmountVo(applyBillRelationOrder));
            }
            deductions.add(applyBillRelationOrder);
            totalDeductionAmount = totalDeductionAmount.add(applyBillRelationOrder.getApplyAmount());
        }
        if (totalDeductionAmount.compareTo(BigDecimal.ZERO) == 0 && CollUtil.isEmpty(cancelBills) && CollUtil.isEmpty(closeBills)) {
            return null;
        }
        checkCancelVo.setTotalAmount(totalDeductionAmount);
        checkCancelVo.setCancelRelationBills(cancelBills);
        checkCancelVo.setCloseRelationBills(closeBills);
        checkCancelVo.setDeductionPayApplyRelationInfos(deductions);
        return checkCancelVo;
    }


    private FmsPaymentBillCancelAmountVo createCancelAmountVo(FmsApplyBillRelationOrder applyBillRelationOrder) {
        FmsPaymentBillCancelAmountVo cancelAmountVo = new FmsPaymentBillCancelAmountVo();
        cancelAmountVo.setOrderId(applyBillRelationOrder.getRelationId());
        cancelAmountVo.setOrderCode(applyBillRelationOrder.getRelationCode());
        cancelAmountVo.setOrderType(applyBillRelationOrder.getRelationBillType());
        cancelAmountVo.setDeductionAmount(applyBillRelationOrder.getApplyAmount());
        return cancelAmountVo;
    }

    public List<BizOrderCreatorVO> getOrderCreator(Set<Long> parentOrderIds) {
        if (CollUtil.isEmpty(parentOrderIds)) {
            return CollUtil.newArrayList();
        }
        // 获取关联订单对应的付款申请单
        List<FmsPaymentApplyBillBase> paymentApplyBillBases = getPaymentApplyBillByRelationIds(Lists.newArrayList(parentOrderIds),
                Lists.newArrayList(BizOrderStatusEnum.UN_COMPLETED.getValue(), BizOrderStatusEnum.EXECUTE.getValue(), BizOrderStatusEnum.COMPLETED.getValue()));
        return paymentApplyBillBases.stream().filter(e -> !CommonConstants.SYSTEM_BY.equals(e.getCreateBy()))
                .map(e -> {
                    BizOrderCreatorVO bizOrderCreatorVo = new BizOrderCreatorVO();
                    bizOrderCreatorVo.setOrderId(e.getBillId());
                    bizOrderCreatorVo.setOrderType(BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue());
                    bizOrderCreatorVo.setOrderCode(e.getBillCode());
                    bizOrderCreatorVo.setCreateBy(e.getCreateBy());
                    bizOrderCreatorVo.setCreateName(e.getCreateName());
                    return bizOrderCreatorVo;
                }).collect(Collectors.toList());
    }

    public Set<Long> getBillIdsByRelation(Set<Long> parentOrderIds) {
        List<FmsApplyBillRelationOrder> billRelationOrders = getPaymentApplyBillByRelation(Lists.newArrayList(parentOrderIds));
        if (CollUtil.isEmpty(billRelationOrders)) {
            return CollUtil.newHashSet();
        }
        // 获取关联订单对应的付款申请单
        return billRelationOrders.stream().map(FmsApplyBillRelationOrder::getBillId).collect(Collectors.toSet());
    }

    /**
     * 获取关联订单
     *
     * @param parentOrderIds 关联订单id集合
     * @return {@link List }<{@link FmsApplyBillRelationOrder }>
     */
    public List<FmsApplyBillRelationOrder> getPaymentApplyBillByRelation(List<Long> parentOrderIds) {
        return relationBillService.getBaseMapper().getFmsApplyRelationBills(parentOrderIds, null);
    }

    public List<FmsPaymentApplyBillBase> getPaymentApplyBillByRelationIds(List<Long> parentOrderIds, List<Integer> billStatusList) {
        return baseMapper.getPaymentApplyBillByRelationIds(parentOrderIds, billStatusList);
    }

    /**
     * 获取流程提交参数
     *
     * @param applyBillBase 付款申请单基础信息
     * @return pcs提交参数
     */
    private PcsSubmitParam getPcsSubmitParam(FmsPaymentApplyBillBase applyBillBase) {
        PcsSubmitParam p = new PcsSubmitParam();
        p.setModelId(applyBillBase.getInstanceId());
        p.setFormId(applyBillBase.getBillId());
        p.setFormCode(applyBillBase.getBillCode());
        p.setPreparedBy(applyBillBase.getCreateBy());
        p.setPreparedName(applyBillBase.getCreateName());
        p.setBillDate(applyBillBase.getBillDate());
        p.setBillType(BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue());
        p.setBizFormData(applyBillBase);
        return p;
    }

    public List<BizPurchasePaymentListVo> getApplyAndPaymentByPurchaseId(List<Long> purchaseIds) {
        return baseMapper.getApplyAndPaymentByPurchaseId(purchaseIds);
    }

    public List<FmsPaymentApplyRelationVo> getPaymentApplyAndRelationByRelationIds(List<Long> parentOrderIds, List<Integer> billStatusList) {
        return baseMapper.getPaymentApplyAndRelationByRelationIds(parentOrderIds, billStatusList);
    }

    /**
     * 撤回时 拆单
     *
     * @param normalRelationOrders 需要拆单的关联订单
     */
    @Transactional(rollbackFor = Exception.class)
    public void splitOrder(List<FmsApplyBillRelationOrder> normalRelationOrders) {
        // 需要拆单的付款申请单id
        Set<Long> splitApplyBills = normalRelationOrders.stream().map(FmsApplyBillRelationOrder::getBillId).collect(toSet());
        // 分组
        Map<Long, List<FmsApplyBillRelationOrder>> normalRelationOrderMap = normalRelationOrders.stream()
                .collect(Collectors.groupingBy(FmsApplyBillRelationOrder::getBillId));
        List<FmsPaymentApplyBillBase> splitApplyBillBases = listByIds(splitApplyBills);
        List<FmsPaymentApplyBillBase> batchInsertBase = new ArrayList<>();
        List<FmsApplyBillRelationOrder> batchUpdateRelation = new ArrayList<>();
        // 查询所有的备注信息
        List<WmsOrderRemark> allWmsOrderRemarks = wmsOrderRemarkService.list(new LambdaQueryWrapper<WmsOrderRemark>()
                .in(WmsOrderRemark::getOrderId, splitApplyBills));
        Map<Long, List<WmsOrderRemark>> wmsOrderRemarkMap = allWmsOrderRemarks.stream().collect(Collectors.groupingBy(WmsOrderRemark::getOrderId));
        for (FmsPaymentApplyBillBase splitApplyBillBase : splitApplyBillBases) {
            Long splitBillId = splitApplyBillBase.getBillId();
            // 复制付款申请单
            FmsPaymentApplyBillBase newApplyBillBase = new FmsPaymentApplyBillBase();
            BeanUtil.copyProperties(splitApplyBillBase, newApplyBillBase);
            long newBillId = IdWorker.getId();
            newApplyBillBase.setBillId(newBillId);
            // 生成编码并校验
            GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.PAYMENT_APPLY_BILL, BizSourceBillTypeEnum.PAYMENT_APPLY_BILL,
                    newApplyBillBase.getBillId(), "", newApplyBillBase.getOrgId(), newApplyBillBase.getTenantId());
            String billCode = sysCodeRuleBillService.getCodeAndValidRepeat(paramVo);
            newApplyBillBase.setBillCode(billCode);
            // 关联订单
            List<FmsApplyBillRelationOrder> relationOrders = normalRelationOrderMap.get(splitApplyBillBase.getBillId());
            // 申请金额
            BigDecimal applyBillAmount = BigDecimal.ZERO;
            for (FmsApplyBillRelationOrder relationOrder : relationOrders) {
                relationOrder.setBillId(newBillId);
                applyBillAmount = applyBillAmount.add(relationOrder.getApplyAmount());
            }
            batchUpdateRelation.addAll(relationOrders);
            // 设置本位币
            newApplyBillBase.setTotalAmount(settingAmountFormat(applyBillAmount));
            BigDecimal newBaseCurrency = CurrencyRateConvertUtil.convert(newApplyBillBase.getCurrencyName(), newApplyBillBase.getTotalAmount());
            newApplyBillBase.setBaseCurrencyAmount(newBaseCurrency);
            batchInsertBase.add(newApplyBillBase);
            // 修改原单的申请金额
            splitApplyBillBase.setTotalAmount(settingAmountFormat(splitApplyBillBase.getTotalAmount().subtract(applyBillAmount)));
            BigDecimal baseCurrency = CurrencyRateConvertUtil.convert(newApplyBillBase.getCurrencyName(), newApplyBillBase.getTotalAmount());
            splitApplyBillBase.setBaseCurrencyAmount(baseCurrency);
            // 关联订单跟踪
            Set<Long> relationIds = relationOrders.stream().map(FmsApplyBillRelationOrder::getRelationId).collect(toSet());
            orderTraceService.update(new LambdaUpdateWrapper<WmsOrderTrace>()
                    .set(WmsOrderTrace::getOrderId, newBillId)
                    .set(WmsOrderTrace::getOrderCode, billCode)
                    .in(WmsOrderTrace::getOrderId, splitBillId)
                    .in(WmsOrderTrace::getPreOrderId, relationIds));
            // 备注传递信息保存
            if (wmsOrderRemarkMap.containsKey(splitBillId)) {
                List<WmsOrderRemark> oldOrderRemarks = wmsOrderRemarkMap.get(splitBillId);
                wmsOrderRemarkService.orderSaveAddRemark(newBillId,
                        newApplyBillBase.getBillCode(), oldOrderRemarks);
            }
            // 附件处理
            List<BizFileResp> oldBizFiles = fileRelatedSearchService.getFullFileByObjIdAndObjType(splitBillId, FileObjTypeEnum.PAYMENT_APPLY_BILL_FILE.getObjType());
            if (CollUtil.isNotEmpty(oldBizFiles)) {
                BizFileReq bizFileReq = new BizFileReq();
                bizFileReq.setObjId(newBillId);
                bizFileReq.setObjType(FileObjTypeEnum.PAYMENT_APPLY_BILL_FILE.getObjType());
                bizFileReq.copyFileRelated(oldBizFiles, FileObjTypeEnum.PAYMENT_APPLY_BILL_FILE.getObjType(), newBillId, oldBizFiles.get(0).getCreateBy());
                sysFileService.updateFileRelated(bizFileReq);
            }
        }
        // 批量保存
        baseMapper.batchSave(batchInsertBase);
        // 批量保存关联订单
        relationBillService.updateBatchById(batchUpdateRelation);
        // 批量修改金额
        updateBatchById(splitApplyBillBases);
    }

    /**
     * 漏斗申请人
     */
    public BaseResult<List<String>> funnelApplicant() {
        return BaseResult.ofSuccess(baseMapper.funnelApplicant(SecurityUtil.getUser().getOrgId(), new PermissionParamVo()));
    }

    /**
     * 通过采购订单id获取付款金额
     *
     * @param purchaseIds 采购id
     * @return {@link Integer }
     */
    public List<FmsApplyBillRelationOrder> getPaymentAmountByPurchaseId(List<Long> purchaseIds) {
        return baseMapper.getPaymentAmountByPurchaseId(purchaseIds);
    }

    /**
     * 付款申请单撤回校验
     *
     * @param sourceOrderId   付款申请单ID
     * @param sourceOrderType 付款申请单类型
     * @return 是否成功
     */
    @Override
    public BaseResult<Object> doCheckRevoke(Long sourceOrderId, Integer sourceOrderType) {
        log.info("FmsPaymentApplyBillBase doCheckRevoke sourceOrderId = {} sourceOrderType = {}", sourceOrderId, sourceOrderType);
        FmsPaymentApplyBillBase paymentApplyBillBase = getById(sourceOrderId);

        // 基础条件验证
        BaseResult<Object> baseResult = baseCheck(paymentApplyBillBase);
        if (Objects.nonNull(baseResult)) {
            return baseResult;
        }

        // 校验下游单据付款单是否已完成或待审核
        fmsPaymentBillBaseService.doCheckRevokeByPayApplyId(sourceOrderId);

        // 关联进项发票 部分收票or全部收票，禁止撤回，提示："该单据已存在收票记录，请先解除绑定后，再撤回"；
        fmsInputInvoiceChangeService.doCheckRevokeBySourceOrderIdAndType(Collections.singletonList(sourceOrderId), BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue(), Boolean.TRUE);

        return BaseResult.ofSuccess();
    }

    private BaseResult<Object> baseCheck(FmsPaymentApplyBillBase paymentApplyBillBase) {
        if (paymentApplyBillBase == null) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        Integer billStatus = paymentApplyBillBase.getBillStatus();
        // 非已完成的费用报销单不能发起撤回
        if (!BizOrderStatusEnum.COMPLETED.getValue().equals(billStatus)) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_NOT_ALLOW_REVOKE);
        }
        // 冻结中的供货计划单不能发起撤回
        if (paymentApplyBillBase.getOrderFreezeStatus()) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_NOT_ALLOW_REVOKE);
        }

        if (BizOrderStatusEnum.UN_COMPLETED.getValue().equals(billStatus)) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_NOT_SUBMIT_FORBID_REVOKE);
        }
        return null;
    }

    /**
     * 付款申请单撤回
     *
     * @param sourceOrderId 付款申请单ID
     * @return 是否成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.PAYMENT_APPLY_BILL, operateType = BizOrderOperateTypeEnum.REVOKE, ids = "#sourceOrderId")
    public BaseResult<Object> doRevoke(Long sourceOrderId, Integer sourceOrderType) {
        FmsPaymentApplyBillBase paymentApplyBillBase = getById(sourceOrderId);
        if (Objects.isNull(paymentApplyBillBase)) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }

        SecurityUserInfo user = SecurityUtil.getUser();
        // 撤回 物理删除下游生成单据
        fmsPaymentBillBaseService.physicalDeleteByUpstreamOrderId(sourceOrderId, user.getOrgId());

        // 撤回 撤回单据状态回归为未完成
        processOperation.disable(sourceOrderId);
        // 付款申请单关联订单
        List<FmsApplyBillRelationOrder> fmsPaymentRelationBills = relationBillService.list(new LambdaQueryWrapper<FmsApplyBillRelationOrder>()
                .in(FmsApplyBillRelationOrder::getBillId, sourceOrderId));
        BigDecimal totalApplyAmount = fmsPaymentRelationBills.stream().map(FmsApplyBillRelationOrder::getApplyAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        totalApplyAmount = settingAmountFormat(totalApplyAmount);
        BigDecimal baseCurrencyAmount = CurrencyRateConvertUtil.convert(paymentApplyBillBase.getCurrencyName(), totalApplyAmount);
        update(new LambdaUpdateWrapper<FmsPaymentApplyBillBase>()
                .set(FmsPaymentApplyBillBase::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .set(FmsPaymentApplyBillBase::getFlowState, PcsFlowStateEnum.NONE_COMMIT.getCode())
                .set(FmsPaymentApplyBillBase::getPaymentStatus, FmsPaymentStatusEnum.UNPAID.getVal())
                .set(FmsPaymentApplyBillBase::getTotalAmount, totalApplyAmount)
                .set(FmsPaymentApplyBillBase::getBaseCurrencyAmount, baseCurrencyAmount)
                .eq(FmsPaymentApplyBillBase::getBillId, sourceOrderId));

        // 删除关联的进项发票
        fmsInputInvoiceChangeService.revokeOrder(Collections.singleton(sourceOrderId), sourceOrderType);

        return BaseResult.ofSuccess();
    }

    /**
     * 付款单红冲处理逻辑
     *
     * @param sourceBillId 付款申请单ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void paymentBillWriteOffProcessLogic(Long sourceBillId) {
        FmsPaymentApplyBillBase paymentApplyBillBase = getById(sourceBillId);
        // 校验：如果没查到，直接返回，如果查到了，但是被冻结，则不能红冲
        if (Objects.isNull(paymentApplyBillBase)) {
            return;
        }

        if (BizOrderStatusEnum.CANCELLED.getValue().equals(paymentApplyBillBase.getBillStatus())) {
            return;
        }

        if (Boolean.TRUE.equals(paymentApplyBillBase.getOrderFreezeStatus())) {
            throw new ServiceException(FmsErrorCode.E70871, paymentApplyBillBase.getBillCode());
        }

        // 将付款申请单状态更新为未完成
        update(new LambdaUpdateWrapper<FmsPaymentApplyBillBase>()
                .set(FmsPaymentApplyBillBase::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .set(FmsPaymentApplyBillBase::getFlowState, PcsFlowStateEnum.NONE_COMMIT.getCode())
                .set(FmsPaymentApplyBillBase::getPaymentStatus, FmsPaymentStatusEnum.UNPAID.getVal())
                .eq(FmsPaymentApplyBillBase::getBillId, sourceBillId));

        processOperation.disable(sourceBillId);

        List<FmsApplyBillRelationOrder> relationOrders = relationBillService.list(new LambdaQueryWrapper<FmsApplyBillRelationOrder>()
                .eq(FmsApplyBillRelationOrder::getBillId, sourceBillId)
                .eq(FmsApplyBillRelationOrder::getDeleteFlag, 0));
        if (CollUtil.isEmpty(relationOrders)) {
            log.warn(">>> 付款单红冲上游单据付款申请单未找到关联订单信息，请排查，但不影响正常功能：付款申请单ID：{}", sourceBillId);
            return;
        }

        List<Long> purchaseOrderIds = new ArrayList<>();
        List<Long> afterSaleOrderIds = new ArrayList<>();
        if (BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(paymentApplyBillBase.getSourceBillType())) {
            // 采购订单生成的付款申请单，需要处理
            List<Long> relationIds = relationOrders.stream().map(FmsApplyBillRelationOrder::getRelationId).filter(Objects::nonNull).toList();
            purchaseOrderIds.addAll(relationIds);
        } else if (BizSourceBillTypeEnum.NONE.getValue().equals(paymentApplyBillBase.getSourceBillType())) {
            Integer relationBillType = relationOrders.get(0).getRelationBillType();
            // 新增的付款申请单，源单类型为采购订单或售后服务单，需要处理
            if (BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(relationBillType)) {
                // 查询对应的费用信息，如果是采购费则处理，并且采购费只能有一条费用信息
                List<FmsApplyBillRelationExpense> relationExpenses =
                        paymentApplyRelationExpenseService.list(new LambdaQueryWrapper<FmsApplyBillRelationExpense>()
                                .eq(FmsApplyBillRelationExpense::getApplyBillId, sourceBillId)
                                .eq(FmsApplyBillRelationExpense::getDeleteFlag, 0)
                                .eq(FmsApplyBillRelationExpense::getExpenseTypeName, "采购费"));
                if (CollUtil.isNotEmpty(relationExpenses)) {
                    if (relationExpenses.size() > 1) {
                        throw new ServiceException(FmsErrorCode.E70873, paymentApplyBillBase.getBillCode());
                    }
                    purchaseOrderIds.add(relationOrders.get(0).getRelationId());
                }
            }
            if (BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue().equals(relationBillType)) {
                // 新增的售后服务单，需要处理
                afterSaleOrderIds = relationOrders.stream().map(FmsApplyBillRelationOrder::getRelationId)
                        .filter(Objects::nonNull).toList();
            }
        }

        if (CollUtil.isNotEmpty(purchaseOrderIds)) {
            purchaseOrderService.paymentBillWriteOffProcessLogic(purchaseOrderIds);
        }

        if (CollUtil.isNotEmpty(afterSaleOrderIds)) {
            afterSalesOrderService.paymentBillWriteOffProcessLogic(afterSaleOrderIds);
        }

        // 发送消息
        MessagePushParam messagePushParam = new MessagePushParam();
        messagePushParam.setToIds(Collections.singleton(paymentApplyBillBase.getCreateBy()));
        messagePushParam.setOrgId(paymentApplyBillBase.getOrgId());
        messagePushParam.setTenantId(paymentApplyBillBase.getTenantId());
        // 消息模板
        MessageBodyParam bodyParam = new MessageBodyParam(new Object[]{
                CommonI18nParamUtil.getCurlyBracesParam(BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue()), paymentApplyBillBase.getBillCode()});
        messagePushParam.setBodyParam(bodyParam);
        messagePushParam.setMessageJumpParamVos(messagePushParam.addMessageJump(paymentApplyBillBase.getBillId(),
                BizSourceBillTypeEnum.PAYMENT_APPLY_BILL,
                paymentApplyBillBase.getBillCode(),
                paymentApplyBillBase.getCreateBy()));
        MessagePushUtil.asyncPushMessage(MessageKeyEnum.PAYMENT_BILL_RED_RESERVES_PAYMENT_APPLY_BILL_MSG, messagePushParam);

    }

    /**
     * 根据采购订单ID查询对应的付款申请单信息
     *
     * @param purchaseIds 采购订单ID集合
     * @return 付款申请单信息
     */
    public List<FmsPaymentApplyBillBase> listByPurchaseIds(List<Long> purchaseIds) {
        return baseMapper.getPaymentApplyBillByRelationIds(purchaseIds, null);
    }

    /**
     * 处理历史付款申请单关联订单本位币金额数据
     *
     * @return 处理结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> handleHistoryRelationOrder() {
        // 查询所有的历史付款申请单
        List<FmsPaymentApplyBillBase> expenseApplies = baseMapper.selectAllApplyNoTenant();
        if (CollUtil.isEmpty(expenseApplies)) {
            return BaseResult.ofSuccess("暂无付款申请单");
        }
        // 查询所有的历史付款申请单明细
        List<FmsApplyBillRelationOrder> relationOrderList = relationBillService.selectRelationOrderNoTenant();
        if (CollUtil.isEmpty(relationOrderList)) {
            return BaseResult.ofSuccess("暂无付款申请单关联订单明细");
        }
        List<FmsApplyBillRelationOrder> orderList = new ArrayList<>();
        List<FmsPaymentApplyBillBase> applyBillList = new ArrayList<>();
        Map<Long, List<FmsApplyBillRelationOrder>> orderMap = relationOrderList.stream().collect(Collectors.groupingBy(FmsApplyBillRelationOrder::getBillId));
        for (FmsPaymentApplyBillBase applyBillBase : expenseApplies) {
            if (applyBillBase.getSubmitDate() == null) {
                applyBillBase.setSubmitDate(applyBillBase.getCreateTime());
            }
            BigDecimal baseBaseCurrencyAmount = applyBillBase.getBaseCurrencyAmount();
            if (Objects.isNull(baseBaseCurrencyAmount) || baseBaseCurrencyAmount.compareTo(BigDecimal.ZERO) == 0) {
                CurrencyRateConvertUtil.batchConvertCurrency(Lists.newArrayList(applyBillBase), FmsPaymentApplyBillBase::getCurrencyName,
                        FmsPaymentApplyBillBase::getTotalAmount, FmsPaymentApplyBillBase::getSubmitDate,
                        FmsPaymentApplyBillBase::getCurrencyNameDate, FmsPaymentApplyBillBase::setBaseCurrencyAmount);
                applyBillList.add(applyBillBase);
            }
        }

        if (CollUtil.isNotEmpty(applyBillList)) {
            baseMapper.updateBatchNoTenant(applyBillList);
        }

        for (FmsPaymentApplyBillBase applyBillBase : expenseApplies) {
            if (!orderMap.containsKey(applyBillBase.getBillId())) {
                continue;
            }
            BigDecimal baseBaseCurrencyAmount = applyBillBase.getBaseCurrencyAmount();
            if (baseBaseCurrencyAmount.compareTo(BigDecimal.ZERO) == 0) {
                continue;
            }
            List<FmsApplyBillRelationOrder> items = orderMap.get(applyBillBase.getBillId());
            BigDecimal rate = BigDecimal.ZERO;
            if (applyBillBase.getTotalAmount().compareTo(BigDecimal.ZERO) != 0) {
                // 计算汇率
                rate = baseBaseCurrencyAmount.divide(applyBillBase.getTotalAmount(), 7, RoundingMode.DOWN);
            }
            for (FmsApplyBillRelationOrder relationOrder : items) {
                BigDecimal applyAmount = relationOrder.getApplyAmount();
                if (Objects.isNull(applyAmount) || applyAmount.compareTo(BigDecimal.ZERO) == 0) {
                    relationOrder.setBaseCurrencyAmount(BigDecimal.ZERO);
                } else {
                    if (ObjectUtil.isNull(applyBillBase.getBaseCurrencyAmount())) {
                        // 本位币计算
                        if (rate.compareTo(BigDecimal.ZERO) == 0) {
                            BigDecimal baseCurrencyAmount = CurrencyRateConvertUtil.convert(applyBillBase.getCurrencyName(), applyAmount);
                            relationOrder.setBaseCurrencyAmount(baseCurrencyAmount.setScale(applyAmount.scale(), RoundingMode.HALF_UP));
                        } else {
                            relationOrder.setBaseCurrencyAmount(applyAmount.multiply(rate).setScale(applyAmount.scale(), RoundingMode.HALF_UP));
                        }
                    }
                }
                orderList.add(relationOrder);
            }
        }
        if (CollUtil.isNotEmpty(orderList)) {
            for (List<FmsApplyBillRelationOrder> relationOrders : CollUtil.split(orderList, NumberConstants.FIVE_HUNDRED)) {
                relationBillService.updateBatchNoTenant(relationOrders);
            }
        }
        return BaseResult.ofSuccess("处理历史付款申请单关联订单本位币金额数据成功");
    }

    /**
     * 查询付款申请详情
     *
     * @param applyId      申请ID
     * @param currencyName 币种名称
     * @param result       结果对象，用于存储查询到的付款申请详情
     */
    public void queryPaymentApplyDetail(Long applyId,
                                        String currencyName,
                                        FmsPaymentRedFlushPopDetailVO result) {
        // 根据申请ID查询付款申请单基础信息
        FmsPaymentApplyBillBase paymentApplyBillBase = baseMapper.selectById(applyId);
        // 如果查询结果为空，直接返回
        if (Objects.isNull(paymentApplyBillBase)) {
            return;
        }
        result.setPayableAmount(paymentApplyBillBase.getTotalAmount());
        // 设置申请单创建人名称
        result.setSourceOrderPreparedName(paymentApplyBillBase.getCreateName());
        // 根据申请ID和组织ID查询关联单据列表
        List<FmsApplyBillRelationOrder> relationBills = relationBillService.getBaseMapper()
                .listApplyRelationBillByBillId(applyId, SecurityUtil.getUser().getOrgId());
        // 如果关联单据列表为空，直接返回
        if (CollUtil.isEmpty(relationBills)) {
            return;
        }
        if (Objects.equals(relationBills.get(0).getRelationBillType(), BizSourceBillTypeEnum.NONE.getValue())) {
            result.setOrderInfo(new ArrayList<>());
            return;
        }
        // 将关联单据列表转换为支付订单项VO列表
        List<FmsPaymentRedFlushPopDetailVO.PaymentOrderItemVO> itemVOList = relationBills.stream().map(relationBill -> {
            // 创建支付订单项VO对象
            FmsPaymentRedFlushPopDetailVO.PaymentOrderItemVO paymentOrderItemVO = new FmsPaymentRedFlushPopDetailVO.PaymentOrderItemVO();
            // 设置关联单ID
            paymentOrderItemVO.setSourceOrderId(relationBill.getRelationId());
            // 设置关联单编号
            paymentOrderItemVO.setSourceOrderCode(relationBill.getRelationCode());
            // 设置关联单类型
            paymentOrderItemVO.setSourceOrderType(relationBill.getRelationBillType());
            // 设置关联单类型名称
            paymentOrderItemVO.setSourceOrderTypeName(BizSourceBillTypeEnum.getDescByValue(relationBill.getRelationBillType()));
            // 设置关联单经手人
            paymentOrderItemVO.setSourceOrderPreparedName(relationBill.getRelationBy());
            paymentOrderItemVO.setPayableAmount(relationBill.getApplyAmount());
            paymentOrderItemVO.setPayableCurrencyName(currencyName);
            paymentOrderItemVO.setActuallyAmount(relationBill.getActualPaymentStatus() == 1 || relationBill.getActualPaymentStatus() == 3
                    ? relationBill.getApplyAmount() : BigDecimal.ZERO);
            paymentOrderItemVO.setActuallyCurrencyName(currencyName);
            paymentOrderItemVO.setCanFlush(relationBill.getActualPaymentStatus() == 1);
            if (relationBill.getActualPaymentStatus() == 3) {
                paymentOrderItemVO.setRedFlushAmount(relationBill.getApplyAmount());
            }
            return paymentOrderItemVO;
        }).collect(Collectors.toList());
        result.setOrderInfo(itemVOList);
    }

    public Page<FmsInputRelOrderPageRespVo> selectPaymentApplyForInputInvoice(FmsInputRelOrderPageVo pageVo) {
        Page<FmsInputRelOrderPageRespVo> page = new Page<>(pageVo.getPageNum(), pageVo.getPageSize());
        return baseMapper.selectPaymentApplyForInputInvoice(page, pageVo);
    }

    public Page<SysUser> selectPaymentApplyCreatorForInputInvoice(Page<SysUser> page, FmsInputRelOrderPageVo pageVo) {
        return baseMapper.selectPaymentApplyCreatorForInputInvoice(page, pageVo);
    }
}
