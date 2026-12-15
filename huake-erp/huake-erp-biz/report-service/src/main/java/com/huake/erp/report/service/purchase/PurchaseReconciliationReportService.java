package com.huake.erp.report.service.purchase;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import com.alibaba.excel.ExcelWriter;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bp.util.BpDynamicCheckUtil;
import com.huake.erp.business.service.BizPurchaseOrderService;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.fms.entity.FmsInputInvoice;
import com.huake.erp.fms.entity.FmsInputInvoiceCardDetail;
import com.huake.erp.fms.enums.FmsPaymentStatusEnum;
import com.huake.erp.fms.enums.FmsReceiptedInvoiceStatusEnum;
import com.huake.erp.fms.service.FmsInputInvoiceService;
import com.huake.erp.fms.service.FmsPaymentBillBaseService;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DeptIdName;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.model.system.enums.SupportCurrencyEnum;
import com.huake.erp.report.vo.req.purchase.PurchaseReconciliationReportReqVo;
import com.huake.erp.report.vo.resp.purchase.PurchaseReconciliationDetailRespVo;
import com.huake.erp.report.vo.resp.purchase.PurchaseReconciliationEntryInfoRespVo;
import com.huake.erp.report.vo.resp.purchase.PurchaseReconciliationInvoiceInfoRespVo;
import com.huake.erp.report.vo.resp.purchase.PurchaseReconciliationPaymentInfoRespVo;
import com.huake.erp.report.vo.resp.purchase.PurchaseReconciliationReportExportVo;
import com.huake.erp.report.vo.resp.purchase.PurchaseReconciliationReportRespVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysExchangeRateService;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.vo.resp.SysUserDeptRespVo;
import com.huake.erp.wms.service.WmsEntryBaseService;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;
import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat4Str;

/**
 * 采购对账报表服务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-04-21
 */
@Slf4j
@Service
public class PurchaseReconciliationReportService {

    @Resource
    private BizPurchaseOrderService purchaseOrderService;
    @Resource
    private SysDeptService deptService;
    @Resource
    private FmsPaymentBillBaseService paymentBillBaseService;
    @Resource
    private WmsEntryBaseService entryBaseService;
    @Resource
    private FmsInputInvoiceService inputInvoiceService;
    @Resource
    private BpDynamicCheckUtil dynamicCheckUtil;
    @Resource
    private SysExchangeRateService exchangeRateService;
    @Resource
    private I18nConverter i18nConverter;

    /**
     * 获取采购对账报表
     *
     * @param reqVo 请求参数
     * @return 采购对账报表
     */
    public BaseResult<Page<PurchaseReconciliationDetailRespVo>> getPurchaseReconciliationReportDetail(
            PurchaseReconciliationReportReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (Objects.nonNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        if (CollUtil.isNotEmpty(reqVo.getDeptIds())) {
            // 如果有部门id，则获取部门下所有人的id
            List<Long> userIdsByDeptIds = deptService.getUserIdsByDeptIds(reqVo.getDeptIds());
            if (Objects.nonNull(reqVo.getCreateIds())) {
                reqVo.getCreateIds().addAll(userIdsByDeptIds);
            } else {
                reqVo.setCreateIds(userIdsByDeptIds);
            }
        }
        reqVo.setOrgId(user.getOrgId());
        Page<PurchaseReconciliationDetailRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        // 获取时间范围内所有的采购订单
        Page<PurchaseReconciliationDetailRespVo> baseData =
                purchaseOrderService.getBaseMapper().getPurchaseReconciliationOrderData(page, reqVo);
        List<PurchaseReconciliationDetailRespVo> records = baseData.getRecords();
        if (CollUtil.isEmpty(records)) {
            return BaseResult.ofSuccess(baseData);
        }

        // 获取采购订单当时汇率信息
        Map<String, BigDecimal> rateMap = getRateMap(records);

        // 获取制单人所属部门信息
        Map<Long, List<SysDept>> userDeptsMap = getUserDeptsMap(records, user);

        // 获取订单ID集合
        Set<Long> orderIds = records.stream().map(PurchaseReconciliationDetailRespVo::getOrderId).collect(Collectors.toSet());

        // 获取付款信息
        Map<Long, List<PurchaseReconciliationPaymentInfoRespVo>> paymentInfoMap = getPaymentInfoMap(orderIds);

        // 获取入库信息
        Map<Long, List<PurchaseReconciliationEntryInfoRespVo>> entryInfoMap = getEntryInfoMap(orderIds);

        // 获取发票信息
        Map<Long, FmsInputInvoice> invoiceInfoMap = getInvoiceInfoMap(orderIds);

        buildDetailList(records, userDeptsMap, paymentInfoMap, entryInfoMap, invoiceInfoMap, rateMap);
        return BaseResult.ofSuccess(baseData);
    }

    public BaseResult<PurchaseReconciliationReportRespVo> getPurchaseReconciliationReportTotal(PurchaseReconciliationReportReqVo reqVo) {
        List<PurchaseReconciliationDetailRespVo> records = getPurchaseReconciliationDetail(reqVo);
        PurchaseReconciliationReportRespVo respVo = new PurchaseReconciliationReportRespVo();
        if (CollUtil.isEmpty(records)) {
            return BaseResult.ofSuccess(respVo);
        }

        // 获取汇率信息
        Map<String, BigDecimal> rateMap = getRateMap(records);
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");

        // 采购总额
        // BigDecimal totalPurchaseAmount = getTotalOrderAmount(records, sdf, rateMap);
        // respVo.setTotalPurchaseAmount(totalPurchaseAmount);
        BigDecimal totalPurchaseAmount = records.stream().map(PurchaseReconciliationDetailRespVo::getBaseCurrencyAmount)
                .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        respVo.setTotalPurchaseAmount(settingAmountFormat(totalPurchaseAmount));

        // 获取订单ID集合
        Set<Long> orderIds = records.stream().map(PurchaseReconciliationDetailRespVo::getOrderId).collect(Collectors.toSet());

        // 获取付款信息
        List<PurchaseReconciliationPaymentInfoRespVo> paymentBillBases =
                paymentBillBaseService.getBaseMapper().listPaymentBillsByPurchaseOrderIds(orderIds);

        // 已付款总额
        BigDecimal totalPaidAmount = getTotalPaidAmount(paymentBillBases);
        respVo.setTotalPaidAmount(settingAmountFormat(totalPaidAmount));

        // 待付款总额：采购总额 - 已付款总额
        BigDecimal totalUnpaidAmount = totalPurchaseAmount.subtract(totalPaidAmount);
        respVo.setTotalUnpaidAmount(settingAmountFormat(totalUnpaidAmount));

        // 获取发票信息
            List<FmsInputInvoice> fmsInputInvoices = inputInvoiceService.getBaseMapper().selectList(new LambdaQueryWrapper<FmsInputInvoice>()
                    .in(FmsInputInvoice::getRelOrderId, orderIds)
                    .eq(FmsInputInvoice::getRelOrderType, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue())
                    .eq(FmsInputInvoice::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));
        // 已收票总额
        BigDecimal totalReceivedInvoiceAmount = fmsInputInvoices.stream().map(FmsInputInvoice::getInvoicedAmount).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        respVo.setTotalReceivedInvoiceAmount(settingAmountFormat(totalReceivedInvoiceAmount));
        // 待收票总额：采购总额 - 已收票总额
        BigDecimal totalUnreceivedInvoiceAmount = fmsInputInvoices.stream().map(FmsInputInvoice::getUnInvoicedAmount).filter(Objects::nonNull)
                .map(PurchaseReconciliationReportService::handleInvoiceTolerance).reduce(BigDecimal.ZERO, BigDecimal::add);
        respVo.setTotalUnreceivedInvoiceAmount(settingAmountFormat(totalUnreceivedInvoiceAmount));

        return BaseResult.ofSuccess(respVo);
    }

    @NotNull
    private static BigDecimal getTotalReceivedInvoiceAmount(List<PurchaseReconciliationInvoiceInfoRespVo> invoiceInfos,
                                                            SimpleDateFormat sdf, Map<String, BigDecimal> rateMap) {
        // writeOffAmount 已是本位币（人民币）金额，直接累加，不再乘汇率
        // （与付款金额口径一致，均为本位币；重复换算会放大已收票总额、远超订单金额）
        BigDecimal totalReceivedInvoiceAmount = BigDecimal.ZERO;
        if (CollUtil.isNotEmpty(invoiceInfos)) {
            for (PurchaseReconciliationInvoiceInfoRespVo i : invoiceInfos) {
                if (Objects.nonNull(i.getWriteOffAmount())) {
                    totalReceivedInvoiceAmount = totalReceivedInvoiceAmount.add(i.getWriteOffAmount());
                }
            }
        }
        return totalReceivedInvoiceAmount;
    }

    @NotNull
    private static BigDecimal getTotalPaidAmount(List<PurchaseReconciliationPaymentInfoRespVo> paymentBillBases) {
        BigDecimal totalPaidAmount = BigDecimal.ZERO;
        if (CollUtil.isNotEmpty(paymentBillBases)) {
            for (PurchaseReconciliationPaymentInfoRespVo i : paymentBillBases) {
                if (Objects.isNull(i.getSubmitDate())) {
                    i.setSubmitDate(new Date());
                }
                // 采购订单场景下 apply_amount 已是本位币金额，直接累加，不再乘汇率（否则会重复换算导致金额放大）
                totalPaidAmount = totalPaidAmount.add(i.getPurchasePaymentAmount());
            }
        }
        return totalPaidAmount;
    }

    @NotNull
    private static BigDecimal getTotalOrderAmount(List<PurchaseReconciliationDetailRespVo> records, SimpleDateFormat sdf, Map<String, BigDecimal> rateMap) {
        BigDecimal totalPurchaseAmount = BigDecimal.ZERO;
        for (PurchaseReconciliationDetailRespVo val : records) {
            if (Objects.isNull(val.getSubmitDate())) {
                // 如果没有提交时间，取当前时间为提交时间
                val.setSubmitDate(new Date());
            }
            if (CharSequenceUtil.isBlank(val.getCurrencyName())) {
                // 如果没有币别，则按照人民币计算
                totalPurchaseAmount = totalPurchaseAmount.add(val.getBaseCurrencyAmount());
                continue;
            }
            String formatDate = sdf.format(val.getSubmitDate());
            String key = val.getCurrencyName() + "-" + formatDate;
            if (!SupportCurrencyEnum.CNY.getCurrencyNameEn().equals(val.getCurrencyName())
                    && SupportCurrencyEnum.checkValueWithEn(val.getCurrencyName())) {
                BigDecimal baseTotalOrderAmount = val.getBaseCurrencyAmount()
                        .multiply(rateMap.get(key));
                totalPurchaseAmount = totalPurchaseAmount.add(baseTotalOrderAmount);
            } else {
                totalPurchaseAmount = totalPurchaseAmount.add(val.getBaseCurrencyAmount());
            }
        }
        return totalPurchaseAmount;
    }

    private List<PurchaseReconciliationDetailRespVo> getPurchaseReconciliationDetail(PurchaseReconciliationReportReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (Objects.nonNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        if (CollUtil.isNotEmpty(reqVo.getDeptIds())) {
            // 如果有部门id，则获取部门下所有人的id
            List<Long> userIdsByDeptIds = deptService.getUserIdsByDeptIds(reqVo.getDeptIds());
            if (Objects.nonNull(reqVo.getCreateIds())) {
                reqVo.getCreateIds().addAll(userIdsByDeptIds);
            } else {
                reqVo.setCreateIds(userIdsByDeptIds);
            }
        }
        reqVo.setOrgId(user.getOrgId());
        // 获取时间范围内所有的采购订单
        return purchaseOrderService.getBaseMapper().getPurchaseReconciliationOrderData(reqVo);
    }

    private static void buildDetailList(List<PurchaseReconciliationDetailRespVo> records,
                                        Map<Long, List<SysDept>> userDeptsMap,
                                        Map<Long, List<PurchaseReconciliationPaymentInfoRespVo>> paymentInfoMap,
                                        Map<Long, List<PurchaseReconciliationEntryInfoRespVo>> entryInfoMap,
                                        Map<Long, FmsInputInvoice> invoiceInfoMap,
                                        Map<String, BigDecimal> rateMap) {
        records.forEach(i -> {
            if (Objects.isNull(i.getSubmitDate())) {
                i.setSubmitDate(new Date());
            }
            // 设置采购订单制单人部门信息
            if (userDeptsMap.containsKey(i.getCreateBy())) {
                List<SysDept> sysDepts = userDeptsMap.get(i.getCreateBy());
                i.setDeptName(sysDepts.stream().map(SysDept::getDeptName).collect(Collectors.joining(",")));
            }
            // 设置采购订单对应付款信息
            if (paymentInfoMap.containsKey(i.getOrderId())) {
                List<PurchaseReconciliationPaymentInfoRespVo> paymentBills = paymentInfoMap.get(i.getOrderId());
                // 采购订单场景下 apply_amount 已是本位币金额，直接使用，不再乘汇率（否则会重复换算导致金额放大）
                BigDecimal paidAmount = calculateUniqueIdSum(paymentBills);
                i.setPaidAmount(settingAmountFormat(paidAmount));
                i.setUnpaidAmount(settingAmountFormat(i.getBaseCurrencyAmount().subtract(paidAmount)));
            }
            // 设置采购订单对应入库信息
            if (entryInfoMap.containsKey(i.getOrderId())) {
                List<PurchaseReconciliationEntryInfoRespVo> entryBases = entryInfoMap.get(i.getOrderId());
                BigDecimal entryAmount = entryBases.stream()
                        .map(PurchaseReconciliationEntryInfoRespVo::getEntryCost)
                        .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
                i.setEntryAmount(settingAmountFormat(entryAmount));
            }
            // 设置采购订单对应发票信息
            if (invoiceInfoMap.containsKey(i.getOrderId())) {
                FmsInputInvoice inputInvoice = invoiceInfoMap.get(i.getOrderId());
                // writeOffAmount 已是本位币（人民币）金额，直接累加，不再乘汇率
                if (ObjectUtil.isNotNull(inputInvoice)) {
                    i.setReceivedInvoiceAmount(settingAmountFormat(inputInvoice.getInvoicedAmount()));
                    i.setUnreceivedInvoiceAmount(settingAmountFormat(handleInvoiceTolerance(inputInvoice.getUnInvoicedAmount())));
                }
            }
            i.setBaseCurrencyAmount(settingAmountFormat(i.getBaseCurrencyAmount()));
        });
    }

    /**
     * 待收票金额容差处理：绝对值小于0.01时归零，保留最小货币单位0.01
     */
    @NotNull
    private static BigDecimal handleInvoiceTolerance(BigDecimal unInvoicedAmount) {
        if (Objects.isNull(unInvoicedAmount)) {
            return null;
        }
        return unInvoicedAmount.abs().compareTo(new BigDecimal("0.01")) < 0 ? BigDecimal.ZERO : unInvoicedAmount;
    }

    @NotNull
    private Map<Long, List<SysDept>> getUserDeptsMap(List<PurchaseReconciliationDetailRespVo> records, SecurityUserInfo user) {
        Set<Long> userIds = records.stream().map(PurchaseReconciliationDetailRespVo::getCreateBy).collect(Collectors.toSet());
        List<SysUserDeptRespVo> userDeptByUserIds = deptService.getUserDeptByUserIds(user.getOrgId(), userIds);
        return userDeptByUserIds.stream().collect(Collectors.toMap(SysUserDeptRespVo::getUserId, SysUserDeptRespVo::getDepts));
    }


    private static BigDecimal calculateUniqueIdSum(List<PurchaseReconciliationPaymentInfoRespVo> list) {
        Set<Long> seenIds = new HashSet<>();
        BigDecimal sum = BigDecimal.ZERO;
        for (PurchaseReconciliationPaymentInfoRespVo obj : list) {
            if (seenIds.add(obj.getPaymentBillId())) { // 当且仅当id未存在时返回true
                sum = sum.add(obj.getPurchasePaymentAmount());
            }
        }
        return sum;
    }

    public BaseResult<List<PurchaseReconciliationPaymentInfoRespVo>> getPaymentDetails(Long id) {
        // 校验采购订单是否存在
        BizPurchaseOrderBase orderBase = purchaseOrderService.checkAndGetOrder(id);
        // 订单属于其它组织时按无数据处理，避免用其它组织的单号查看付款明细
        if (!Objects.equals(orderBase.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofSuccess(Collections.emptyList());
        }
        // 获取对应采购订单的付款信息
        List<PurchaseReconciliationPaymentInfoRespVo> paymentBillBases =
                paymentBillBaseService.getBaseMapper().listPaymentBillsByPurchaseOrderIds(Collections.singleton(id));
        for (PurchaseReconciliationPaymentInfoRespVo i : paymentBillBases) {
            if (Objects.isNull(i.getSubmitDate())) {
                i.setSubmitDate(new Date());
            }
            // 采购订单场景下 apply_amount 已是本位币金额，直接使用，不再乘汇率（否则会重复换算导致金额放大）
            i.setPurchasePaymentAmount(settingAmountFormat(i.getPurchasePaymentAmount()));
            i.setPaymentAmount(settingAmountFormat(i.getPurchasePaymentAmount()));
        }
        return BaseResult.ofSuccess(paymentBillBases);
    }

    public BaseResult<List<PurchaseReconciliationEntryInfoRespVo>> getEntryDetails(Long id) {
        // 订单属于其它组织时按无数据处理，避免用其它组织的单号查看入库明细
        BizPurchaseOrderBase orderBase = purchaseOrderService.checkAndGetOrder(id);
        if (!Objects.equals(orderBase.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofSuccess(Collections.emptyList());
        }
        List<PurchaseReconciliationEntryInfoRespVo> entryInfos =
                entryBaseService.getBaseMapper().listEntryBasesByPurchaseOrderIds(Collections.singleton(id));
        entryInfos.forEach(i -> {
            i.setEntryPrice(settingAmountFormat(i.getEntryPrice()));
            i.setEntryCost(settingAmountFormat(i.getEntryCost()));
        });
        return BaseResult.ofSuccess(entryInfos);
    }

    public BaseResult<List<FmsInputInvoiceCardDetail>> getInvoiceDetails(Long id) {
        // 订单属于其它组织时按无数据处理，避免用其它组织的单号查看发票核销明细
        BizPurchaseOrderBase orderBase = purchaseOrderService.checkAndGetOrder(id);
        if (!Objects.equals(orderBase.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofSuccess(Collections.emptyList());
        }
        // 根据采购订单获取对应进项发票的 核销明细
        return BaseResult.ofSuccess(inputInvoiceService.getInvoiceDetailItems(id));
    }

    public BaseResult<List<DownListVo>> funnelCreator() {
        List<DownListVo> funnel = purchaseOrderService.getBaseMapper()
                .getPurchaseReconciliationOrderCreator(SecurityUtil.getUser().getOrgId(), new PermissionParamVo());
        return BaseResult.ofSuccess(funnel);
    }

    public BaseResult<List<DeptIdName>> funnelDept() {
        List<DeptIdName> funnel = purchaseOrderService.getBaseMapper()
                .getPurchaseReconciliationOrderDeptInfo(SecurityUtil.getUser().getOrgId(), new PermissionParamVo());
        return BaseResult.ofSuccess(funnel);
    }

    public BaseResult<Object> export(PurchaseReconciliationReportReqVo reqVo, HttpServletResponse response) {
        // 获取需要导出的数据
        List<PurchaseReconciliationDetailRespVo> records = getPurchaseReconciliationDetail(reqVo);
        if (records.isEmpty()) {
            return BaseResult.ofFail(CommonErrorCode.THERE_IS_NO_DATA_AVAILABLE_FOR_EXPORT_TEMPORARILY);
        }

        // 获取制单人所属部门信息
        Map<Long, List<SysDept>> userDeptsMap = getUserDeptsMap(records, SecurityUtil.getUser());

        // 获取订单ID集合
        Set<Long> orderIds = records.stream().map(PurchaseReconciliationDetailRespVo::getOrderId).collect(Collectors.toSet());

        // 获取付款信息
        Map<Long, List<PurchaseReconciliationPaymentInfoRespVo>> paymentInfoMap = getPaymentInfoMap(orderIds);

        // 获取入库信息
        Map<Long, List<PurchaseReconciliationEntryInfoRespVo>> entryInfoMap = getEntryInfoMap(orderIds);

        // 获取发票信息
        Map<Long, FmsInputInvoice> invoiceInfoMap = getInvoiceInfoMap(orderIds);

        // 获取汇率信息
        Map<String, BigDecimal> rateMap = getRateMap(records);
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");

        List<PurchaseReconciliationReportExportVo> exportVos = new ArrayList<>();
        int num = 0;
        for (PurchaseReconciliationDetailRespVo i : records) {
            PurchaseReconciliationReportExportVo exportVo = new PurchaseReconciliationReportExportVo();
            BeanUtils.copyProperties(i, exportVo);
            exportVo.setNum(String.valueOf(++num));
            exportVo.setOrderDate(DateUtil.formatDate(i.getOrderDate()));

            // 订单状态处理及订单金额处理
            orderStatusAndAmountHandle(i, exportVo);
            // 设置采购订单制单人部门信息
            if (userDeptsMap.containsKey(i.getCreateBy())) {
                List<SysDept> sysDepts = userDeptsMap.get(i.getCreateBy());
                exportVo.setDeptName(sysDepts.stream().map(SysDept::getDeptName).collect(Collectors.joining(",")));
            }

            // 付款状态处理及付款金额处理
            paymentStatusAndAmountHandle(i, exportVo, paymentInfoMap, rateMap, sdf);

            // 入库状态处理及入库金额处理
            entryStatusAndAmountHandle(i, exportVo, entryInfoMap);

            // 收票状态处理
            invoiceStatusAndAmountHandle(i, exportVo, invoiceInfoMap, rateMap, sdf);

            exportVos.add(exportVo);
        }

        try {
            ExcelWriter excelWriter = dynamicCheckUtil.getExcelWriter("procurementReconciliationExcel", response);
            dynamicCheckUtil.writeSheet(excelWriter, 0, exportVos);
            excelWriter.finish();
        } catch (IOException e) {
            throw new ServiceException(BusinessCenterErrorCode.E39401, e.getMessage());
        }

        return BaseResult.ofSuccess();
    }

    @NotNull
    private Map<String, BigDecimal> getRateMap(List<PurchaseReconciliationDetailRespVo> records) {
        Set<String> submitDates = records.stream().map(PurchaseReconciliationDetailRespVo::getSubmitDate)
                .filter(Objects::nonNull).map(DateUtil::formatDate).collect(Collectors.toSet());
        submitDates.add(DateUtil.formatDate(new Date()));
        Set<String> currencyNames = records.stream().map(PurchaseReconciliationDetailRespVo::getCurrencyName)
                .collect(Collectors.toSet());
        if (CollUtil.isEmpty(submitDates) || CollUtil.isEmpty(currencyNames)) {
            throw new ServiceException(BusinessCenterErrorCode.E39400);
        }
        return exchangeRateService.listBySubmitDateAndCurrency(submitDates, currencyNames);
    }

    @NotNull
    private Map<Long, FmsInputInvoice> getInvoiceInfoMap(Set<Long> orderIds) {
        List<FmsInputInvoice> fmsInputInvoices = inputInvoiceService.getBaseMapper().selectList(new LambdaQueryWrapper<FmsInputInvoice>()
                .in(FmsInputInvoice::getRelOrderId, orderIds)
                .eq(FmsInputInvoice::getRelOrderType, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue())
                .eq(FmsInputInvoice::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));
        if (CollUtil.isEmpty(fmsInputInvoices)) {
            return new HashMap<>();
        }
        return fmsInputInvoices.stream().collect(Collectors.toMap(FmsInputInvoice::getRelOrderId, f -> f, (existing, replacement) -> existing));
    }

    @NotNull
    private Map<Long, List<PurchaseReconciliationEntryInfoRespVo>> getEntryInfoMap(Set<Long> orderIds) {
        List<PurchaseReconciliationEntryInfoRespVo> entryInfos = entryBaseService.getBaseMapper().listEntryBasesByPurchaseOrderIds(orderIds);
        return entryInfos.stream()
                .collect(Collectors.groupingBy(PurchaseReconciliationEntryInfoRespVo::getPurchaseOrderId));
    }

    @NotNull
    private Map<Long, List<PurchaseReconciliationPaymentInfoRespVo>> getPaymentInfoMap(Set<Long> orderIds) {
        List<PurchaseReconciliationPaymentInfoRespVo> paymentBillBases =
                paymentBillBaseService.getBaseMapper().listPaymentBillsByPurchaseOrderIds(orderIds);
        return paymentBillBases.stream()
                .collect(Collectors.groupingBy(PurchaseReconciliationPaymentInfoRespVo::getPurchaseOrderId));
    }

    /**
     * 组装采购对账导出的收票金额及国际化状态文案。
     *
     * @param i            采购对账明细
     * @param exportVo     导出行
     * @param invoiceInfoMap 订单对应的有效进项发票
     * @param rateMap      当前汇率映射
     * @param sdf          导出日期格式
     */
    private void invoiceStatusAndAmountHandle(PurchaseReconciliationDetailRespVo i,
                                                     PurchaseReconciliationReportExportVo exportVo,
                                                     Map<Long, FmsInputInvoice> invoiceInfoMap,
                                                     Map<String, BigDecimal> rateMap, SimpleDateFormat sdf) {
        // 设置采购订单对应发票信息
        if (invoiceInfoMap.containsKey(i.getOrderId())) {
            FmsInputInvoice inputInvoice = invoiceInfoMap.get(i.getOrderId());
            if (ObjectUtil.isNotNull(inputInvoice)) {
                exportVo.setReceivedInvoiceAmount(settingAmountFormat4Str(inputInvoice.getInvoicedAmount()));
                exportVo.setUnreceivedInvoiceAmount(settingAmountFormat4Str(inputInvoice.getUnInvoicedAmount()));
            } else {
                exportVo.setReceivedInvoiceAmount(settingAmountFormat4Str(BigDecimal.ZERO));
                exportVo.setUnreceivedInvoiceAmount(settingAmountFormat4Str(BigDecimal.ZERO));
            }
        } else {
            exportVo.setReceivedInvoiceAmount(settingAmountFormat4Str(BigDecimal.ZERO));
            exportVo.setUnreceivedInvoiceAmount(settingAmountFormat4Str(BigDecimal.ZERO));
        }
        // 导出按当前用户语言转换枚举文案，未知编码沿用空白结果。
        String invoiceStatusKey = FmsReceiptedInvoiceStatusEnum.getI18nKeyByStatus(i.getInvoiceStatus());
        if (invoiceStatusKey != null) {
            exportVo.setInvoiceStatus(i18nConverter.convertConstant(invoiceStatusKey, UserLocaleContextHolder.getLocale()));
        }
    }

    private static void entryStatusAndAmountHandle(PurchaseReconciliationDetailRespVo i,
                                                   PurchaseReconciliationReportExportVo exportVo,
                                                   Map<Long, List<PurchaseReconciliationEntryInfoRespVo>> entryInfoMap) {
        // 设置采购订单对应入库信息
        if (entryInfoMap.containsKey(i.getOrderId())) {
            List<PurchaseReconciliationEntryInfoRespVo> entryBases = entryInfoMap.get(i.getOrderId());
            BigDecimal entryAmount = entryBases.stream()
                    .map(PurchaseReconciliationEntryInfoRespVo::getEntryCost)
                    .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
            exportVo.setEntryAmount(settingAmountFormat4Str(entryAmount));
        } else {
            exportVo.setEntryAmount(settingAmountFormat4Str(BigDecimal.ZERO));
        }
        if (Objects.nonNull(i.getEntryStatus())) {
            switch (i.getEntryStatus()) {
                case 0:
                    exportVo.setEntryStatus("未入库");
                    break;
                case 1:
                    exportVo.setEntryStatus("部分入库");
                    break;
                case 2:
                    exportVo.setEntryStatus("已入库");
                    break;
                default:
                    break;
            }
        }
    }

    /**
     * 组装采购对账导出的付款金额及国际化状态文案。
     *
     * @param i            采购对账明细
     * @param exportVo     导出行
     * @param paymentInfoMap 订单对应的付款记录
     * @param rateMap      当前汇率映射
     * @param sdf          导出日期格式
     */
    private void paymentStatusAndAmountHandle(PurchaseReconciliationDetailRespVo i,
                                                     PurchaseReconciliationReportExportVo exportVo,
                                                     Map<Long, List<PurchaseReconciliationPaymentInfoRespVo>> paymentInfoMap,
                                                     Map<String, BigDecimal> rateMap, SimpleDateFormat sdf) {
        // 设置采购订单对应付款信息
        if (paymentInfoMap.containsKey(i.getOrderId())) {
            List<PurchaseReconciliationPaymentInfoRespVo> paymentBills = paymentInfoMap.get(i.getOrderId());
            // 采购订单场景下 apply_amount 已是本位币金额，直接使用，不再乘汇率（否则会重复换算导致金额放大）
            BigDecimal paidAmount = calculateUniqueIdSum(paymentBills);
            exportVo.setPaidAmount(settingAmountFormat4Str(paidAmount));
            exportVo.setUnpaidAmount((settingAmountFormat4Str(i.getBaseCurrencyAmount().subtract(paidAmount))));
        } else {
            exportVo.setPaidAmount(settingAmountFormat4Str(BigDecimal.ZERO));
            exportVo.setUnpaidAmount(settingAmountFormat4Str(BigDecimal.ZERO));
        }
        // 保留数字状态契约，仅导出文本使用枚举国际化资源。
        FmsPaymentStatusEnum paymentStatus = FmsPaymentStatusEnum.getEnumByVal(i.getPaymentStatus());
        if (paymentStatus != null) {
            exportVo.setPaymentStatus(i18nConverter.convertConstant(paymentStatus.getI18nKey(), UserLocaleContextHolder.getLocale()));
        }
    }

    private static void orderStatusAndAmountHandle(PurchaseReconciliationDetailRespVo i,
                                                   PurchaseReconciliationReportExportVo exportVo) {
        if (Objects.nonNull(i.getBaseCurrencyAmount())) {
            exportVo.setBaseCurrencyAmount(settingAmountFormat4Str(i.getBaseCurrencyAmount()));
        } else {
            exportVo.setBaseCurrencyAmount(settingAmountFormat4Str(BigDecimal.ZERO));
        }
        if (Objects.nonNull(i.getOrderStatus())) {
            switch (i.getOrderStatus()) {
                case -2:
                    exportVo.setOrderStatus("关闭中");
                    break;
                case -1:
                    exportVo.setOrderStatus("作废中");
                    break;
                case 2:
                    exportVo.setOrderStatus("执行中");
                    break;
                case 3:
                    exportVo.setOrderStatus("已完成");
                    break;
                case 4:
                    exportVo.setOrderStatus("已关闭");
                    break;
                default:
                    break;
            }
        }
    }

}
