package com.huake.erp.report.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ObjectUtil;
import com.alibaba.excel.EasyExcelFactory;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.support.ExcelTypeEnum;
import com.alibaba.excel.write.metadata.style.WriteCellStyle;
import com.alibaba.excel.write.style.HorizontalCellStyleStrategy;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.vo.req.BizSaleTypePieChartReqVo;
import com.huake.erp.business.vo.req.BizSaleTypeReportStatisticReqVo;
import com.huake.erp.business.vo.resp.BizSaleTypeCustomerSourceRespVo;
import com.huake.erp.business.vo.resp.BizSaleTypeCustomerSourceVo;
import com.huake.erp.business.vo.resp.BizSaleTypeFunnelRespVo;
import com.huake.erp.business.vo.resp.BizSaleTypePieChartRespVo;
import com.huake.erp.business.vo.resp.BizSaleTypePieChartVo;
import com.huake.erp.business.vo.resp.BizSaleTypeStatisticsRespVo;
import com.huake.erp.business.vo.resp.BizSaleTypeStatisticsSummaryVo;
import com.huake.erp.business.vo.resp.BizSaleTypeTotalRespVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.util.PageUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.fms.entity.FmsCollectionClaimRelate;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizOrderSaleTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.SortVO;
import com.huake.erp.report.dao.BizSaleTypeReportStatisticMapper;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserDeptService;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.user.util.ExcelUtil;
import com.huake.erp.user.vo.resp.SysDeptUserVo;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;

/**
 * 销售订单类型分析报表统计业务
 *
 * @author jiangzc
 * @since 2023-12-20
 **/
@Slf4j
@Service
public class BizSaleTypeReportStatisticService {
    @Resource
    private BizSaleTypeReportStatisticMapper saleTypeReportStatisticMapper;

    @Resource
    private SysUserService userService;

    @Resource
    private SysUserDeptService userDeptService;

    @Resource
    private I18nConverter i18nConverter;

    /**
     * 销售订单统计表数据查询
     */
    public BaseResult<Page<BizSaleTypeStatisticsRespVo>> getReportStatistic(BizSaleTypeReportStatisticReqVo request) {
        if (ObjectUtil.isNotNull(request.getStartDate())) {
            request.setStartDate(DateUtil.beginOfDay(request.getStartDate()));
        }
        if (ObjectUtil.isNotNull(request.getEndDate())) {
            request.setEndDate(DateUtil.endOfDay(request.getEndDate()));
        }

        SecurityUserInfo user = SecurityUtil.getUser();
        //查询当前数据结构下满足条件的数据
        Page<BizSaleTypeStatisticsRespVo> page = new Page<>(request.getPageNum(), request.getPageSize());
        // 由于polardb 不支持DATE()函数，导致索引失效，从而引发联查汇率表实时获取本位币金额性能下降(1000条数据22秒)，优化查询后再处理金额
        List<BizSaleTypeStatisticsSummaryVo> allOrderInfos = saleTypeReportStatisticMapper.selectSaleOrders(request, user.getOrgId());

        if (CollUtil.isEmpty(allOrderInfos)) {
            return BaseResult.ofSuccess(page);
        }

        // 填充销售订单对应的已完成 的收款认领单的结汇金额
        fillOrderExchangeSettlementAmount(allOrderInfos, user.getOrgId());

        // 根据部门进行聚合
        List<BizSaleTypeStatisticsRespVo> resultList = new ArrayList<>();
        Map<Long, List<BizSaleTypeStatisticsSummaryVo>> deptOrdersMap = allOrderInfos.stream().collect(Collectors.groupingBy(BizSaleTypeStatisticsSummaryVo::getDeptId));
        for (Map.Entry<Long, List<BizSaleTypeStatisticsSummaryVo>> deptOrder : deptOrdersMap.entrySet()) {
            Map<Long, List<BizSaleTypeStatisticsSummaryVo>> userOrdersMap = deptOrder.getValue().stream().collect(Collectors.groupingBy(BizSaleTypeStatisticsSummaryVo::getCreateBy));
            for (Map.Entry<Long, List<BizSaleTypeStatisticsSummaryVo>> userOrder : userOrdersMap.entrySet()) {
                // 获取不同的销售类型的数据聚合
                Map<Integer, List<BizSaleTypeStatisticsSummaryVo>> orderTypeMap = userOrder.getValue().stream().collect(Collectors.groupingBy(BizSaleTypeStatisticsSummaryVo::getOrderType));
                for (Map.Entry<Integer, List<BizSaleTypeStatisticsSummaryVo>> orderTypeOrder : orderTypeMap.entrySet()) {
                    BizSaleTypeStatisticsSummaryVo tempOrder = orderTypeOrder.getValue().get(0);
                    BizSaleTypeStatisticsRespVo entity = new BizSaleTypeStatisticsRespVo();
                    BeanUtil.copyProperties(tempOrder, entity);
                    entity.setUserId(tempOrder.getCreateBy());
                    entity.setUserName(tempOrder.getCreateName());

                    int selectedOrderTypeNum = orderTypeOrder.getValue().size();
                    // 客户数
                    long customerNum = orderTypeOrder.getValue().stream().map(BizSaleTypeStatisticsSummaryVo::getCustomerId).distinct().count();
                    entity.setCustomerNum((int) customerNum);

                    // 计算新签单和复购单相关信息
                    Map<Integer, List<BizSaleTypeStatisticsSummaryVo>> saleTypeMap = orderTypeOrder.getValue().stream()
                            .collect(Collectors.groupingBy(
                                    vo -> Optional.ofNullable(vo.getSaleType()).orElse(-1), // 使用-1或其他标识符表示null
                                    Collectors.toList()));
                    buildSaleTypeInfos(saleTypeMap, entity, selectedOrderTypeNum);

                    // 计算纯赠品单数和含赠品单数
                    buildOrderCountInfos(orderTypeOrder, entity);
                    resultList.add(entity);
                }
            }
        }

        // 添加排序
        Comparator<BizSaleTypeStatisticsRespVo> comparator;
        if (CollUtil.isEmpty(request.getSorts())) {
            comparator = Comparator.comparing(BizSaleTypeStatisticsRespVo::getDeptId)
                    .thenComparing(BizSaleTypeStatisticsRespVo::getUserId)
                    .thenComparing(BizSaleTypeStatisticsRespVo::getOrderType);
        } else {
            comparator = createComparator(request.getSorts());
        }
        List<BizSaleTypeStatisticsRespVo> sortedList = resultList.parallelStream()
                .sorted(comparator)
                .toList();

        // 分页
        page.setCurrent(page.getCurrent());
        page = PageUtil.getPage(sortedList, request.getPageNum(), request.getPageSize());

        return BaseResult.ofSuccess(page);
    }

    private void fillOrderExchangeSettlementAmount(List<BizSaleTypeStatisticsSummaryVo> allOrderInfos, Long orgId) {
        List<Long> saleOrderIds = allOrderInfos.stream().map(BizSaleTypeStatisticsSummaryVo::getOrderId).toList();
        if (CollUtil.isNotEmpty(saleOrderIds)) {
            List<FmsCollectionClaimRelate> relates = saleTypeReportStatisticMapper.selectCollectionClaimExChangeSettlementAmount(saleOrderIds, orgId);
            if (CollUtil.isNotEmpty(relates)) {
                Map<Long, BigDecimal> map = relates.stream().collect(Collectors.groupingBy(FmsCollectionClaimRelate::getRelatedOrderId,
                        Collectors.mapping(
                                FmsCollectionClaimRelate::getExchangeSettlementAmount,
                                Collectors.reducing(BigDecimal.ZERO, BigDecimal::add)
                        )));
                for (BizSaleTypeStatisticsSummaryVo allOrderInfo : allOrderInfos) {
                    if (map.containsKey(allOrderInfo.getOrderId())) {
                        allOrderInfo.setExchangeSettlementAmount(map.get(allOrderInfo.getOrderId()));
                    }
                }
            }
        }
    }

    private static void buildOrderCountInfos(Map.Entry<Integer, List<BizSaleTypeStatisticsSummaryVo>> orderTypeOrder, BizSaleTypeStatisticsRespVo entity) {
        AtomicInteger pureGiveawayOrderCount = new AtomicInteger();
        AtomicInteger pureStandardOrderCount = new AtomicInteger();
        AtomicInteger includingGiveawayOrderCount = new AtomicInteger();
        for (BizSaleTypeStatisticsSummaryVo value : orderTypeOrder.getValue()) {
            BigDecimal totalCount = Optional.ofNullable(value.getTotalCount()).orElse(BigDecimal.ZERO);
            BigDecimal totalGiveawayCount = Optional.ofNullable(value.getTotalGiveawayCount()).orElse(BigDecimal.ZERO);

            if (totalCount.compareTo(BigDecimal.ZERO) == 0 && totalGiveawayCount.compareTo(BigDecimal.ZERO) > 0) {
                // 纯赠品订单：标准数量为0且赠品数量大于0
                pureGiveawayOrderCount.incrementAndGet();
            } else if (totalGiveawayCount.compareTo(BigDecimal.ZERO) == 0 && totalCount.compareTo(BigDecimal.ZERO) > 0) {
                // 纯标准品订单：赠品数量为0且标准数量大于0
                pureStandardOrderCount.incrementAndGet();
            } else if (totalCount.compareTo(BigDecimal.ZERO) > 0 && totalGiveawayCount.compareTo(BigDecimal.ZERO) > 0) {
                // 包含赠品的订单：总数量和赠品数量都大于0
                includingGiveawayOrderCount.incrementAndGet();
            }
        }
        entity.setPureGiveawayOrder(pureGiveawayOrderCount.get());
        entity.setIncludingGiveawayOrder(includingGiveawayOrderCount.get());
        entity.setPureStandardOrder(pureStandardOrderCount.get());
    }

    private static void buildSaleTypeInfos(Map<Integer, List<BizSaleTypeStatisticsSummaryVo>> saleTypeMap, BizSaleTypeStatisticsRespVo entity, int selectedOrderTypeNum) {
        for (Map.Entry<Integer, List<BizSaleTypeStatisticsSummaryVo>> saleTypeOrders : saleTypeMap.entrySet()) {
            if (NumberUtil.equals(NumberConstants.INTEGER_TWO, saleTypeOrders.getKey())) {
                int newOrderNum = saleTypeOrders.getValue().size();
                BigDecimal newOrderAmountCount = saleTypeOrders.getValue().stream()
                        .map(BizSaleTypeStatisticsSummaryVo::getExchangeSettlementAmount)
                        .filter(ObjectUtil::isNotNull)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);

                entity.setNewOrderNum(newOrderNum);
                entity.setNewOrderAmount(settingAmountFormat(newOrderAmountCount));
                entity.setNewOrderRate(calculateSignRate(newOrderNum, selectedOrderTypeNum));
            }
            if (NumberUtil.equals(NumberConstants.INTEGER_THREE, saleTypeOrders.getKey())) {
                int reorderNum = saleTypeOrders.getValue().size();
                BigDecimal reorderAmountCount = saleTypeOrders.getValue().stream()
                        .map(BizSaleTypeStatisticsSummaryVo::getExchangeSettlementAmount)
                        .filter(ObjectUtil::isNotNull)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                entity.setReorderNum(reorderNum);
                entity.setReorderAmount(settingAmountFormat(reorderAmountCount));
                entity.setReorderRate(calculateSignRate(reorderNum, selectedOrderTypeNum));
            }
        }
    }

    @SuppressWarnings("unchecked")
    private Comparator<BizSaleTypeStatisticsRespVo> createComparator(List<SortVO> sorts) {
        Comparator<BizSaleTypeStatisticsRespVo> comparator = Comparator.comparing(t -> "", (s1, s2) -> 0); // 初始空比较器

        for (SortVO sort : sorts) {
            final String sortKey = sort.getSortKey();
            final boolean isDesc = "desc".equalsIgnoreCase(sort.getSortValue());

            Comparator<BizSaleTypeStatisticsRespVo> currentComparator = Comparator.comparing(o -> {
                try {
                    Field field = BizSaleTypeStatisticsRespVo.class.getDeclaredField(sortKey);
                    field.setAccessible(true);
                    return (Comparable) field.get(o);
                } catch (NoSuchFieldException | IllegalAccessException e) {
                    throw new RuntimeException("Failed to access field: " + sortKey, e);
                }
            });

            if (isDesc) {
                currentComparator = currentComparator.reversed();
            }
            comparator = comparator.thenComparing(currentComparator);
        }
        return comparator;
    }

    public static BigDecimal calculateSignRate(int orderNum, int totalOrderNum) {
        if (totalOrderNum == 0) {
            // 处理分母为0的情况
            return BigDecimal.ZERO;
        }

        // 将int值转换为BigDecimal
        BigDecimal orderNumBD = BigDecimal.valueOf(orderNum);
        BigDecimal totalOrderNumBD = BigDecimal.valueOf(totalOrderNum);

        // 计算新签率并乘以100转换成百分比形式
        BigDecimal newSignRate = orderNumBD.divide(totalOrderNumBD, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP); // 保留两位小数

        return newSignRate;
    }

    /**
     * 销售订单统计表数据查询
     */
    public BaseResult<BizSaleTypeTotalRespVo> getTotalStatistic(BizSaleTypeReportStatisticReqVo request) {
        BizSaleTypeReportStatisticReqVo reqVo = new BizSaleTypeReportStatisticReqVo();
        if (ObjectUtil.isNotNull(request.getStartDate())) {
            reqVo.setStartDate(DateUtil.beginOfDay(request.getStartDate()));
        }
        if (ObjectUtil.isNotNull(request.getEndDate())) {
            reqVo.setEndDate(DateUtil.endOfDay(request.getEndDate()));
        }
        reqVo.setCreateUserIds(request.getCreateUserIds());
        SecurityUserInfo user = SecurityUtil.getUser();
        //查询当前数据结构下满足条件的数据
        List<BizSaleTypeStatisticsSummaryVo> allOrderInfos = saleTypeReportStatisticMapper.selectSaleOrders(reqVo, user.getOrgId());
        BizSaleTypeTotalRespVo totalRespVo = new BizSaleTypeTotalRespVo();
        if (CollUtil.isEmpty(allOrderInfos)) {
            return BaseResult.ofSuccess(totalRespVo);
        }
        // 填充销售订单对应的已完成 的收款认领单的结汇金额
        fillOrderExchangeSettlementAmount(allOrderInfos, user.getOrgId());

        Map<Integer, List<BizSaleTypeStatisticsSummaryVo>> orderTypeMap = allOrderInfos.stream().collect(Collectors.groupingBy(BizSaleTypeStatisticsSummaryVo::getOrderType));
        for (Map.Entry<Integer, List<BizSaleTypeStatisticsSummaryVo>> integerListEntry : orderTypeMap.entrySet()) {
            if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(integerListEntry.getKey())) {
                long domesticOrderCount = integerListEntry.getValue().stream().count();
                BigDecimal domesticOrderAmount = integerListEntry.getValue().stream()
                        .map(BizSaleTypeStatisticsSummaryVo::getExchangeSettlementAmount)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                totalRespVo.setDomesticNum((int) domesticOrderCount);
                totalRespVo.setDomesticTotalAmount(settingAmountFormat(domesticOrderAmount));
            }

            if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(integerListEntry.getKey())) {
                long exportOrderCount = integerListEntry.getValue().stream().count();
                BigDecimal exportOrderAmount = integerListEntry.getValue().stream()
                        .map(BizSaleTypeStatisticsSummaryVo::getExchangeSettlementAmount)
                        .filter(ObjectUtil::isNotNull)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                totalRespVo.setExportNum((int) exportOrderCount);
                totalRespVo.setExportTotalAmount(settingAmountFormat(exportOrderAmount));
            }
        }
        totalRespVo.setSaleTotalAmount(settingAmountFormat(totalRespVo.getDomesticTotalAmount().add(totalRespVo.getExportTotalAmount())));
        totalRespVo.setOrderNum(totalRespVo.getDomesticNum() + totalRespVo.getExportNum());
        return BaseResult.ofSuccess(totalRespVo);
    }

    /**
     * 销售类型统计表用户漏斗查询
     */
    public BaseResult<BizSaleTypeFunnelRespVo> getCreatorsAndDepts(BizSaleTypeReportStatisticReqVo request) {
        // 根据销售订单数据权限获取对应时间内的创建人列表（名字实时查询展示）
        SecurityUserInfo user = SecurityUtil.getUser();
        BizSaleTypeReportStatisticReqVo userCheckReq = new BizSaleTypeReportStatisticReqVo();
        if (ObjectUtil.isNotNull(request.getStartDate())) {
            userCheckReq.setStartDate(DateUtil.beginOfDay(request.getStartDate()));
        }
        if (ObjectUtil.isNotNull(request.getEndDate())) {
            userCheckReq.setEndDate(DateUtil.endOfDay(request.getEndDate()));
        }
        BizSaleTypeFunnelRespVo respVo = new BizSaleTypeFunnelRespVo();

        List<BizSaleTypeStatisticsSummaryVo> summaryVos = saleTypeReportStatisticMapper.selectSaleOrders(userCheckReq, user.getOrgId());
        if (CollUtil.isEmpty(summaryVos)) {
            return BaseResult.ofSuccess(respVo);
        }

        // 填充销售订单对应的已完成 的收款认领单的结汇金额
        fillOrderExchangeSettlementAmount(summaryVos, user.getOrgId());


        List<Long> createByIds = summaryVos.stream().map(BizSaleTypeStatisticsSummaryVo::getCreateBy).distinct().toList();
        List<SysUser> userList = userService.getUserByIds(createByIds);
        respVo.setUserList(userList);

        // 查询创建人所属部门信息
        List<SysDeptUserVo> userDeptByUserIds = userDeptService.getUserDeptByUserIds(SecurityUtil.getUser().getOrgId(), new HashSet<>(createByIds));
        respVo.setSysUserDept(userDeptByUserIds);
        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 销售订单统计表数据导出
     */
    @SneakyThrows
    public void excelExport(BizSaleTypeReportStatisticReqVo orderSelVo, HttpServletResponse response) {
        ExcelUtil.setMetaData(response);
        // 导出当前页数据
        BaseResult<Page<BizSaleTypeStatisticsRespVo>> reportStatistic = getReportStatistic(orderSelVo);
        List<BizSaleTypeStatisticsRespVo> data = reportStatistic.getData().getRecords();
        if (CollUtil.isNotEmpty(data)) {
            DecimalFormat df = new DecimalFormat("0.00");
            for (BizSaleTypeStatisticsRespVo datum : data) {
                datum.setOrderTypeName(BizSourceBillTypeEnum.getDescByValue(datum.getOrderType()));
                datum.setNewOrderRateStr(String.format("%s%%", datum.getNewOrderRate().setScale(2, RoundingMode.HALF_UP)));
                datum.setReorderRateStr(String.format("%s%%", datum.getReorderRate().setScale(2, RoundingMode.HALF_UP)));
            }
        }
        //内容策略
        WriteCellStyle headWriteCellStyle = new WriteCellStyle();
        WriteCellStyle contentWriteCellStyle = new WriteCellStyle();
        //设置 水平居中
        contentWriteCellStyle.setHorizontalAlignment(HorizontalAlignment.CENTER);
        HorizontalCellStyleStrategy horizontalCellStyleStrategy = new HorizontalCellStyleStrategy(headWriteCellStyle, contentWriteCellStyle);
        org.springframework.core.io.Resource resource = new ClassPathResource("templates/saleTypeReportStatisticExportExcel.xlsx");
        ExcelWriter excelWriter = EasyExcelFactory.write(response.getOutputStream())
                .registerWriteHandler(horizontalCellStyleStrategy)
                .withTemplate(resource.getInputStream())
                .excelType(ExcelTypeEnum.XLSX)
                .build();

        // 无信息 导出模板即可
        if (CollUtil.isEmpty(data)) {
            excelWriter.finish();
            return;
        }
        ExcelUtil.writeSheet(excelWriter, NumberConstants.ZERO, NumberConstants.ZERO, data);
        ExcelUtil.close(excelWriter, response);
    }


    public BaseResult<BizSaleTypeCustomerSourceRespVo> customerSourceList(BizSaleTypePieChartReqVo request) {
        BizSaleTypeCustomerSourceRespVo respVo = new BizSaleTypeCustomerSourceRespVo();
        BizSaleTypeReportStatisticReqVo reqVo = new BizSaleTypeReportStatisticReqVo();
        if (ObjectUtil.isNotNull(request.getStartDate())) {
            reqVo.setStartDate(DateUtil.beginOfDay(request.getStartDate()));
        }
        if (ObjectUtil.isNotNull(request.getEndDate())) {
            reqVo.setEndDate(DateUtil.endOfDay(request.getEndDate()));
        }
        reqVo.setCreateUserIds(request.getCreateUserIds());
        SecurityUserInfo user = SecurityUtil.getUser();
        //查询当前数据结构下满足条件的数据
        List<BizSaleTypeStatisticsSummaryVo> allOrderInfos = saleTypeReportStatisticMapper.selectSaleOrders(reqVo, user.getOrgId());
        if (allOrderInfos == null || allOrderInfos.isEmpty()) {
            return BaseResult.ofSuccess();
        }

        // 填充销售订单对应的已完成 的收款认领单的结汇金额
        fillOrderExchangeSettlementAmount(allOrderInfos, user.getOrgId());

        // 1. 替换 null 的 customerSourceName 为 "无来源"
        List<BizSaleTypeStatisticsSummaryVo> processedList = allOrderInfos.stream()
                .map(vo -> {
                    BizSaleTypeStatisticsSummaryVo newVo = new BizSaleTypeStatisticsSummaryVo();
                    // 模拟 copyProperties（你可以用 BeanUtils.copyProperties 或你自己 VO 的 builder）
                    BeanUtil.copyProperties(vo, newVo);
                    if (newVo.getCustomerSourceName() == null) {
                        newVo.setCustomerSourceName("无来源");
                    }
                    return newVo;
                })
                .collect(Collectors.toList());

        // 2. 总订单数与总金额
        long totalOrderCount = processedList.size();
        BigDecimal totalAmount = processedList.stream()
                .map(BizSaleTypeStatisticsSummaryVo::getExchangeSettlementAmount)
                .filter(ObjectUtil::isNotNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 3. 分组
        Map<String, List<BizSaleTypeStatisticsSummaryVo>> groupedMap = processedList.stream().collect(Collectors.groupingBy(BizSaleTypeStatisticsSummaryVo::getCustomerSourceName));

        // 4. 聚合并生成 StatsVo 列表
        Comparator<BizSaleTypeCustomerSourceVo> reversed;
        if (request.getTableType() == 0) {
            reversed = Comparator.comparing(BizSaleTypeCustomerSourceVo::getOrderNum).reversed();
        } else {
            reversed = Comparator.comparing(BizSaleTypeCustomerSourceVo::getOrderAmount).reversed();
        }
        List<BizSaleTypeCustomerSourceVo> statsList = groupedMap.entrySet().stream()
                .map(entry -> {
                    String sourceName = entry.getKey();
                    List<BizSaleTypeStatisticsSummaryVo> orders = entry.getValue();

                    Long orderCount = (long) orders.size();
                    BigDecimal amount = orders.stream()
                            .map(BizSaleTypeStatisticsSummaryVo::getExchangeSettlementAmount)
                            .filter(ObjectUtil::isNotNull)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    BizSaleTypeCustomerSourceVo vo = new BizSaleTypeCustomerSourceVo();
                    vo.setCustomerSourceName(sourceName);
                    vo.setOrderNum(Math.toIntExact(orderCount));
                    vo.setOrderAmount(amount);
                    return vo;
                })
                .sorted(reversed)
                .collect(Collectors.toList());

        // 5. 取前10名
        List<BizSaleTypeCustomerSourceVo> topTen = statsList.subList(0, Math.min(statsList.size(), 10));

        // 6. 如果还有剩余项，合并成“其他”
        if (statsList.size() > 10) {
            combineOtherItems(respVo, statsList.subList(10, statsList.size()), totalOrderCount, totalAmount);
        }

        // 7. 计算占比
        setPercentage(topTen, totalOrderCount, totalAmount);

        // 重新排序
        if ("asc".equals(request.getSortStr())) {
            Comparator<BizSaleTypeCustomerSourceVo> endReversed = reversed.reversed();
            topTen.sort(endReversed);
        }
        respVo.setTopTen(topTen);

        return BaseResult.ofSuccess(respVo);
    }

    private void combineOtherItems(BizSaleTypeCustomerSourceRespVo respVo, List<BizSaleTypeCustomerSourceVo> others, long totalOrderCount, BigDecimal totalAmount) {
        BizSaleTypeCustomerSourceVo otherVo = others.stream()
                .reduce(new BizSaleTypeCustomerSourceVo(), (acc, item) -> {
                    acc.setOrderNum(acc.getOrderNum() + item.getOrderNum());
                    acc.setOrderAmount(acc.getOrderAmount().add(item.getOrderAmount()));
                    return acc;
                });
        otherVo.setCustomerSourceName("其他");
        setPercentage(Collections.singletonList(otherVo), totalOrderCount, totalAmount);
        respVo.setOther(otherVo);
    }

    private void setPercentage(List<BizSaleTypeCustomerSourceVo> list, long totalOrderCount, BigDecimal totalAmount) {
        list.forEach(vo -> {
            BigDecimal orderRate = calculateRate(vo.getOrderNum(), totalOrderCount);
            BigDecimal amountRate = calculateRate(vo.getOrderAmount(), totalAmount);
            vo.setOrderNumRate(orderRate);
            vo.setOrderAmountRate(amountRate);
            vo.setOrderAmount(settingAmountFormat(vo.getOrderAmount()));
        });
    }

    private BigDecimal calculateRate(Number value, Number total) {
        if (total.doubleValue() == 0) {
            return BigDecimal.ZERO;
        }
        return new BigDecimal(value.toString())
                .divide(new BigDecimal(total.toString()), 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP);
    }

    public BaseResult<BizSaleTypePieChartRespVo> saleTypeList(BizSaleTypePieChartReqVo request) {
        BizSaleTypePieChartRespVo respVo = new BizSaleTypePieChartRespVo();
        Locale locale = UserLocaleContextHolder.getLocale();

        BizSaleTypeReportStatisticReqVo reqVo = new BizSaleTypeReportStatisticReqVo();
        if (ObjectUtil.isNotNull(request.getStartDate())) {
            reqVo.setStartDate(DateUtil.beginOfDay(request.getStartDate()));
        }
        if (ObjectUtil.isNotNull(request.getEndDate())) {
            reqVo.setEndDate(DateUtil.endOfDay(request.getEndDate()));
        }
        reqVo.setCreateUserIds(request.getCreateUserIds());
        SecurityUserInfo user = SecurityUtil.getUser();
        //查询当前数据结构下满足条件的数据
        List<BizSaleTypeStatisticsSummaryVo> allOrderInfos = saleTypeReportStatisticMapper.selectSaleOrders(reqVo, user.getOrgId());
        if (CollUtil.isEmpty(allOrderInfos)) {
            return BaseResult.ofSuccess();
        }

        // 填充销售订单对应的已完成 的收款认领单的结汇金额
        fillOrderExchangeSettlementAmount(allOrderInfos, user.getOrgId());

        // 1. 替换 null 的 customerSourceName 为 "未知"
        List<BizSaleTypeStatisticsSummaryVo> processedList = allOrderInfos.stream()
                .map(vo -> {
                    BizSaleTypeStatisticsSummaryVo newVo = new BizSaleTypeStatisticsSummaryVo();
                    // 模拟 copyProperties（你可以用 BeanUtils.copyProperties 或你自己 VO 的 builder）
                    BeanUtil.copyProperties(vo, newVo);
                    if (ObjectUtil.isNull(newVo.getSaleType())) {
                        newVo.setSaleType(-1);
                    } else if (newVo.getSaleType() != 2 && newVo.getSaleType() != 3) {
                        newVo.setSaleType(-1);
                    }
                    return newVo;
                })
                .collect(Collectors.toList());

        Integer totalOrderCount = processedList.size();
        BigDecimal totalAmount = processedList.stream()
                .map(BizSaleTypeStatisticsSummaryVo::getExchangeSettlementAmount)
                .filter(ObjectUtil::isNotNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 根据销售类型进行分类
        Map<Integer, List<BizSaleTypeStatisticsSummaryVo>> groupedMap = processedList.stream()
                .filter(vo -> vo.getSaleType() != -1)
                .collect(Collectors.groupingBy(BizSaleTypeStatisticsSummaryVo::getSaleType));
        if (CollUtil.isNotEmpty(groupedMap)) {
            // 构造反参
            Comparator<BizSaleTypePieChartVo> reversed;
            if (request.getTableType() == 0) {
                reversed = Comparator.comparing(BizSaleTypePieChartVo::getOrderNum).reversed();
            } else {
                reversed = Comparator.comparing(BizSaleTypePieChartVo::getOrderAmount).reversed();
            }
            List<BizSaleTypePieChartVo> statsList = groupedMap.entrySet().stream()
                    .map(entry -> {
                        Integer saleType = entry.getKey();
                        List<BizSaleTypeStatisticsSummaryVo> orders = entry.getValue();

                        BigDecimal amount = orders.stream()
                                .map(BizSaleTypeStatisticsSummaryVo::getExchangeSettlementAmount)
                                .filter(ObjectUtil::isNotNull)
                                .reduce(BigDecimal.ZERO, BigDecimal::add);
                        BizSaleTypePieChartVo vo = new BizSaleTypePieChartVo();
                        if (saleType == BizOrderSaleTypeEnum.NEWLY_SIGNED_ORDERS.getValue()) {
                            vo.setSaleTypeStr(i18nConverter.convertConstant(BizOrderSaleTypeEnum.NEWLY_SIGNED_ORDERS.getI18nKey(), locale));
                        } else if (saleType == BizOrderSaleTypeEnum.REPURCHASE_ORDER.getValue()) {
                            vo.setSaleTypeStr(i18nConverter.convertConstant(BizOrderSaleTypeEnum.REPURCHASE_ORDER.getI18nKey(), locale));
                        }
                        vo.setOrderNum(Math.toIntExact(orders.size()));
                        vo.setOrderAmount(amount);
                        return vo;
                    })
                    .sorted(reversed)
                    .collect(Collectors.toList());

            // 计算占比
            statsList.forEach(vo -> {
                BigDecimal orderRate = calculateRate(vo.getOrderNum(), totalOrderCount);
                BigDecimal amountRate = calculateRate(vo.getOrderAmount(), totalAmount);
                vo.setOrderNumRate(orderRate);
                vo.setOrderAmountRate(amountRate);
                vo.setOrderAmount(settingAmountFormat(vo.getOrderAmount()));
            });

            respVo.setShowList(statsList);
        }
        // 处理其他类型
        Map<Integer, List<BizSaleTypeStatisticsSummaryVo>> otherMap = processedList.stream()
                .filter(vo -> vo.getSaleType() == -1)
                .collect(Collectors.groupingBy(BizSaleTypeStatisticsSummaryVo::getSaleType));
        if (CollUtil.isNotEmpty(otherMap)) {
            List<BizSaleTypePieChartVo> otherList = otherMap.entrySet().stream()
                    .map(entry -> {
                        List<BizSaleTypeStatisticsSummaryVo> orders = entry.getValue();
                        Long orderCount = (long) orders.size();
                        BigDecimal amount = orders.stream()
                                .map(BizSaleTypeStatisticsSummaryVo::getExchangeSettlementAmount)
                                .filter(ObjectUtil::isNotNull)
                                .reduce(BigDecimal.ZERO, BigDecimal::add);
                        BizSaleTypePieChartVo vo = new BizSaleTypePieChartVo();
                        vo.setSaleTypeStr("其它");
                        vo.setOrderNum(Math.toIntExact(orderCount));
                        vo.setOrderAmount(amount);
                        return vo;
                    })
                    .collect(Collectors.toList());
            otherList.forEach(vo -> {
                BigDecimal orderRate = calculateRate(vo.getOrderNum(), totalOrderCount);
                BigDecimal amountRate = calculateRate(vo.getOrderAmount(), totalAmount);
                vo.setOrderNumRate(orderRate);
                vo.setOrderAmountRate(amountRate);
                vo.setOrderAmount(settingAmountFormat(vo.getOrderAmount()));
            });
            respVo.setOther(otherList.get(0));
        }
        return BaseResult.ofSuccess(respVo);
    }
}


