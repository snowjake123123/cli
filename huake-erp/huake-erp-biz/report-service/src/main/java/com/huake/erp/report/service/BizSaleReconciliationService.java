package com.huake.erp.report.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ObjectUtil;
import com.alibaba.excel.EasyExcelFactory;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.support.ExcelTypeEnum;
import com.alibaba.excel.util.StringUtils;
import com.alibaba.excel.write.metadata.style.WriteCellStyle;
import com.alibaba.excel.write.style.HorizontalCellStyleStrategy;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.google.common.collect.Lists;
import com.huake.erp.business.util.OrgBaseCurrencyContext;
import com.huake.erp.business.vo.req.BizSaleReconciliationReqVo;
import com.huake.erp.business.vo.resp.BizReportStatisticUpdateRecord;
import com.huake.erp.business.vo.resp.report.BizSaleReconciliationExportVo;
import com.huake.erp.business.vo.resp.report.BizSaleReconciliationPageVo;
import com.huake.erp.business.vo.resp.report.BizSaleReconciliationStatisticVo;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.RecordTimeUtil;
import com.huake.erp.common.tools.util.RedisKeyCacheUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.message.enums.MessagePushEnum;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.report.dao.BizSaleReconciliationMapper;
import com.huake.erp.business.util.ReconciliationExportTemplateUtil;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.util.ExcelUtil;
import com.huake.erp.user.util.JHCellMergeHandler;
import com.huake.erp.wms.api.dto.BusinessBillInfoDto;
import com.huake.erp.wms.service.inv.SaleOutboundCostQueryService;
import com.huake.erp.wms.vo.resp.WmsSaleOutboundCostRowVo;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.springframework.core.io.ClassPathResource;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;

/**
 * @author jiangzc
 * @since 2024-10-30
 */
@Service
@Slf4j
public class BizSaleReconciliationService {


    private static final String CALC_DATA_KEY = RedisKeyCacheUtil.PREFIX + "sale_reconciliation:";

    private static final String CALC_DATA_USER_KEY = RedisKeyCacheUtil.PREFIX + "sale_reconciliation:user:";

    @Resource
    private BizSaleReconciliationMapper saleReconciliationMapper;

    @Resource
    private BizReportStatisticUpdateRecordService reportStatisticUpdateRecordService;

    @Resource
    private SaleOutboundCostQueryService saleOutboundCostQueryService;

    @Resource(name = "threadPoolTaskExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;


    private void formatReqParam(BizSaleReconciliationReqVo request) {
        if (ObjectUtil.isNotNull(request.getStartTime())) {
            request.setStartTime(DateUtil.beginOfDay(request.getStartTime()));
        }
        if (ObjectUtil.isNotNull(request.getEndTime())) {
            request.setEndTime(DateUtil.endOfDay(request.getEndTime()));
        }
        if (CollUtil.isNotEmpty(request.getSupplyOrderTypeList()) && request.getSupplyOrderTypeList().contains(BizSourceBillTypeEnum.INVENTORY.getValue())) {
            // 库存供货行改为 WMS 实际出库口径，供货单据落为销售出库单（9）；11/14/21 仅兼容历史结果数据，待全量刷新覆盖后移除
            ArrayList<Integer> invTypes = Lists.newArrayList(BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue(),
                    BizSourceBillTypeEnum.ENTRY_SHEET.getValue(),
                    BizSourceBillTypeEnum.OTHER_ENTRY_ORDER.getValue(), BizSourceBillTypeEnum.TRANSFER_IN_ORDER.getValue());
            request.getSupplyOrderTypeList().addAll(invTypes);
        }
    }


    /**
     * 获取分页数据
     *
     * @param request 查询条件
     * @return 分页数据
     */
    public BaseResult<Page<BizSaleReconciliationPageVo>> getPage(BizSaleReconciliationReqVo request) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();
        long exportVos = saleReconciliationMapper.getCountByOrgId(orgId);
        // 查询报表更新时间
        BizReportStatisticUpdateRecord updateRecord = reportStatisticUpdateRecordService.getByOrgId(request.getOrgId(), BizSourceBillTypeEnum.SALE_RECONCILIATION.getValue());
        // 首次统计或有源单但统计结果被清理时刷新；已统计完成且无源单时，空结果是正常结果。
        if (updateRecord == null || (exportVos < 1 && saleReconciliationMapper.hasSourceOrdersByOrgId(orgId))) {
            refresh();
            return BaseResult.ofFail(CommonErrorCode.DATA_COMPUTING);
        }
        formatReqParam(request);

        // 创建分页对象
        Page<BizSaleReconciliationPageVo> page = new Page<>(request.getPageNum(), request.getPageSize());
        // 先获取正确的总记录数
        int total = saleReconciliationMapper.getPageCount(request);
        // 如果总数为0，直接返回空分页
        if (total == 0) {
            return BaseResult.ofSuccess(page);
        }
        // 获取分页数据
        List<BizSaleReconciliationPageVo> pageRecords = saleReconciliationMapper.getData(request);
        int start = (request.getPageNum() - 1) * request.getPageSize();
        int end = Math.min(start + request.getPageSize(), pageRecords.size());
        List<BizSaleReconciliationPageVo> pageData = pageRecords.subList(start, end);
        calcAmount(pageData, true);
        page.setTotal(total);
        page.setRecords(pageData);
        return BaseResult.ofSuccess(page);
    }


    /**
     * 异步统计业务对账数据
     *
     * @param request 查询条件
     */
    private void calcSaleReconciliationData(BizSaleReconciliationReqVo request, String processKey, String userKey, boolean isDel) {
        request.setPageNum(CommonConstants.DEFAULT_PAGE_NUM);
        request.setPageSize(Integer.MAX_VALUE);
        if (isDel) {
            saleReconciliationMapper.deleteData(request.getOrgId());
        }
        SecurityUserInfo userInfo = SecurityUtil.getUser();
        threadPoolTaskExecutor.submit(() -> {
            try {
                HuakeSecurityContextHolder.setContext(userInfo);
                List<BizSaleReconciliationPageVo> pageRecords = saleReconciliationMapper.queryOrgAllSales(
                        request, OrgBaseCurrencyContext.currentBaseCurrency());
                if (CollUtil.isNotEmpty(pageRecords)) {
                    // 库存供货运 WMS 实际出库 + ERP 成本结转口径补充（旧冻结乘旧入库单价 SQL 已移除）
                    appendInventorySupply(pageRecords, userInfo.getOrgId());
                    // 计算费用、利润等
                    calcAmount(pageRecords, true);
                    List<BizSaleReconciliationExportVo> exportVos = convertData(pageRecords);
                    List<List<BizSaleReconciliationExportVo>> split = CollUtil.split(exportVos, NumberConstants.ONE_HUNDRED);
                    split.forEach(v -> saleReconciliationMapper.saveData(v));
                }
                // 发送消息广播通知
                Set<Long> members = RedisUtil.getSetMembers(userKey);
                List<Long> userIds = Lists.newArrayList(members);
                Object[] contentParams = {};
                MessagePushParam pushParam = new MessagePushParam(userIds, userInfo.getTenantId(), userInfo.getOrgId());
                pushParam.setBodyParam(new MessageBodyParam(contentParams));
                pushParam.setIsPersistence(Boolean.FALSE);
                pushParam.setPushType(MessagePushEnum.OTHER_PUSH.getKey());
                MessagePushUtil.asyncPushNoTemplateMessage(MessageKeyEnum.CALC_DATA_OVER_MSG, pushParam);

                // 覆盖更新最后记录时间
                reportStatisticUpdateRecordService.updateLatestUpdateRecord(userInfo.getOrgId(), BizSourceBillTypeEnum.SALE_RECONCILIATION.getValue());

                RedisUtil.delete(userKey);
                RedisUtil.delete(processKey);
            } catch (Exception e) {
                log.error("calcSaleReconciliationData error ", e);
            } finally {
                HuakeSecurityContextHolder.clearContext();
            }
        });
    }


    /**
     * 按销售订单补充公共库存供货行，订单专项成本沿用采购、生产等供货金额。
     * 数量与出库事实取 WMS 实际出库，金额取 ERP 成本结转净额（仅已出库口径）；
     * 未出库占用的预计成本待财务确认口径后另行补充，不再沿用旧冻结数量乘旧入库单价的口径。
     *
     * @param pageRecords 业务对账全量订单记录
     * @param orgId       业务组织 ID
     */
    private void appendInventorySupply(List<BizSaleReconciliationPageVo> pageRecords, Long orgId) {
        List<BusinessBillInfoDto> saleOrders = new ArrayList<>();
        for (BizSaleReconciliationPageVo pageRecord : pageRecords) {
            if (pageRecord.getOrderType() == null || !JHLongUtil.isNotNullOrZero(pageRecord.getSaleOrderId())
                    || ObjectUtil.isEmpty(pageRecord.getSaleOrderCode())
                    || !JHLongUtil.isNotNullOrZero(pageRecord.getCreateBy())) {
                log.warn("业务对账库存供货查询跳过身份不完整订单，saleOrderId={}", pageRecord.getSaleOrderId());
                continue;
            }
            BusinessBillInfoDto sourceBill = new BusinessBillInfoDto();
            sourceBill.setBusinessBillType(pageRecord.getOrderType());
            sourceBill.setBusinessBillId(pageRecord.getSaleOrderId());
            sourceBill.setBusinessBillCode(pageRecord.getSaleOrderCode());
            sourceBill.setBusinessBillCreatorId(pageRecord.getCreateBy());
            saleOrders.add(sourceBill);
        }
        if (CollUtil.isEmpty(saleOrders)) {
            return;
        }
        List<WmsSaleOutboundCostRowVo> rows = saleOutboundCostQueryService.queryOutboundCostBySaleOrders(orgId, saleOrders);
        Map<Long, List<WmsSaleOutboundCostRowVo>> rowsByOrder = rows.stream()
                .filter(row -> JHLongUtil.isNotNullOrZero(row.getSaleOrderId()))
                .collect(Collectors.groupingBy(WmsSaleOutboundCostRowVo::getSaleOrderId));
        for (BizSaleReconciliationPageVo pageRecord : pageRecords) {
            List<WmsSaleOutboundCostRowVo> orderRows = rowsByOrder.get(pageRecord.getSaleOrderId());
            if (CollUtil.isEmpty(orderRows)) {
                continue;
            }
            for (WmsSaleOutboundCostRowVo row : orderRows) {
                if (row.getExecutionBillType() == null) {
                    // 导出与筛选按供货单据类型识别库存行，缺少出库单身份的行跳过并依赖日志排查
                    log.warn("业务对账库存供货行缺少出库单身份，saleOrderId={}", pageRecord.getSaleOrderId());
                    continue;
                }
                BizSaleReconciliationPageVo.SupplyOrderVo supplyOrderVo = new BizSaleReconciliationPageVo.SupplyOrderVo();
                supplyOrderVo.setSupplyOrderId(row.getExecutionBillId());
                supplyOrderVo.setSupplyOrderCode(row.getExecutionBillCode());
                supplyOrderVo.setSupplyOrderType(row.getExecutionBillType());
                supplyOrderVo.setSupplyOrderAmount(ObjectUtil.defaultIfNull(row.getCostAmount(), BigDecimal.ZERO));
                pageRecord.getSupplyOrderList().add(supplyOrderVo);
            }
        }
    }

    private static void calcAmount(List<BizSaleReconciliationPageVo> pageRecords, boolean formatDecimal) {
        // 计算毛利润等字段
        for (BizSaleReconciliationPageVo pageRecord : pageRecords) {
            // 结汇总额
            List<BizSaleReconciliationPageVo.CollectionClaimVo> collectionClaimList = pageRecord.getCollectionClaimList();
            BigDecimal totalExchangeSettlementAmount = collectionClaimList.stream()
                    .map(BizSaleReconciliationPageVo.CollectionClaimVo::getExchangeSettlementAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
            pageRecord.setTotalExchangeSettlementAmount(settingAmountFormat(totalExchangeSettlementAmount));
            // 供货单金额
            List<BizSaleReconciliationPageVo.SupplyOrderVo> supplyOrderList = pageRecord.getSupplyOrderList();
            // 空成本按历史口径不计金额，避免币别字段缺失阻断整批刷新。
            supplyOrderList.forEach(supply -> supply.setSupplyOrderAmount(
                    settingAmountFormat(Objects.requireNonNullElse(supply.getSupplyOrderAmount(), BigDecimal.ZERO))));
            BigDecimal totalSupplyOrderAmount = supplyOrderList.stream()
                    .map(BizSaleReconciliationPageVo.SupplyOrderVo::getSupplyOrderAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
            pageRecord.setTotalSupplyOrderAmount(settingAmountFormat(totalSupplyOrderAmount));
            // 费用单金额
            List<BizSaleReconciliationPageVo.FmsExpenseVo> expenseOrderList = pageRecord.getFmsExpenseList();
            BigDecimal totalExpenseOrderAmount = expenseOrderList.stream()
                    .map(BizSaleReconciliationPageVo.FmsExpenseVo::getExpenseOrderAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
            pageRecord.setTotalExpenseOrderAmount(settingAmountFormat(totalExpenseOrderAmount));
            // 毛利润=结汇总额-供货总额-费用总额，毛利率等于毛利润除以结汇总额(本币)*100%，保留2位小数
            BigDecimal grossProfit = totalExchangeSettlementAmount.subtract(totalSupplyOrderAmount).subtract(totalExpenseOrderAmount);
            pageRecord.setGrossProfit(settingAmountFormat(grossProfit));
            if (ObjectUtil.isNotNull(totalExchangeSettlementAmount) && totalExchangeSettlementAmount.compareTo(BigDecimal.ZERO) > 0) {
                String s = grossProfit.multiply(BigDecimal.valueOf(100)).divide(totalExchangeSettlementAmount, 2, RoundingMode.HALF_UP) + "%";
                pageRecord.setGrossProfitRate(s);
            }
            if (CollUtil.isEmpty(collectionClaimList) && formatDecimal) {
                pageRecord.setTotalExchangeSettlementAmount(null);
            }
            // 供货单金额
            if (CollUtil.isEmpty(supplyOrderList) && formatDecimal) {
                pageRecord.setTotalSupplyOrderAmount(null);
            }
            // 费用单金额
            if (CollUtil.isEmpty(expenseOrderList) && formatDecimal) {
                pageRecord.setTotalExpenseOrderAmount(null);
            }
            pageRecord.setTotalOrderAmount(settingAmountFormat(pageRecord.getTotalOrderAmount()));
            pageRecord.setBaseCurrencyTotalAmount(settingAmountFormat(pageRecord.getBaseCurrencyTotalAmount()));
        }
    }


    /**
     * 汇总金额
     *
     * @param request 请求参数
     * @return 查询结果
     */
    public BizSaleReconciliationStatisticVo getStatistic(BizSaleReconciliationReqVo request) {
        formatReqParam(request);
        List<BizSaleReconciliationPageVo> pageVoList = saleReconciliationMapper.getData(request);
        BizSaleReconciliationStatisticVo statisticVo = new BizSaleReconciliationStatisticVo();
        if (CollUtil.isEmpty(pageVoList)) {
            return statisticVo;
        }
        // 费用、利润等计算
        calcAmount(pageVoList, false);
        statisticVo.setBaseCurrencyTotalAmount(settingAmountFormat(pageVoList.stream().map(BizSaleReconciliationPageVo::getBaseCurrencyTotalAmount).reduce(BigDecimal.ZERO, BigDecimal::add)));
        statisticVo.setTotalExchangeSettlementAmount(
                settingAmountFormat(pageVoList.stream().map(BizSaleReconciliationPageVo::getTotalExchangeSettlementAmount).reduce(BigDecimal.ZERO, BigDecimal::add)));
        statisticVo.setSupplyOrderAmount(settingAmountFormat(pageVoList.stream().map(BizSaleReconciliationPageVo::getTotalSupplyOrderAmount).reduce(BigDecimal.ZERO, BigDecimal::add)));
        statisticVo.setExpenseOrderAmount(settingAmountFormat(pageVoList.stream().map(BizSaleReconciliationPageVo::getTotalExpenseOrderAmount).reduce(BigDecimal.ZERO, BigDecimal::add)));
        statisticVo.setGrossProfit(settingAmountFormat(pageVoList.stream().map(BizSaleReconciliationPageVo::getGrossProfit).reduce(BigDecimal.ZERO, BigDecimal::add)));

        // 查询报表更新时间
        BizReportStatisticUpdateRecord updateRecord = reportStatisticUpdateRecordService.getByOrgId(request.getOrgId(), BizSourceBillTypeEnum.SALE_RECONCILIATION.getValue());
        if (Objects.nonNull(updateRecord)) {
            statisticVo.setLatestUpdateTime(updateRecord.getLatestUpdateTime());
        }
        return statisticVo;
    }


    /**
     * 销售制单人列表
     *
     * @return 查询结果
     */
    public BaseResult<List<DownListVo>> getCreators() {
        BizSaleReconciliationReqVo request = new BizSaleReconciliationReqVo();
        request.setOrgId(SecurityUtil.getUser().getOrgId());
        return BaseResult.ofSuccess(saleReconciliationMapper.getSalesCreators(request));
    }


    /**
     * 所属部门列表
     *
     * @return 查询结果
     */
    public BaseResult<List<DownListVo>> getDeptList() {
        BizSaleReconciliationReqVo request = new BizSaleReconciliationReqVo();
        request.setOrgId(SecurityUtil.getUser().getOrgId());
        return BaseResult.ofSuccess(saleReconciliationMapper.getSalesDepts(request));
    }


    /**
     * 认领人列表
     *
     * @return 查询结果
     */
    public BaseResult<List<DownListVo>> getClaimantUsers() {
        BizSaleReconciliationReqVo request = new BizSaleReconciliationReqVo();
        request.setOrgId(SecurityUtil.getUser().getOrgId());
        return BaseResult.ofSuccess(saleReconciliationMapper.getClaimantUsers(request));
    }

    /**
     * 按组织本位币表头导出业务对账，订单金额保留原币。
     *
     * @param request 请求参数
     * @param response Excel 文件响应
     * @return 业务对账导出结果
     */
    public BaseResult<Object> export(BizSaleReconciliationReqVo request, HttpServletResponse response) {
        // 1. 沿用现有组织权限及筛选条件取数。
        formatReqParam(request);
        log.info("业务对账导出开始，orgId = {}", request.getOrgId());
        RecordTimeUtil.task("export");
        RecordTimeUtil.start("getData");
        List<BizSaleReconciliationPageVo> pageVoList = saleReconciliationMapper.getData(request);
        RecordTimeUtil.stop();
        if (CollUtil.isEmpty(pageVoList)) {
            return BaseResult.ofFail(CommonErrorCode.THERE_IS_NO_DATA_AVAILABLE_FOR_EXPORT_TEMPORARILY);
        }
        String baseCurrency = OrgBaseCurrencyContext.currentBaseCurrency();
        // 费用、利润等计算
        RecordTimeUtil.start("calcAmount");
        calcAmount(pageVoList, true);
        RecordTimeUtil.stop();
        ExcelUtil.setMetaData(response);
        //内容策略
        WriteCellStyle headWriteCellStyle = new WriteCellStyle();
        WriteCellStyle contentWriteCellStyle = new WriteCellStyle();
        //设置 水平居中
        contentWriteCellStyle.setHorizontalAlignment(HorizontalAlignment.CENTER);
        //设置 垂直居中
        contentWriteCellStyle.setVerticalAlignment(VerticalAlignment.CENTER);
        HorizontalCellStyleStrategy horizontalCellStyleStrategy = new HorizontalCellStyleStrategy(headWriteCellStyle, contentWriteCellStyle);
        org.springframework.core.io.Resource resource = new ClassPathResource("templates/saleReconciliationExportExcel.xlsx");
        RecordTimeUtil.start("convertExportData");
        List<BizSaleReconciliationExportVo> exportVos = convertExportData(pageVoList);
        RecordTimeUtil.stop();
        // 2. 仅替换模板本位币标签，已落位金额不重复换算。
        try (InputStream template = ReconciliationExportTemplateUtil.withBaseCurrency(resource.getInputStream(), baseCurrency)) {
            ExcelWriter excelWriter = EasyExcelFactory.write(response.getOutputStream())
                    .registerWriteHandler(horizontalCellStyleStrategy)
                    .registerWriteHandler(new JHCellMergeHandler(0, BizSaleReconciliationExportVo.class))
                    .withTemplate(template)
                    .excelType(ExcelTypeEnum.XLSX)
                    .build();
            RecordTimeUtil.start("writeSheet");
            ExcelUtil.writeSheet(excelWriter, NumberConstants.ZERO, NumberConstants.ZERO, exportVos);
            ExcelUtil.close(excelWriter, response);
            RecordTimeUtil.stop();
        } catch (IOException e) {
            log.error("业务对账数据-导出失败", e);
            return BaseResult.ofFail(CommonErrorCode.EXPORT_FAILED);
        }
        RecordTimeUtil.printAndClear();
        log.info("业务对账导出完成，orderCount = {}，baseCurrency = {}", pageVoList.size(), baseCurrency);
        return BaseResult.ofSuccess(pageVoList);
    }

    private List<BizSaleReconciliationExportVo> convertExportData(List<BizSaleReconciliationPageVo> pageVoList) {
        List<BizSaleReconciliationExportVo> exportVos = new ArrayList<>();
        AtomicInteger index = new AtomicInteger(1);

        for (BizSaleReconciliationPageVo orderVo : pageVoList) {
            // 设置行号
            orderVo.setRowIndex(index.getAndIncrement());

            // 获取三个列表的最大长度，确保至少有一行数据
            int maxRows = Math.max(1, Math.max(
                    CollUtil.isEmpty(orderVo.getCollectionClaimList()) ? 0 : orderVo.getCollectionClaimList().size(),
                    Math.max(
                            CollUtil.isEmpty(orderVo.getSupplyOrderList()) ? 0 : orderVo.getSupplyOrderList().size(),
                            CollUtil.isEmpty(orderVo.getFmsExpenseList()) ? 0 : orderVo.getFmsExpenseList().size()
                    )
            ));

            // 循环创建行数据
            for (int i = 0; i < maxRows; i++) {
                BizSaleReconciliationExportVo exportVo = BeanUtil.copyProperties(orderVo, BizSaleReconciliationExportVo.class);
                exportVo.setTotalOrderAmount(settingAmountFormat(exportVo.getTotalOrderAmount()));
                exportVo.setBaseCurrencyTotalAmount(settingAmountFormat(exportVo.getBaseCurrencyTotalAmount()));
                // 设置收款信息
                List<BizSaleReconciliationPageVo.CollectionClaimVo> claimList = orderVo.getCollectionClaimList();
                if (!CollUtil.isEmpty(claimList) && i < claimList.size()) {
                    BeanUtil.copyProperties(claimList.get(i), exportVo);
                    exportVo.setExchangeSettlementAmount(settingAmountFormat(exportVo.getExchangeSettlementAmount()));
                }

                // 设置供货信息
                List<BizSaleReconciliationPageVo.SupplyOrderVo> supplyList = orderVo.getSupplyOrderList();
                if (!CollUtil.isEmpty(supplyList) && i < supplyList.size()) {
                    BeanUtil.copyProperties(supplyList.get(i), exportVo);
                    String supplyOrderName;
                    switch (exportVo.getSupplyOrderType()) {
                        case 3 -> supplyOrderName = "采购";
                        case 7 -> supplyOrderName = "生产";
                        case 9 -> supplyOrderName = "销售出库单";
                        case 11, 14, 21 -> supplyOrderName = "入库单";
                        default -> supplyOrderName = StringUtils.EMPTY;
                    }
                    exportVo.setSupplyOrderName(supplyOrderName);
                    exportVo.setSupplyOrderAmount(settingAmountFormat(exportVo.getSupplyOrderAmount()));
                    exportVo.setTotalSupplyOrderAmount(settingAmountFormat(exportVo.getTotalSupplyOrderAmount()));
                }

                // 设置费用信息
                List<BizSaleReconciliationPageVo.FmsExpenseVo> expenseList = orderVo.getFmsExpenseList();
                if (!CollUtil.isEmpty(expenseList) && i < expenseList.size()) {
                    BeanUtil.copyProperties(expenseList.get(i), exportVo);
                    exportVo.setExpenseOrderAmount(settingAmountFormat(exportVo.getExpenseOrderAmount()));
                    exportVo.setTotalExpenseOrderAmount(settingAmountFormat(exportVo.getTotalExpenseOrderAmount()));
                    exportVo.setGrossProfit(settingAmountFormat(exportVo.getGrossProfit()));
                }

                exportVos.add(exportVo);
            }
        }
        return exportVos;
    }

    private List<BizSaleReconciliationExportVo> convertData(List<BizSaleReconciliationPageVo> pageVoList) {
        List<BizSaleReconciliationExportVo> exportVos = new ArrayList<>();
        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();
        Long tenantId = user.getTenantId();
        Date updateTime = new Date();

        for (BizSaleReconciliationPageVo orderVo : pageVoList) {
            List<BizSaleReconciliationPageVo.CollectionClaimVo> claimList = orderVo.getCollectionClaimList();
            List<BizSaleReconciliationPageVo.SupplyOrderVo> supplyList = orderVo.getSupplyOrderList();
            List<BizSaleReconciliationPageVo.FmsExpenseVo> expenseList = orderVo.getFmsExpenseList();

            if (orderVo.getBaseCurrencyTotalAmount() == null) {
                log.warn("订单 {} 本位币总金额为空，设置为 0", orderVo.getId());
                orderVo.setBaseCurrencyTotalAmount(BigDecimal.ZERO);
            }

            // 如果三个列表都为空，则只添加一条基本记录
            if (CollUtil.isEmpty(expenseList) && CollUtil.isEmpty(supplyList) && CollUtil.isEmpty(claimList)) {
                BizSaleReconciliationExportVo exportVo = BeanUtil.copyProperties(orderVo, BizSaleReconciliationExportVo.class);
                exportVo.setId(IdWorker.getId());
                exportVo.setOrgId(orgId);
                exportVo.setTenantId(tenantId);
                exportVo.setUpdateTime(updateTime);
                exportVos.add(exportVo);
                continue;
            }

            // 获取三个列表的最大长度
            int claimSize = CollUtil.isEmpty(claimList) ? 0 : claimList.size();
            int supplySize = CollUtil.isEmpty(supplyList) ? 0 : supplyList.size();
            int expenseSize = CollUtil.isEmpty(expenseList) ? 0 : expenseList.size();
            int maxSize = Math.max(claimSize, Math.max(supplySize, expenseSize));

            // 创建结果列表
            for (int i = 0; i < maxSize; i++) {
                BizSaleReconciliationExportVo exportVo = new BizSaleReconciliationExportVo(IdWorker.getId());

                // 复制基本属性
                BeanUtil.copyProperties(orderVo, exportVo);

                // 设置组织ID和租户ID
                exportVo.setId(IdWorker.getId());
                exportVo.setUpdateTime(updateTime);
                exportVo.setOrgId(orgId);
                exportVo.setTenantId(tenantId);

                // 设置收款信息
                if (i < claimSize) {
                    BizSaleReconciliationPageVo.CollectionClaimVo claimVo = claimList.get(i);
                    exportVo.setOrderId(claimVo.getOrderId());
                    exportVo.setOrderCode(claimVo.getOrderCode());
                    exportVo.setReceiveDate(claimVo.getReceiveDate());
                    exportVo.setIsFullReceipt(claimVo.getIsFullReceipt());
                    exportVo.setReceiptAccountId(claimVo.getReceiptAccountId());
                    exportVo.setReceiptAccountName(claimVo.getReceiptAccountName());
                    exportVo.setExchangeSettlementAmount(settingAmountFormat(claimVo.getExchangeSettlementAmount()));
                    exportVo.setClaimantId(claimVo.getClaimantId());
                    exportVo.setClaimantName(claimVo.getClaimantName());
                }

                // 设置供货信息
                if (i < supplySize) {
                    BizSaleReconciliationPageVo.SupplyOrderVo supplyVo = supplyList.get(i);
                    exportVo.setSupplyOrderId(supplyVo.getSupplyOrderId());
                    exportVo.setSupplyOrderCode(supplyVo.getSupplyOrderCode());
                    exportVo.setSupplyOrderType(supplyVo.getSupplyOrderType());
                    exportVo.setSupplyOrderAmount(settingAmountFormat(supplyVo.getSupplyOrderAmount()));
                }

                // 设置费用信息
                if (i < expenseSize) {
                    BizSaleReconciliationPageVo.FmsExpenseVo expenseVo = expenseList.get(i);
                    exportVo.setExpenseOrderId(expenseVo.getExpenseOrderId());
                    exportVo.setExpenseOrderCode(expenseVo.getExpenseOrderCode());
                    exportVo.setExpenseOrderType(expenseVo.getExpenseOrderType());
                    exportVo.setExpenseOrderAmount(settingAmountFormat(expenseVo.getExpenseOrderAmount()));
                }

                exportVos.add(exportVo);
            }
        }
        return exportVos;
    }

    public Boolean refresh() {
        SecurityUserInfo user = SecurityUtil.getUser();
        String userKey = CALC_DATA_USER_KEY + user.getOrgId();
        RedisUtil.setAdd(userKey, user.getUserId());
        String processKey = CALC_DATA_KEY + user.getOrgId();
        Boolean tryLock = RedisUtil.tryLock(processKey, 1, NumberConstants.SIX_HUNDRED, TimeUnit.SECONDS);
        if (tryLock) {
            // 统计数据
            BizSaleReconciliationReqVo request = new BizSaleReconciliationReqVo();
            request.setOrgId(user.getOrgId());
            calcSaleReconciliationData(request, processKey, userKey, true);
        }
        return true;
    }

    public void emptyBizSaleReconciliation() {
        saleReconciliationMapper.emptyData();
    }
}
