package com.huake.erp.report.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.NumberUtil;
import com.alibaba.excel.EasyExcelFactory;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.support.ExcelTypeEnum;
import com.alibaba.excel.write.metadata.style.WriteCellStyle;
import com.alibaba.excel.write.style.HorizontalCellStyleStrategy;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.huake.erp.business.util.CurrencyRateConvertUtil;
import com.huake.erp.business.util.OrgBaseCurrencyContext;
import com.huake.erp.business.vo.req.BizSaleReportStatisticReqVo;
import com.huake.erp.business.vo.resp.BizCrmRespVo;
import com.huake.erp.business.vo.resp.BizSaleStatisticsCollectionClaimRespVo;
import com.huake.erp.business.vo.resp.BizSaleStatisticsDataVo;
import com.huake.erp.business.vo.resp.BizSaleStatisticsPageVo;
import com.huake.erp.business.vo.resp.BizSaleStatisticsRespVo;
import com.huake.erp.common.tools.util.PageUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.report.dao.BizSaleReportStatisticMapper;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.user.util.ExcelUtil;
import com.huake.erp.user.vo.resp.SysUserDeptReportVo;
import com.huake.erp.user.vo.resp.SysUserListVo;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.jetbrains.annotations.NotNull;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;

/**
 * 销售订单统计业务
 *
 * @author kimi
 * @since 2023-12-06
 **/
@Slf4j
@Service
public class BizSaleReportStatisticService {
    @Resource
    private BizSaleReportStatisticMapper bizSaleReportStatisticsMapper;

    /**
     * 销售订单统计表数据导出
     */
    @SneakyThrows
    public void excelExport(BizSaleReportStatisticReqVo orderSelVo, HttpServletResponse response) {
        log.info("saleOrder report excelExport, orderSelVo:{}", orderSelVo);
        ExcelUtil.setMetaData(response);
        // 报表信息
        BizSaleStatisticsRespVo respVo = sale(orderSelVo).getData();
        //内容策略
        WriteCellStyle headWriteCellStyle = new WriteCellStyle();
        WriteCellStyle contentWriteCellStyle = new WriteCellStyle();
        //设置 水平居中
        contentWriteCellStyle.setHorizontalAlignment(HorizontalAlignment.CENTER);
        HorizontalCellStyleStrategy horizontalCellStyleStrategy = new HorizontalCellStyleStrategy(headWriteCellStyle, contentWriteCellStyle);
        org.springframework.core.io.Resource resource = new ClassPathResource("templates/saleReportStatisticExportExcel.xlsx");
        ExcelWriter excelWriter = EasyExcelFactory.write(response.getOutputStream())
                .registerWriteHandler(horizontalCellStyleStrategy)
                .withTemplate(resource.getInputStream())
                .excelType(ExcelTypeEnum.XLSX)
                .build();

        // 无信息 导出模板即可
        if (Objects.isNull(respVo) || CollUtil.isEmpty(respVo.getRecords())) {
            excelWriter.finish();
            return;
        }
        ExcelUtil.writeSheet(excelWriter, NumberConstants.ZERO, NumberConstants.ZERO, respVo.getRecords());
        ExcelUtil.close(excelWriter, response);
    }

    /**
     * 销售订单统计
     *
     * @param request 入参
     * @return BaseResult
     */
    public BaseResult<BizSaleStatisticsRespVo> sale(BizSaleReportStatisticReqVo request) {
        log.info("saleOrder report sale, request:{}", request);
        SecurityUserInfo user = SecurityUtil.getUser();
        request.setOrgId(user.getOrgId());
        // 如果请求的开始时间不为空
        if (Objects.nonNull(request.getStartTime())) {
            // 将请求的开始时间设置为当天的开始时间
            request.setStartTime(DateUtil.beginOfDay(request.getStartTime()));
        }
        // 如果请求的结束时间不为空
        if (Objects.nonNull(request.getEndTime())) {
            // 将请求的结束时间设置为当天的结束时间
            request.setEndTime(DateUtil.endOfDay(request.getEndTime()));
        }
        return BaseResult.ofSuccess(buildData(request));
    }


    private static void buildResult(BizSaleReportStatisticReqVo request,
                                    List<BizSaleStatisticsPageVo> sortedList,
                                    BizSaleStatisticsRespVo respVo,
                                    List<BizSaleStatisticsPageVo> list) {
        Page<BizSaleStatisticsPageVo> page = PageUtil.getPage(sortedList, request.getPageNum(), request.getPageSize());
        respVo.setTotal(page.getTotal());
        respVo.setRecords(page.getRecords());
        respVo.setOrderCount(list.stream().mapToLong(BizSaleStatisticsPageVo::getOrderCount).sum());
        respVo.setExportCount(list.stream().mapToLong(BizSaleStatisticsPageVo::getExportCount).sum());
        respVo.setDomesticCount(list.stream().mapToLong(BizSaleStatisticsPageVo::getDomesticCount).sum());
        respVo.setQuoteCount(list.stream().mapToLong(BizSaleStatisticsPageVo::getQuoteCount).sum());
        respVo.setExportAmount(settingAmountFormat(list.stream().map(BizSaleStatisticsPageVo::getExportAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)));
        respVo.setDomesticAmount(settingAmountFormat(list.stream().map(BizSaleStatisticsPageVo::getDomesticAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)));
        respVo.setSaleAmount(settingAmountFormat(list.stream().map(BizSaleStatisticsPageVo::getSaleAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)));
        respVo.setQuoteAmount(settingAmountFormat(list.stream().map(BizSaleStatisticsPageVo::getQuoteAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)));
    }

    private static void buildConversionRate(SysUserDeptReportVo u, Map<Long, Long> privateCrmMap, BizSaleStatisticsPageVo bizSaleStatisticsPageVo) {
        Long privateCount = privateCrmMap.getOrDefault(u.getUserId(), 0L);
        Long orderCount = Objects.isNull(bizSaleStatisticsPageVo.getOrderCount()) ? 0 : bizSaleStatisticsPageVo.getOrderCount();
        long count = privateCount + orderCount;
        if (count == 0) {
            bizSaleStatisticsPageVo.setCustomerConversionRate(BigDecimal.ZERO);
        } else {
            bizSaleStatisticsPageVo.setCustomerConversionRate(new BigDecimal(orderCount)
                    .divide(new BigDecimal(count), NumberConstants.FOUR, RoundingMode.HALF_UP));
        }
    }

    private static void buildCustomerCount(Map<String, List<BizCrmRespVo>> crmMap, String ukey, BizSaleStatisticsPageVo bizSaleStatisticsPageVo) {
        if (crmMap.containsKey(ukey)) {
            List<BizCrmRespVo> crmList = crmMap.get(ukey);
            if (CollUtil.isNotEmpty(crmList)) {
                bizSaleStatisticsPageVo.setCustomerCount(CollUtil.isEmpty(crmList) ? 0 : crmList.size());
            }
        }
    }

    /**
     * 计算用户出口单占比、内销单占比、出口额占比、内销额占比
     *
     * @param bizSaleStatisticsPageVo 报表信息
     */
    private static void calculateRate(BizSaleStatisticsPageVo bizSaleStatisticsPageVo) {
        // 如果出口数量和内销数量都为空，则设置出口占比、内销占比、出口金额占比、内销金额占比为0
        if (Objects.isNull(bizSaleStatisticsPageVo.getExportCount()) && Objects.isNull(bizSaleStatisticsPageVo.getDomesticCount())) {
            // 设置出口占比为0
            bizSaleStatisticsPageVo.setExportRate(BigDecimal.ZERO);
            // 设置出口金额占比为0
            bizSaleStatisticsPageVo.setExportAmountRate(BigDecimal.ZERO);
            // 设置内销占比为0
            bizSaleStatisticsPageVo.setDomesticRate(BigDecimal.ZERO);
            // 设置内销金额占比为0
            bizSaleStatisticsPageVo.setDomesticAmountRate(BigDecimal.ZERO);

            // 如果出口数量为空，则设置出口占比、出口金额占比为0，内销占比、内销金额占比为1
        } else if (Objects.isNull(bizSaleStatisticsPageVo.getExportCount())) {
            // 设置出口占比为0
            bizSaleStatisticsPageVo.setExportRate(BigDecimal.ZERO);
            // 设置出口金额占比为0
            bizSaleStatisticsPageVo.setExportAmountRate(BigDecimal.ZERO);
            // 设置内销占比为1
            bizSaleStatisticsPageVo.setDomesticRate(BigDecimal.ONE);
            // 设置内销金额占比为1
            bizSaleStatisticsPageVo.setDomesticAmountRate(BigDecimal.ONE);

            // 如果内销数量为空，则设置出口占比、内销金额占比为1，出口占比、内销金额占比为0
        } else if (Objects.isNull(bizSaleStatisticsPageVo.getDomesticCount())) {
            // 设置出口占比为1
            bizSaleStatisticsPageVo.setExportRate(BigDecimal.ONE);
            // 设置出口金额占比为1
            bizSaleStatisticsPageVo.setExportAmountRate(BigDecimal.ONE);
            // 设置内销占比为0
            bizSaleStatisticsPageVo.setDomesticRate(BigDecimal.ZERO);
            // 设置内销金额占比为0
            bizSaleStatisticsPageVo.setDomesticAmountRate(BigDecimal.ZERO);

        } else {
            // 如果都不为空，则计算出口单占比、内销单占比、出口额占比、内销额占比
            if (Objects.nonNull(bizSaleStatisticsPageVo.getOrderCount())
                    && bizSaleStatisticsPageVo.getExportCount().compareTo(NumberConstants.LONG_ZERO) > 0) {
                // 计算出口占比并设置到bizSaleStatisticsRespVo对象中
                bizSaleStatisticsPageVo.setExportRate(NumberUtil.div(bizSaleStatisticsPageVo.getExportCount(),
                        bizSaleStatisticsPageVo.getOrderCount(), NumberConstants.FOUR, RoundingMode.HALF_UP));
            }
            // 计算进口占比并设置到bizSaleStatisticsRespVo对象中
            bizSaleStatisticsPageVo.setDomesticRate(bizSaleStatisticsPageVo.getDomesticCount().compareTo(NumberConstants.LONG_ZERO) > 0
                    ? BigDecimal.ONE.subtract(bizSaleStatisticsPageVo.getExportRate()) : BigDecimal.ZERO);
            if (Objects.nonNull(bizSaleStatisticsPageVo.getSaleAmount())
                    && bizSaleStatisticsPageVo.getExportAmount().compareTo(BigDecimal.ZERO) > 0) {
                // 计算出口金额占比并设置到bizSaleStatisticsRespVo对象中
                bizSaleStatisticsPageVo.setExportAmountRate(bizSaleStatisticsPageVo.getExportAmount()
                        .divide(bizSaleStatisticsPageVo.getSaleAmount(), NumberConstants.FOUR, RoundingMode.HALF_UP));
            }
            // 计算进口金额占比并设置到bizSaleStatisticsRespVo对象中
            bizSaleStatisticsPageVo.setDomesticAmountRate(
                    bizSaleStatisticsPageVo.getDomesticAmount().compareTo(BigDecimal.ZERO) > 0 ?
                            BigDecimal.ONE.subtract(bizSaleStatisticsPageVo.getExportAmountRate()) : BigDecimal.ZERO);
        }

    }

    private static void buildSaleInfo(Map<String, BizSaleStatisticsPageVo> exportMap,
                                      Map<String, BizSaleStatisticsPageVo> domesticMap,
                                      String u,
                                      BizSaleStatisticsPageVo bizSaleStatisticsPageVo) {
        BizSaleStatisticsPageVo export = exportMap.get(u);
        long orderCount = 0L;
        BigDecimal saleAmount = BigDecimal.ZERO;
        if (Objects.nonNull(export)) {
            // 用户出口总数、出口总额
            bizSaleStatisticsPageVo.setExportCount(export.getExportCount());
            bizSaleStatisticsPageVo.setExportAmount(settingAmountFormat(export.getExportAmount()));
            // 用户订单总数、销售总额
            orderCount += export.getExportCount();
            saleAmount = AmountUtil.add(saleAmount, export.getExportAmount());
        }
        //用户内销总数、内销总额
        BizSaleStatisticsPageVo domestic = domesticMap.get(u);
        if (Objects.nonNull(domestic)) {
            // 用户内销总数、内销总额
            bizSaleStatisticsPageVo.setDomesticCount(domestic.getDomesticCount());
            bizSaleStatisticsPageVo.setDomesticAmount(settingAmountFormat(domestic.getDomesticAmount()));
            // 用户订单总数、销售总额
            orderCount += domestic.getDomesticCount();
            saleAmount = AmountUtil.add(saleAmount, domestic.getDomesticAmount());
        }
        bizSaleStatisticsPageVo.setOrderCount(orderCount);
        bizSaleStatisticsPageVo.setSaleAmount(settingAmountFormat(saleAmount));
    }

    private <T extends Comparable<T>> Comparator<? super BizSaleStatisticsPageVo> getComparator(Integer sortMark,
                                                                                                Function<BizSaleStatisticsPageVo, T> keyExtractor) {
        return sortMark == 0 ?
                Comparator.comparing(keyExtractor).reversed() :
                Comparator.comparing(keyExtractor);
    }


    private Set<SysUserListVo> buildCreateUserList(Map<Long, String> saleCreateMap,
                                                   Map<Long, String> exportCreateMap,
                                                   Map<Long, String> domesticCreateMap,
                                                   Map<Long, String> collectionClaimClaimantMap) {
        Set<Long> userIds = new HashSet<>();
        Set<SysUserListVo> userListVos = new HashSet<>();
        if (CollUtil.isNotEmpty(saleCreateMap)) {
            for (Map.Entry<Long, String> longStringEntry : saleCreateMap.entrySet()) {
                if (!userIds.contains(longStringEntry.getKey())) {
                    userIds.add(longStringEntry.getKey());
                    SysUserListVo userListVo = new SysUserListVo();
                    userListVo.setUserId(longStringEntry.getKey());
                    userListVo.setRealName(longStringEntry.getValue());
                    userListVos.add(userListVo);
                }
            }
        }

        if (CollUtil.isNotEmpty(exportCreateMap)) {
            for (Map.Entry<Long, String> longStringEntry : exportCreateMap.entrySet()) {
                if (!userIds.contains(longStringEntry.getKey())) {
                    userIds.add(longStringEntry.getKey());
                    SysUserListVo userListVo = new SysUserListVo();
                    userListVo.setUserId(longStringEntry.getKey());
                    userListVo.setRealName(longStringEntry.getValue());
                    userListVos.add(userListVo);
                }
            }
        }

        if (CollUtil.isNotEmpty(domesticCreateMap)) {
            for (Map.Entry<Long, String> longStringEntry : domesticCreateMap.entrySet()) {
                if (!userIds.contains(longStringEntry.getKey())) {
                    userIds.add(longStringEntry.getKey());
                    SysUserListVo userListVo = new SysUserListVo();
                    userListVo.setUserId(longStringEntry.getKey());
                    userListVo.setRealName(longStringEntry.getValue());
                    userListVos.add(userListVo);
                }
            }
        }

        if (CollUtil.isNotEmpty(collectionClaimClaimantMap)) {
            for (Map.Entry<Long, String> longStringEntry : collectionClaimClaimantMap.entrySet()) {
                if (!userIds.contains(longStringEntry.getKey())) {
                    userIds.add(longStringEntry.getKey());
                    SysUserListVo userListVo = new SysUserListVo();
                    userListVo.setUserId(longStringEntry.getKey());
                    userListVo.setRealName(longStringEntry.getValue());
                    userListVos.add(userListVo);
                }
            }
        }
        return userListVos;

    }

    private Map<String, List<BizCrmRespVo>> getCrm(BizSaleReportStatisticReqVo request) {
        //查询出口成交客户
        List<BizCrmRespVo> exportCustomerCount = bizSaleReportStatisticsMapper.selectExportCustomerCount(request);
        //查询内销成交客户
        List<BizCrmRespVo> domesticCustomerCount = bizSaleReportStatisticsMapper.selectDomesticCustomerCount(request);
        List<BizCrmRespVo> bizCrmRespVos = CollUtil.addAllIfNotContains(exportCustomerCount, domesticCustomerCount);
        if (CollUtil.isNotEmpty(bizCrmRespVos)) {
            return bizCrmRespVos.stream().collect(Collectors.groupingBy(q -> q.getCreateBy() + StrPool.COLON + q.getDeptId()));
        }
        return MapUtil.newHashMap();
    }

    private static void buildQuoteInfo(Map<String, BizSaleStatisticsPageVo> quoteMap,
                                       Map<String, BizSaleStatisticsPageVo> exportCountByQuoteMap,
                                       Map<String, BizSaleStatisticsPageVo> domesticCountByQuoteMap,
                                       String u,
                                       BizSaleStatisticsPageVo bizSaleStatisticsPageVo) {
        BizSaleStatisticsPageVo quote = quoteMap.get(u);
        if (Objects.nonNull(quote)) {
            // 用户报价总数、报价总额
            bizSaleStatisticsPageVo.setQuoteCount(quote.getQuoteCount());
            bizSaleStatisticsPageVo.setQuoteAmount(settingAmountFormat(quote.getQuoteAmount()));
        }
        //报价转化出口单据总数
        BizSaleStatisticsPageVo exportCountByQuote = exportCountByQuoteMap.get(u);
        //报价转化内销单据总数
        BizSaleStatisticsPageVo domesticCountByQuote = domesticCountByQuoteMap.get(u);
        //报价单生成销售订单总数
        Long orderByQuoteCount = (Objects.nonNull(exportCountByQuote) ? exportCountByQuote.getExportCount() : 0)
                + (Objects.nonNull(domesticCountByQuote) ? domesticCountByQuote.getDomesticCount() : 0);
        //计算报价转化率
        if (Objects.nonNull(quote) && Objects.nonNull(quote.getQuoteCount()) && quote.getQuoteCount().compareTo(NumberConstants.LONG_ZERO) > 0) {
            bizSaleStatisticsPageVo.setQuoteConversionRate(NumberUtil.div(orderByQuoteCount, quote.getQuoteCount(),
                    NumberConstants.FOUR, RoundingMode.HALF_UP));
        }
    }

    private BizSaleStatisticsRespVo buildData(BizSaleReportStatisticReqVo request) {
        log.info("selectData, request:{}", request);
        Set<SysUserDeptReportVo> userList = new HashSet<>();
        // 查询用户报价单生成出口总数
        Map<String, BizSaleStatisticsPageVo> exportCountByQuoteMap =
                getRespMap(bizSaleReportStatisticsMapper.exportCountByQuote(request), userList, Boolean.FALSE);
        // 查询用户报价单生成的内销总数
        Map<String, BizSaleStatisticsPageVo> domesticCountByQuoteMap =
                getRespMap(bizSaleReportStatisticsMapper.domesticCountByQuote(request), userList, Boolean.FALSE);
        //查询用户在部门报价总数、报价总额
        List<BizSaleStatisticsPageVo> bizSaleStatisticsPageVos = bizSaleReportStatisticsMapper.quoteInfoWithScope(request);
        Map<Long, String> saleCreateMap = bizSaleStatisticsPageVos.stream()
                .collect(Collectors.toMap(BizSaleStatisticsPageVo::getCreateBy, BizSaleStatisticsPageVo::getCreateName,
                        (v1, v2) -> v1));

        //查询用户出口总数、出口总额
        List<BizSaleStatisticsDataVo> exportInfoWithScopeTrans = bizSaleReportStatisticsMapper.exportInfoWithScope(request);
        List<BizSaleStatisticsPageVo> exportInfoWithScope = transExportStatisticsInfo(exportInfoWithScopeTrans);
        Map<Long, String> exportCreateMap = exportInfoWithScope.stream()
                .collect(Collectors.toMap(BizSaleStatisticsPageVo::getCreateBy, BizSaleStatisticsPageVo::getCreateName,
                        (v1, v2) -> v1));

        //查询用户内销总数、内销总额
        List<BizSaleStatisticsDataVo> domesticInfoWithScopeTrans = bizSaleReportStatisticsMapper.domesticInfoWithScope(request);
        List<BizSaleStatisticsPageVo> domesticInfoWithScope = transDomesticStaticsticsInfo(domesticInfoWithScopeTrans);
        Map<Long, String> domesticCreateMap = domesticInfoWithScope.stream()
                .collect(Collectors.toMap(BizSaleStatisticsPageVo::getCreateBy, BizSaleStatisticsPageVo::getCreateName,
                        (v1, v2) -> v1));

        // 查询用户的收款认领单
        List<BizSaleStatisticsCollectionClaimRespVo> collectionClaimRespVos = bizSaleReportStatisticsMapper.collectionClaimWithScope(request);
        Map<String, BigDecimal> collectionClaimMap = collectionClaimRespVos.stream()
                .filter(u -> u.getExchangeSettlementAmount() != null)
                .collect(Collectors.groupingBy(
                        u -> u.getClaimantId() + StrPool.COLON + u.getDeptId(), // 构造 key
                        Collectors.reducing(BigDecimal.ZERO, BizSaleStatisticsCollectionClaimRespVo::getExchangeSettlementAmount, BigDecimal::add)
                ));
        Map<Long, String> collectionClaimClaimantMap = collectionClaimRespVos.stream()
                .collect(Collectors.toMap(BizSaleStatisticsCollectionClaimRespVo::getClaimantId, BizSaleStatisticsCollectionClaimRespVo::getClaimantName,
                        (v1, v2) -> v1));


        Set<SysUserListVo> userListVos = buildCreateUserList(saleCreateMap, exportCreateMap, domesticCreateMap, collectionClaimClaimantMap);
        List<BizSaleStatisticsPageVo> saleInfos;
        List<BizSaleStatisticsPageVo> exportInfos;
        List<BizSaleStatisticsPageVo> domesticInfos;
        List<BizSaleStatisticsCollectionClaimRespVo> collectionClaimInfos;
        if (CollUtil.isNotEmpty(request.getCreators())) {
            saleInfos = bizSaleStatisticsPageVos.stream().filter(item -> request.getCreators().contains(item.getCreateBy())).toList();
            exportInfos = exportInfoWithScope.stream().filter(item -> request.getCreators().contains(item.getCreateBy())).toList();
            domesticInfos = domesticInfoWithScope.stream().filter(item -> request.getCreators().contains(item.getCreateBy())).toList();
            collectionClaimInfos = collectionClaimRespVos.stream().filter(item -> request.getCreators().contains(item.getClaimantId())).toList();
        } else {
            saleInfos = bizSaleStatisticsPageVos;
            exportInfos = exportInfoWithScope;
            domesticInfos = domesticInfoWithScope;
            collectionClaimInfos = collectionClaimRespVos;
        }

        Map<String, BizSaleStatisticsPageVo> quoteMap = getRespMap(saleInfos, userList, Boolean.TRUE);
        Map<String, BizSaleStatisticsPageVo> exportMap = getRespMap(exportInfos, userList, Boolean.TRUE);
        Map<String, BizSaleStatisticsPageVo> domesticMap = getRespMap(domesticInfos, userList, Boolean.TRUE);

        // 收款认领单相关认领人添加
        userList.addAll(CollUtil.trans(collectionClaimInfos, r -> {
            SysUserDeptReportVo userListVo = new SysUserDeptReportVo();
            userListVo.setRealName(r.getClaimantName());
            userListVo.setUserId(r.getClaimantId());
            userListVo.setDeptId(r.getDeptId());
            userListVo.setDeptName(r.getDeptName());
            return userListVo;
        }));

        // todo 查询成交客户数
        Map<String, List<BizCrmRespVo>> crmMap = getCrm(request);
        // todo 查询私海客户总数累计和
        if (CollUtil.isEmpty(userList)) {
            // 如果userList为空，则返回一个空的ArrayList
            return new BizSaleStatisticsRespVo();
        }
        Set<Long> userIds = userList.stream().map(SysUserDeptReportVo::getUserId).collect(Collectors.toSet());
        Map<Long, Map<Long, Long>> privateCrmList = bizSaleReportStatisticsMapper.selectPrivateCustomerCount(userIds, request.getOrgId());
        Map<Long, Long> privateCrmMap = Maps.transformEntries(privateCrmList, (k, v) -> v.get("count"));

        BizSaleStatisticsRespVo respVo = new BizSaleStatisticsRespVo();
//        log.info("build user respVo {}", userIds);
        List<BizSaleStatisticsPageVo> list = CollUtil.trans(userList, u -> {
            if (Objects.isNull(u)) {
                return null;
            }
            BizSaleStatisticsPageVo bizSaleStatisticsPageVo = buildCreateInfo(u);
            //用户在部门报价总数、报价总额
            String ukey = u.getUserId() + StrPool.COLON + u.getDeptId();
            buildQuoteInfo(quoteMap, exportCountByQuoteMap, domesticCountByQuoteMap, ukey, bizSaleStatisticsPageVo);
            //用户出口总数、出口总额
            buildSaleInfo(exportMap, domesticMap, ukey, bizSaleStatisticsPageVo);
            //计算用户出口单占比、内销单占比
            //计算用户出口额占比、内销额占比
            calculateRate(bizSaleStatisticsPageVo);
            // 统计金额经 batchConvertCurrency 换算为本位币，标签随组织本位币切换（GGXM-2285）
            bizSaleStatisticsPageVo.setCurrencyName(OrgBaseCurrencyContext.currentBaseCurrency());
            // todo 用户成交客户数
            buildCustomerCount(crmMap, ukey, bizSaleStatisticsPageVo);
            // 成交转化率 订单总数/（私海客户总数累计和+订单总数）
            buildConversionRate(u, privateCrmMap, bizSaleStatisticsPageVo);
            // 添加收款总额
            bizSaleStatisticsPageVo.setReceivedAmount(settingAmountFormat(collectionClaimMap.getOrDefault(ukey, BigDecimal.ZERO)));

            return bizSaleStatisticsPageVo;
        }).stream().toList();

        list = list.stream().filter(Objects::nonNull).toList();
        respVo.setCreators(userListVos);
        if (CollUtil.isNotEmpty(list)) {
            //排序
            List<BizSaleStatisticsPageVo> sortedList = doSortByMark(request, list);

            buildResult(request, sortedList, respVo, list);
        }
        return respVo;
    }

    @NotNull
    private List<BizSaleStatisticsPageVo> doSortByMark(BizSaleReportStatisticReqVo request,
                                                       List<BizSaleStatisticsPageVo> list) {
        List<BizSaleStatisticsPageVo> sortedList;
        if (request.getQuoteCountSortMark() != null) {
            sortedList = list.stream().sorted(getComparator(request.getQuoteCountSortMark(),
                    BizSaleStatisticsPageVo::getQuoteCount)).toList();
        } else if (request.getQuoteAmountSortMark() != null) {
            sortedList = list.stream().sorted(getComparator(request.getQuoteAmountSortMark(),
                    BizSaleStatisticsPageVo::getQuoteAmount)).toList();
        } else if (request.getExportCountSortMark() != null) {
            sortedList = list.stream().sorted(getComparator(request.getExportCountSortMark(),
                    BizSaleStatisticsPageVo::getExportCount)).toList();
        } else if (request.getExportAmountSortMark() != null) {
            sortedList = list.stream().sorted(getComparator(request.getExportAmountSortMark(),
                    BizSaleStatisticsPageVo::getExportAmount)).toList();
        } else if (request.getDomesticCountSortMark() != null) {
            sortedList = list.stream().sorted(getComparator(request.getDomesticCountSortMark(),
                    BizSaleStatisticsPageVo::getDomesticCount)).toList();
        } else if (request.getDomesticAmountSortMark() != null) {
            sortedList = list.stream().sorted(getComparator(request.getDomesticAmountSortMark(),
                    BizSaleStatisticsPageVo::getDomesticAmount)).toList();
        } else if (request.getOrderCountSortMark() != null) {
            sortedList = list.stream().sorted(getComparator(request.getOrderCountSortMark(),
                    BizSaleStatisticsPageVo::getOrderCount)).toList();
        } else if (request.getSaleAmountSortMark() != null) {
            sortedList = list.stream().sorted(getComparator(request.getSaleAmountSortMark(),
                    BizSaleStatisticsPageVo::getSaleAmount)).toList();
        } else if (request.getReceivedAmountSortMark() != null) {
            sortedList = list.stream().sorted(getComparator(request.getReceivedAmountSortMark(),
                    BizSaleStatisticsPageVo::getReceivedAmount)).toList();
        } else {
            sortedList = list.stream().sorted(Comparator.comparing(BizSaleStatisticsPageVo::getSaleAmount).reversed()).toList();
        }
        return sortedList;
    }

    @NotNull
    private static BizSaleStatisticsPageVo buildCreateInfo(SysUserDeptReportVo u) {

        // 创建一个BizSaleStatisticsRespVo对象
        BizSaleStatisticsPageVo bizSaleStatisticsPageVo = new BizSaleStatisticsPageVo();
        // 将userId设置为bizSaleStatisticsRespVo的创建者
        bizSaleStatisticsPageVo.setCreateBy(u.getUserId());
        // 将userId在userNameMap中对应的值设置为bizSaleStatisticsRespVo的创建者名称
        bizSaleStatisticsPageVo.setCreateName(u.getRealName());
        // 将deptId设置为bizSaleStatisticsRespVo的部门ID
        bizSaleStatisticsPageVo.setDeptId(u.getDeptId());
        // 将deptId在deptNameMap中对应的值设置为bizSaleStatisticsRespVo的部门名称
        bizSaleStatisticsPageVo.setDeptName(u.getDeptName());
        return bizSaleStatisticsPageVo;
    }

    private Map<String, BizSaleStatisticsPageVo> getRespMap(List<BizSaleStatisticsPageVo> respVos,
                                                            Set<SysUserDeptReportVo> userList, Boolean isAddUser) {
        log.info("transform data, respVos:{}", respVos);
        if (CollUtil.isEmpty(respVos)) {
            // 如果 respVos 集合为空
            return MapUtil.newHashMap();
        }
        // 如果 respVos 集合不为空
        Map<String, BizSaleStatisticsPageVo> respMap = respVos.stream()
                // 从 respVos 集合中创建一个流
                .collect(Collectors.toMap(q -> q.getCreateBy() + StrPool.COLON + q.getDeptId(), Function.identity()));
        // 将每个元素的 CreateBy 字段和 DeptId 字段拼接为键，元素本身为值收集到 respMap 映射中
        if (Boolean.TRUE.equals(isAddUser)) {
            // 如果 isAddUser 为真
            userList.addAll(CollUtil.trans(respVos, r -> {
                SysUserDeptReportVo userListVo = new SysUserDeptReportVo();
                userListVo.setRealName(r.getCreateName());
                userListVo.setUserId(r.getCreateBy());
                userListVo.setDeptId(r.getDeptId());
                userListVo.setDeptName(r.getDeptName());
                return userListVo;
            }));
            // 将 respMap 的所有键添加到 userList 集合中
        }
        return respMap;
    }

    /**
     * 转换出口订单数据
     *
     * @param transInfoList 出口订单数据
     * @return 转换后的数据
     */
    private List<BizSaleStatisticsPageVo> transExportStatisticsInfo(List<BizSaleStatisticsDataVo> transInfoList) {
        List<BizSaleStatisticsPageVo> result = Lists.newArrayList();
        if (CollUtil.isEmpty(transInfoList)) {
            return result;
        }

        CurrencyRateConvertUtil.batchConvertCurrency(transInfoList,
                BizSaleStatisticsDataVo::getCurrencyName,
                BizSaleStatisticsDataVo::getOrderAmount,
                BizSaleStatisticsDataVo::getSubmitDate,
                BizSaleStatisticsDataVo::getCurrencyNameDate,
                BizSaleStatisticsDataVo::setBaseCurrencyOrderAmount);

        Map<String, BizSaleStatisticsPageVo> map = Maps.newHashMap();
        for (BizSaleStatisticsDataVo transInfo : transInfoList) {
            String key = String.valueOf(transInfo.getCreateBy()).concat(String.valueOf(transInfo.getDeptId()));
            BizSaleStatisticsPageVo bizSaleStatisticsPageVo = map.get(key);
            if (Objects.isNull(bizSaleStatisticsPageVo)) {
                bizSaleStatisticsPageVo = new BizSaleStatisticsPageVo();
                bizSaleStatisticsPageVo.setCreateBy(transInfo.getCreateBy());
                bizSaleStatisticsPageVo.setCreateName(transInfo.getCreateName());
                bizSaleStatisticsPageVo.setDeptId(transInfo.getDeptId());
                bizSaleStatisticsPageVo.setDeptName(transInfo.getDeptName());
                bizSaleStatisticsPageVo.setExportCount(NumberConstants.LONG_ZERO);
                bizSaleStatisticsPageVo.setExportAmount(BigDecimal.ZERO);
            }
            bizSaleStatisticsPageVo.setExportCount(bizSaleStatisticsPageVo.getExportCount() + 1);
            bizSaleStatisticsPageVo.setExportAmount(bizSaleStatisticsPageVo.getExportAmount().add(transInfo.getBaseCurrencyOrderAmount()));
            map.put(key, bizSaleStatisticsPageVo);
        }
        return map.values().stream().toList();
    }

    /**
     * 转换出口订单数据
     *
     * @param transInfoList 出口订单数据
     * @return 转换后的数据
     */
    private List<BizSaleStatisticsPageVo> transDomesticStaticsticsInfo(List<BizSaleStatisticsDataVo> transInfoList) {
        List<BizSaleStatisticsPageVo> result = Lists.newArrayList();
        if (CollUtil.isEmpty(transInfoList)) {
            return result;
        }

        CurrencyRateConvertUtil.batchConvertCurrency(transInfoList,
                BizSaleStatisticsDataVo::getCurrencyName,
                BizSaleStatisticsDataVo::getOrderAmount,
                BizSaleStatisticsDataVo::getSubmitDate,
                BizSaleStatisticsDataVo::getCurrencyNameDate,
                BizSaleStatisticsDataVo::setBaseCurrencyOrderAmount);

        Map<String, BizSaleStatisticsPageVo> map = Maps.newHashMap();
        for (BizSaleStatisticsDataVo transInfo : transInfoList) {
            String key = String.valueOf(transInfo.getCreateBy()).concat(String.valueOf(transInfo.getDeptId()));
            BizSaleStatisticsPageVo bizSaleStatisticsPageVo = map.get(key);
            if (Objects.isNull(bizSaleStatisticsPageVo)) {
                bizSaleStatisticsPageVo = new BizSaleStatisticsPageVo();
                bizSaleStatisticsPageVo.setCreateBy(transInfo.getCreateBy());
                bizSaleStatisticsPageVo.setCreateName(transInfo.getCreateName());
                bizSaleStatisticsPageVo.setDeptId(transInfo.getDeptId());
                bizSaleStatisticsPageVo.setDeptName(transInfo.getDeptName());
                bizSaleStatisticsPageVo.setDomesticCount(NumberConstants.LONG_ZERO);
                bizSaleStatisticsPageVo.setDomesticAmount(BigDecimal.ZERO);
            }
            bizSaleStatisticsPageVo.setDomesticCount(bizSaleStatisticsPageVo.getDomesticCount() + 1);
            bizSaleStatisticsPageVo.setDomesticAmount(bizSaleStatisticsPageVo.getDomesticAmount().add(transInfo.getBaseCurrencyOrderAmount()));
            map.put(key, bizSaleStatisticsPageVo);
        }
        return map.values().stream().toList();
    }

}


