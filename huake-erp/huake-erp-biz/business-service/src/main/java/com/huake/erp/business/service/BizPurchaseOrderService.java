package com.huake.erp.business.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.extra.servlet.ServletUtil;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.bp.dao.BpSupplierArchivesDetailsMapper;
import com.huake.erp.bp.entity.BpSupplierArchivesDetails;
import com.huake.erp.business.annotation.BizOrderStatusChange;
import com.huake.erp.business.dao.BizPurchaseOrderBaseMapper;
import com.huake.erp.business.entity.BizCost;
import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.entity.BizFactoryInvoiceOrder;
import com.huake.erp.business.entity.BizFactoryInvoiceProduct;
import com.huake.erp.business.entity.BizGiveawayOrderBase;
import com.huake.erp.business.entity.BizOrderTransPlan;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderFinance;
import com.huake.erp.business.entity.BizPurchaseOrderLogistics;
import com.huake.erp.business.entity.BizPurchaseOrderPayment;
import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import com.huake.erp.business.entity.BizPurchaseOrderTrade;
import com.huake.erp.business.enums.BizLabelTypeEnum;
import com.huake.erp.business.enums.BizOrderRequestStatusEnum;
import com.huake.erp.business.enums.BizOrderSourceEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizSchemeNameEnum;
import com.huake.erp.business.enums.PurchaseTypeEnum;
import com.huake.erp.business.service.imports.ErpService;
import com.huake.erp.business.service.pd.BizProductPackSnapshotService;
import com.huake.erp.business.service.pd.snapshot.BizProductSpuSnapshotService;
import com.huake.erp.business.service.print.ExcelFileCheckService;
import com.huake.erp.business.service.printutils.HtmlToPdfUtils;
import com.huake.erp.business.service.purchase.BizPurchaseOrderChangeService;
import com.huake.erp.business.service.wms.PurchaseInTransitDispatchService;
import com.huake.erp.business.util.CurrencyRateConvertUtil;
import com.huake.erp.business.util.JhStringUtil;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.business.vo.req.BizCostManageVo;
import com.huake.erp.business.vo.req.BizPurchaseOrderBaseVo;
import com.huake.erp.business.vo.req.BizPurchaseOrderCoordinatorReqVo;
import com.huake.erp.business.vo.req.BizPurchaseOrderFinanceVo;
import com.huake.erp.business.vo.req.BizPurchaseOrderReqVo;
import com.huake.erp.business.vo.req.BizPurchaseOrderVo;
import com.huake.erp.business.vo.req.BizPurchaseSupplierPaymentVo;
import com.huake.erp.business.vo.resp.BizExcelPrintCodeAccountVo;
import com.huake.erp.business.vo.resp.BizFactoryInvoiceOrderDetailVo;
import com.huake.erp.business.vo.resp.BizPurchaseGeneratePaymentRespVo;
import com.huake.erp.business.vo.resp.BizPurchaseInfosForSaleProfitDTO;
import com.huake.erp.business.vo.resp.BizPurchaseOrderBasePrintRespVo;
import com.huake.erp.business.vo.resp.BizPurchaseOrderFinancePtVo;
import com.huake.erp.business.vo.resp.BizPurchaseOrderListVo;
import com.huake.erp.business.vo.resp.BizPurchaseOrderPageVo;
import com.huake.erp.business.vo.resp.BizPurchaseOrderProductPrintRespVo;
import com.huake.erp.business.vo.resp.BizPurchaseOrderPtRespVo;
import com.huake.erp.business.vo.resp.BizPurchaseOrderRespVo;
import com.huake.erp.business.vo.resp.trace.BizPurchaseEntryTraceVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.service.BizLabelService;
import com.huake.erp.common.tools.annotation.CancelOrderOperateCheck;
import com.huake.erp.common.tools.annotation.OperationPermissionCheck;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.ColumnUtil;
import com.huake.erp.common.tools.util.IpAddressUtils;
import com.huake.erp.common.tools.util.PrintContext;
import com.huake.erp.common.tools.util.PrintContextHolder;
import com.huake.erp.common.tools.util.QuickSqlUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.vo.BizLabelAddVo;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.fms.entity.FmsApplyBillRelationOrder;
import com.huake.erp.fms.entity.FmsPaymentApplyBillBase;
import com.huake.erp.fms.entity.FmsPaymentApplyBillExt;
import com.huake.erp.fms.enums.FmsPaymentStatusEnum;
import com.huake.erp.fms.enums.FmsReceiptedInvoiceStatusEnum;
import com.huake.erp.fms.service.FmsApplyBillRelationOrderService;
import com.huake.erp.fms.service.FmsInputInvoiceService;
import com.huake.erp.fms.service.FmsPaymentApplyBillService;
import com.huake.erp.fms.vo.req.FmsApplyBillSelectBillReqVO;
import com.huake.erp.fms.vo.req.FmsGeneratePaymentApplyBillVo;
import com.huake.erp.fms.vo.req.FmsInputRelOrderPageVo;
import com.huake.erp.fms.vo.req.FmsInvNotifySelBillReqVo;
import com.huake.erp.fms.vo.req.FmsOtherReceiptChoiceBillPageVo;
import com.huake.erp.fms.vo.resp.FmsApplyBillSelectBillPageVO;
import com.huake.erp.fms.vo.resp.FmsInputRelOrderPageRespVo;
import com.huake.erp.fms.vo.resp.FmsOtherReceiptChoiceBillRespVo;
import com.huake.erp.fms.vo.resp.FmsPurchaseListRespVo;
import com.huake.erp.follower.service.FollowerOrderService;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.inter.ErpServiceFactory;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizOrderIsCancelEnum;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.DefaultStatusEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.enums.PvEnum;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.FileErrorCode;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.base.validation.SubmitGroup;
import com.huake.erp.model.base.vo.CheckPrintDataAttachmentVo;
import com.huake.erp.model.base.vo.DownListTypeVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.system.entity.SysBankAccount;
import com.huake.erp.model.system.entity.buildin.MBaseData;
import com.huake.erp.model.system.enums.AttachmentTypeEnum;
import com.huake.erp.model.system.enums.PrintExtEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.enums.BizOrderSourceMappingEnum;
import com.huake.erp.system.service.SysBankAccountService;
import com.huake.erp.system.service.SysBaseDataService;
import com.huake.erp.system.service.SysContractService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.annotation.PrintTemplateData;
import com.huake.erp.user.entity.IpLocation;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.IBizPrintService;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.wms.entity.WmsEntryBase;
import com.huake.erp.wms.enums.WmsEntryTypeEnum;
import com.huake.erp.wms.enums.WmsInspectionStatusEnum;
import com.huake.erp.wms.service.WmsEntryBaseService;
import com.huake.erp.wms.service.WmsOrderRemarkService;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.ListIterator;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 采购订单信息业务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-14
 */
@Slf4j
@Service("bizPurchaseOrderService")
@PrintTemplateData(billType = SysRuleBillCodeEnum.PURCHASE_ORDER, dataCode = "purchase")
@FileObjTypeData(objType = {FileObjTypeEnum.PURCHASE_ORDER})
public class BizPurchaseOrderService extends ServiceImpl<BizPurchaseOrderBaseMapper, BizPurchaseOrderBase> implements IBizPrintService, IFileObjService {

    @Resource
    private SysContractService sysContractService;

    public static final int REQUEST_STATUS_NOT_GENERATED = 1;
    public static final int REQUEST_STATUS_ALL_GENERATED = 3;
    public static final int REQUEST_STATUS_SOME_GENERATED = 2;
    @Resource
    private BizPurchaseQueryService purchaseQueryService;
    @Resource
    private com.huake.erp.fms.service.filing.FmsTaxRefundFilingMaterialTriggerService filingMaterialTriggerService;
    @Resource
    private PurchaseInTransitDispatchService purchaseInTransitDispatchService;
    @Resource
    private BizPurchaseOrderProductService purchaseOrderProductService;
    @Resource
    private BizPurchaseOrderTradeService tradeService;
    @Resource
    private BizPurchaseOrderFinanceService financeService;
    @Resource
    private BizPurchaseOrderPaymentService paymentPlanService;
    @Resource
    private BizPurchaseOrderLogisticsService logisticsService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private BizLabelService bizLabelService;
    @Resource
    private WmsOrderTraceService orderTraceService;
    @Resource
    private SysBankAccountService bankAccountService;
    @Resource
    private FmsPaymentApplyBillService paymentApplyBillService;
    @Resource
    private FmsApplyBillRelationOrderService applyRelationBillService;
    @Resource
    private BizPurchaseOrderApproveService approveService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private BizCostService costService;
    @Resource
    private PdImgAlbumRelationService imgAlbumRelationService;
    @Resource
    private BpSupplierArchivesDetailsMapper supplierArchivesDetailsMapper;
    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;
    @Resource
    private SysFileRelatedService sysFileRelatedService;
    @Resource
    private FmsInputInvoiceService fmsInputInvoiceService;
    @Resource
    private BizValidService validService;
    @Resource
    private BizCommonCheckUtils commonEditCheckUtils;
    @Resource
    private ExcelFileCheckService fileCheckService;
    @Resource
    private ErpServiceFactory erpServiceFactory;
    @Resource
    private WmsEntryBaseService wmsEntryBaseService;
    @Resource
    private BizFactoryInvoiceOrderService factoryInvoiceOrderService;
    @Resource
    private BizDomesticOrderBaseService domesticOrderBaseService;
    @Resource
    private BizExportOrderBaseService exportOrderBaseService;
    @Resource
    private BizGiveawayOrderBaseService giveawayOrderBaseService;
    @Resource
    private BizOrderTransPlanService transPlanService;
    @Resource
    private BizProductSpuSnapshotService productSpuSnapshotService;
    @Resource
    private BizProductPackSnapshotService productPackSnapshotService;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;
    @Resource
    private SysBaseDataService baseDataService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private BizPurchaseOrderChangeService bizPurchaseOrderChangeService;
    @Resource
    private FollowerOrderService followerOrderService;
    @Resource
    private SysUserQueryService userQueryService;

    private static void setPaymentClauseAndDate(BizPurchaseOrderBase orderBase, BizPurchaseOrderFinance finance) {
        switch (finance.getPaymentClause()) {
            case 0 -> {
                finance.setPaymentClauseName("按订单付款");
                finance.setPaymentDate(orderBase.getFormatOrderDate());
            }
            case 1 -> {
                finance.setPaymentClauseName("指定日期付款");
                if (ObjectUtil.isNotNull(finance.getPaymentDateMonth()) && finance.getPaymentDateMonth() == NumberConstants.ZERO) {
                    finance.setPaymentDate("每月 " + finance.getPaymentDateDay() + " 日支付上月");
                }
                if (ObjectUtil.isNotNull(finance.getPaymentDateMonth()) && finance.getPaymentDateMonth() == NumberConstants.ONE) {
                    finance.setPaymentDate("每月 " + finance.getPaymentDateDay() + " 日支付本月");
                }
            }
            case 2 -> finance.setPaymentClauseName("按账期付款");
            case 3 -> finance.setPaymentClauseName(finance.getCustomizeCondition());
            default -> finance.setPaymentClauseName(null);
        }
    }

    /**
     * 处理费用总和和费用本位币 (支持固定汇率)
     *
     * @param costs     费用集合
     * @param fixedCurrency 主单固定汇率对应的币别
     * @param fixedRate 固定汇率
     * @param rateDate 原换算日期
     */
    public void totalCostAmountAndBaseCurrencyHandle(List<@Valid BizCost> costs, String fixedCurrency,
                                                     BigDecimal fixedRate, Date rateDate) {
        Set<String> sourceCurrencies = costs.stream()
                .filter(cost -> ObjectUtil.isNotEmpty(cost.getCostAmount())
                        && cost.getCostAmount().compareTo(BigDecimal.ZERO) != 0)
                .map(BizCost::getCurrencyName)
                .collect(Collectors.toSet());
        Map<String, BigDecimal> fixedCurrencyRates = CurrencyRateConvertUtil.getFixedCurrencyRates(sourceCurrencies,
                fixedCurrency, fixedRate, rateDate);
        for (BizCost e : costs) {
            if (ObjectUtil.isNotEmpty(e.getCostAmount())) {
                BigDecimal fixedCurrencyRate = CurrencyRateConvertUtil.getFixedCurrencyRate(fixedCurrencyRates,
                        e.getCurrencyName());
                e.setBaseCurrencyCostAmount(CurrencyRateConvertUtil.newRuleConvertByFixedRate(e.getCurrencyName(),
                        e.getCostAmount(), fixedCurrencyRate));
            }
        }
    }

    private static void setData(BizPurchaseOrderReqVo orderReqVo) {
        if (ObjectUtil.isNotNull(orderReqVo.getEndTime())) {
            orderReqVo.setEndTime(DateUtil.endOfDay(orderReqVo.getEndTime()));
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        orderReqVo.setUserId(user.getUserId());
        orderReqVo.setOrgId(user.getOrgId());
        orderReqVo.setNullChargeUser(CollUtil.isNotEmpty(orderReqVo.getChargeUserIdList())
                && orderReqVo.getChargeUserIdList().contains(NullDefaultConstants.NULL_LONG));
    }

    /**
     * 校验采购订单是否存在
     *
     * @param orderId 采购订单ID
     * @return 采购订单信息
     */
    public BizPurchaseOrderBase checkAndGetOrder(Long orderId) {
        BizPurchaseOrderBase purchaseOrderBase = getById(orderId);
        if (Objects.isNull(purchaseOrderBase)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_PURCHASE_ORDER_NO_EXISTS);
        }
        return purchaseOrderBase;
    }

    public void setPurchaseOrderBaseInfo(BizPurchaseOrderBaseVo orderBaseVo,
                                         BizPurchaseOrderBase orderBase, Long id) {
        BeanUtils.copyProperties(orderBaseVo, orderBase);
        orderBase.setOrderId(id);
        if (Objects.isNull(orderBase.getFlowState())) {
            orderBase.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
        }
        if (Objects.isNull(orderBase.getOrderDate())) {
            orderBase.setOrderDate(new Date());
        }
        orderBase.setPaymentStatus(FmsPaymentStatusEnum.UNPAID.getVal());
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        orderBase.setCreateName(user.getRealName());
        orderBase.setOrgId(user.getOrgId());
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.PURCHASE_ORDER,
                BizSourceBillTypeEnum.PURCHASE_ORDER, id, orderBaseVo.getOrderCode(), user.getOrgId(), user.getTenantId());
        orderBase.setOrderCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));
    }

    /**
     * 新增采购订单信息
     *
     * @param purchaseOrderVo 采购订单信息接收实体类
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.PURCHASE_ORDER, operateType = BizOrderOperateTypeEnum.INSERT)
    public BaseResult<Long> save(BizPurchaseOrderVo purchaseOrderVo) {
        // 校验是否是暂存
        checkIsTemp(purchaseOrderVo);

        Long id = IdWorker.getId();
        BizPurchaseOrderBase orderBase = new BizPurchaseOrderBase();
        BizPurchaseOrderBaseVo orderBaseVo = purchaseOrderVo.getPurchaseBaseVo();
        // 设置采购订单基础信息
        setPurchaseOrderBaseInfo(orderBaseVo, orderBase, id);
        // 处理产品信息、费用信息并将费用总和设置到基础信息中
        pdInfoAndCostInfoAndSetTotalAmountHandle(purchaseOrderVo, id, orderBaseVo, orderBase);
        // 校验订单金额不能小于0
        if (Boolean.FALSE.equals(orderBase.getIsTemp())) {
            if (orderBase.getTotalOrderAmount() != null && orderBase.getTotalOrderAmount().compareTo(BigDecimal.ZERO) < 0) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_ORDER_AMOUNT_CANNOT_BE_NEGATIVE);
            }
        }
        // 判断是否是合并的采购订单，如果是则同步子单信息
        checkMergeAndSyncSubInfo(purchaseOrderVo, orderBase, id);
        // 保存单据信息
        orderBase.setIsTemp(purchaseOrderVo.getIsTemp());
        baseMapper.insert(orderBase);
        bizLabelService.addTag(new BizLabelAddVo().withObjId(id)
                .withObjType(BizLabelTypeEnum.ORDER_LABEL.getType())
                .withLabels(purchaseOrderVo.getLabels()));
        // 处理关联信息
        associationInfoProcess(purchaseOrderVo, id);
        Long preOrderId = null;
        if (ObjectUtil.isNotNull(orderBaseVo.getSourceOrderId())) {
            preOrderId = orderBaseVo.getSourceOrderId();
        }
        // 添加订单溯源
        orderTraceService.insert(BizSourceBillTypeEnum.PURCHASE_ORDER, orderBase.getOrderId(), orderBase.getOrderCode(), preOrderId);
        //增加备注传递信息保存
        if (!ObjectUtil.equals(orderBase.getSaleOrderType(), BizSourceBillTypeEnum.MERGE.getValue())) {
            wmsOrderRemarkService.orderSaveAddRemark(orderBase.getOrderId(),
                    orderBase.getOrderCode(), purchaseOrderVo.getWmsOrderRemark());
        }
        return BaseResult.ofSuccess(id);
    }

    /**
     * 校验付款计划
     */
    private void checkPaymentPlan(List<BizPurchaseOrderPayment> purchasePaymentList) {
        if (CollUtil.isNotEmpty(purchasePaymentList)) {
            BigDecimal total = purchasePaymentList.stream().map(BizPurchaseOrderPayment::getPercentage)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            if (total.compareTo(new BigDecimal("100")) != 0) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_PAYMENT_RATIO_NOT_100_ERROR);
            }
        }
    }

    /**
     * 判断采购订单是否为子单
     *
     * @param purchaseOrderBase 采购订单
     */
    public boolean isSubOrder(BizPurchaseOrderBase purchaseOrderBase) {
        if (Objects.nonNull(purchaseOrderBase)) {
            Long masterOrderId = purchaseOrderBase.getMasterOrderId();
            Boolean subBill = purchaseOrderBase.getSubBill();
            return subBill && !NumberConstants.LONG_ZERO.equals(masterOrderId);
        }
        return false;
    }

    /**
     * 删除采购订单信息
     *
     * @param ids 采购订单id集合
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = BizPurchaseOrderBase.class, ids = "#ids", statusColumn = "order_status")
    @OperationPermissionCheck(objClass = BizPurchaseOrderBase.class, ids = "#ids")
    public BaseResult<String> remove(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_UNSELECTED_DATA);
        }
        // 判断是否为子单
        List<BizPurchaseOrderBase> purchaseOrderBases = listByIds(ids);
        long count = purchaseOrderBases.stream().filter(i -> Boolean.TRUE.equals(i.getSubBill())).distinct().count();
        if (!NumberConstants.LONG_ZERO.equals(count)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_MERGE_SELECT_ORDER_CONTAINS_SUB_ORDER);
        }

        SecurityUserInfo user = SecurityUtil.getUser();
        purchaseOrderBases.forEach(i -> {
            if (!BizOrderStatusEnum.UN_COMPLETED.getValue().equals(i.getOrderStatus())) {
                throw new ServiceException(BusinessCenterErrorCode.DOCUMENT_STATUS_NOT_UNFINISHED_CANNOT_BE_DELETED, i.getOrderCode());
            }
            if (PcsFlowStateEnum.PENDING.getCode().equals(i.getFlowState())
                    || PcsFlowStateEnum.AGREED.getCode().equals(i.getFlowState())
                    || PcsFlowStateEnum.EMPTY.getCode().equals(i.getFlowState())) {
                throw new ServiceException(BusinessCenterErrorCode.DOCUMENT_STATUS_NOT_UNSUBMIT_AND_REJECTED_CANNOT_BE_DELETED, i.getOrderCode());
            }
            if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(i.getSaleOrderType())
                    || BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(i.getSaleOrderType())) {
                throw new ServiceException(BusinessCenterErrorCode.DOCUMENT_GENERATED_BY_THE_UPSTREAM_CANNOT_BE_DELETED, i.getOrderCode());
            }
            if (BizOrderStatusEnum.TO_CANCEL.getValue().equals(i.getOrderStatus())
                    || BizOrderStatusEnum.CANCELLED.getValue().equals(i.getOrderStatus())) {
                throw new ServiceException(BusinessCenterErrorCode.DOCUMENT_INVALIDATED_CANNOT_BE_DELETED, i.getOrderCode());
            }
        });

        // 校验关联的进项发票：存在已收票/部分收票的进项发票时阻断删除
        fmsInputInvoiceService.doCheckRemoveByPurchaseOrderIds(ids);

        // 如果是母单则删除后变更子单标识
        List<Long> mergeOrderIds = purchaseOrderBases.stream()
                .filter(p -> BizSourceBillTypeEnum.MERGE.getValue().equals(p.getSaleOrderType()))
                .map(BizPurchaseOrderBase::getOrderId).distinct().toList();
        if (CollUtil.isNotEmpty(mergeOrderIds)) {
            // 母单删除，修改子单标记
            update(new LambdaUpdateWrapper<BizPurchaseOrderBase>()
                    .set(BizPurchaseOrderBase::getMasterOrderId, null)
                    .set(BizPurchaseOrderBase::getSubBill, false)
                    .set(BizPurchaseOrderBase::getUpdateBy, user.getUserId())
                    .set(BizPurchaseOrderBase::getUpdateTime, new Date())
                    .in(BizPurchaseOrderBase::getMasterOrderId, mergeOrderIds));
        }
        // 清理单据自身的关联数据（产品、快照、交易、财务、物流、付款计划、费用、附件关联）
        deleteRelatedInfoHandle(ids);
        baseMapper.deleteByIds(ids);
        //删除溯源记录
        orderTraceService.delete(ids);
        wmsOrderRemarkService.batchDeleteRemarkAfterOrderRemove(ids, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
        // 未收票的关联进项发票随采购订单删除
        fmsInputInvoiceService.removeForPurchaseOrderDelete(ids);
        filingMaterialTriggerService.syncOnSourceAttachmentChanged(
                com.huake.erp.model.base.enums.FileObjTypeEnum.PURCHASE_ORDER.getObjType(), ids);
        return BaseResult.ofSuccess();
    }

    /**
     * 批量清理采购订单自身的关联数据：产品行、产品标签、产品快照、包装快照、交易信息、财务信息、
     * 物流信息、付款计划、费用、附件关联
     * <p>附件只删除关联关系，物理文件不删除；调用方需保证单据本身允许删除</p>
     *
     * @param orderIds 采购订单id集合
     */
    private void deleteRelatedInfoHandle(List<Long> orderIds) {
        // 产品行、产品标签及产品快照（SPU/SKU 快照、包装快照）
        List<BizPurchaseOrderProduct> products = purchaseOrderProductService.findProductByOrderIds(orderIds);
        if (CollUtil.isNotEmpty(products)) {
            purchaseOrderProductService.deleteByPurchaseId(orderIds, true);
            productSpuSnapshotService.deleteSnapshotByIds(
                    products.stream().map(BizPurchaseOrderProduct::getSpuSnapshotId)
                            .filter(Objects::nonNull).toList(),
                    products.stream().map(BizPurchaseOrderProduct::getSkuSnapshotId)
                            .filter(Objects::nonNull).toList());
            List<Long> packageSnapshotIds = products.stream()
                    .map(BizPurchaseOrderProduct::getPackageSnapshotId)
                    .filter(Objects::nonNull).distinct().toList();
            if (CollUtil.isNotEmpty(packageSnapshotIds)) {
                productPackSnapshotService.removeByIds(packageSnapshotIds);
            }
        }
        // 交易信息、财务信息、物流信息
        tradeService.remove(new LambdaQueryWrapper<BizPurchaseOrderTrade>()
                .in(BizPurchaseOrderTrade::getPurchaseId, orderIds));
        financeService.remove(new LambdaQueryWrapper<BizPurchaseOrderFinance>()
                .in(BizPurchaseOrderFinance::getPurchaseId, orderIds));
        logisticsService.remove(new LambdaQueryWrapper<BizPurchaseOrderLogistics>()
                .in(BizPurchaseOrderLogistics::getPurchaseId, orderIds));
        // 付款计划
        paymentPlanService.deleteByPurchaseIds(orderIds);
        // 费用
        costService.remove(new LambdaQueryWrapper<BizCost>()
                .in(BizCost::getBillId, orderIds));
        // 附件、合同附件关联
        sysFileRelatedService.deleteFileRelatedByObjIdsAndObjType(orderIds,
                FileObjTypeEnum.PURCHASE_ORDER.getObjType());
    }

    /**
     * 修改采购订单信息
     *
     * @param id              采购订单id
     * @param purchaseOrderVo 采购订单信息接收实体类
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = BizPurchaseOrderBase.class, ids = "#id", statusColumn = "order_status")
    @OperationPermissionCheck(objClass = BizPurchaseOrderBase.class, ids = "#id")
    public BaseResult<Long> edit(Long id, BizPurchaseOrderVo purchaseOrderVo) {
        checkIsTemp(purchaseOrderVo);

        BizPurchaseOrderBaseVo orderBaseVo = purchaseOrderVo.getPurchaseBaseVo();
        BizPurchaseOrderBase orderBase = purchaseQueryService.checkAndGetOrder(id);
        // 校验订单锁状态
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        BizOrderLockService.verifyLock(id, user.getUserId(), BizSourceBillTypeEnum.PURCHASE_ORDER);
        // 操作合法性校验
        operationValidityCheck(orderBase);

        if (orderBaseVo.getSubmitDateRate() != null && orderBaseVo.getSubmitDate() == null) {
            orderBaseVo.setSubmitDate(orderBase.getSubmitDate());
        }
        BeanUtils.copyProperties(orderBaseVo, orderBase);
        orderBase.setOrderId(id);
        orderBase.setIsTemp(purchaseOrderVo.getIsTemp());
        // 默认协作人
        if (Objects.isNull(orderBase.getCooperationBy())) {
            orderBase.setCooperationBy(NumberConstants.LONG_ZERO);
        }
        // 审核驳回订单状态变更为未提交
        if (PcsFlowStateEnum.REJECTED.getCode().equals(orderBase.getFlowState())) {
            processOperation.disable(id);
        }
        // 设置产品、费用信息并给基础信息中设置产品、费用总额及订单总金额和本位币信息
        setProductInfoAndExpensesInfoAndSetOrderTotalAmount(id, purchaseOrderVo, orderBaseVo, orderBase);
        // 校验订单金额不能小于0
        if (Boolean.FALSE.equals(purchaseOrderVo.getIsTemp())) {
            if (orderBase.getTotalOrderAmount() != null && orderBase.getTotalOrderAmount().compareTo(BigDecimal.ZERO) < 0) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_ORDER_AMOUNT_CANNOT_BE_NEGATIVE);
            }
        }
        // 交易信息、财务信息、付款计划、物流信息、附件处理
        relatedInfoHandle(id, purchaseOrderVo);
        // 判断是否为母单，如果是，则同步子单信息
        if (BizSourceBillTypeEnum.MERGE.getValue().equals(orderBase.getSaleOrderType())) {
            // 获取子单id
            List<BizPurchaseOrderBase> purchaseOrderBaseList = list(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                    .eq(BizPurchaseOrderBase::getMasterOrderId, id));
            if (CollUtil.isNotEmpty(purchaseOrderBaseList)) {
                purchaseOrderBaseList.forEach(i -> {
                    i.setSubmitDate(orderBaseVo.getSubmitDate());
                    i.setSubmitDateRate(orderBaseVo.getSubmitDateRate());
                });
            }
            subOrderInfoHandle(id, purchaseOrderVo, orderBase, purchaseOrderBaseList);
        }
        bizLabelService.addTag(new BizLabelAddVo().withObjId(id)
                .withObjType(BizLabelTypeEnum.ORDER_LABEL.getType())
                .withLabels(purchaseOrderVo.getLabels()));
        baseMapper.updateById(orderBase);
        return BaseResult.ofSuccess(id);
    }

    /**
     * 采购订单发起审批
     *
     * @param id              采购订单id
     * @param purchaseOrderVo 提交采购实体类
     * @return 提交审核的单据数量
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = BizPurchaseOrderBase.class, ids = "#id", statusColumn = "order_status")
    @OperationPermissionCheck(objClass = BizPurchaseOrderBase.class, ids = "#id")
    public BaseResult<Object> approve(Long id, BizPurchaseOrderVo purchaseOrderVo) {
        BizPurchaseOrderBaseVo purchaseBaseVo = purchaseOrderVo.getPurchaseBaseVo();
        if (!BizCommonCheckUtils.isEnableApproval(purchaseBaseVo.getInstanceId())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_APPROVE_DISABLE);
        }
        // 审批数据校验
        submitCheck(purchaseOrderVo);
        // 设置提交时间
        purchaseOrderVo.getPurchaseBaseVo().setSubmitDate(new Date());
        // 设置提交时汇率
        purchaseOrderVo.getPurchaseBaseVo().setSubmitDateRate(CurrencyRateConvertUtil.getCurrencyRate(purchaseOrderVo.getPurchaseBaseVo().getCurrencyName()));
        if (BizCommonCheckUtils.isNewOrder(id)) {
            BaseResult<Long> saveResult = save(purchaseOrderVo);
            if (!saveResult.isSuccess()) {
                return BaseResult.ofFail(saveResult.errorCode());
            }
            id = saveResult.getData();
        } else {
            BizPurchaseOrderBase orderBase = purchaseQueryService.checkAndGetOrder(id);
            BizCommonCheckUtils.validateExistingRecordForApproval(orderBase.getFlowState());
            if (SecurityUtil.getUser().getUserId().equals(orderBase.getCreateBy()) || CommonConstants.SYSTEM_BY.equals(orderBase.getCreateBy())) {
                BaseResult<Long> result = edit(id, purchaseOrderVo);
                if (!result.isSuccess()) {
                    return BaseResult.ofFail(result.errorCode());
                }
            }
        }
        // 发起审批前校验订单金额不能小于0
        BizPurchaseOrderBase bizPurchaseOrderBase = purchaseQueryService.checkAndGetOrder(id);
        if (bizPurchaseOrderBase.getTotalOrderAmount() != null && bizPurchaseOrderBase.getTotalOrderAmount().compareTo(BigDecimal.ZERO) < 0) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_ORDER_AMOUNT_CANNOT_BE_NEGATIVE);
        }
        // 更新审核状态及提交时间
        updateApprovalStatus(id, purchaseOrderVo.getPurchaseBaseVo().getInstanceId());
        //提交审核
        processOperation.createProcess(getPcsSubmitParam(purchaseOrderVo, id, bizPurchaseOrderBase))
                .addTrigger(PcsHiTriggerEnum.AGREE, approveService::pass)
                .addTrigger(PcsHiTriggerEnum.REJECT, approveService::reject)
                .setStateColumn(BizPurchaseOrderBase::getFlowState)
                .start();
        return BaseResult.ofSuccess();
    }

    /**
     * 提交采购订单
     *
     * @param id              采购订单ID，新建时为空
     * @param purchaseOrderVo 采购订单提交实体类
     * @return 提交后的采购订单ID
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = BizPurchaseOrderBase.class, ids = "#id", statusColumn = "order_status")
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.PURCHASE_ORDER, operateType = BizOrderOperateTypeEnum.SUBMIT, ids = "#id")
    @OperationPermissionCheck(objClass = BizPurchaseOrderBase.class, ids = "#id")
    public BaseResult<Long> submit(Long id, BizPurchaseOrderVo purchaseOrderVo) {
        // 审批数据校验
        submitCheck(purchaseOrderVo);
        SecurityUserInfo user = SecurityUtil.getUser();
        ErpService erpService = (ErpService) erpServiceFactory.getErpService(PvEnum.parseValue(user.getPvId()).name());
        erpService.performBusinessLogic(id, purchaseOrderVo);
        Long orderId = purchaseOrderVo.getPurchaseBaseVo().getOrderId();
        // 零金额采购订单无需付款、无需收票，不代表已经发生付款或收票。
        updatePaymentStatusIfZeroAmount(orderId);
        // 提交与审批均按落库状态判断合同生成，避免受流程顺序影响。
        sysContractService.tryGenerateBusinessContract(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue(), orderId, true);
        return BaseResult.ofSuccess(orderId);
    }

    /**
     * 提交后将零金额采购订单及合并子单设置为无需付款、无需收票。
     *
     * @param orderId 本次提交的采购订单ID
     */
    private void updatePaymentStatusIfZeroAmount(Long orderId) {
        // 合并母单提交会同步提交子单，按各单当前原币金额判零，正金额单据沿用原状态。
        update(new LambdaUpdateWrapper<BizPurchaseOrderBase>()
                .eq(BizPurchaseOrderBase::getTotalOrderAmount, BigDecimal.ZERO)
                .and(w -> w.eq(BizPurchaseOrderBase::getOrderId, orderId)
                        .or().eq(BizPurchaseOrderBase::getMasterOrderId, orderId))
                .set(BizPurchaseOrderBase::getPaymentStatus, FmsPaymentStatusEnum.NO_PAYMENT_REQUIRED.getVal())
                .set(BizPurchaseOrderBase::getInvoiceStatus, FmsReceiptedInvoiceStatusEnum.NO_RECEIPT_REQUIRED.getStatus()));
    }

    /**
     * 提交时更新单据的审核状态
     *
     * @param id         采购订单id
     * @param instanceId 流程实例id
     */
    private void updateApprovalStatus(Long id, Long instanceId) {
        // 更新母单审核状态
        update(new LambdaUpdateWrapper<BizPurchaseOrderBase>()
                .set(BizPurchaseOrderBase::getUpdateBy, SecurityUtil.getUser().getUserId())
                .set(BizPurchaseOrderBase::getUpdateTime, new Date())
                .set(BizPurchaseOrderBase::getFlowState, PcsFlowStateEnum.PENDING.getCode())
                .set(BizPurchaseOrderBase::getInstanceId, instanceId)
                .eq(BizPurchaseOrderBase::getOrderId, id)
                .or()
                .eq(BizPurchaseOrderBase::getMasterOrderId, id));
    }

    /**
     * 取消审核
     *
     * <p>存在未实收在途时，先按 WMS 在途事实登记在途关闭 Saga（动作 13），全部关闭成功后
     * 由完成步骤执行 {@link #finishCancelApproval} 本地回退；无剩余在途时立即回退。
     * 避免取消审核后再次提交时 WMS 侧活动在途无法重新形成。</p>
     *
     * @param id 采购订单id
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = BizPurchaseOrderBase.class, ids = "#id", statusColumn = "order_status")
    @OperationPermissionCheck(objClass = BizPurchaseOrderBase.class, ids = "#id")
    public BaseResult<Object> cancelApproval(Long id) {
        BizPurchaseOrderBase orderBase = purchaseQueryService.checkAndGetOrder(id);
        Integer flowState = orderBase.getFlowState();
        if (!(PcsFlowStateEnum.PENDING.getCode().equals(flowState) || PcsFlowStateEnum.AGREED.getCode().equals(flowState))) {
            return BaseResult.ofFail(BusinessCenterErrorCode.SELECTED_DOCUMENTS_DO_NOT_ALLOW_CANCELLATION_OF_AUDIT);
        }
        BaseResult<Object> result;
        if (PcsFlowStateEnum.AGREED.getCode().equals(flowState)) {
            processOperation.backEnd(id);
            result = processOperation.disable(id);
        } else {
            result = processOperation.cancel(id);
        }
        if (!result.isSuccess()) {
            return result;
        }
        // 取消审核成功：先关闭未实收在途，再回退审核状态与提交时间
        boolean sagaDispatched = purchaseInTransitDispatchService.dispatchCancelApprovalTransitClose(id);
        if (!sagaDispatched) {
            finishCancelApproval(id, SecurityUtil.getUser().getUserId());
        }
        return result;
    }

    /**
     * 取消审核完成回退：审核状态改为未提交并清空提交时间。
     *
     * <p>由取消审核本地路径或在途关闭 Saga 完成步骤调用，重复执行幂等。</p>
     *
     * @param masterOrderId 采购母单 ID
     * @param operateUserId 发起取消审核的操作人 ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void finishCancelApproval(Long masterOrderId, Long operateUserId) {
        // 更新母单及子单审核状态为未提交
        update(new LambdaUpdateWrapper<BizPurchaseOrderBase>()
                .set(BizPurchaseOrderBase::getUpdateBy, operateUserId)
                .set(BizPurchaseOrderBase::getUpdateTime, new Date())
                .set(BizPurchaseOrderBase::getFlowState, PcsFlowStateEnum.NONE_COMMIT.getCode())
                .eq(BizPurchaseOrderBase::getOrderId, masterOrderId)
                .or()
                .eq(BizPurchaseOrderBase::getMasterOrderId, masterOrderId));
        clearSubmitDate(masterOrderId);
    }

    /**
     * 供货商转采购订单
     *
     * @param supplierId   供货商id
     * @param supplierCode 供货商编码
     * @param supplierName 供货商名称
     * @return 采购订单id
     */
    public BaseResult<Long> supplierToPurchase(Long supplierId, String supplierCode, String supplierName) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        BizPurchaseOrderBase purchaseOrderBase = new BizPurchaseOrderBase();
        long id = IdWorker.getId();
        purchaseOrderBase.setOrderId(id);
        purchaseOrderBase.setOrderDate(new Date());
        purchaseOrderBase.setOrderStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        purchaseOrderBase.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.PURCHASE_ORDER,
                BizSourceBillTypeEnum.PURCHASE_ORDER, id, "", user.getOrgId(), user.getTenantId());
        purchaseOrderBase.setOrderCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));
        purchaseOrderBase.setSaleOrderType(BizOrderSourceEnum.CREATE.getValue());
        purchaseOrderBase.setSupplierId(supplierId);
        purchaseOrderBase.setSupplierCode(supplierCode);
        purchaseOrderBase.setSupplierName(supplierName);

        purchaseOrderBase.setOrgId(user.getOrgId());
        purchaseOrderBase.setCreateName(user.getRealName());
        baseMapper.insert(purchaseOrderBase);
        return BaseResult.ofSuccess(purchaseOrderBase.getOrderId());
    }

    /**
     * 更新订单状态
     *
     * @param orderIds    订单ID集合
     * @param orderStatus 订单状态
     */
    public void updateOrdersStatus(Set<Long> orderIds, Integer orderStatus, BizOrderOperateTypeEnum operateTypeEnum) {
        LambdaUpdateWrapper<BizPurchaseOrderBase> purchaseOrderWrapper = new LambdaUpdateWrapper<BizPurchaseOrderBase>()
                .set(BizPurchaseOrderBase::getOrderStatus, orderStatus)
                .in(BizPurchaseOrderBase::getOrderId, orderIds);
        if (operateTypeEnum.isClose()) {
            purchaseOrderWrapper.ne(BizPurchaseOrderBase::getOrderStatus, BizOrderStatusEnum.COMPLETED.getValue());
        }
        update(purchaseOrderWrapper);
    }

    /**
     * 生成付款申请单接口
     *
     * @param ids 采购订单id集合
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = BizPurchaseOrderBase.class, ids = "#ids", statusColumn = "order_status")
    @OperationPermissionCheck(objClass = BizPurchaseOrderBase.class, ids = "#ids")
    public BaseResult<FmsPaymentApplyBillExt> generatePaymentApplyBill(Boolean mergeFlag, List<Long> ids) {
        List<BizPurchaseGeneratePaymentRespVo> orderBases = baseMapper.listPurchaseGeneratePayment(ids);
        if (CollUtil.isEmpty(orderBases)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        long count = orderBases.stream().filter(item -> BigDecimal.ZERO.compareTo(item.getTotalOrderAmount()) == 0).count();
        if (count > 0) {
            return BaseResult.ofFail(BusinessCenterErrorCode.TOTAL_AMOUNT_IS_ZERO);
        }
        // 本位币校验
        long baseCurrencyAmountErrorCount = orderBases.stream()
                .filter(item -> ObjectUtil.isNull(item.getBaseCurrencyAmount()) || BigDecimal.ZERO.compareTo(item.getBaseCurrencyAmount()) == 0)
                .count();
        if (baseCurrencyAmountErrorCount > 0) {
            return BaseResult.ofFail(BusinessCenterErrorCode.TOTAL_BASE_CURRENCY_AMOUNT_IS_ZERO);
        }

        // 如果有母单，则取其子单信息
        List<Long> masterOrderIds =
                orderBases.stream().filter(i -> BizSourceBillTypeEnum.MERGE.getValue().equals(i.getSaleOrderType()))
                        .map(BizPurchaseGeneratePaymentRespVo::getOrderId).toList();
        if (CollUtil.isNotEmpty(masterOrderIds)) {
            // 根据母单id获取子单信息
            List<BizPurchaseGeneratePaymentRespVo> subOrderBases =
                    baseMapper.listPurchaseGeneratePaymentByMasterIds(masterOrderIds);
            // 给过滤子单中金额为空的订单
            long subBaseCurrencyAmountErrorCount = orderBases.stream()
                    .filter(item -> ObjectUtil.isNull(item.getBaseCurrencyAmount()) || BigDecimal.ZERO.compareTo(item.getBaseCurrencyAmount()) == 0)
                    .count();
            if (subBaseCurrencyAmountErrorCount > 0) {
                return BaseResult.ofFail(BusinessCenterErrorCode.TOTAL_BASE_CURRENCY_AMOUNT_IS_ZERO);
            }
            // 筛除母单并添加子单
            orderBases = Stream.concat(orderBases.stream()
                    .filter(i -> !BizSourceBillTypeEnum.MERGE.getValue()
                            .equals(i.getSaleOrderType())), subOrderBases.stream()).toList();
            ids = orderBases.stream().map(BizPurchaseGeneratePaymentRespVo::getOrderId).distinct().toList();
        }
        // 判断币别和供货商一致并且审核通过的单子才可以合并生成
        if (orderBases.stream().anyMatch(e -> !BizOrderStatusEnum.EXECUTE.getValue().equals(e.getOrderStatus()))) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_CANNOT_MERGE_GENERATE);
        }
        // 校验币别、供货商、含税状态
        ErrorCodeModel errorCodeModel = verifyCurrencyAndSupplierAndTax(orderBases);
        if (Objects.nonNull(errorCodeModel)) {
            return BaseResult.ofFail(errorCodeModel);
        }
        // 构建付款申请单对象
        FmsGeneratePaymentApplyBillVo paymentApplyBill = new FmsGeneratePaymentApplyBillVo();
        paymentApplyBill.setBillId(IdWorker.getId());
        paymentApplyBill.setCurrencyId(orderBases.get(0).getCurrencyId());
        paymentApplyBill.setCurrencyName(orderBases.get(0).getCurrencyName());
        paymentApplyBill.setSourceBillType(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
        paymentApplyBill.setTax(orderBases.get(0).getTax());
        // 构建付款申请单关联单据对象
        if (Boolean.TRUE.equals(mergeFlag)) {
            if (buildPaymentApplyBillEntity(ids, orderBases, paymentApplyBill)) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_CANNOT_GENERATE_PAYMENT_APPLY_BILL);
            }
        } else {
            if (buildPaymentApplyBillEntityNoMerge(ids, orderBases, paymentApplyBill)) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_CANNOT_GENERATE_PAYMENT_APPLY_BILL);
            }
        }
        // 获取供货商银行信息
        List<SysBankAccount> bankAccounts = bankAccountService.list(new LambdaQueryWrapper<SysBankAccount>()
                .eq(SysBankAccount::getAccountStatus, EnableDisableEnum.ENABLE.getValue())
                .eq(SysBankAccount::getModuleId, orderBases.get(0).getSupplierId())
                .eq(SysBankAccount::getOrgId, SecurityUtil.getUser().getOrgId()));
        Optional<SysBankAccount> defaultBank = bankAccounts.stream()
                .filter(i -> DefaultStatusEnum.THE_DEFAULT.getKey().equals(i.getIsDefault())).findFirst();
        if (defaultBank.isPresent()) {
            SysBankAccount sysBankAccount = defaultBank.get();
            paymentApplyBill.setAccountId(sysBankAccount.getAccountId());
            paymentApplyBill.setAccountName(sysBankAccount.getAccountName());
            paymentApplyBill.setBankAccount(sysBankAccount.getBankAccount());
            paymentApplyBill.setBankOfDeposit(sysBankAccount.getBankOfDeposit());
        } else {
            // 如果没有默认账户，获取随机一个账户
            if (CollUtil.isNotEmpty(bankAccounts)) {
                paymentApplyBill.setAccountId(bankAccounts.get(0).getAccountId());
                paymentApplyBill.setAccountName(bankAccounts.get(0).getAccountName());
                paymentApplyBill.setBankAccount(bankAccounts.get(0).getBankAccount());
                paymentApplyBill.setBankOfDeposit(bankAccounts.get(0).getBankOfDeposit());
            }
        }
        FmsPaymentApplyBillExt applyBillExt = paymentApplyBillService.getGenerateBillBase(paymentApplyBill);
        return BaseResult.ofSuccess(applyBillExt);
    }

    private ErrorCodeModel verifyCurrencyAndSupplierAndTax(List<BizPurchaseGeneratePaymentRespVo> orderBases) {
        // 校验币别
        long currencyCount = orderBases.stream().map(BizPurchaseGeneratePaymentRespVo::getCurrencyId)
                .distinct().count();
        if (currencyCount != NumberConstants.LONG_ONE) {
            return BusinessCenterErrorCode.BIZ_SELECTED_DATA_CURRENCY_INCONSISTENCY;
        }
        // 校验供货商
        long supplierCount = orderBases.stream().map(BizPurchaseGeneratePaymentRespVo::getSupplierId)
                .distinct().count();
        if (supplierCount != NumberConstants.LONG_ONE) {
            return BusinessCenterErrorCode.BIZ_SELECTED_DATA_SUPPLIER_INCONSISTENCY;
        }
        // 校验含税状态
        long taxCount = orderBases.stream().map(BizPurchaseGeneratePaymentRespVo::getTax).distinct().count();
        if (taxCount != NumberConstants.LONG_ONE) {
            return BusinessCenterErrorCode.BIZ_SELECTED_DATA_TAX_INCONSISTENCY;
        }
        return null;
    }

    /**
     * 构建付款申请单关联订单对象并判断订单金额的合法性
     *
     * @param ids              采购订单ids
     * @param orderBases       需要生成付款申请单的采购订单信息集合
     * @param paymentApplyBill 付款申请单对象
     * @return 是否可以生成
     */
    private boolean buildPaymentApplyBillEntityNoMerge(List<Long> ids, List<BizPurchaseGeneratePaymentRespVo> orderBases,
                                                       FmsGeneratePaymentApplyBillVo paymentApplyBill) {
        // 校验订单金额
        List<FmsApplyBillRelationOrder> list = applyRelationBillService.getBaseMapper().getFmsApplyRelationBills(ids, null);
        BigDecimal totalAmount = BigDecimal.ZERO;
        List<FmsApplyBillRelationOrder> relationBills = new ArrayList<>();
        SecurityUserInfo user = SecurityUtil.getUser();
        // 过滤出采购费
        List<FmsApplyBillRelationOrder> purExpenseOrderBases = list.stream().filter(i -> Boolean.TRUE.equals(i.getIsPurExpense())).toList();
        Map<Long, List<FmsApplyBillRelationOrder>> collect = purExpenseOrderBases.stream().collect(Collectors.groupingBy(FmsApplyBillRelationOrder::getRelationId));
        for (BizPurchaseGeneratePaymentRespVo e : orderBases) {
            BigDecimal applyAmount = BigDecimal.ZERO;
            if (collect.containsKey(e.getOrderId())) {
                List<FmsApplyBillRelationOrder> relationOrders = collect.get(e.getOrderId());
                BigDecimal reduce = relationOrders.stream().map(FmsApplyBillRelationOrder::getApplyAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
                applyAmount = applyAmount.add(reduce);
            }
            if (e.getBaseCurrencyAmount().compareTo(applyAmount) <= NumberConstants.INTEGER_ZERO) {
                //修改为已生成（保底操作，一般情况在生成付款申请单并且保存的时候状态就变更了）
                update(new LambdaUpdateWrapper<BizPurchaseOrderBase>()
                        .set(BizPurchaseOrderBase::getRequestStatus, BizOrderRequestStatusEnum.GENERATED.getValue()).eq(BizPurchaseOrderBase::getOrderId, e.getOrderId()));
                return true;
            }
            // 封装关联订单数据
            FmsApplyBillRelationOrder relationBill = new FmsApplyBillRelationOrder();
            relationBill.setBillId(paymentApplyBill.getBillId());
            relationBill.setBillType(BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue());
            relationBill.setRelationId(e.getOrderId());
            relationBill.setRelationCode(e.getOrderCode());
            relationBill.setRelationBillType(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
            relationBill.setRelationBy(e.getPreparedName());
            relationBill.setRelationById(e.getPreparedBy());
            relationBill.setRelationAmount(e.getTotalOrderAmount());
            relationBill.setBaseCurrencyAmount(e.getBaseCurrencyAmount());
            relationBill.setRelationCustomerId(e.getCurrencyId());
            relationBill.setRelationCurrency(e.getCurrencyName());
            relationBill.setApplyAmount(e.getBaseCurrencyAmount().subtract(applyAmount));
            totalAmount = totalAmount.add(relationBill.getApplyAmount());
            relationBill.setTax(e.getTax());
            relationBill.setIsPurExpense(true);
            relationBill.setOrgId(user.getOrgId());
            if (e.getSaleOrderId() != null) {
                relationBill.setSaleOrderId(e.getSaleOrderId());
                relationBill.setSaleOrderCode(e.getSaleOrderCode());
                relationBill.setSaleOrderType(e.getSaleOrderType());
            }
            relationBills.add(relationBill);
        }
        paymentApplyBill.setTotalAmount(totalAmount);
        paymentApplyBill.setRelationBillList(relationBills);
        return false;
    }

    /**
     * 构建付款申请单关联订单对象并判断订单金额的合法性
     *
     * @param ids              采购订单ids
     * @param orderBases       需要生成付款申请单的采购订单信息集合
     * @param paymentApplyBill 付款申请单对象
     * @return 是否可以生成
     */
    private boolean buildPaymentApplyBillEntity(List<Long> ids,
                                                List<BizPurchaseGeneratePaymentRespVo> orderBases,
                                                FmsGeneratePaymentApplyBillVo paymentApplyBill) {
        // 校验订单金额
        List<FmsApplyBillRelationOrder> list = applyRelationBillService
                .list(new LambdaQueryWrapper<FmsApplyBillRelationOrder>()
                        .in(FmsApplyBillRelationOrder::getRelationId, ids)
                        .eq(FmsApplyBillRelationOrder::getIsCancel, BizOrderIsCancelEnum.NORMAL.getValue()));
        BigDecimal totalAmount = BigDecimal.ZERO;
        List<FmsApplyBillRelationOrder> relationBills = new ArrayList<>();
        SecurityUserInfo user = SecurityUtil.getUser();

        // 查询对应的关联费用信息
        List<FmsApplyBillRelationOrder> relationOrderList = list.stream()
                .filter(i -> Boolean.TRUE.equals(i.getIsPurExpense())).toList();

        boolean allOrdersValid = true;
        for (BizPurchaseGeneratePaymentRespVo e : orderBases) {
            // 校验订单金额
            BigDecimal applyAmount = relationOrderList.stream().filter(i -> e.getOrderId().equals(i.getRelationId()))
                    .map(FmsApplyBillRelationOrder::getApplyAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
            if (e.getBaseCurrencyAmount().compareTo(applyAmount) > NumberConstants.INTEGER_ZERO) {
                // 如果订单金额没有超出，则标记可以继续生成订单
                allOrdersValid = false;
            } else {
                // 如果订单金额超出，则继续处理下一个订单，不需要封装数据
                continue;
            }
            // 封装关联订单数据
            FmsApplyBillRelationOrder relationBill = new FmsApplyBillRelationOrder();
            relationBill.setBillId(paymentApplyBill.getBillId());
            relationBill.setBillType(BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue());
            relationBill.setRelationId(e.getOrderId());
            relationBill.setRelationCode(e.getOrderCode());
            relationBill.setRelationBillType(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
            relationBill.setRelationBy(e.getPreparedName());
            relationBill.setRelationById(e.getPreparedBy());
            relationBill.setRelationAmount(e.getTotalOrderAmount());
            relationBill.setBaseCurrencyAmount(e.getBaseCurrencyAmount());
            relationBill.setRelationCustomerId(e.getCurrencyId());
            relationBill.setRelationCurrency(e.getCurrencyName());
            relationBill.setApplyAmount(e.getBaseCurrencyAmount().subtract(applyAmount));
            totalAmount = totalAmount.add(relationBill.getApplyAmount());
            relationBill.setTax(e.getTax());
            relationBill.setIsPurExpense(true);
            relationBill.setOrgId(user.getOrgId());
            if (e.getSaleOrderId() != null) {
                relationBill.setSaleOrderId(e.getSaleOrderId());
                relationBill.setSaleOrderCode(e.getSaleOrderCode());
                relationBill.setSaleOrderType(e.getSaleOrderType());
            }
            relationBills.add(relationBill);
        }
        paymentApplyBill.setTotalAmount(totalAmount);
        paymentApplyBill.setRelationBillList(relationBills);
        return allOrdersValid;
    }

    /**
     * 更新采购订单收票状态，零金额订单保持无需收票。
     *
     * @param ids           采购订单ID列表
     * @param invoiceStatus 收票状态
     */
    public void updateInvoicingStatus(List<Long> ids, Integer invoiceStatus) {
        if (CollUtil.isEmpty(ids)) {
            return;
        }
        // 收票仅回写财务状态，订单是否完成由入库、付款入口判断，不检查收票状态。
        update(new LambdaUpdateWrapper<BizPurchaseOrderBase>()
                .in(BizPurchaseOrderBase::getOrderId, ids)
                .eq(BizPurchaseOrderBase::getTotalOrderAmount, BigDecimal.ZERO)
                .set(BizPurchaseOrderBase::getInvoiceStatus, FmsReceiptedInvoiceStatusEnum.NO_RECEIPT_REQUIRED.getStatus()));
        update(new LambdaUpdateWrapper<BizPurchaseOrderBase>()
                .in(BizPurchaseOrderBase::getOrderId, ids)
                .and(w -> w.ne(BizPurchaseOrderBase::getTotalOrderAmount, BigDecimal.ZERO)
                        .or().isNull(BizPurchaseOrderBase::getTotalOrderAmount))
                .set(BizPurchaseOrderBase::getInvoiceStatus, invoiceStatus));
    }

    /**
     * 获取用户请求的IP地址
     * <p>
     * 本方法首先尝试获取客户端的IP地址，如果获取到的IP地址是内部IP，则返回null，
     * 表示无法获取有效的地理位置信息如果获取到的IP地址不是内部IP，进一步尝试获取
     * IP地址对应的地理位置信息如果获取成功且城市信息不为空，则返回城市信息；
     * 否则，记录异常信息，并返回null
     *
     * @param httpRequest 用户请求的HttpServletRequest对象，用于获取请求的IP地址
     * @return 返回IP地址对应的城市信息字符串，如果无法获取有效信息，则返回null
     */
    public String getIpAddr(HttpServletRequest httpRequest) {
        // 获取客户端IP
        String ip = ServletUtil.getClientIP(httpRequest);
        // 检查IP是否为内部IP，如果是，则直接返回null
        if (IpAddressUtils.internalIp(ip)) {
            log.info("getIpAddr internalIp:{}", ip);
            return null;
        }
        try {
            // 根据IP获取地理位置信息
            IpLocation realAddress = IpAddressUtils.getRealAddressByIP(ip);
            // 检查获取到的地理位置信息是否有效，如果有效且城市信息不为空，则返回城市信息
            if (ObjectUtil.isNotNull(realAddress) && CharSequenceUtil.isNotBlank(realAddress.getCity())) {
                log.info("getIpAddr getCity:{},{}", ip, realAddress.getCity());
                return realAddress.getCity();
            }
        } catch (Exception e) {
            // 异常处理：记录获取IP地址信息时发生的异常
            log.error("get ip address exception", e);
        }
        // 如果无法获取有效信息或发生异常，则返回null
        log.info("getIpAddr otherwise:{},{}", ip);
        return null;
    }

    @Override
    public PrintModel getPrintData(Long orderId) {
        PrintContext printContext = PrintContextHolder.getContext();
        String versionStr = printContext != null ? printContext.getVersionStr() : null;
        Long version = versionStr != null ? Long.valueOf(versionStr.replace("V", "")) : null;
        Long versionId = null;
        if (version != null) {
            versionId = bizPurchaseOrderChangeService.getId(orderId, version);
        }
        // ---- 1. 按数据来源获取原始数据 ----
        final BizPurchaseOrderBase orderBase;
        final List<BizPurchaseOrderProduct> products;
        final BizPurchaseOrderFinance finance;
        final BizPurchaseOrderLogistics logistics;
        final BizPurchaseOrderTrade orderTrade;
        final List<BizCost> costs;

        if (version != null && versionId != null) {
            // === 版本数据：从版本快照表获取 ===
            BizPurchaseOrderRespVo snap = purchaseQueryService.findByVersionId(versionId);
            orderBase = BeanUtil.copyProperties(snap.getOrderBase(), BizPurchaseOrderBase.class);
            products = new ArrayList<>(purchaseQueryService.findAllProductsByVersionId(versionId));
            finance = snap.getOrderFinance() != null
                    ? snap.getOrderFinance() : new BizPurchaseOrderFinance();
            logistics = snap.getOrderLogistics() != null
                    ? snap.getOrderLogistics() : new BizPurchaseOrderLogistics();
            orderTrade = snap.getOrderTrades() != null
                    ? snap.getOrderTrades() : new BizPurchaseOrderTrade();
            costs = snap.getBizCosts();
        } else {
            // === 当前数据：从原表获取 ===
            orderBase = purchaseQueryService.checkAndGetOrder(orderId);
            products = purchaseQueryService.getPurchaseOrderProducts(orderId);

            // 财务
            List<BizPurchaseOrderFinance> financeList = financeService.list(
                    new LambdaQueryWrapper<BizPurchaseOrderFinance>()
                            .eq(BizPurchaseOrderFinance::getPurchaseId, orderId));
            if (financeList.size() > NumberConstants.ONE) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_FINANCE_INFO_EXCEPTION);
            }
            finance = CollUtil.isEmpty(financeList) ? new BizPurchaseOrderFinance() : financeList.get(0);

            // 物流
            List<BizPurchaseOrderLogistics> logisticsList = logisticsService.list(
                    new LambdaQueryWrapper<BizPurchaseOrderLogistics>()
                            .eq(BizPurchaseOrderLogistics::getPurchaseId, orderId));
            if (logisticsList.size() > NumberConstants.ONE) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_LOGISTICS_INFO_EXCEPTION);
            }
            logistics = CollUtil.isEmpty(logisticsList)
                    ? new BizPurchaseOrderLogistics() : logisticsList.get(0);

            // 交易
            List<BizPurchaseOrderTrade> tradeList = tradeService.list(
                    new LambdaQueryWrapper<BizPurchaseOrderTrade>()
                            .eq(BizPurchaseOrderTrade::getPurchaseId, orderId));
            if (tradeList.size() > NumberConstants.ONE) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_TRADE_INFO_EXCEPTION);
            }
            if (!CollUtil.isEmpty(tradeList)) {
                BizPurchaseOrderFinance finalFinance = finance;
                if (ObjectUtil.isNotNull(finalFinance.getPaymentClause())) {
                    setPaymentClauseAndDate(orderBase, finalFinance);
                }
            }
            orderTrade = CollUtil.isEmpty(tradeList) ? new BizPurchaseOrderTrade() : tradeList.get(0);
            costs = costService.getCostListByBillId(orderId);
        }

        // ---- 2. 如果有 paymentClause 则处理（版本路径补充执行） ----
        if (versionId != null && ObjectUtil.isNotNull(finance.getPaymentClause())) {
            setPaymentClauseAndDate(orderBase, finance);
        }

        // ---- 3. 统一组装打印模型 ----
        return buildPrintRespVo(orderBase, products, finance, logistics, orderTrade, costs);
    }

    /**
     * 统一组装打印响应模型（原始订单数据与版本快照均走此逻辑）
     *
     * @param orderBase  订单基础信息
     * @param products   产品列表（BizPurchaseOrderProductVersion 是其子类，可直接传入）
     * @param finance    财务信息
     * @param logistics  物流信息
     * @param orderTrade 交易信息
     * @param costs      费用列表
     * @return 打印响应模型
     */
    private BizPurchaseOrderPtRespVo buildPrintRespVo(BizPurchaseOrderBase orderBase,
                                                      List<BizPurchaseOrderProduct> products,
                                                      BizPurchaseOrderFinance finance,
                                                      BizPurchaseOrderLogistics logistics,
                                                      BizPurchaseOrderTrade orderTrade,
                                                      List<BizCost> costs) {
        BizPurchaseOrderPtRespVo respVo = new BizPurchaseOrderPtRespVo();

        // ---- 基础信息：日期格式化、大写金额、币种符号 ----
        if (ObjectUtil.isNotNull(orderBase.getOrderDate())) {
            orderBase.setFormatOrderDate(DateUtil.format(orderBase.getOrderDate(), DatePattern.NORM_DATE_PATTERN));
        }
        BizPurchaseOrderBasePrintRespVo orderBasePrintRespVo =
                BeanUtil.copyProperties(orderBase, BizPurchaseOrderBasePrintRespVo.class);
        if (Objects.nonNull(orderBasePrintRespVo.getTotalProductAmount())) {
            orderBasePrintRespVo.setTotalProductAmountInWords(
                    HtmlToPdfUtils.convertToChinese(orderBasePrintRespVo.getTotalProductAmount()));
            orderBasePrintRespVo.setTotalOrderAmountInWords(
                    HtmlToPdfUtils.convertToChinese(orderBasePrintRespVo.getTotalOrderAmount()));
        }
        Long currencyId = orderBase.getCurrencyId();
        if (currencyId != null) {
            MBaseData data = baseDataService.selectOneById(currencyId);
            orderBasePrintRespVo.setCurrencySymbol(Objects.nonNull(data) ? data.getCurrencySymbol() : "");
        }
        respVo.setOrderBase(orderBasePrintRespVo);

        // ---- 产品信息 ----
        respVo.setOrderProducts(buildPrintProductList(products));

        // ---- 供货商信息 ----
        if (ObjectUtil.isNotNull(orderBase.getSupplierId())) {
            BpSupplierArchivesDetails supplierDetails =
                    supplierArchivesDetailsMapper.selectOne(new LambdaQueryWrapper<BpSupplierArchivesDetails>()
                            .eq(BpSupplierArchivesDetails::getSupplierId, orderBase.getSupplierId()));
            respVo.setSupplierDetails(supplierDetails);
        }

        // ---- 财务信息 ----
        BizPurchaseOrderFinancePtVo financePtVo = new BizPurchaseOrderFinancePtVo();
        BeanUtil.copyProperties(finance, financePtVo);
        if (Objects.nonNull(finance.getTax())) {
            financePtVo.setTaxName("开票");
            if (Boolean.FALSE.equals(finance.getTax())) {
                financePtVo.setTaxName("不用开票");
            }
        }
        respVo.setOrderFinance(financePtVo);

        // ---- 物流信息 ----
        respVo.setOrderLogistics(logistics);

        // ---- 交易信息：日期格式化、补充条款默认值 ----
        if (ObjectUtil.isNotNull(orderTrade.getDeliveryDate())) {
            orderTrade.setFormatDeliveryDate(DateUtil.format(orderTrade.getDeliveryDate(), DatePattern.NORM_DATE_PATTERN));
        }
        if (StringUtils.isBlank(orderTrade.getReplenishClauseContent())) {
            orderTrade.setReplenishClauseContent(StrUtil.SLASH);
        }
        respVo.setOrderTrades(orderTrade);

        // ---- 费用信息 ----
        respVo.setBizCosts(costs);

        // ---- 用户/组织/状态信息 ----
        SecurityUserInfo user = SecurityUtil.getUser();
        respVo.setPrintOrgId(user.getOrgId());
        respVo.setPrintUserId(orderBase.getPreparedBy());
        respVo.setOrderFlowStatus(orderBase.getFlowState());
        respVo.setIsEnableApproval(BizCommonCheckUtils.isEnableApproval(orderBase.getInstanceId()));
        return respVo;
    }

    /**
     * 组装打印产品列表
     * <p>处理赠品行（赠品展开为独立行）、单价/金额为空补零、产品主图、包装数量计算</p>
     *
     * @param orderProducts 原始产品列表（BizPurchaseOrderProductVersion 是其子类，可直接传入）
     * @return 格式化后的打印产品列表
     */
    private List<BizPurchaseOrderProductPrintRespVo> buildPrintProductList(
            List<BizPurchaseOrderProduct> orderProducts) {
        List<BizPurchaseOrderProductPrintRespVo> productList =
                BeanUtil.copyToList(orderProducts, BizPurchaseOrderProductPrintRespVo.class);
        List<Long> pdIds = productList.stream()
                .map(BizPurchaseOrderProductPrintRespVo::getPdId).collect(Collectors.toList());
        Map<Long, String> pdMainImgPathMap = imgAlbumRelationService.selectPdMainImgPathMap(pdIds);
        ListIterator<BizPurchaseOrderProductPrintRespVo> iterator = productList.listIterator();
        while (iterator.hasNext()) {
            BizPurchaseOrderProductPrintRespVo product = iterator.next();
            // 赠品：展开为独立行，数量为赠品数量，单价/金额清零
            if (Objects.nonNull(product.getGiveawayNum())
                    && product.getGiveawayNum().compareTo(BigDecimal.ZERO) > 0) {
                BizPurchaseOrderProductPrintRespVo giveawayProduct = new BizPurchaseOrderProductPrintRespVo();
                BeanUtil.copyProperties(product, giveawayProduct);
                giveawayProduct.setPurchaseNum(product.getGiveawayNum());
                giveawayProduct.setUnitPrice(BigDecimal.ZERO);
                giveawayProduct.setOrderPrice(BigDecimal.ZERO);
                iterator.add(giveawayProduct);
            }
            // 防止多行产品缺值时单元格无边框
            if (product.getUnitPrice() == null) {
                product.setUnitPrice(BigDecimal.ZERO);
            }
            if (product.getOrderPrice() == null) {
                product.setOrderPrice(BigDecimal.ZERO);
            }
            product.setPdMainPath(pdMainImgPathMap.get(product.getPdId()));
        }
        // 数量去除末尾多余的零；计算包装数量
        productList.forEach(o -> {
            o.setPurchaseNumStr(Objects.nonNull(o.getPurchaseNum())
                    ? o.getPurchaseNum().stripTrailingZeros().toPlainString()
                    : BigDecimal.ZERO.toPlainString());
            if (Objects.nonNull(o.getPurchaseNum())
                    && o.getPurchaseNum().compareTo(BigDecimal.ZERO) > 0
                    && Objects.nonNull(o.getPackageCount())) {
                BigDecimal packageNum = o.getPurchaseNum();
                if (o.getPackageCount().compareTo(BigDecimal.ZERO) != 0) {
                    packageNum = o.getPurchaseNum().divide(o.getPackageCount(), 0, RoundingMode.UP);
                }
                o.setPackageNum(packageNum.intValue());
            }
        });
        return productList;
    }


    @Override
    public List<String> specialFields() {
        return Lists.newArrayList("");
    }

    @Override
    public String specialProcessingFields(JSONObject obj, String printKey) {
        return IBizPrintService.super.specialProcessingFields(obj, printKey);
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
        List<BizPurchaseOrderBase> manages = this.list(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                .in(BizPurchaseOrderBase::getOrderId, ids));
        for (BizPurchaseOrderBase info : manages) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(info.getOrderCode());
            model.setObjId(info.getOrderId());
            codes.add(model);
        }
        return codes;
    }

    /**
     * 母单修改反填子单数据
     *
     * @param id              母单id
     * @param purchaseOrderVo 修改参数对象
     * @param orderBase       母单基础信息
     */
    public void subOrderInfoHandle(Long id,
                                   BizPurchaseOrderVo purchaseOrderVo,
                                   BizPurchaseOrderBase orderBase,
                                   List<BizPurchaseOrderBase> subOrderBaseList) {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<Long> subIds = purchaseOrderVo.getSubIds();
        if (CollUtil.isEmpty(subIds)) {
            subIds = subOrderBaseList.stream().map(BizPurchaseOrderBase::getOrderId).toList();
        }
        // 同步子单与母单的产品单价
        List<BizPurchaseOrderProduct> masterOrderProductList = purchaseOrderVo.getPurchaseProductList();
        List<BizPurchaseOrderProduct> subOrderProducts = purchaseOrderProductService.findProductByOrderIds(subIds);
        syncSubAndMasterProductUnitPriceHandle(masterOrderProductList, orderBase, subOrderProducts);
        // 同步子单与母单的交货日期
        syncSubAndMasterDeliveryDate(purchaseOrderVo, subIds);
        // 同步子单与母单基础信息
        syncSubAndMasterBaseInfoHandle(id, orderBase, subOrderBaseList, user, subOrderProducts);
    }

    private void syncSubAndMasterProductUnitPriceHandle(List<BizPurchaseOrderProduct> purchaseProductList,
                                                        BizPurchaseOrderBase orderBase,
                                                        List<BizPurchaseOrderProduct> subOrderProducts) {
        if (CollUtil.isNotEmpty(purchaseProductList)) {
            purchaseProductList.forEach(i -> {
                for (BizPurchaseOrderProduct e : subOrderProducts) {
                    if (i.getPdId().equals(e.getPdId())) {
                        e.setUnitPrice(i.getUnitPrice());
                        if (Objects.nonNull(i.getUnitPrice()) && Objects.nonNull(e.getPurchaseNum())) {
                            e.setOrderPrice(i.getUnitPrice().multiply(e.getPurchaseNum()));
                        }
                        if (Objects.nonNull(e.getOrderPrice())) {
                            e.setBaseCurrencyProductAmount(CurrencyRateConvertUtil.newRuleConvertByFixedRate(orderBase.getCurrencyName(),
                                    e.getOrderPrice(), orderBase.getSubmitDateRate()));
                        }
                        if (Objects.nonNull(e.getUnitPrice())) {
                            e.setBaseCurrencyUnitPrice(CurrencyRateConvertUtil.newRuleConvertByFixedRate(orderBase.getCurrencyName(),
                                    e.getUnitPrice(), orderBase.getSubmitDateRate()));
                        }
                    }
                }
            });
            purchaseOrderProductService.updateBatchById(subOrderProducts);
        }
    }

    private void syncSubAndMasterBaseInfoHandle(Long id, BizPurchaseOrderBase orderBase,
                                                List<BizPurchaseOrderBase> subOrderBaseList, SecurityUserInfo user,
                                                List<BizPurchaseOrderProduct> subOrderProducts) {
        Map<Long, BigDecimal> subOrderPdTotalAmountMap = subOrderProducts.stream()
                .collect(Collectors.groupingBy(BizPurchaseOrderProduct::getPurchaseId,
                        Collectors.reducing(BigDecimal.ZERO, BizPurchaseOrderProduct::getOrderPrice, BigDecimal::add)));
        // 同步子单与母单基础信息
        subOrderBaseList.forEach(i -> {
            i.setSubmitDate(orderBase.getSubmitDate());
            i.setSubmitDateRate(orderBase.getSubmitDateRate());
            // 同步母单与子单的单据状态
            i.setOrderStatus(orderBase.getOrderStatus());
            // 同步母单与子单的审批状态
            i.setFlowState(orderBase.getFlowState());
            // 如果子单是系统制单，将制单人变更人当前登录人
            if (CommonConstants.SYSTEM_BY.equals(i.getPreparedBy())) {
                i.setPreparedBy(user.getUserId());
                i.setPreparedName(user.getCreateName());
            }
            // 设置子单标识
            i.setSubBill(Boolean.TRUE);
            // 设置母单id
            i.setMasterOrderId(id);
            // 重新计算子单产品总金额和订单总额
            BigDecimal pdTotalAmount = subOrderPdTotalAmountMap.get(i.getOrderId());
            i.setTotalProductAmount(pdTotalAmount);
            i.setTotalOrderAmount(i.getTotalExpensesAmount().add(pdTotalAmount));
            i.setBaseCurrencyAmount(CurrencyRateConvertUtil.newRuleConvertByFixedRate(orderBase.getCurrencyName(), i.getTotalOrderAmount(),
                    orderBase.getSubmitDateRate()));
        });
        // 更新子单基础信息
        updateBatchById(subOrderBaseList);
    }

    private void syncSubAndMasterDeliveryDate(BizPurchaseOrderVo purchaseOrderVo, List<Long> subOrderIds) {
        if (ObjectUtil.isNotNull(purchaseOrderVo.getPurchaseTradeVo())
                && ObjectUtil.isNotNull(purchaseOrderVo.getPurchaseTradeVo().getDeliveryDate())) {
            List<BizPurchaseOrderTrade> subOrderTrades = tradeService
                    .list(new LambdaQueryWrapper<BizPurchaseOrderTrade>()
                            .in(BizPurchaseOrderTrade::getPurchaseId, subOrderIds));
            if (CollUtil.isEmpty(subOrderTrades)) {
                tradeService.insertBatch(subOrderIds, purchaseOrderVo.getPurchaseTradeVo().getDeliveryDate(), null);
            } else {
                for (BizPurchaseOrderTrade e : subOrderTrades) {
                    e.setDeliveryDate(purchaseOrderVo.getPurchaseTradeVo().getDeliveryDate());
                }
                List<Long> subOrderTradesIds = subOrderTrades.stream().map(BizPurchaseOrderTrade::getPurchaseId).toList();
                tradeService.insertBatch(CollUtil.disjunction(subOrderTradesIds, subOrderIds).stream().toList(),
                        purchaseOrderVo.getPurchaseTradeVo().getDeliveryDate(), subOrderTrades);
            }
        }
    }

    public void pdInfoAndCostInfoAndSetTotalAmountHandle(BizPurchaseOrderVo purchaseOrderVo, Long id,
                                                         BizPurchaseOrderBaseVo orderBaseVo,
                                                         BizPurchaseOrderBase orderBase) {
        purchaseOrderProductService.insertBatch(id, orderBase, orderBaseVo.getCurrencyName(), purchaseOrderVo.getPurchaseProductList(), true);
        // 处理费用信息
        if (ObjectUtil.isNotNull(purchaseOrderVo.getCostManageVo())) {
            expenseInfoHandle(purchaseOrderVo.getCostManageVo(), id, orderBase);
        }
        // 计算订单总金额本位币值
        setBaseCurrency(CharSequenceUtil.isNotBlank(orderBase.getCurrencyName()), orderBase);
    }

    public void checkMergeAndSyncSubInfo(BizPurchaseOrderVo purchaseOrderVo, BizPurchaseOrderBase orderBase, Long id) {
        if (CollUtil.isNotEmpty(purchaseOrderVo.getSubIds())) {
            if (purchaseOrderVo.getSubIds().size() < NumberConstants.TWO) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_SUB_DEFICIENCY);
            }
            // 该单据是合并主单，设置合并标识
            orderBase.setPurchaseType(PurchaseTypeEnum.MERGE.getVal());
            orderBase.setSaleOrderType(BizSourceBillTypeEnum.MERGE.getValue());
            // 处理子单信息
            List<BizPurchaseOrderBase> subOrderBaseList = baseMapper.selectByIds(purchaseOrderVo.getSubIds());
            subOrderInfoHandle(id, purchaseOrderVo, orderBase, subOrderBaseList);
        }
    }

    public void checkIsTemp(BizPurchaseOrderVo purchaseOrderVo) {
//        if (Boolean.TRUE.equals(purchaseOrderVo.getIsTemp())) {
//            if (CollUtil.isNotEmpty(purchaseOrderVo.getSubIds())) {
//                throw new ServiceException(BusinessCenterErrorCode.MERGED_MAIN_DOCUMENT_NOT_ALLOWED_TO_BE_TEMPORARILY_SAVED);
//            }
//        }
        if (Objects.nonNull(purchaseOrderVo.getPurchaseBaseVo().getFollowerId())) {
            SysUser user = userQueryService.getById(purchaseOrderVo.getPurchaseBaseVo().getFollowerId());
            if (Objects.isNull(user) || Objects.equals(user.getUserStatus(), EnableDisableEnum.DISABLE.getValue())) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_BASE_ORDER_FOLLOWER_NOT_EXIST_OR_DISABLE);
            }
        }
    }

    /**
     * 采购订单关联信息处理
     *
     * @param purchaseOrderVo 参数对象
     * @param id              采购订单id
     */
    private void associationInfoProcess(BizPurchaseOrderVo purchaseOrderVo, Long id) {
        // 处理交易信息
        BizPurchaseOrderTrade orderTrade = new BizPurchaseOrderTrade();
        if (ObjectUtil.isNotNull(purchaseOrderVo.getPurchaseTradeVo())) {
            BeanUtils.copyProperties(purchaseOrderVo.getPurchaseTradeVo(), orderTrade);
        }
        orderTrade.setId(null);
        orderTrade.setPurchaseId(id);
        tradeService.save(orderTrade);
        // 处理财务信息
        BizPurchaseOrderFinance orderFinance = new BizPurchaseOrderFinance();
        if (ObjectUtil.isNotNull(purchaseOrderVo.getPurchaseFinanceVo())) {
            BeanUtils.copyProperties(purchaseOrderVo.getPurchaseFinanceVo(), orderFinance);
        }
        orderFinance.setId(null);
        orderFinance.setPurchaseId(id);
        financeService.save(orderFinance);
        // 处理付款计划
        if (CollUtil.isNotEmpty(purchaseOrderVo.getPurchasePaymentList())) {
            paymentPlanService.insertBatch(id, purchaseOrderVo.getPurchasePaymentList());
        }
        // 处理物流信息
        if (ObjectUtil.isNotNull(purchaseOrderVo.getPurchaseLogisticsVo())) {
            logisticsService.addLogisticsWithOrder(purchaseOrderVo.getPurchaseLogisticsVo(), id);
        }
        // 获取对应单据附件信息
        sysFileService.updateFileRelated(purchaseOrderVo.getFileReq(), id);
    }

    /**
     * 采购订单关联费用信息处理方法
     *
     * @param id 采购订单id
     */
    private void expenseInfoHandle(@NotNull BizCostManageVo costManageVo, Long id, BizPurchaseOrderBase orderBase) {
        costManageVo.setBillId(id);
        costManageVo.setBillType(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
        if (CollUtil.isNotEmpty(costManageVo.getAddCosts())) {
            List<@Valid BizCost> costs = costManageVo.getAddCosts();
            Date rateDate = ObjectUtil.defaultIfNull(orderBase.getSubmitDate(), orderBase.getCreateTime());
            totalCostAmountAndBaseCurrencyHandle(costs, orderBase.getCurrencyName(), orderBase.getSubmitDateRate(), rateDate);
        }
        costService.costManage(costManageVo);
    }

    private void relatedCostHandle(Long id, @NotNull BizPurchaseOrderVo purchaseOrderVo, BizPurchaseOrderBase orderBase) {
        if (ObjectUtil.isNotNull(purchaseOrderVo.getCostManageVo())) {
            BizCostManageVo costManageVo = purchaseOrderVo.getCostManageVo();
            costManageVo.setBillId(id);
            costManageVo.setBillType(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
            BigDecimal submitDateRate = purchaseOrderVo.getPurchaseBaseVo().getSubmitDateRate();
            Date rateDate = ObjectUtil.defaultIfNull(orderBase.getSubmitDate(), orderBase.getCreateTime());
            String fixedCurrency = ObjectUtil.defaultIfNull(purchaseOrderVo.getPurchaseBaseVo().getCurrencyName(),
                    orderBase.getCurrencyName());
            if (CollUtil.isNotEmpty(costManageVo.getAddCosts())) {
                // 处理费用总和和费用本位币
                List<@Valid BizCost> costs = costManageVo.getAddCosts();
                totalCostAmountAndBaseCurrencyHandle(costs, fixedCurrency, submitDateRate, rateDate);
            }
            if (CollUtil.isNotEmpty(costManageVo.getEditCosts())) {
                // 处理费用总和和费用本位币
                List<@Valid BizCost> costs = costManageVo.getEditCosts();
                totalCostAmountAndBaseCurrencyHandle(costs, fixedCurrency, submitDateRate, rateDate);
            }
            costService.costManage(costManageVo);
        }
    }

    /**
     * 判断单据是否可以修改
     *
     * @param orderBase 采购订单基础信息
     */
    public void operationValidityCheck(BizPurchaseOrderBase orderBase) {
        if (ObjectUtil.isNull(orderBase)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        commonEditCheckUtils.editCheck(orderBase.getOrderId(),
                orderBase.getOrderStatus(), orderBase.getInstanceId(), orderBase.getFlowState());
        // 单据状态为已作废不允许修改
        if (BizOrderStatusEnum.CANCELLED.getValue().equals(orderBase.getOrderStatus())) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_UPDATE);
        }
    }

    public void relatedInfoHandle(Long id, @NotNull BizPurchaseOrderVo purchaseOrderVo) {
        // 相关交易信息
        orderTradeHandle(id, purchaseOrderVo);
        // 相关财务信息
        orderFinanceHandle(id, purchaseOrderVo);
        // 相关付款计划
        orderPaymentPlanHandle(id, purchaseOrderVo);
        // 相关物流信息
        orderLogisticsHandle(id, purchaseOrderVo);
        // 附件
        orderAttachmentsHandle(id, purchaseOrderVo);
    }

    private void orderAttachmentsHandle(Long id, @NotNull BizPurchaseOrderVo purchaseOrderVo) {
        if (!sysFileService.updateFileRelated(purchaseOrderVo.getFileReq(), id)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_FILE_UPDATE_FALSE);
        }
    }

    private void orderLogisticsHandle(Long id, @NotNull BizPurchaseOrderVo purchaseOrderVo) {
        if (ObjectUtil.isNotNull(purchaseOrderVo.getPurchaseLogisticsVo())) {
            BizPurchaseOrderLogistics logistics =
                    logisticsService.getOne(new LambdaQueryWrapper<BizPurchaseOrderLogistics>()
                            .eq(BizPurchaseOrderLogistics::getPurchaseId, id));
            if (ObjectUtil.isNull(logistics)) {
                logistics = new BizPurchaseOrderLogistics();
                BeanUtils.copyProperties(purchaseOrderVo.getPurchaseLogisticsVo(), logistics);
                logistics.setPurchaseId(id);
                logisticsService.save(logistics);
            } else {
                BeanUtils.copyProperties(purchaseOrderVo.getPurchaseLogisticsVo(), logistics);
                logisticsService.updateById(logistics);
            }
        }
    }

    private void orderPaymentPlanHandle(Long id, @NotNull BizPurchaseOrderVo purchaseOrderVo) {
        paymentPlanService.deleteByPurchaseIds(Collections.singletonList(id));
        if (CollUtil.isNotEmpty(purchaseOrderVo.getPurchasePaymentList())) {
            // 更新相关费用信息
            paymentPlanService.insertBatch(id, purchaseOrderVo.getPurchasePaymentList());
        }
    }

    private void orderFinanceHandle(Long id, @NotNull BizPurchaseOrderVo purchaseOrderVo) {
        BizPurchaseOrderFinance oldFinances = financeService.getOne(new LambdaQueryWrapper<BizPurchaseOrderFinance>()
                .eq(BizPurchaseOrderFinance::getPurchaseId, id));
        if (ObjectUtil.isNull(oldFinances)) {
            oldFinances = new BizPurchaseOrderFinance();
            BeanUtils.copyProperties(purchaseOrderVo.getPurchaseFinanceVo(), oldFinances);
            oldFinances.setPurchaseId(id);
            financeService.save(oldFinances);
        } else {
            BeanUtils.copyProperties(purchaseOrderVo.getPurchaseFinanceVo(), oldFinances);
            financeService.updateById(oldFinances);
        }
    }

    private void orderTradeHandle(Long id, @NotNull BizPurchaseOrderVo purchaseOrderVo) {
        BizPurchaseOrderTrade oldTrades = tradeService.getOne(new LambdaQueryWrapper<BizPurchaseOrderTrade>()
                .eq(BizPurchaseOrderTrade::getPurchaseId, id));
        if (ObjectUtil.isNull(oldTrades)) {
            oldTrades = new BizPurchaseOrderTrade();
            BeanUtils.copyProperties(purchaseOrderVo.getPurchaseTradeVo(), oldTrades);
            oldTrades.setPurchaseId(id);
            tradeService.save(oldTrades);
        } else {
            BeanUtils.copyProperties(purchaseOrderVo.getPurchaseTradeVo(), oldTrades);
            tradeService.updateById(oldTrades);
        }
    }

    public void setProductInfoAndExpensesInfoAndSetOrderTotalAmount(Long id,
                                                                    BizPurchaseOrderVo purchaseOrderVo,
                                                                    BizPurchaseOrderBaseVo orderBaseVo,
                                                                    BizPurchaseOrderBase orderBase) {
        // 如果是新增，需要删除掉之前的产品信息快照
        if (Objects.equals(orderBase.getSaleOrderType(), BizSourceBillTypeEnum.NONE.getValue())) {
            List<BizPurchaseOrderProduct> purchaseOrderProducts = purchaseQueryService.getPurchaseOrderProducts(orderBase.getOrderId());
            List<Long> delSpuSnapshots = new ArrayList<>();
            List<Long> delSkuSnapshots = new ArrayList<>();
            for (BizPurchaseOrderProduct purchaseOrderProduct : purchaseOrderProducts) {
                delSpuSnapshots.add(purchaseOrderProduct.getSpuSnapshotId());
                delSkuSnapshots.add(purchaseOrderProduct.getSkuSnapshotId());
            }
            productSpuSnapshotService.deleteSnapshotByIds(delSpuSnapshots, delSkuSnapshots);
        }
        // 产品包装信息快照处理
        purchaseOrderProductService.packageHandle(id, purchaseOrderVo.getPurchaseProductList());
        purchaseOrderProductService.deleteByPurchaseId(Collections.singletonList(id), true);
        purchaseOrderProductService.insertBatch(id, orderBase, orderBaseVo.getCurrencyName(),
                purchaseOrderVo.getPurchaseProductList(), false);
        // 费用信息
        relatedCostHandle(id, purchaseOrderVo, orderBase);
        // 设置本位币
        setBaseCurrency(ObjectUtil.isNotNull(orderBase.getCurrencyName()), orderBase);
    }

    /**
     * 设置本位币
     *
     * @param isNull    币别是否为null
     * @param orderBase 采购订单基本信息
     */
    public void setBaseCurrency(boolean isNull, BizPurchaseOrderBase orderBase) {
        if (isNull) {
            BigDecimal baseCurrency =
                    CurrencyRateConvertUtil.newRuleConvertByFixedRate(orderBase.getCurrencyName(), orderBase.getTotalOrderAmount(),
                            orderBase.getSubmitDateRate());
            orderBase.setBaseCurrencyAmount(baseCurrency);
        }
    }

    /**
     * 处理打印订单中的单据编号和产品编码
     *
     * @param obj             json数据
     * @param orderCodeList   订单编号
     * @param productCodeList 产品编号
     */
    @Override
    public void dealPrintData(JSONObject obj, List<String> orderCodeList, List<String> productCodeList) {
        //出口订单
        if (obj.containsKey("本单数据源-基础信息")) {
            String orderCode = obj.getJSONObject("本单数据源-基础信息").getString("本单数据源-基础信息-单据编号");
            orderCodeList.add(orderCode);
        }
        if (obj.containsKey("本单数据源-产品信息")) {
            JSONArray products = obj.getJSONArray("本单数据源-产品信息");
            List<String> codeList = Lists.newArrayList();
            for (int i = 0; i < products.size(); i++) {
                JSONObject product = products.getJSONObject(i);
                codeList.add(product.getString("本单数据源-产品信息-产品编码"));
            }
            if (CollUtil.isNotEmpty(codeList)) {
                String productNo = String.join("|", codeList);

                productCodeList.add(productNo);
            }
        }
    }

    /**
     * 检查打印单据是否包含附件
     *
     * @param orderId 单据id
     * @return true：包含 ，false：不包含
     */
    @Override
    @SneakyThrows
    public CheckPrintDataAttachmentVo checkPrintDataAttachment(Long orderId) {
        CheckPrintDataAttachmentVo attachmentVo = new CheckPrintDataAttachmentVo();
        List<String> corruptFileNames = Lists.newArrayList();
        //获得主单对应附件
        List<BizFileResp> files = fileRelatedSearchService.getFullFileByObjId(orderId);
        //主单关联产品附件添加
        List<BizPurchaseOrderProduct> orderProducts = purchaseQueryService.getPurchaseOrderProducts(orderId);
        List<Long> pdIds = orderProducts.stream().map(BizPurchaseOrderProduct::getPdId).collect(Collectors.toList());
        List<BizFileResp> prodFiles = fileRelatedSearchService.queryFileRespByObj(pdIds, FileObjTypeEnum.RELEVANT_FILE.getObjType());
        if (CollUtil.isNotEmpty(prodFiles)) {
            files.addAll(prodFiles);
        }
        List<Boolean> isHasAttachmentList = Lists.newArrayList();
        for (BizFileResp fileResp : files) {
            //损坏的文件集合
            if (StringUtils.equalsAnyIgnoreCase("0.0KB", fileResp.getFileSize())) {
                corruptFileNames.add(fileResp.getFileRealName());
            } else {
                //预估打印后文件大小
                String fileRealName = fileCheckService.checkFileAndPdfPageNumber(fileResp);
                if (StringUtils.isNotEmpty(fileRealName)) {
                    corruptFileNames.add(fileRealName);
                    continue;
                }
                //判断是否有打印附件
                if (StringUtils.isNotEmpty(fileResp.getFileExt())) {
                    String ext = fileResp.getFileExt().toLowerCase();
                    if (!PrintExtEnum.checkValue(ext)) {
                        isHasAttachmentList.add(Boolean.FALSE);
                    } else {
                        isHasAttachmentList.add(Boolean.TRUE);
                    }
                } else {
                    String fileStoragePath = fileResp.getFileStoragePath();
                    String ext = JhStringUtil.getLastPartAfterDot(fileStoragePath);
                    if (!PrintExtEnum.checkValue(ext)) {
                        isHasAttachmentList.add(Boolean.FALSE);
                    } else {
                        isHasAttachmentList.add(Boolean.TRUE);
                    }
                }
            }
        }
        attachmentVo.setHasAttachment(isHasAttachmentList.contains(Boolean.TRUE));
        attachmentVo.setCorruptFileNames(corruptFileNames);
        return attachmentVo;
    }

    /**
     * 获得单据编号
     *
     * @param orderId 单据id
     * @return 单据编号
     */
    @Override
    public BizExcelPrintCodeAccountVo loadOrderCodeAndAccountId(Long orderId) {
        BizPurchaseOrderBase orderBase = purchaseQueryService.checkAndGetOrder(orderId);
        BizExcelPrintCodeAccountVo vo = new BizExcelPrintCodeAccountVo();
        vo.setOrderCode(orderBase.getOrderCode());
        vo.setCollectionAccountId(null);
        return vo;
    }

    /**
     * 获取打印/下载模板附件信息
     *
     * @param orderId            订单id
     * @param attachmentTypeEnum 附件类型
     * @return 附件信息
     */
    @Override
    public List<BizFileResp> getAttachment(Long orderId, AttachmentTypeEnum attachmentTypeEnum) {
        // 订单不存在
        BizPurchaseOrderBase orderBase = purchaseQueryService.checkAndGetOrder(orderId);
        List<BizFileResp> result = Lists.newArrayList();
        if (Objects.isNull(orderBase)) {
            return result;
        }
        switch (attachmentTypeEnum) {
            case DOCUMENT_ATTACHMENT -> result.addAll(getOrderAttachment(orderId));
            case PRODUCT_ASSOCIATION_FILE -> result.addAll(getOrderProductAttachment(orderId));
            case ALL -> {
                result.addAll(getOrderAttachment(orderId));
                result.addAll(getOrderProductAttachment(orderId));
            }
            default -> log.info("采购订单打印模板数据错误");
        }
        return result;
    }

    private List<BizFileResp> getOrderAttachment(Long orderId) {
        return fileRelatedSearchService.getFullFileByObjId(orderId);
    }

    /**
     * 获取产品关联文件
     *
     * @param orderId 订单id
     * @return 产品关联文件
     */
    private List<BizFileResp> getOrderProductAttachment(Long orderId) {
        // 根据采购订单id获取相关产品
        List<BizPurchaseOrderProduct> orderProducts = purchaseQueryService.getPurchaseOrderProducts(orderId);
        List<Long> pdIds = orderProducts.stream().map(BizPurchaseOrderProduct::getPdId).toList();
        return fileRelatedSearchService.queryFileRespByObj(pdIds, FileObjTypeEnum.RELEVANT_FILE.getObjType());
    }

    /**
     * 校验采购订单是否可生成工厂发货单
     *
     * @param id 采购订单ID
     * @return 结果
     * @throws ServiceException 采购单状态、入库草稿或可直发余量不满足生成条件时抛出
     */
    @OperationPermissionCheck(objClass = BizPurchaseOrderBase.class, ids = "#id")
    public BaseResult<Boolean> checkFactoryInvoice(Long id) {
        log.debug("校验采购单是否可生成工厂发货单，purchaseId={}", id);
        // 1. 检查采购单来源、状态及关联工厂单
        BizPurchaseOrderBase purchaseOrderBase = purchaseQueryService.checkAndGetOrder(id);
        if (BizSourceBillTypeEnum.NONE.getValue().equals(purchaseOrderBase.getSaleOrderType())) {
            throw new ServiceException(BusinessCenterErrorCode.NEWLY_ADDED_PURCHASE_ORDER_CANNOT_GENERATE_A_FACTORY_DELIVERY);
        }
        if (PurchaseTypeEnum.MERGE.getVal().equals(purchaseOrderBase.getPurchaseType())) {
            throw new ServiceException(BusinessCenterErrorCode.MERGED_PURCHASE_ORDERS_CANNOT_GENERATE_FACTORY_DELIVERY);
        }
        if (!BizOrderStatusEnum.EXECUTE.getValue().equals(purchaseOrderBase.getOrderStatus())) {
            throw new ServiceException(BusinessCenterErrorCode.CURRENT_PURCHASE_ORDER_STATUS_CONNOT_ALLOW_GENERATION_FACTORY_DELIVERY);
        }
        List<BizFactoryInvoiceOrder> noticeOrders = factoryInvoiceOrderService.list(new LambdaQueryWrapper<BizFactoryInvoiceOrder>()
                .eq(BizFactoryInvoiceOrder::getSourceOrderId, id)
                .in(BizFactoryInvoiceOrder::getOrderStatus, BizOrderStatusEnum.UN_COMPLETED.getValue(), BizOrderStatusEnum.EXECUTE.getValue()));
        if (CollUtil.isNotEmpty(noticeOrders)) {
            throw new ServiceException(BusinessCenterErrorCode
                    .PURCHASE_ORDER_WITH_UNPAID_FACTORY_DELIVERY_NOTES_CANNOT_BE_REGENERATED);
        }
        // 2. 检查入库草稿状态和可直发产品
        List<WmsEntryBase> entryBases = listFactoryInvoiceEntryDrafts(purchaseOrderBase.getOrderId());
        if (CollUtil.isEmpty(entryBases)) {
            throw new ServiceException(BusinessCenterErrorCode
                    .PURCHASE_ORDER_RECEIVED_INTO_WAREHOUSE_CANNOT_GENERATE_FACTORY_DELIVERY);
        }
        if (entryBases.stream().noneMatch(e -> Objects.equals(e.getInspectionStatus(), WmsInspectionStatusEnum.NO_INSPECTION.getValue())
                || Objects.equals(e.getInspectionStatus(), WmsInspectionStatusEnum.EMPTY.getValue()))) {
            throw new ServiceException(BusinessCenterErrorCode
                    .ENTRY_ORDER_OF_PURCHASE_SUBMITTED_FOR_INSPECTION_CANNOT_GENERATE_FACTORY_DELIVERY);
        }
        requireFactoryDirectQuantities(id, entryBases, purchaseQueryService.getPurchaseOrderProducts(id));
        log.debug("采购单通过工厂发货单生成预检，purchaseId={}", id);
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    private List<WmsEntryBase> listFactoryInvoiceEntryDrafts(Long purchaseId) {
        return wmsEntryBaseService.list(new LambdaQueryWrapper<WmsEntryBase>()
                .eq(WmsEntryBase::getSourceBillId, purchaseId)
                .eq(WmsEntryBase::getSourceBillType, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue())
                .eq(WmsEntryBase::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .eq(WmsEntryBase::getEntryType, WmsEntryTypeEnum.NORM.getEntryType()));
    }

    private Map<Long, BigDecimal> requireFactoryDirectQuantities(Long purchaseId, List<WmsEntryBase> entryBases,
                                                                List<BizPurchaseOrderProduct> purchaseProducts) {
        Map<Long, BigDecimal> quantities = factoryInvoiceOrderService.getNewFactoryDirectQuantities(entryBases, purchaseProducts);
        if (quantities.isEmpty()) {
            log.debug("采购单无可直发产品，purchaseId={}，入库草稿数={}，采购产品行数={}", purchaseId, entryBases.size(), purchaseProducts.size());
            throw new ServiceException(BusinessCenterErrorCode.PURCHASE_NO_REMAINING_FACTORY_DIRECT_QUANTITY);
        }
        return quantities;
    }

    /**
     * 生成工厂发货单数据
     *
     * @param purchaseId 采购订单ID
     * @return 结果
     * @throws ServiceException 当前采购单无可直发产品时抛出
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = BizPurchaseOrderBase.class, ids = "#purchaseId", statusColumn = "order_status")
    @OperationPermissionCheck(objClass = BizPurchaseOrderBase.class, ids = "#purchaseId")
    public BaseResult<BizFactoryInvoiceOrderDetailVo> generateFactoryInvoice(Long purchaseId) {
        log.debug("生成工厂发货单预填数据，purchaseId={}", purchaseId);
        // 1. 生成请求独立校验余量，覆盖预检后销售数量变化的情况
        BizPurchaseOrderBase purchaseOrderBase = purchaseQueryService.checkAndGetOrder(purchaseId);
        List<BizPurchaseOrderProduct> purchaseProducts = purchaseQueryService.getPurchaseOrderProducts(purchaseId);
        Map<Long, BigDecimal> directQuantities = requireFactoryDirectQuantities(purchaseId,
                listFactoryInvoiceEntryDrafts(purchaseId), purchaseProducts);
        List<BizPurchaseOrderProduct> directProducts = purchaseProducts.stream()
                .filter(product -> directQuantities.containsKey(product.getId())).toList();

        // 2. 组装当前可直发产品和工厂发货单预填信息
        Locale locale = UserLocaleContextHolder.getLocale();
        BizFactoryInvoiceOrderDetailVo noticeOrderDetailVo = new BizFactoryInvoiceOrderDetailVo();
        BizFactoryInvoiceOrder noticeOrder = new BizFactoryInvoiceOrder();
        // 预填主单 ID 用于关联返回给页面的产品行。
        noticeOrder.setNoticeId(IdWorker.getId());
        noticeOrder.setOrderTime(new Date());
        SecurityUserInfo user = SecurityUtil.getUser();
        noticeOrder.setCreateBy(user.getUserId());
        noticeOrder.setPreparedBy(user.getUserId());
        noticeOrder.setPreparedName(user.getRealName());
        noticeOrder.setCooperationBy(NumberConstants.LONG_ZERO);
        noticeOrder.setCreateTime(new Date());
        noticeOrder.setOrderStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        noticeOrder.setCustomerId(getCustomerId(purchaseOrderBase));
        noticeOrder.setSourceOrderId(purchaseOrderBase.getOrderId());
        noticeOrder.setSourceOrderCode(purchaseOrderBase.getOrderCode());
        noticeOrder.setPurchaseType(purchaseOrderBase.getPurchaseType());

        noticeOrder.setPurchaseTypeName(i18nConverter.convertConstant(PurchaseTypeEnum.getI18nKeyByValue(purchaseOrderBase.getPurchaseType()), locale));
        noticeOrder.setSourcePreparedBy(purchaseOrderBase.getPreparedBy());
        noticeOrder.setSourcePreparedName(purchaseOrderBase.getPreparedName());
        noticeOrder.setSupplierId(purchaseOrderBase.getSupplierId());
        noticeOrder.setSupplierName(purchaseOrderBase.getSupplierName());
        noticeOrder.setSupplierId(purchaseOrderBase.getSupplierId());
        if (Objects.nonNull(purchaseOrderBase.getSaleOrderId())) {
            Long saleFollowerId = followerOrderService.getSaleFollowerId(purchaseOrderBase.getSaleOrderId(),
                    purchaseOrderBase.getSaleOrderType(), BizSourceBillTypeEnum.FACTORY_INVOICE_SHEET.getValue());
            noticeOrder.setFollowerId(saleFollowerId);
            noticeOrder.setFollowerName(userQueryService.getUserName(saleFollowerId));
        }
        noticeOrderDetailVo.setFactoryInvoiceOrder(noticeOrder);
        List<Long> pdIds = directProducts.stream().map(BizPurchaseOrderProduct::getPdId).distinct().toList();
        Map<Long, String> pdImgAlbumRelationMap = imgAlbumRelationService.selectPdMainImgPathMap(pdIds);
        noticeOrderDetailVo.setOrderProducts(CollUtil.trans(directProducts, purchaseProduct -> {
            BizFactoryInvoiceProduct p = new BizFactoryInvoiceProduct();
            BeanUtil.copyProperties(purchaseProduct, p);
            p.setNoticeId(noticeOrder.getNoticeId());
            // 预填产品行 ID 用于页面组装装箱分组与产品的关联。
            p.setReceiptProductId(IdWorker.getId());
            p.setPdMainPath(pdImgAlbumRelationMap.getOrDefault(purchaseProduct.getPdId(), StringUtils.EMPTY));
            p.setSaleId(purchaseOrderBase.getSaleOrderId());
            p.setSaleCode(purchaseOrderBase.getSaleOrderCode());
            p.setSaleType(purchaseOrderBase.getSaleOrderType());
            p.setSaleCreateName(purchaseOrderBase.getSaleOrderBy());
            if (Objects.isNull(purchaseProduct.getGiveawayNum())) {
                purchaseProduct.setGiveawayNum(BigDecimal.ZERO);
            }
            if (Objects.isNull(purchaseProduct.getPurchaseNum())) {
                purchaseProduct.setPurchaseNum(BigDecimal.ZERO);
            }
            p.setPurchaseNum(purchaseProduct.getPurchaseNum().add(purchaseProduct.getGiveawayNum()));
            p.setUnEntryNum(directQuantities.get(purchaseProduct.getId()));
            p.setExpectNum(BigDecimal.ZERO);
            return p;
        }).stream().toList());
        // 复制销售订单运输方案
        dealFactoryInvoiceTransPlan(purchaseOrderBase, noticeOrder, noticeOrderDetailVo);
        // 唛头
        noticeOrderDetailVo.setMark(exportOrderBaseService.getMarkById(purchaseOrderBase.getSaleOrderId()));
        log.debug("工厂发货单预填完成，purchaseId={}，可直发产品行数={}", purchaseId, directProducts.size());
        return BaseResult.ofSuccess(noticeOrderDetailVo);
    }

    private void dealFactoryInvoiceTransPlan(BizPurchaseOrderBase purchaseOrderBase, BizFactoryInvoiceOrder noticeOrder, BizFactoryInvoiceOrderDetailVo noticeOrderDetailVo) {
        //获取销售订单下挂所有运输方案卡片
        List<BizOrderTransPlanCard> transPlansCards = transPlanService.getTransPlanBySaleId(purchaseOrderBase.getSaleOrderId(), false)
                .stream().filter(p -> Objects.nonNull(p.getCardId())).toList();
        //如果运输方案卡片为空，则需要前端处理新增方案卡片
        if (CollUtil.isEmpty(transPlansCards)) {
            return;
        }
        //获取最新运输方案卡片
        List<BizOrderTransPlanCard> saleOrderTransPlanCards = transPlansCards.stream().filter(c -> Objects.equals(c.getBillType(), BizSourceBillTypeEnum.EXPORT_ORDER.getValue())
                || Objects.equals(c.getBillType(), BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())).collect(Collectors.toList());
        if (CollUtil.isNotEmpty(saleOrderTransPlanCards)) {
            BizOrderTransPlanCard planCard = saleOrderTransPlanCards.get(0);
            // 复制销售订单的运输方案
            // 2025-03-18按照需求修改为全部复制一份，不再继承
            planCard.setBillCode(null);
            BizOrderTransPlanCard card = BeanUtil.copyProperties(planCard, BizOrderTransPlanCard.class);
            card.setCardId(null);
            card.setIsFromSaleOrder(Boolean.TRUE);
            card.setIsSaleOrderModifiable(Boolean.TRUE);
            card.setBillId(noticeOrder.getNoticeId());
            card.setBillType(BizSourceBillTypeEnum.FACTORY_INVOICE_SHEET.getValue());
            List<BizOrderTransPlan> orderTransPlans = card.getTransPlans();
            if (CollUtil.isNotEmpty(orderTransPlans)) {
                // 2506迭代按照需求复制运输方案卡片 规则如下
                // 1. 工厂发货单复制运输方案时进行判断：
                //     上游销售订单为出口订单时，复制地址标签-客户地址以外的其他地址；可为空；
                //     上游销售订单为内销订单时，复制所有运输方案；可为空
                if (Objects.equals(purchaseOrderBase.getSaleOrderType(), BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
                    orderTransPlans = orderTransPlans.stream()
                            .filter(tran -> !Objects.equals(tran.getTransportationModeId(), BizSchemeNameEnum.CUSTOMER_SHIPPING_ADDRESS.getValue())).collect(Collectors.toList());
                }
                orderTransPlans.forEach(t -> {
                    t.setCardId(null);
                    t.setId(null);
                    t.setParcelIdStr(null);
                });
                card.setTransPlans(orderTransPlans);
            }
            noticeOrderDetailVo.setTransPlanCard(card);
        }
    }

    private Long getCustomerId(BizPurchaseOrderBase purchaseOrderBase) {
        Long customerId = null;
        if (Objects.equals(purchaseOrderBase.getSaleOrderType(), BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())) {
            BizDomesticOrderBase saleOrder = domesticOrderBaseService.checkAndGetOrder(purchaseOrderBase.getSaleOrderId());
            customerId = saleOrder.getCustomerId();
        } else if (Objects.equals(purchaseOrderBase.getSaleOrderType(), BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
            BizExportOrderBase saleOrder = exportOrderBaseService.checkAndGetOrder(purchaseOrderBase.getSaleOrderId());
            customerId = saleOrder.getCustomerId();
        } else if (Objects.equals(purchaseOrderBase.getSaleOrderType(), BizSourceBillTypeEnum.GIVEAWAY_ORDER.getValue())) {
            BizGiveawayOrderBase saleOrder = giveawayOrderBaseService.getById(purchaseOrderBase.getSaleOrderId());
            customerId = saleOrder.getCustomerId();
        }
        return customerId;
    }

    public DownListVo getBpIdByOrderId(Long moduleId) {
        return getBaseMapper().getBpIdByOrderId(moduleId);
    }

    public BaseResult<BizPurchaseOrderFinanceVo> getSupplierPayment(BizPurchaseSupplierPaymentVo supplierPaymentVo) {
        // 获取供货商档案详细信息
        BpSupplierArchivesDetails archivesDetails = supplierArchivesDetailsMapper
                .selectOne(new LambdaQueryWrapper<BpSupplierArchivesDetails>()
                        .eq(BpSupplierArchivesDetails::getSupplierId, supplierPaymentVo.getSupplierId())
                        .eq(BpSupplierArchivesDetails::getPaymentClause, supplierPaymentVo.getPaymentClause()));

        BizPurchaseOrderFinanceVo orderFinanceVo = new BizPurchaseOrderFinanceVo();
        if (Objects.nonNull(archivesDetails)) {
            BeanUtils.copyProperties(archivesDetails, orderFinanceVo);
        }
        return BaseResult.ofSuccess(orderFinanceVo);
    }

    public List<Long> listSupplierIdsByPurchaseIds(List<Long> relationIds) {
        return baseMapper.listSupplierIdsByPurchaseIds(relationIds);
    }

    public void clearSubmitDate(Long formId) {
        baseMapper.clearSubmitDate(formId);
    }

    public List<BizPurchaseInfosForSaleProfitDTO> selectSupplierBySaleIds(List<Long> saleIds) {
        return baseMapper.selectSupplierBySaleIds(saleIds);
    }

    public List<BizPurchaseInfosForSaleProfitDTO> selectSupplierCostsBySaleIds(List<Long> saleIds) {
        return baseMapper.selectSupplierCostsBySaleIds(saleIds);
    }

    /**
     * 通过上游单据id查询下游采购订单
     *
     * @param sourceOrderId 上游单据id
     * @return #{@return BizPurchaseOrderBase}
     */
    public List<BizPurchaseOrderBase> getPurchaseOrderBySourceOrderId(Long sourceOrderId) {
        LambdaQueryWrapper<BizPurchaseOrderBase> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BizPurchaseOrderBase::getSourceOrderId, sourceOrderId);
        wrapper.ne(BizPurchaseOrderBase::getOrderStatus, BizOrderStatusEnum.CANCELLED.getValue());
        wrapper.ne(BizPurchaseOrderBase::getOrderStatus, BizOrderStatusEnum.CLOSED.getValue());
        return super.list(wrapper);
    }

    /**
     * 通过多个上游单据id批量查询下游采购订单
     *
     * @param sourceOrderIds 上游单据id集合
     * @return #{@return BizPurchaseOrderBase}
     */
    public List<BizPurchaseOrderBase> getPurchaseOrderBySourceOrderIds(List<Long> sourceOrderIds) {
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return Lists.newArrayList();
        }
        LambdaQueryWrapper<BizPurchaseOrderBase> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(BizPurchaseOrderBase::getSourceOrderId, sourceOrderIds);
        wrapper.ne(BizPurchaseOrderBase::getOrderStatus, BizOrderStatusEnum.CANCELLED.getValue());
        wrapper.ne(BizPurchaseOrderBase::getOrderStatus, BizOrderStatusEnum.CLOSED.getValue());
        return super.list(wrapper);
    }

    /**
     * 通过上游单据id查询下游采购订单
     *
     * @param sourceOrderId 上游单据id
     * @return #{@return BizPurchaseOrderBase}
     */
    public List<BizPurchaseOrderBase> getPurchaseBySourceOrderId(Long sourceOrderId) {
        LambdaQueryWrapper<BizPurchaseOrderBase> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BizPurchaseOrderBase::getSourceOrderId, sourceOrderId);
        return super.list(wrapper);
    }

    /**
     * 采购订单变更已完成
     *
     * @param orderIds 采购订单id集合
     */
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.PURCHASE_ORDER, operateType = BizOrderOperateTypeEnum.COMPLETE_ORDER, ids = "#orderIds")
    public void completePurchaseOrder(List<Long> orderIds) {
        if (CollUtil.isEmpty(orderIds)) {
            return;
        }
        update(new LambdaUpdateWrapper<BizPurchaseOrderBase>()
                .set(BizPurchaseOrderBase::getUpdateBy, SecurityUtil.getUser().getUserId())
                .set(BizPurchaseOrderBase::getUpdateTime, new Date())
                .set(BizPurchaseOrderBase::getOrderStatus, BizOrderStatusEnum.COMPLETED.getValue())
                .in(BizPurchaseOrderBase::getOrderStatus,
                        BizOrderStatusEnum.EXECUTE.getValue(), BizOrderStatusEnum.COMPLETED.getValue())
                .in(BizPurchaseOrderBase::getOrderId, orderIds));
    }

    /**
     * 采购订单变更已完成
     *
     * @param orderIds 采购订单id集合
     */
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.PURCHASE_ORDER, operateType = BizOrderOperateTypeEnum.COMPLETE_ORDER, ids = "#orderIds")
    public void completePurchaseOrderByWrapper(LambdaUpdateWrapper<BizPurchaseOrderBase> wrapper, Set<Long> orderIds) {
        if (CollUtil.isEmpty(orderIds)) {
            return;
        }
        update(wrapper);
    }

    /**
     * 获取pcs提交参数
     *
     * @param purchaseOrderVo      采购订单
     * @param orderId              订单id
     * @param bizPurchaseOrderBase 采购订单
     * @return pcs提交参数
     */
    private PcsSubmitParam getPcsSubmitParam(BizPurchaseOrderVo purchaseOrderVo, Long orderId, BizPurchaseOrderBase bizPurchaseOrderBase) {
        PcsSubmitParam p = new PcsSubmitParam();
        p.setModelId(purchaseOrderVo.getPurchaseBaseVo().getInstanceId());
        p.setFormId(orderId);
        p.setFormCode(bizPurchaseOrderBase.getOrderCode());
        p.setPreparedBy(bizPurchaseOrderBase.getPreparedBy());
        p.setPreparedName(bizPurchaseOrderBase.getPreparedName());
        p.setBillDate(bizPurchaseOrderBase.getOrderDate());
        p.setBillType(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
        p.setBizFormData(bizPurchaseOrderBase);
        return p;
    }

    /**
     * 根据供货计划单查询对应采购订单和入库单信息
     *
     * @param sourceOrderIds 来源单据 ID 集合
     * @return #{@link List<BizPurchaseEntryTraceVo>}
     */
    public List<BizPurchaseEntryTraceVo> getPurchaseEntriesBySourceOrderIds(List<Long> sourceOrderIds) {
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return List.of();
        }
        List<BizPurchaseEntryTraceVo> purchaseEntryBySourceOrderId = baseMapper.getPurchaseEntriesBySourceOrderIds(sourceOrderIds);
        bizLabelService.setLabelByObjIds(purchaseEntryBySourceOrderId,
                BizPurchaseEntryTraceVo::getOrderId, BizLabelTypeEnum.ORDER_LABEL.getType(), "labels");
        return purchaseEntryBySourceOrderId;
    }

    /**
     * 根据销售订单查询是否有合并采购订单
     *
     * @param saleId 销售订单id
     * @return 是否有合并的采购订单
     */
    public boolean checkPurchaseOrderIsMerge(Long saleId) {
        // 如果有采购订单则校验采购订单是否合并
        List<BizPurchaseOrderBase> purchaseOrderBases = list(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                .eq(BizPurchaseOrderBase::getSaleOrderId, saleId));
        if (CollUtil.isNotEmpty(purchaseOrderBases)) {
            return purchaseOrderBases.stream().anyMatch(i -> Boolean.TRUE.equals(i.getSubBill()));
        }
        return false;
    }

    /**
     * 修改 协作人
     *
     * @param reqVo 修改信息
     * @return 修改结果
     */
    public BaseResult<Object> updateBatchCoordinator(BizPurchaseOrderCoordinatorReqVo reqVo) {
        List<Long> idList = Lists.newArrayList();
        if (reqVo.getEditType().equals(NumberConstants.ONE)) {
            if (CollUtil.isEmpty(reqVo.getOrderIds())) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_CANCEL_VOID_NUMBER_ERROR);
            }
            // 根据订单id获取订单信息
            List<BizPurchaseOrderBase> orderBaseList = listByIds(reqVo.getOrderIds());
            for (BizPurchaseOrderBase base : orderBaseList) {
                idList.add(base.getOrderId());
            }
        } else {
            BizPurchaseOrderReqVo orderSelVo = reqVo.getReqVo();
            setData(orderSelVo);
            Page<BizPurchaseOrderListVo> page = new Page<>(NumberConstants.INTEGER_ONE, Integer.MAX_VALUE);
            Page<BizPurchaseOrderListVo> purchaseOrderPage = baseMapper.findList(page, orderSelVo);
            for (BizPurchaseOrderListVo r : purchaseOrderPage.getRecords()) {
                idList.add(r.getOrderId());
            }
        }
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofSuccess();
        }
        return QuickSqlUtil.updateBatchCoordinator(baseMapper, idList, reqVo.getCooperationBy(), ColumnUtil.getFieldNameToUnderlineCase(BizPurchaseOrderBase::getOrderId));
    }

    /**
     * 付款单红冲处理关联采购订单逻辑
     *
     * @param purchaseOrderIds 采购订单ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void paymentBillWriteOffProcessLogic(List<Long> purchaseOrderIds) {
        // 根据采购订单ID查询采购订单信息
        List<BizPurchaseOrderBase> purchaseOrderBases = listByIds(purchaseOrderIds);
        if (CollUtil.isEmpty(purchaseOrderBases)) {
            return;
        }

        // 零金额订单不依赖付款事实，记录原单据状态，红冲后不能因无付款记录回退。
        Map<Long, Integer> zeroAmountOrderStatuses = purchaseOrderBases.stream()
                .filter(i -> i.getTotalOrderAmount() != null && i.getTotalOrderAmount().compareTo(BigDecimal.ZERO) == 0)
                .collect(Collectors.toMap(BizPurchaseOrderBase::getOrderId, BizPurchaseOrderBase::getOrderStatus));
        Map<Long, BizPurchaseOrderBase> purchaseOrderMap = purchaseOrderBases.stream()
                .collect(Collectors.toMap(BizPurchaseOrderBase::getOrderId, Function.identity(), (v1, v2) -> v1));

        List<Long> purchaseIds = purchaseOrderBases.stream().map(BizPurchaseOrderBase::getOrderId).toList();
        // 根据采购订单对应的关联付款申请单中的订单信息
        List<FmsApplyBillRelationOrder> relationOrders = applyRelationBillService.list(new LambdaQueryWrapper<FmsApplyBillRelationOrder>()
                .in(FmsApplyBillRelationOrder::getRelationId, purchaseIds)
                .eq(FmsApplyBillRelationOrder::getActualPaymentStatus, 1)
                .ne(FmsApplyBillRelationOrder::getIsCancel, BizOrderIsCancelEnum.CANCEL.getValue()));


        List<BizPurchaseOrderBase> unPaid = new ArrayList<>();
        List<BizPurchaseOrderBase> partialPayment = new ArrayList<>();
        // 获取所有付款申请单的付款状态
        if (CollUtil.isNotEmpty(relationOrders)) {
            List<Long> paymentApplyIds = relationOrders.stream().map(FmsApplyBillRelationOrder::getBillId).filter(Objects::nonNull).toList();
            // 已付款的付款申请单
            List<FmsPaymentApplyBillBase> fmsPaymentApplyBillBases = paymentApplyBillService.list(new LambdaQueryWrapper<FmsPaymentApplyBillBase>()
                    .eq(FmsPaymentApplyBillBase::getPaymentStatus, FmsPaymentStatusEnum.PAID.getVal())
                    .ne(FmsPaymentApplyBillBase::getSourceBillType, BizSourceBillTypeEnum.NONE.getValue())
                    .in(FmsPaymentApplyBillBase::getBillId, paymentApplyIds));
            if (CollUtil.isEmpty(fmsPaymentApplyBillBases)) {
                // 如果没有已付款的付款申请单，则所有的采购订单都属于 未付款
                purchaseOrderBases.forEach(i -> {
                    i.setPaymentStatus(FmsPaymentStatusEnum.UNPAID.getVal());
                    if (Objects.equals(i.getOrderStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
                        i.setOrderStatus(BizOrderStatusEnum.EXECUTE.getValue());
                    }
                    unPaid.add(i);
                });
            } else {
                List<Long> paidPaymentApplyIds = fmsPaymentApplyBillBases.stream().map(FmsPaymentApplyBillBase::getBillId).toList();
                List<FmsApplyBillRelationOrder> paidRelationOrders = relationOrders.stream()
                        .filter(i -> paidPaymentApplyIds.contains(i.getBillId())).toList();
                Map<Long, List<FmsApplyBillRelationOrder>> paidRelationOrderMap = paidRelationOrders.stream()
                        .collect(Collectors.groupingBy(FmsApplyBillRelationOrder::getRelationId));
                purchaseOrderMap.forEach((k, v) -> {
                    if (paidRelationOrderMap.containsKey(k)) {
                        v.setPaymentStatus(FmsPaymentStatusEnum.PARTIAL_PAYMENT.getVal());
                        if (Objects.equals(v.getOrderStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
                            v.setOrderStatus(BizOrderStatusEnum.EXECUTE.getValue());
                        }
                        partialPayment.add(v);
                    } else {
                        v.setPaymentStatus(FmsPaymentStatusEnum.UNPAID.getVal());
                        if (Objects.equals(v.getOrderStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
                            v.setOrderStatus(BizOrderStatusEnum.EXECUTE.getValue());
                        }
                        unPaid.add(v);
                    }
                });
            }
        } else {
            // 如果没有已付款的付款申请单，则所有的采购订单都属于 未付款
            purchaseOrderBases.forEach(i -> {
                i.setPaymentStatus(FmsPaymentStatusEnum.UNPAID.getVal());
                if (Objects.equals(i.getOrderStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
                    i.setOrderStatus(BizOrderStatusEnum.EXECUTE.getValue());
                }
                unPaid.add(i);
            });
        }

        // 上述普通订单红冲规则保持不变；零金额订单恢复无需付款及原单据状态。
        purchaseOrderBases.forEach(i -> {
            if (zeroAmountOrderStatuses.containsKey(i.getOrderId())) {
                i.setPaymentStatus(FmsPaymentStatusEnum.NO_PAYMENT_REQUIRED.getVal());
                i.setOrderStatus(zeroAmountOrderStatuses.get(i.getOrderId()));
            }
        });
        if (CollUtil.isNotEmpty(unPaid)) {
            updateBatchById(unPaid);
        }
        if (CollUtil.isNotEmpty(partialPayment)) {
            updateBatchById(partialPayment);
        }

        // 子单处理母单逻辑添加，所有子单已完成->母单已完成，子单状态不同->母单执行中
        // 过滤出所有子单
        List<BizPurchaseOrderBase> subPurchaseOrderBases = purchaseOrderBases.stream()
                .filter(i -> Boolean.TRUE.equals(i.getSubBill()))
                .toList();
        if (CollUtil.isNotEmpty(subPurchaseOrderBases)) {
            //查询出对应的母单id列表
            List<Long> masterOrderIds = subPurchaseOrderBases.stream().map(BizPurchaseOrderBase::getMasterOrderId).distinct().toList();
            // 查询母单下所有的子单
            List<BizPurchaseOrderPageVo> allSubOrders = baseMapper.querySubOrderByParentOrderIds(masterOrderIds);
            if (CollUtil.isNotEmpty(allSubOrders)) {
                List<Long> executeIds = new ArrayList<>();
                List<Long> completeIds = new ArrayList<>();
                Map<Long, List<BizPurchaseOrderPageVo>> orderSubListMap = allSubOrders.stream().collect(Collectors.groupingBy(BizPurchaseOrderPageVo::getMasterOrderId));
                for (Map.Entry<Long, List<BizPurchaseOrderPageVo>> longListEntry : orderSubListMap.entrySet()) {
                    Long masterOrderId = longListEntry.getKey();
                    List<BizPurchaseOrderPageVo> subOrders = longListEntry.getValue();

                    // 1. 提取所有子单的状态（先过滤状态为空的异常情况）
                    List<Integer> distinctCoreStatuses = subOrders.stream()
                            .map(BizPurchaseOrderPageVo::getOrderStatus)
                            .filter(Objects::nonNull)
                            .filter(status -> status.equals(BizOrderStatusEnum.EXECUTE.getValue())
                                    || status.equals(BizOrderStatusEnum.COMPLETED.getValue()))
                            .distinct().toList();

                    if (CollUtil.isNotEmpty(distinctCoreStatuses) && distinctCoreStatuses.size() > 1) {
                        executeIds.add(masterOrderId);
                    } else if (CollUtil.isNotEmpty(distinctCoreStatuses) && distinctCoreStatuses.size() == 1) {
                        Integer soleStatus = distinctCoreStatuses.iterator().next();
                        if (soleStatus.equals(BizOrderStatusEnum.COMPLETED.getValue())) {
                            completeIds.add(masterOrderId);
                        } else if (soleStatus.equals(BizOrderStatusEnum.EXECUTE.getValue())) {
                            executeIds.add(masterOrderId);
                        }
                    }
                }

                // 更新「已完成」母单
                if (CollUtil.isNotEmpty(completeIds)) {
                    baseMapper.update(
                            new LambdaUpdateWrapper<BizPurchaseOrderBase>()
                                    .set(BizPurchaseOrderBase::getOrderStatus, BizOrderStatusEnum.COMPLETED.getValue())
                                    .set(BizPurchaseOrderBase::getUpdateBy, SecurityUtil.getUser().getUserId())
                                    .set(BizPurchaseOrderBase::getUpdateTime, new Date())
                                    .in(BizPurchaseOrderBase::getOrderStatus,
                                            BizOrderStatusEnum.EXECUTE.getValue(), BizOrderStatusEnum.COMPLETED.getValue())
                                    .in(BizPurchaseOrderBase::getOrderId, completeIds)
                    );
                }

                // 更新「执行中」母单
                if (CollUtil.isNotEmpty(executeIds)) {
                    baseMapper.update(
                            new LambdaUpdateWrapper<BizPurchaseOrderBase>()
                                    .set(BizPurchaseOrderBase::getOrderStatus, BizOrderStatusEnum.EXECUTE.getValue())
                                    .set(BizPurchaseOrderBase::getUpdateBy, SecurityUtil.getUser().getUserId())
                                    .set(BizPurchaseOrderBase::getUpdateTime, new Date())
                                    .in(BizPurchaseOrderBase::getOrderStatus,
                                            BizOrderStatusEnum.EXECUTE.getValue(), BizOrderStatusEnum.COMPLETED.getValue())
                                    .in(BizPurchaseOrderBase::getOrderId, executeIds)
                    );
                }
            }
        }
    }

    /**
     * 计算采购订单的付款状态
     * <p>
     * 通过 listTotalApplyAmountByRelationIds 查询该订单所有已付款申请单的金额之和，
     * 与订单总金额比对来判断付款状态：
     * - 原币订单金额为零 → NO_PAYMENT_REQUIRED（无需付款）
     * - 非零订单无已付款记录 → UNPAID（未付款）
     * - 已付款金额 = 订单金额 → PAID（已付款）
     * - 已付款金额 < 订单金额 → PARTIAL_PAYMENT（部分付款）
     * </p>
     *
     * @param orderId                 采购订单ID
     * @param totalOrderAmount        当前订单原币总金额，零金额不参与付款记录比对
     * @param totalBaseCurrencyAmount 当前订单本位币总金额
     * @return 付款状态值 {@link FmsPaymentStatusEnum}
     */
    public Integer calculatePaymentStatus(Long orderId, BigDecimal totalOrderAmount, BigDecimal totalBaseCurrencyAmount) {
        // 原币金额为零才无需付款，不能将汇率换算舍入后的零值当作零金额订单。
        if (totalOrderAmount != null && totalOrderAmount.compareTo(BigDecimal.ZERO) == 0) {
            return FmsPaymentStatusEnum.NO_PAYMENT_REQUIRED.getVal();
        }
        // 查询该订单所有已付款申请单的申请总金额（与 editPaymentApplyBillPaymentStatus 逻辑一致）
        List<FmsApplyBillRelationOrder> result = applyRelationBillService.getBaseMapper()
                .listTotalApplyAmountByRelationIds(
                        Collections.singletonList(orderId),
                        BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
        if (CollUtil.isEmpty(result)) {
            return FmsPaymentStatusEnum.UNPAID.getVal();
        }
        // 因为上面查询是汇总所有已付款申请单的金额，所以结果列表只有一个元素
        FmsApplyBillRelationOrder order = result.get(0);
        if (totalBaseCurrencyAmount == null || order.getApplyAmount() == null) {
            return FmsPaymentStatusEnum.UNPAID.getVal();
        }
        // applyAmount = 所有已付款申请单的金额之和
        // relationAmount = 订单总金额
        int cmp = totalBaseCurrencyAmount.compareTo(order.getApplyAmount());
        if (cmp == 0) {
            return FmsPaymentStatusEnum.PAID.getVal();
        }
        if (cmp > 0) {
            return FmsPaymentStatusEnum.PARTIAL_PAYMENT.getVal();
        }
        // 超额付款也视为已付款
        return FmsPaymentStatusEnum.PAID.getVal();
    }

    /**
     * 付款申请单选单
     *
     * @param page  分页模型
     * @param reqVO 查询参数
     * @return 列表
     */
    public Page<FmsApplyBillSelectBillPageVO> choiceBill(Page<FmsApplyBillSelectBillPageVO> page,
                                                         FmsApplyBillSelectBillReqVO reqVO) {
        return baseMapper.choiceBill(page, reqVO);
    }

    /**
     * 查询当前用户权限范围内采购订单关联的来源销售订单id
     *
     * @param reqVO         选单查询参数（权限字段由切面填充）
     * @param saleOrderType 来源销售订单类型
     * @return 来源销售订单id集合
     */
    public List<Long> listPermittedSourceSaleOrderIds(FmsApplyBillSelectBillReqVO reqVO, Integer saleOrderType) {
        return baseMapper.listPermittedSourceSaleOrderIds(reqVO, saleOrderType);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<List<BizFileResp>> uploadFile(List<BizFileReq> fileReq) {
        boolean b = sysFileService.updateFileRelated(fileReq, null);
        if (b) {
            Long objId = fileReq.get(0).getObjId();
            // ── 备案库资料同步触发点 4：采购订单合同附件变更（采购订单→出口订单→电子报关单→备案库）
            filingMaterialTriggerService.syncOnSourceAttachmentChanged(
                    com.huake.erp.model.base.enums.FileObjTypeEnum.PURCHASE_ORDER.getObjType(), List.of(objId));
            List<BizFileResp> fileRespList = fileRelatedSearchService.getFullFileByObjId(objId);
            return BaseResult.ofSuccess(fileRespList);
        }

        return BaseResult.ofFail(FileErrorCode.STREAM_FILE_UPLOAD_FAILED);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<String> deleteFile(List<BizFileReq> fileReq) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (CollUtil.isEmpty(fileReq)) {
            return BaseResult.ofSuccess();
        }
        BizFileReq bizFileReq = fileReq.get(0);
        List<Long> deleteIdList = bizFileReq.getDeleteIdList();
        // 附件不是当前用户上传，不能删除
        List<BizFileResp> fileRespList = fileRelatedSearchService.getFullFileByObjId(bizFileReq.getObjId());
        for (BizFileResp bizFileResp : fileRespList) {
            if (deleteIdList.contains(bizFileResp.getRelatedId())) {
                if (!bizFileResp.getCreateBy().equals(user.getUserId())) {
                    return BaseResult.ofFail(FmsErrorCode.PAYMENT_BILL_ATTACHMENTS_UPLOADED_BY_OTHERS_CANNOT_DELETED);
                }
            }
        }
        sysFileService.updateFileRelated(fileReq);
        // ── 备案库资料同步触发点 4：采购订单合同附件删除
        filingMaterialTriggerService.syncOnSourceAttachmentChanged(
                com.huake.erp.model.base.enums.FileObjTypeEnum.PURCHASE_ORDER.getObjType(), List.of(bizFileReq.getObjId()));
        return BaseResult.ofSuccess();
    }

    public BaseResult<Object> markKeyPoint(Long id) {
        BizPurchaseOrderBase purchaseOrderBase = checkAndGetOrder(id);

        if (Boolean.TRUE.equals(purchaseOrderBase.getSubBill())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.SUB_ORDER_NOT_ALLOWED_TO_MARKED);
        }

        update(new LambdaUpdateWrapper<BizPurchaseOrderBase>()
                .set(BizPurchaseOrderBase::getIsKeyPointMark, true)
                .eq(BizPurchaseOrderBase::getOrderId, id));

        return BaseResult.ofSuccess();
    }

    public BaseResult<Object> unmarkKeyPoint(Long id) {
        BizPurchaseOrderBase purchaseOrderBase = checkAndGetOrder(id);

        if (Boolean.TRUE.equals(purchaseOrderBase.getSubBill())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.SUB_ORDER_NOT_ALLOWED_TO_MARKED);
        }

        update(new LambdaUpdateWrapper<BizPurchaseOrderBase>()
                .set(BizPurchaseOrderBase::getIsKeyPointMark, false)
                .eq(BizPurchaseOrderBase::getOrderId, id));

        return BaseResult.ofSuccess();
    }

    public List<BizPurchaseOrderBase> getPurchaseOrdersByOrderIdsAndStatus(List<Long> sourceOrderIds, List<Integer> status) {
        return baseMapper.selectList(new LambdaQueryWrapper<>(BizPurchaseOrderBase.class)
                .in(BizPurchaseOrderBase::getOrderId, sourceOrderIds)
                .in(BizPurchaseOrderBase::getOrderStatus, status)
                .eq(BizPurchaseOrderBase::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));
    }

    public Page<FmsOtherReceiptChoiceBillRespVo> choiceBillOtherReceipt(Page<FmsOtherReceiptChoiceBillRespVo> page,
                                                                        FmsOtherReceiptChoiceBillPageVo pageVo) {
        return baseMapper.choiceBillOtherReceipt(page, pageVo);
    }

    /**
     * 更新采购订单状态
     *
     * @param purchaseIds   采购订单ID列表
     * @param paymentStatus 付款状态
     */
    public void updatePurchasePaymentStatus(List<Long> purchaseIds, Integer paymentStatus) {
        if (CollUtil.isEmpty(purchaseIds)) {
            return;
        }
        log.info("updatePurchasePaymentStatus purchaseCount:{} paymentStatus:{}", purchaseIds.size(), paymentStatus);
        // 按当前订单金额分支回写，避免付款申请单中的旧金额覆盖变更后的无需付款状态。
        update(new LambdaUpdateWrapper<BizPurchaseOrderBase>()
                .in(BizPurchaseOrderBase::getOrderId, purchaseIds)
                .eq(BizPurchaseOrderBase::getTotalOrderAmount, BigDecimal.ZERO)
                .set(BizPurchaseOrderBase::getPaymentStatus, FmsPaymentStatusEnum.NO_PAYMENT_REQUIRED.getVal()));
        update(new LambdaUpdateWrapper<BizPurchaseOrderBase>()
                .in(BizPurchaseOrderBase::getOrderId, purchaseIds)
                .and(w -> w.ne(BizPurchaseOrderBase::getTotalOrderAmount, BigDecimal.ZERO)
                        .or().isNull(BizPurchaseOrderBase::getTotalOrderAmount))
                .set(BizPurchaseOrderBase::getPaymentStatus, paymentStatus));
        log.info("updatePurchasePaymentStatus finished purchaseCount:{}", purchaseIds.size());
    }

    public Integer calculateRequestStatus(Long orderId, BigDecimal totalBaseCurrencyAmount) {

        // 查询该订单所有付款申请单的申请总金额（与 updateRequestStatus 逻辑一致）
        // 根据采购订单ID获取所有对应的采购费的付款申请单金额
        BigDecimal totalApplyAmount = BigDecimal.ZERO;
        List<FmsApplyBillRelationOrder> relationOrders = listValidPurExpenseRelationOrders(orderId);
        if (CollUtil.isNotEmpty(relationOrders)) {
            totalApplyAmount = relationOrders.stream().map(FmsApplyBillRelationOrder::getApplyAmount)
                    .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        }

        int requestStatus;
        if (totalApplyAmount.compareTo(BigDecimal.ZERO) == 0) {
            requestStatus = REQUEST_STATUS_NOT_GENERATED;
        } else if (totalBaseCurrencyAmount.compareTo(totalApplyAmount) > NumberConstants.INTEGER_ZERO) {
            requestStatus = REQUEST_STATUS_SOME_GENERATED;
        } else if (totalBaseCurrencyAmount.compareTo(totalApplyAmount) <= NumberConstants.INTEGER_ZERO) {
            requestStatus = REQUEST_STATUS_ALL_GENERATED;
        } else {
            requestStatus = REQUEST_STATUS_NOT_GENERATED;
        }
        return requestStatus;
    }

    public void updateOrdersRequestStatus(List<Long> affectedOrderIds, List<Long> needDeleteIds) {
        List<BizPurchaseOrderBase> affectedPurchaseOrderBases = baseMapper.selectByIds(affectedOrderIds);
        List<FmsApplyBillRelationOrder> deletedRelationOrders = new ArrayList<>();
        for (BizPurchaseOrderBase affectedPurchaseOrderBase : affectedPurchaseOrderBases) {
            List<FmsApplyBillRelationOrder> relationOrders = listValidPurExpenseRelationOrders(affectedPurchaseOrderBase.getOrderId());

            // 过滤出需要删除的关联订单信息
            List<FmsApplyBillRelationOrder> deleteRelationOrders = relationOrders.stream()
                    .filter(relationOrder -> needDeleteIds.contains(relationOrder.getBillId()))
                    .collect(Collectors.toList());
            if (CollUtil.isNotEmpty(deleteRelationOrders)) {
                deletedRelationOrders.addAll(deleteRelationOrders);
            }
            List<FmsApplyBillRelationOrder> otherRelationOrders = relationOrders.stream()
                    .filter(relationOrder -> !needDeleteIds.contains(relationOrder.getBillId()))
                    .collect(Collectors.toList());

            BigDecimal totalApplyAmount = BigDecimal.ZERO;
            if (CollUtil.isNotEmpty(otherRelationOrders)) {
                totalApplyAmount = otherRelationOrders.stream().map(FmsApplyBillRelationOrder::getApplyAmount)
                        .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
            }

            int requestStatus;
            if (totalApplyAmount.compareTo(BigDecimal.ZERO) == 0) {
                requestStatus = REQUEST_STATUS_NOT_GENERATED;
            } else if (affectedPurchaseOrderBase.getBaseCurrencyAmount().compareTo(totalApplyAmount) > NumberConstants.INTEGER_ZERO) {
                requestStatus = REQUEST_STATUS_SOME_GENERATED;
            } else if (affectedPurchaseOrderBase.getBaseCurrencyAmount().compareTo(totalApplyAmount) <= NumberConstants.INTEGER_ZERO) {
                requestStatus = REQUEST_STATUS_ALL_GENERATED;
            } else {
                requestStatus = REQUEST_STATUS_NOT_GENERATED;
            }


            affectedPurchaseOrderBase.setRequestStatus(requestStatus);
            Integer paymentStatus = affectedPurchaseOrderBase.getPaymentStatus();
            if (FmsPaymentStatusEnum.PAID.getVal().equals(paymentStatus) && BizOrderRequestStatusEnum.GENERATED.getValue().equals(requestStatus)) {
                affectedPurchaseOrderBase.setOrderStatus(BizOrderStatusEnum.COMPLETED.getValue());
            } else {
                affectedPurchaseOrderBase.setOrderStatus(BizOrderStatusEnum.EXECUTE.getValue());
            }
        }
        updateBatchById(affectedPurchaseOrderBases);

        // 删除多余的关联单据
        if (CollUtil.isNotEmpty(deletedRelationOrders)) {
            List<Long> list = deletedRelationOrders.stream().map(FmsApplyBillRelationOrder::getId).filter(Objects::nonNull).toList();
            if (CollUtil.isNotEmpty(list)) {
                applyRelationBillService.deleteBatchById(list);
            }
        }
    }

    /**
     * 查询采购订单关联的有效付款申请单关联单据（采购费）
     * 过滤子单已作废/关闭的关联单据，并排除主单已作废的付款申请单：
     * 部分作废路径（如采购订单变更）历史上只更新主单状态不更新关联单据isCancel，
     * 需按主单状态二次过滤，避免已作废申请金额被计入有效申请金额
     *
     * @param orderId 采购订单id
     * @return 有效关联单据
     */
    private List<FmsApplyBillRelationOrder> listValidPurExpenseRelationOrders(Long orderId) {
        List<FmsApplyBillRelationOrder> relationOrders = applyRelationBillService.list(new LambdaQueryWrapper<FmsApplyBillRelationOrder>()
                .eq(FmsApplyBillRelationOrder::getRelationId, orderId)
                .eq(FmsApplyBillRelationOrder::getIsPurExpense, true)
                .eq(FmsApplyBillRelationOrder::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                .eq(FmsApplyBillRelationOrder::getIsCancel, 0));
        if (CollUtil.isEmpty(relationOrders)) {
            return Collections.emptyList();
        }
        Set<Long> relationBillIds = relationOrders.stream().map(FmsApplyBillRelationOrder::getBillId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> cancelledBillIds = CollUtil.isEmpty(relationBillIds) ? Collections.emptySet()
                : paymentApplyBillService.list(new LambdaQueryWrapper<FmsPaymentApplyBillBase>()
                        .in(FmsPaymentApplyBillBase::getBillId, relationBillIds)
                        .eq(FmsPaymentApplyBillBase::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue()))
                .stream().map(FmsPaymentApplyBillBase::getBillId).collect(Collectors.toSet());
        return relationOrders.stream()
                .filter(relationOrder -> !cancelledBillIds.contains(relationOrder.getBillId()))
                .collect(Collectors.toList());
    }

    /**
     * 付款申请单作废后回滚采购订单的申请单状态（不删除关联单据）
     * 按下游有效付款申请单重新计算：无有效申请单回滚为未生成，申请金额未覆盖订单金额回滚为部分生成，否则保持已生成
     *
     * @param affectedOrderIds 受影响的采购订单id集合
     * @param voidBillIds      本次作废的付款申请单id集合
     */
    public void updateOrdersRequestStatusForVoid(List<Long> affectedOrderIds, List<Long> voidBillIds) {
        if (CollUtil.isEmpty(affectedOrderIds) || CollUtil.isEmpty(voidBillIds)) {
            return;
        }
        List<BizPurchaseOrderBase> affectedPurchaseOrderBases = baseMapper.selectByIds(affectedOrderIds);
        if (CollUtil.isEmpty(affectedPurchaseOrderBases)) {
            return;
        }
        for (BizPurchaseOrderBase affectedPurchaseOrderBase : affectedPurchaseOrderBases) {
            List<FmsApplyBillRelationOrder> relationOrders = listValidPurExpenseRelationOrders(affectedPurchaseOrderBase.getOrderId());
            // 排除本次作废的付款申请单后，剩余的申请金额即为有效申请金额
            BigDecimal totalApplyAmount = relationOrders.stream()
                    .filter(relationOrder -> !voidBillIds.contains(relationOrder.getBillId()))
                    .map(FmsApplyBillRelationOrder::getApplyAmount)
                    .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);

            int requestStatus;
            if (totalApplyAmount.compareTo(BigDecimal.ZERO) == 0) {
                // 下游没有有效的付款申请单，申请单状态回滚为未生成
                requestStatus = REQUEST_STATUS_NOT_GENERATED;
            } else if (affectedPurchaseOrderBase.getBaseCurrencyAmount().compareTo(totalApplyAmount) > NumberConstants.INTEGER_ZERO) {
                // 申请金额未覆盖订单金额，申请单状态回滚为部分生成
                requestStatus = REQUEST_STATUS_SOME_GENERATED;
            } else {
                // 申请金额已覆盖订单金额，保持已生成
                requestStatus = REQUEST_STATUS_ALL_GENERATED;
            }

            affectedPurchaseOrderBase.setRequestStatus(requestStatus);
            Integer paymentStatus = affectedPurchaseOrderBase.getPaymentStatus();
            if (FmsPaymentStatusEnum.PAID.getVal().equals(paymentStatus) && BizOrderRequestStatusEnum.GENERATED.getValue().equals(requestStatus)) {
                affectedPurchaseOrderBase.setOrderStatus(BizOrderStatusEnum.COMPLETED.getValue());
            } else {
                affectedPurchaseOrderBase.setOrderStatus(BizOrderStatusEnum.EXECUTE.getValue());
            }
        }
        updateBatchById(affectedPurchaseOrderBases);
    }

    /**
     * 提交数据校验
     *
     * @param purchaseOrderVo 提交的数据
     */
    public void submitCheck(BizPurchaseOrderVo purchaseOrderVo) {
        validService.validWithAnno(purchaseOrderVo, SubmitGroup.class);
        // 校验制单人和协作人是否一致
        BizPurchaseOrderBaseVo purchaseBaseVo = purchaseOrderVo.getPurchaseBaseVo();
        if (purchaseBaseVo.getPreparedBy().equals(purchaseBaseVo.getCooperationBy())) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_ORDER_PREPARED_COOPERATION_ERROR);
        }
        // 校验付款计划的比例
        checkPaymentPlan(purchaseOrderVo.getPurchasePaymentList());
        // 校验子单的产品金额合计+费用金额>=0 @雷秉阳 bug：GGXM-5169
        checkMergeSubAmount(purchaseOrderVo);
    }

    public void checkMergeSubAmount(BizPurchaseOrderVo purchaseOrderVo) {
        List<Long> subIds = purchaseOrderVo.getSubIds();
        if (CollUtil.isNotEmpty(subIds)) {
            if (purchaseOrderVo.getSubIds().size() < NumberConstants.TWO) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_SUB_DEFICIENCY);
            }
            // 获取子单信息
            List<BizPurchaseOrderBase> subOrderBaseList = baseMapper.selectByIds(subIds);
            Map<Long, BigDecimal> subOrderExpensesAmountMap = subOrderBaseList.stream()
                    .collect(Collectors.toMap(BizPurchaseOrderBase::getOrderId, BizPurchaseOrderBase::getTotalExpensesAmount, (v1, v2) -> v2));
            // 母单产品
            List<BizPurchaseOrderProduct> masterOrderProductList = purchaseOrderVo.getPurchaseProductList();
            Map<Long, BigDecimal> masterOrderProductUnitPriceMap = masterOrderProductList.stream()
                    .collect(Collectors.toMap(BizPurchaseOrderProduct::getPdId, BizPurchaseOrderProduct::getUnitPrice, (v1, v2) -> v2));
            // 子单产品
            List<BizPurchaseOrderProduct> subOrderProducts = purchaseOrderProductService.findProductByOrderIds(subIds);
            Map<Long, List<BizPurchaseOrderProduct>> subOrderProductMap = subOrderProducts.stream().collect(Collectors.groupingBy(BizPurchaseOrderProduct::getPurchaseId));
            for (Map.Entry<Long, List<BizPurchaseOrderProduct>> entry : subOrderProductMap.entrySet()) {
                Long subPurchaseId = entry.getKey();
                List<BizPurchaseOrderProduct> subOrderProductList = entry.getValue();
                BigDecimal subOrderAmount = BigDecimal.ZERO;
                for (BizPurchaseOrderProduct subOrderProduct : subOrderProductList) {
                    if (masterOrderProductUnitPriceMap.containsKey(subOrderProduct.getPdId())) {
                        BigDecimal masterOrderProductUnit = masterOrderProductUnitPriceMap.get(subOrderProduct.getPdId());
                        subOrderAmount = subOrderAmount.add(masterOrderProductUnit.multiply(subOrderProduct.getPurchaseNum()));
                    }
                }
                BigDecimal expensesAmount = subOrderExpensesAmountMap.get(subPurchaseId);
                if (subOrderAmount.add(expensesAmount).compareTo(BigDecimal.ZERO) < 0) {
                    throw new ServiceException(BusinessCenterErrorCode.BIZ_SUB_ORDER_AMOUNT_LESS_THAN_ZERO);
                }
            }
        }
    }

    public Page<FmsInputRelOrderPageRespVo> selectPurchaseOrderForInputInvoice(FmsInputRelOrderPageVo pageVo) {
        Page<FmsInputRelOrderPageRespVo> page = new Page<>(pageVo.getPageNum(), pageVo.getPageSize());
        return baseMapper.selectPurchaseOrderForInputInvoice(page, pageVo);
    }

    public Page<SysUser> selectPurchaseOrderCreatorForInputInvoice(Page<SysUser> page, FmsInputRelOrderPageVo pageVo) {
        return baseMapper.selectPurchaseOrderCreatorForInputInvoice(page, pageVo);
    }

    public List<DownListTypeVo> getSourceSaleOrderDeclareCustome(List<Long> purchaseIds) {
        return baseMapper.getSourceSaleOrderDeclareCustom(purchaseIds);
    }

    public Page<FmsPurchaseListRespVo> selectPurchaseOrderForInvoiceNotification(Page<FmsPurchaseListRespVo> page, FmsInvNotifySelBillReqVo reqVo) {
        return baseMapper.selectPurchaseOrderForInvoiceNotification(page, reqVo);
    }

    public Page<SysUser> selectPurchaseOrderCreatorForInvoiceNotification(Page<SysUser> page, FmsInvNotifySelBillReqVo reqVo) {
        return baseMapper.selectPurchaseOrderCreatorForInvoiceNotification(page, reqVo);
    }
}
