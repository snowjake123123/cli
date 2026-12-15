package com.huake.erp.report.service.purchase;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bp.service.BpSupplierArchivesService;
import com.huake.erp.business.dao.BizPurchaseOrderBaseMapper;
import com.huake.erp.business.service.inq.InqPurInquiryQueryService;
import com.huake.erp.business.vo.req.inq.InqPurInquirySheetQueryVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHDateComparisonUtils;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.report.vo.resp.purchase.PurchaseSupplierAnalysisRespVo;
import com.huake.erp.report.vo.resp.purchase.PurchaseSupplierAnalysisTotalRespVo;
import com.huake.erp.report.vo.resp.purchase.PurchaseSupplierProcurementReportParam;
import com.huake.erp.report.vo.resp.purchase.PurchaseSupplierProcurementRespVo;
import com.huake.erp.report.vo.resp.purchase.PurchasestParam;
import com.huake.erp.report.vo.resp.purchase.SupplierAfterSalesDetailRespVo;
import com.huake.erp.report.vo.resp.purchase.SupplierInquiryDetailRespVo;
import com.huake.erp.report.vo.resp.purchase.SupplierInquiryKindRespVo;
import com.huake.erp.report.vo.resp.purchase.SupplierOrderDetailRespVo;
import com.huake.erp.report.vo.resp.purchase.SupplierOverviewRespVo;
import com.huake.erp.report.vo.resp.purchase.SupplierProductDetailRespVo;
import com.huake.erp.report.vo.resp.purchase.SupplierSummaryRespVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.user.aspect.DataScopeAspect;
import com.huake.erp.user.service.SysRoleDataPermissionService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.collections4.MapUtils;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static com.huake.erp.common.tools.util.TimeUtil.dateToString;
import static com.huake.erp.common.tools.util.TimeUtil.yearAndMonthToDate;
import static com.huake.erp.model.base.constants.CharacterConstants.PLUS;
import static com.huake.erp.system.util.AmountUtil.compareCalculation;
import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;

/**
 * @author rex
 * @since 2025-04-23
 */
@Slf4j
@Service
public class PurchaseSupplierReportService {

    @Resource
    private BizPurchaseOrderBaseMapper purchaseOrderBaseMapper;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private InqPurInquiryQueryService inqPurInquiryQueryService;
    @Resource
    private SysRoleDataPermissionService roleDataPermissionService;
    @Resource
    private SysParamSettingService paramSettingService;
    @Resource
    private BpSupplierArchivesService supplierArchivesService;

    /**
     * 生成原趋势图的顺序月份映射。
     *
     * @return 月份映射
     */
    public static Map<Integer, Integer> generateMonthMapWithOrder() {
        int currentYear = YearMonth.now().getYear();
        Map<Integer, Integer> monthMap = new LinkedHashMap<>();

        IntStream.rangeClosed(1, 12)
                .forEach(month -> {
                    YearMonth ym = YearMonth.of(currentYear, month);
                    monthMap.put(Integer.valueOf(ym.format(DateTimeFormatter.ofPattern("MM"))), month);
                });

        return monthMap;
    }

    /**
     * 查询原采购产品分析分页。
     *
     * @param param 查询条件
     * @return 原采购产品分页
     */
    public Page<PurchaseSupplierProcurementRespVo> list(PurchaseSupplierProcurementReportParam param) {
        // 设置结束时间为最后一天的结束时间
        setTime(param);
        Page<PurchaseSupplierProcurementReportParam> page = new Page<>(param.getPageNum(), param.getPageSize());
        SecurityUserInfo user = SecurityUtil.getUser();
        param.setOrgId(user.getOrgId());
        Page<PurchaseSupplierProcurementRespVo> funnelCreateBy = purchaseOrderBaseMapper.reportList(page, param);
        funnelCreateBy.getRecords().forEach(i -> {
            i.setPurchasePdAmount(settingAmountFormat(i.getPurchasePdAmount()));
            if (i.getPurchasePdNum() != null && i.getPurchasePdNum().compareTo(BigDecimal.ZERO) > 0) {
                i.setAveragePurchasePrice(settingAmountFormat(i.getPurchasePdAmount().divide(i.getPurchasePdNum(), 2, RoundingMode.HALF_UP)));
            }
        });
        return funnelCreateBy;
    }

    /**
     * 按供货商聚合采购、询价成交和售后指标，在数据库全局排序后分页。
     *
     * @param param 统计日期、供货商及分页排序条件
     * @return 供货商统计分页
     */
    public Page<SupplierSummaryRespVo> supplierSummaryList(PurchaseSupplierProcurementReportParam param) {
        prepareReportParam(param, false);
        return purchaseOrderBaseMapper.supplierSummaryList(reportPage(param), param, inquiryContext(param));
    }

    /**
     * 按产品编码归并采购数量和本位币产品金额，改为数据库分页。
     *
     * @param param 必须指定单个供货商
     * @return 采购产品种类分页
     */
    public Page<SupplierProductDetailRespVo> supplierProductDetailList(PurchaseSupplierProcurementReportParam param) {
        prepareReportParam(param, true);
        return purchaseOrderBaseMapper.supplierProductDetailList(reportPage(param), param);
    }

    /**
     * 直接聚合采购主单与去重售后单，不再加载全部产品到Java累加。
     *
     * @param param 统计日期及供货商筛选
     * @return 顶部订单金额、单数、均额及售后单数
     */
    public BaseResult<PurchaseSupplierAnalysisTotalRespVo> getSupplierAnalysisTotal(PurchaseSupplierProcurementReportParam param) {
        prepareReportParam(param, false);
        return BaseResult.ofSuccess(purchaseOrderBaseMapper.getSupplierAnalysisTotal(param));
    }

    /**
     * 查询同口径供货商摘要，并经原档案权限校验后读取默认业务联系人。
     *
     * @param param 必须指定单个供货商
     * @return 统计概览；采购来源范围内无可见记录时为空
     */
    public SupplierOverviewRespVo overview(PurchaseSupplierProcurementReportParam param) {
        // 1. 摘要复用主表数据集，不能通过供货商ID绕过报表数据范围。
        prepareReportParam(param, true);
        SupplierOverviewRespVo result = purchaseOrderBaseMapper.supplierOverview(param, inquiryContext(param));
        if (result == null) {
            return null;
        }
        // 2. 联系人属于档案信息，沿用档案详情权限，不借报表权限扩大可见范围。
        BaseResult<Object> permission = supplierArchivesService.detailPermissionCheck(param.getSupplierId(), null, null);
        if (!permission.isSuccess()) {
            throw new ServiceException(permission.errorCode());
        }
        result.setBusinessContacts(purchaseOrderBaseMapper.supplierBusinessContacts(param));
        result.setStartTime(param.getStartTime());
        result.setEndTime(param.getEndTime());
        log.debug("供货商订购分析概览完成，supplierId={}, contactCount={}",
                param.getSupplierId(), result.getBusinessContacts().size());
        return result;
    }

    /**
     * 查询计入采购统计的订单，每张主单一行。
     *
     * @param param 必须指定单个供货商
     * @return 采购订单分页
     */
    public Page<SupplierOrderDetailRespVo> orderDetail(PurchaseSupplierProcurementReportParam param) {
        prepareReportParam(param, true);
        return purchaseOrderBaseMapper.supplierOrderDetail(reportPage(param), param);
    }

    /**
     * 查询当前可见的报价产品记录，同产品多数量、多单位报价分别保留。
     *
     * @param param 必须指定单个供货商
     * @return 询价产品行分页，销售订单编号为去重列表
     */
    public Page<SupplierInquiryDetailRespVo> inquiryDetail(PurchaseSupplierProcurementReportParam param) {
        prepareReportParam(param, true);
        return purchaseOrderBaseMapper.supplierInquiryDetail(reportPage(param), param, inquiryContext(param));
    }

    /**
     * 按产品编码归并当前可见询价报价，指导价不乘数量。
     *
     * @param param 必须指定单个供货商
     * @return 询价产品种类分页
     */
    public Page<SupplierInquiryKindRespVo> inquiryProductDetail(PurchaseSupplierProcurementReportParam param) {
        prepareReportParam(param, true);
        return purchaseOrderBaseMapper.supplierInquiryProductDetail(reportPage(param), param, inquiryContext(param));
    }

    /**
     * 按售后SKU产品行展示问题，同单多个产品不合并。
     *
     * @param param 必须指定单个供货商
     * @return 售后SKU产品行分页
     */
    public Page<SupplierAfterSalesDetailRespVo> afterSalesDetail(PurchaseSupplierProcurementReportParam param) {
        prepareReportParam(param, true);
        return purchaseOrderBaseMapper.supplierAfterSalesDetail(reportPage(param), param);
    }

    /**
     * 校验报表日期、分页和供货商，并覆盖客户端组织及权限上下文。
     *
     * @param param           报表查询条件
     * @param requireSupplier 是否要求单个供货商
     */
    private void prepareReportParam(PurchaseSupplierProcurementReportParam param, boolean requireSupplier) {
        // 1. 默认包含当天的最近90天，不交换错误日期，不吞掉非法分页或排序。
        Date today = DateUtil.beginOfDay(new Date());
        param.setStartTime(DateUtil.beginOfDay(param.getStartTime() == null ? DateUtil.offsetDay(today, -89) : param.getStartTime()));
        param.setEndTime(DateUtil.endOfDay(param.getEndTime() == null ? today : param.getEndTime()));
        if (param.getStartTime().after(param.getEndTime()) || param.getPageNum() == null || param.getPageSize() == null
                || param.getPageNum() < 1 || param.getPageSize() < 1
                || (requireSupplier && !JHLongUtil.isNotNullOrZero(param.getSupplierId()))) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        if (!requireSupplier) {
            param.setSupplierId(null);
        } else {
            param.setSupplierIds(List.of(param.getSupplierId()));
        }
        if (param.getSortList() != null) {
            param.getSortList().forEach(sort -> {
                if (sort == null || sort.getSortName() == null || !sort.getSortName().matches("[A-Za-z][A-Za-z0-9_]*")
                        || !("ASC".equalsIgnoreCase(sort.getSortMark()) || "DESC".equalsIgnoreCase(sort.getSortMark()))) {
                    throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
                }
            });
        }
        // 2. 数据范围仍由原权限组件生成，采购按制单人、售后按创建人；清空客户端注入参数。
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        param.setOrgId(simpleUser.getOrgId());
        param.setUserId(simpleUser.getUserId());
        param.setParams(new HashMap<>());
        param.setUserIdsPermission(Collections.emptyList());
        param.setDeptIdsPermission(Collections.emptyList());
        param.setPostIdsPermission(Collections.emptyList());
        SecurityUserInfo user = SecurityUtil.getUser();
        HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getRequest();
        Set<Long> scopeUserIds = Boolean.TRUE.equals(user.getIsTenantAdmin()) || user.isOrgGeneralManager()
                ? Set.of(0L) : roleDataPermissionService.getCurrentUserAuthScopeUser(user, request.getHeader(CommonConstants.MENU_KEY));
        param.getParams().put("purchaseScope", DataScopeAspect.buildDataScopeSql(scopeUserIds, "bpob", "prepared_by"));
        param.getParams().put("afterSalesScope", DataScopeAspect.buildDataScopeSql(scopeUserIds, "aso", "create_by"));
        log.debug("供货商订购分析查询，orgId={}, supplierId={}, startTime={}, endTime={}",
                simpleUser.getOrgId(), param.getSupplierId(), param.getStartTime(), param.getEndTime());
    }

    /**
     * 复用采购询价团队查询上下文；产品与报价权限在同一基础SQL中进一步收敛。
     *
     * @param param 已覆盖组织和用户的报表条件
     * @return 后端创建的询价权限条件，不从客户端接收
     */
    private InqPurInquirySheetQueryVo inquiryContext(PurchaseSupplierProcurementReportParam param) {
        InqPurInquirySheetQueryVo query = new InqPurInquirySheetQueryVo();
        query.setTab(1);
        inqPurInquiryQueryService.setData(query, SecurityUtil.getUser());
        param.getParams().put("restrictQuotation", Boolean.FALSE.equals(
                paramSettingService.getBooleanValue(SysParamKeyEnum.PURCHASE_RFQ_QUOTATION_ISOLATE, param.getOrgId())));
        return query;
    }

    /**
     * 设置比较数据(同比/环比)
     *
     * @param target       目标对象(设置结果)
     * @param source       来源数据(比较期数据)
     * @param isYearOnYear true-同比 false-环比
     */
    private void setComparisonData(PurchaseSupplierAnalysisTotalRespVo target,
                                   PurchaseSupplierAnalysisTotalRespVo source,
                                   boolean isYearOnYear) {
        if (Objects.isNull(source)) {
            return;
        }
        if (isYearOnYear) {
            target.setPurchasePdNumYear(compareCalculation(
                    target.getPurchasePdNum() != null ? target.getPurchasePdNum() : BigDecimal.ZERO,
                    source.getPurchasePdNum() != null ? source.getPurchasePdNum() : BigDecimal.ZERO
            ));
            target.setPurchasePdAmountYear(compareCalculation(
                    target.getPurchasePdAmount() != null ? target.getPurchasePdAmount() : BigDecimal.ZERO,
                    source.getPurchasePdAmount() != null ? source.getPurchasePdAmount() : BigDecimal.ZERO
            ));
            target.setAveragePurchasePriceYear(compareCalculation(
                    target.getAveragePurchasePrice() != null ? target.getAveragePurchasePrice() : BigDecimal.ZERO,
                    source.getAveragePurchasePrice() != null ? source.getAveragePurchasePrice() : BigDecimal.ZERO
            ));
        } else {
            target.setPurchasePdNumChain(compareCalculation(
                    target.getPurchasePdNum() != null ? target.getPurchasePdNum() : BigDecimal.ZERO,
                    source.getPurchasePdNum() != null ? source.getPurchasePdNum() : BigDecimal.ZERO
            ));
            target.setPurchasePdAmountChain(compareCalculation(
                    target.getPurchasePdAmount() != null ? target.getPurchasePdAmount() : BigDecimal.ZERO,
                    source.getPurchasePdAmount() != null ? source.getPurchasePdAmount() : BigDecimal.ZERO
            ));
            target.setAveragePurchasePriceChain(compareCalculation(
                    target.getAveragePurchasePrice() != null ? target.getAveragePurchasePrice() : BigDecimal.ZERO,
                    source.getAveragePurchasePrice() != null ? source.getAveragePurchasePrice() : BigDecimal.ZERO
            ));
        }
    }

    /**
     * 报表分组、CTE的总数交由数据库包装查询计算，关闭分页器的连接裁剪优化。
     *
     * @param param 分页条件
     * @return 数据库分页参数
     */
    private Page<PurchaseSupplierProcurementReportParam> reportPage(PurchaseSupplierProcurementReportParam param) {
        Page<PurchaseSupplierProcurementReportParam> page = new Page<>(param.getPageNum(), param.getPageSize());
        page.setOptimizeCountSql(false);
        return page;
    }

    /**
     * 查询产品名称分页候选。
     *
     * @param param 查询条件
     * @return 产品名称分页
     */
    public Page<DownListVo> groupPdNameList(PurchaseSupplierProcurementReportParam param) {
        // 设置结束时间为最后一天的结束时间
        setTime(param);
        Page<PurchaseSupplierProcurementReportParam> page = new Page<>(param.getPageNum(), param.getPageSize());
        SecurityUserInfo user = SecurityUtil.getUser();
        param.setOrgId(user.getOrgId());
        Page<DownListVo> funnelCreateBy = purchaseOrderBaseMapper.groupPdNameList(page, param);
        return funnelCreateBy;
    }

    /**
     * 查询供货商分页候选。
     *
     * @param param 查询条件
     * @return 供货商分页
     */
    public Page<DownListVo> supplierList(PurchaseSupplierProcurementReportParam param) {
        // 设置结束时间为最后一天的结束时间
        setTime(param);
        Page<PurchaseSupplierProcurementReportParam> page = new Page<>(param.getPageNum(), param.getPageSize());
        SecurityUserInfo user = SecurityUtil.getUser();
        param.setOrgId(user.getOrgId());
        Page<DownListVo> funnelDepts = purchaseOrderBaseMapper.supplierList(page, param);
        return funnelDepts;
    }

    /**
     * 查询原产品名称漏斗候选。
     *
     * @param param 查询条件
     * @return 产品名称候选
     */
    public List<DownListVo> funnelGroupPdNameList(PurchaseSupplierProcurementReportParam param) {
        // 设置结束时间为最后一天的结束时间
        setTime(param);
        SecurityUserInfo user = SecurityUtil.getUser();
        param.setOrgId(user.getOrgId());
        List<DownListVo> funnelCreateBy = purchaseOrderBaseMapper.groupPdNameList(param);
        return funnelCreateBy;
    }

    /**
     * 查询原供货商漏斗候选。
     *
     * @param param 查询条件
     * @return 供货商候选
     */
    public List<DownListVo> funnelSupplierList(PurchaseSupplierProcurementReportParam param) {
        // 设置结束时间为最后一天的结束时间
        setTime(param);
        SecurityUserInfo user = SecurityUtil.getUser();
        param.setOrgId(user.getOrgId());
        List<DownListVo> funnelDepts = purchaseOrderBaseMapper.supplierList(param);
        return funnelDepts;
    }

    private PurchaseSupplierAnalysisRespVo createEmptyVo(Long supplierId, int year, int month) {
        PurchaseSupplierAnalysisRespVo vo = new PurchaseSupplierAnalysisRespVo();
        vo.setSupplierId(supplierId);
        vo.setYear(year);
        vo.setMonth(month);
        return vo;
    }

    /**
     * 查询产品型号分页候选。
     *
     * @param param 查询条件
     * @return 产品型号分页
     */
    public Page<DownListVo> groupPdModelList(PurchaseSupplierProcurementReportParam param) {
        // 设置结束时间为最后一天的结束时间
        setTime(param);
        Page<PurchaseSupplierProcurementReportParam> page = new Page<>(param.getPageNum(), param.getPageSize());
        SecurityUserInfo user = SecurityUtil.getUser();
        param.setOrgId(user.getOrgId());
        Page<DownListVo> funnelCreateBy = purchaseOrderBaseMapper.groupPdModelList(page, param);
        Locale locale = UserLocaleContextHolder.getLocale();
        funnelCreateBy.getRecords().forEach(downListVo -> {
            if (CharSequenceUtil.equals(downListVo.getValue(), NullDefaultConstants.NULL_STR)) {
                downListVo.setValue(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return funnelCreateBy;
    }

    public List<PurchaseSupplierAnalysisRespVo> getSupplierAnalysisList(PurchaseSupplierProcurementReportParam param) {
        // 1. 获取所有月份范围（保持原有顺序）
        Map<Integer, Integer> allMonths = generateMonthMapWithOrder();

        SecurityUserInfo user = SecurityUtil.getUser();
        param.setOrgId(user.getOrgId());
        // 2. 获取并预处理数据
        List<PurchaseSupplierAnalysisRespVo> purchaseOrders = purchaseOrderBaseMapper.groupOrdersByMonthList(param);

        // 3. 构建快速查找的映射表
        Map<String, PurchaseSupplierAnalysisRespVo> supplierYearMonthMap = new HashMap<>();

        // 1. 首先处理已有数据
        purchaseOrders.forEach(order -> {
            String key = order.getSupplierId() + PLUS + order.getYear() + order.getMonth();
            supplierYearMonthMap.put(key, order);
        });

        // 2. 获取所有供应商ID和年月范围
        Set<Long> supplierIds = purchaseOrders.stream()
                .map(PurchaseSupplierAnalysisRespVo::getSupplierId)
                .collect(Collectors.toSet());

        // 假设查询的年份是当前年和前一年（根据SQL中的条件）
        int currentYear = param.getTrendYear();
        int prevYear = currentYear - 1;

        // 3. 为每个供应商填充所有可能的年月组合
        for (Long supplierId : supplierIds) {
            // 遍历前一年的所有月份
            for (int month = 1; month <= 12; month++) {
                String key = supplierId + PLUS + prevYear + month;
                if (!supplierYearMonthMap.containsKey(key)) {
                    PurchaseSupplierAnalysisRespVo emptyVo = createEmptyVo(supplierId, prevYear, month);
                    supplierYearMonthMap.put(key, emptyVo);
                }
            }

            // 遍历当前年的所有月份
            for (int month = 1; month <= 12; month++) {
                String key = supplierId + PLUS + currentYear + month;
                if (!supplierYearMonthMap.containsKey(key)) {
                    PurchaseSupplierAnalysisRespVo emptyVo = createEmptyVo(supplierId, currentYear, month);
                    supplierYearMonthMap.put(key, emptyVo);
                }
            }
        }

        // 4. 按年份和供应商分组（年份降序排列）
        Map<Integer, Map<Long, List<PurchaseSupplierAnalysisRespVo>>> yearSupplierDataMap = purchaseOrders.stream()
                .collect(Collectors.groupingBy(
                        PurchaseSupplierAnalysisRespVo::getYear,
                        () -> new TreeMap<>(Comparator.reverseOrder()),
                        Collectors.groupingBy(PurchaseSupplierAnalysisRespVo::getSupplierId)
                ));

        // 5. 获取目标年份的供应商数据
        Map<Long, List<PurchaseSupplierAnalysisRespVo>> supplierDataMap = yearSupplierDataMap.getOrDefault(
                param.getTrendYear(), Collections.emptyMap());

        // 6. 准备结果集
        List<PurchaseSupplierAnalysisRespVo> result = new ArrayList<>();

        // 如果有供应商数据则处理
        if (!supplierDataMap.isEmpty()) {
            supplierDataMap.forEach((supplierId, supplierDataList) -> {
                // 7. 处理每个月的数据
                allMonths.forEach((monthNum, month) -> {
                    // 创建默认月份数据（无供应商数据时使用）
                    PurchaseSupplierAnalysisRespVo monthDefaultVo = createDefaultMonthVo(param.getTrendYear(), monthNum);
                    Date currentMonthDate = yearAndMonthToDate(param.getTrendYear(), monthNum);
                    String tbYearAndMonth = dateToString(JHDateComparisonUtils.getYearOverYearDate(currentMonthDate));
                    String hbYearAndMonth = dateToString(JHDateComparisonUtils.getMonthOverMonthDate(currentMonthDate));
                    if (MapUtils.isNotEmpty(supplierYearMonthMap) && supplierYearMonthMap.containsKey(supplierId + PLUS + param.getTrendYear() + month)) {
                        monthDefaultVo = supplierYearMonthMap.get(supplierId + PLUS + param.getTrendYear() + month);
                        // 设置比较数据
                        setComparisonData(monthDefaultVo, supplierYearMonthMap.get(supplierId + PLUS + tbYearAndMonth) == null
                                ? new PurchaseSupplierAnalysisTotalRespVo() : supplierYearMonthMap.get(supplierId + PLUS + tbYearAndMonth), true);
                        setComparisonData(monthDefaultVo, supplierYearMonthMap.get(supplierId + PLUS + hbYearAndMonth) == null
                                ? new PurchaseSupplierAnalysisTotalRespVo() : supplierYearMonthMap.get(supplierId + PLUS + hbYearAndMonth), false);
                    }
                    monthDefaultVo.setSupplierId(supplierId);
                    monthDefaultVo.setSupplierName(CollectionUtils.isNotEmpty(supplierDataList)
                            ? supplierDataList.get(NumberConstants.ZERO).getSupplierName() : null);
                    // 添加默认月份数据
                    result.add(monthDefaultVo);
                });
            });
        } else {
            initSupplierMonthData(allMonths, param, result);
        }
        List<PurchaseSupplierAnalysisRespVo> collect = result.stream()
                .sorted(Comparator.comparing(PurchaseSupplierAnalysisRespVo::getYear)
                        .thenComparing(PurchaseSupplierAnalysisRespVo::getMonth))
                .collect(Collectors.toList());
        collect.forEach(i -> {
            i.setAveragePurchasePrice(settingAmountFormat(i.getAveragePurchasePrice()));
            i.setPurchasePdAmount(settingAmountFormat(i.getPurchasePdAmount()));
        });
        return collect;
    }

    // 辅助方法定义
    private PurchaseSupplierAnalysisRespVo createDefaultMonthVo(Integer year, Integer month) {
        PurchaseSupplierAnalysisRespVo vo = new PurchaseSupplierAnalysisRespVo();
        vo.setYear(year);
        vo.setMonth(month);
        return vo;
    }

    /**
     * 初始化原趋势图月份数据。
     *
     * @param allMonths 月份范围
     * @param param 趋势查询条件
     * @param result 待填充月份结果
     */
    public void initSupplierMonthData(Map<Integer, Integer> allMonths, PurchaseSupplierProcurementReportParam param,
                                      List<PurchaseSupplierAnalysisRespVo> result) {
        allMonths.forEach((monthNum, month) -> {
            // 创建默认月份数据（无供应商数据时使用）
            PurchaseSupplierAnalysisRespVo monthDefaultVo = createDefaultMonthVo(param.getTrendYear(), monthNum);
            // 添加默认月份数据
            result.add(monthDefaultVo);
        });
    }

    public void setTime(PurchaseSupplierProcurementReportParam param) {
        //设置 同比 和 环比
        if (Objects.nonNull(param.getStartTime())) {
            param.setYoyStartTimeStartTime(JHDateComparisonUtils.getYearOverYearDate(param.getStartTime()));
            param.setLtyStartTimeStartTime(JHDateComparisonUtils.getMonthOverMonthDate(param.getStartTime()));
        }
        if (Objects.nonNull(param.getEndTime())) {
            param.setEndTime(DateUtil.endOfDay(param.getEndTime()));
            param.setYoyStartTimeEndTime(JHDateComparisonUtils.getYearOverYearDate(param.getEndTime()));
            param.setLtyStartTimeEndTime(JHDateComparisonUtils.getMonthOverMonthDate(param.getEndTime()));
        }
    }

    public PurchaseSupplierProcurementRespVo getDefaultSupplier() {
        PurchaseSupplierProcurementReportParam param = new PurchaseSupplierProcurementReportParam();
        // 获取当前用户组织ID
        SecurityUserInfo user = SecurityUtil.getUser();
        param.setOrgId(user.getOrgId());

        // 设置分页参数 - 只需要取第一条记录
        Page<PurchaseSupplierProcurementReportParam> page = new Page<>(1, 1);

        // 设置排序参数 - 按采购总额降序排列
        List<PurchasestParam> sortList = new ArrayList<>();
        PurchasestParam sortVo = new PurchasestParam();
        sortVo.setSortName("purchasePdAmount");
        sortVo.setSortMark("DESC");
        sortList.add(sortVo);
        param.setSortList(sortList);

        // 获取采购总额最高的供货商
        Page<PurchaseSupplierProcurementRespVo> resultPage = purchaseOrderBaseMapper.reportList(page, param);
        if (resultPage != null && !resultPage.getRecords().isEmpty()) {
            return resultPage.getRecords().get(0);
        }
        return null;
    }
}
