package com.huake.erp.report.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateField;
import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.service.BizDomesticOrderProductService;
import com.huake.erp.business.service.BizExportOrderProductService;
import com.huake.erp.business.service.BizSaleQuotationProductService;
import com.huake.erp.business.util.CurrencyRateConvertUtil;
import com.huake.erp.business.vo.resp.SaleOrderPdInfoVo;
import com.huake.erp.business.vo.resp.SaleQuotationPdInfoVo;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.PageUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.system.vo.resp.SysBrandFunnelVo;
import com.huake.erp.product.service.PdInfoSpuTwoService;
import com.huake.erp.product.vo.req.ProductSalesAnalysisReqVo;
import com.huake.erp.product.vo.resp.ProductSalesAnalysisRespVo;
import com.huake.erp.product.vo.resp.ProductSalesAnalysisStatisticsRespVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.wms.service.WmsOutboundDeliveryProductSkuService;
import com.huake.erp.wms.service.WmsPackingProductSkuService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;

/**
 * @author huixiao.song
 * @date 2024-10-14
 * @desc
 */
@Slf4j
@Service
public class ProductSalesAnalysisService {

    @Resource(name = "virThreadPoolExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;

    @Resource
    private WmsOutboundDeliveryProductSkuService wmsOutboundDeliveryProductSkuService;

    private WmsPackingProductSkuService wmsPackingProductSkuService;

    @Resource
    private BizSaleQuotationProductService bizSaleQuotationProductService;

    @Resource
    private BizDomesticOrderProductService bizDomesticOrderProductService;

    @Resource
    private BizExportOrderProductService bizExportOrderProductService;

    @Resource
    private PdInfoSpuTwoService pdInfoSpuTwoService;

    /**
     * 产品销量分析报表-漏斗【品牌】
     *
     * @param reqVo
     * @return
     */
    public List<SysBrandFunnelVo> funnelBrand(ProductSalesAnalysisReqVo reqVo) {
        // 汇总订单数据
        List<SaleOrderPdInfoVo> allSaleOrderPdInfo = allSaleOrderPdInfo(reqVo);
        if (CollectionUtils.isEmpty(allSaleOrderPdInfo)) {
            return Collections.emptyList();
        }

        // 根据【品牌ID】进行分组
        Map<Long, String> brandMap = new HashMap<>();
        for (SaleOrderPdInfoVo info : allSaleOrderPdInfo) {
            brandMap.putIfAbsent(info.getBrandId(), info.getBrandNameCn());
        }

        // 组装返回数据
        return brandMap.entrySet().stream().map(entry -> {
            SysBrandFunnelVo brandFunnelVo = new SysBrandFunnelVo();
            brandFunnelVo.setBrandId(NumberConstants.LONG_ZERO.equals(entry.getKey()) ? null : entry.getKey());
            brandFunnelVo.setBrandNameCn(entry.getValue());
            return brandFunnelVo;
        }).collect(Collectors.toList());
    }

    /**
     * 产品销量分析报表【分页列表-辅助报价相关】
     *
     * @param reqVo 请求参数
     * @return
     */
    public List<ProductSalesAnalysisRespVo> pageSupportQuote(ProductSalesAnalysisReqVo reqVo) {
        if (reqVo.getOrderDateEnd() != null) {
            reqVo.setOrderDateEnd(DateUtil.endOfDay(reqVo.getOrderDateEnd()));
        }
        List<Long> pdIds = reqVo.getPdIds();
        if (CollectionUtils.isEmpty(pdIds)) {
            return Collections.emptyList();
        }
        Date orderDateBegin = reqVo.getOrderDateBegin();
        Date orderDateEnd = reqVo.getOrderDateEnd();

        // 通过【产品ID集】查询销售报价单的产品信息【出口、内销】
        // K：产品ID, V：销售报价单产品信息
        Map<Long, List<SaleQuotationPdInfoVo>> saleQuotationPdInfoVoMap = querySaleQuotePdInfoByPdIdsForMap(pdIds, orderDateBegin, orderDateEnd);

        // 通过【产品ID集】查询该产品成功转化为销售订单【出口、内销】的报价数
        // K：产品ID, V：报价次数
        Map<Long, Integer> orderPdQuoteNumMap = queryOrderPdQuotePdNumByPdIdsForMap(pdIds, orderDateBegin, orderDateEnd);

        // 组装返回数据
        return pdIds.stream().map(pdId -> {
            // 报价相关信息
            List<SaleQuotationPdInfoVo> saleQuotationPdInfoVoList = saleQuotationPdInfoVoMap.getOrDefault(pdId, Collections.emptyList());
            Set<Long> orderIdSet = new HashSet<>();
            Set<Long> customerIdSet = new HashSet<>();
            BigDecimal quoteAmountSum = BigDecimal.ZERO;
            BigDecimal quoteQuantitySum = BigDecimal.ZERO;
            // 处理汇率
            CurrencyRateConvertUtil.batchConvertCurrency(saleQuotationPdInfoVoList, SaleQuotationPdInfoVo::getCurrency,
                    SaleQuotationPdInfoVo::getOrderPrice, SaleQuotationPdInfoVo::getSheetTime,
                    SaleQuotationPdInfoVo::getCurrencyNameDate,
                    SaleQuotationPdInfoVo::setOrderPrice);
            for (SaleQuotationPdInfoVo saleQuotationPdInfoVo : saleQuotationPdInfoVoList) {
                orderIdSet.add(saleQuotationPdInfoVo.getQuotationId());
                customerIdSet.add(saleQuotationPdInfoVo.getCustomerId());
                quoteQuantitySum = quoteQuantitySum.add(ObjectUtils.isEmpty(saleQuotationPdInfoVo.getQuantity()) ?
                        BigDecimal.ZERO : saleQuotationPdInfoVo.getQuantity());
                quoteAmountSum = quoteAmountSum.add(saleQuotationPdInfoVo.getOrderPrice());
            }
            // 拼装数据
            ProductSalesAnalysisRespVo respVo = new ProductSalesAnalysisRespVo();
            respVo.setPdId(pdId);
            respVo.setQuoteNumber(orderIdSet.size());
            respVo.setQuoteQuantity(quoteQuantitySum);
            respVo.setQuoteAmount(settingAmountFormat(quoteAmountSum));
            respVo.setQuoteCustomerNumber(customerIdSet.size());
            // 报价转换率 =（该产品成功转化为销售订单的报价数 / 该产品的总报价数）* 100%
            if (NumberConstants.ZERO == respVo.getQuoteNumber()) {
                respVo.setQuoteConversionRate(BigDecimal.ZERO);
            } else {
                BigDecimal pdQuotationNum = new BigDecimal(orderPdQuoteNumMap.getOrDefault(pdId, NumberConstants.ZERO));
                respVo.setQuoteConversionRate(pdQuotationNum.divide(BigDecimal.valueOf(respVo.getQuoteNumber()), NumberConstants.FOUR, RoundingMode.HALF_UP)
                        .multiply(new BigDecimal(NumberConstants.ONE_HUNDRED)).setScale(NumberConstants.TWO, RoundingMode.HALF_UP));
            }
            return respVo;
        }).collect(Collectors.toList());
    }

    /**
     * 过【产品ID集】查询销售报价单的产品信息【出口、内销】
     *
     * @param pdIds
     * @param orderDateBegin
     * @param orderDateEnd
     * @return
     */
    private Map<Long, List<SaleQuotationPdInfoVo>> querySaleQuotePdInfoByPdIdsForMap(List<Long> pdIds, Date orderDateBegin, Date orderDateEnd) {
        // 通过【产品ID集】查询销售报价单的产品信息【出口、内销】
        List<SaleQuotationPdInfoVo> saleQuotationPdInfoVos = bizSaleQuotationProductService.listOrderPdInfoByPdIds(pdIds, SecurityUtil.getUser().getOrgId(),
                orderDateBegin, orderDateEnd);
        if (CollUtil.isEmpty(saleQuotationPdInfoVos)) {
            return Collections.emptyMap();
        }
        // 根据【产品ID】进行分组
        return saleQuotationPdInfoVos.stream().collect(Collectors.groupingBy(SaleQuotationPdInfoVo::getPdId));
    }

    /**
     * 通过【产品ID集】查询该产品成功转化为销售订单的报价数
     *
     * @param pdIds
     * @param orderDateBegin
     * @param orderDateEnd
     * @return
     */
    private Map<Long, Integer> queryOrderPdQuotePdNumByPdIdsForMap(List<Long> pdIds, Date orderDateBegin, Date orderDateEnd) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 通过【产品ID集】查询该产品成功转化为销售订单的报价数【出口】
        CompletableFuture<Map<Long, Integer>> exportOrderPdNumFuture = CompletableFuture.supplyAsync(() -> {
            try {
                HuakeSecurityContextHolder.setContext(user);
                return bizExportOrderProductService.listOrderPdNumByPdIds(pdIds, user.getOrgId(), orderDateBegin, orderDateEnd);
            } finally {
                HuakeSecurityContextHolder.clearContext();
            }
        }, threadPoolTaskExecutor);

        // 通过【产品ID集】查询该产品成功转化为销售订单的报价数【内销】
        CompletableFuture<Map<Long, Integer>> domesticOrderPdNumFuture = CompletableFuture.supplyAsync(() -> {
            try {
                HuakeSecurityContextHolder.setContext(user);
                return bizDomesticOrderProductService.listOrderPdNumByPdIds(pdIds, user.getOrgId(), orderDateBegin, orderDateEnd);
            } finally {
                HuakeSecurityContextHolder.clearContext();
            }
        }, threadPoolTaskExecutor);

        Map<Long, Integer> orderPdNumMap;
        // 异步任务的结果值exportOrderPdNumFuture, domesticOrderPdNumFuture, 进行计算, 相同key的值进行累加，不相同的，直接put进入，最终得到的结果值，赋值给 orderPdNumMap
        try {
            orderPdNumMap = exportOrderPdNumFuture.thenCombine(domesticOrderPdNumFuture, (map1, map2) -> {
                ConcurrentMap<Long, Integer> concurrentMap2 = new ConcurrentHashMap<>(map2);
                map1.forEach((key, value) -> concurrentMap2.compute(key, (k, v) -> v == null ? value : v + value));
                return new HashMap<>(concurrentMap2); // 转换回 HashMap
            }).get();
        } catch (InterruptedException | ExecutionException e) {
            log.error("queryOrderPdQuotePdNumByPdIds completableFuture error: ", e);
            Thread.currentThread().interrupt();
            throw new RuntimeException("queryOrderPdQuotePdNumByPdIds completableFuture error", e);
        }

        return MapUtils.isEmpty(orderPdNumMap) ? Collections.emptyMap() : orderPdNumMap;
    }

    private static void buildResp(List<ProductSalesAnalysisRespVo> respVoList,
                                  Map<Long, List<SaleOrderPdInfoVo>> saleOrderPdInfoMap,
                                  Map<Long, BigDecimal> pdCostMap,
                                  Map<Long, List<SaleQuotationPdInfoVo>> saleQuotationPdInfoVoMap,
                                  Map<Long, Integer> orderPdQuoteNumMap) {
        saleOrderPdInfoMap.forEach((key, value) -> {
            ProductSalesAnalysisRespVo productSalesAnalysisRespVo = new ProductSalesAnalysisRespVo();
            // 产品基本信息
            productSalesAnalysisRespVo.setPdId(key);
            productSalesAnalysisRespVo.setPdCode(value.get(0).getPdCode());
            productSalesAnalysisRespVo.setPdCnName(value.get(0).getPdCnName());
            productSalesAnalysisRespVo.setBrandNameCn(value.get(0).getBrandNameCn());
            productSalesAnalysisRespVo.setPdCnModel(value.get(0).getPdCnModel());
            productSalesAnalysisRespVo.setSpecsCnName(value.get(0).getSpecsCnName());
            // 销售相关信息
            Set<Long> orderIdSet = new HashSet<>();
            Set<Long> customerIdSet = new HashSet<>();
            BigDecimal saleQuantitySum = BigDecimal.ZERO;
            BigDecimal saleAmountSum = BigDecimal.ZERO;
            for (SaleOrderPdInfoVo saleOrderPdInfoVo : value) {
                saleQuantitySum = saleQuantitySum.add(ObjectUtils.isEmpty(saleOrderPdInfoVo.getQuantity()) ? BigDecimal.ZERO : saleOrderPdInfoVo.getQuantity())
                        .add(ObjectUtils.isEmpty(saleOrderPdInfoVo.getGiveawayCount()) ? BigDecimal.ZERO : saleOrderPdInfoVo.getGiveawayCount());
                saleAmountSum = saleAmountSum.add(ObjectUtils.isEmpty(saleOrderPdInfoVo.getBaseCurrencyAmount()) ?
                        BigDecimal.ZERO : saleOrderPdInfoVo.getBaseCurrencyAmount());
                orderIdSet.add(saleOrderPdInfoVo.getOrderId());
                customerIdSet.add(saleOrderPdInfoVo.getCustomerId());
            }
            productSalesAnalysisRespVo.setSaleNumber(orderIdSet.size());
            productSalesAnalysisRespVo.setSaleQuantity(saleQuantitySum.setScale(NumberConstants.SIX, RoundingMode.HALF_UP));
            productSalesAnalysisRespVo.setSaleAmount(settingAmountFormat(saleAmountSum));
            productSalesAnalysisRespVo.setSaleCustomerNumber(customerIdSet.size());
            if (BigDecimal.ZERO.compareTo(productSalesAnalysisRespVo.getSaleQuantity()) != NumberConstants.ZERO) {
                BigDecimal divide = productSalesAnalysisRespVo.getSaleAmount()
                        .divide(productSalesAnalysisRespVo.getSaleQuantity(), NumberConstants.SIX, RoundingMode.HALF_UP);
                productSalesAnalysisRespVo.setAverageSalePrice(settingAmountFormat(divide));
            }
            if (NumberConstants.ZERO != productSalesAnalysisRespVo.getSaleNumber()) {
                productSalesAnalysisRespVo.setAverageSaleQuantity(productSalesAnalysisRespVo.getSaleQuantity()
                        .divide(BigDecimal.valueOf(productSalesAnalysisRespVo.getSaleNumber()), NumberConstants.SIX, RoundingMode.HALF_UP));
            }
            productSalesAnalysisRespVo.setTotalCost(settingAmountFormat(pdCostMap.getOrDefault(key, BigDecimal.ZERO)));
            if (BigDecimal.ZERO.compareTo(productSalesAnalysisRespVo.getSaleAmount()) != NumberConstants.ZERO) {
                //如果为空则设置为0
                BigDecimal profitRate = productSalesAnalysisRespVo.getSaleAmount()
                        .subtract(productSalesAnalysisRespVo.getTotalCost())
                        .divide(productSalesAnalysisRespVo.getSaleAmount(), NumberConstants.FOUR, RoundingMode.HALF_UP)
                        .multiply(BigDecimal.valueOf(NumberConstants.ONE_HUNDRED)).setScale(NumberConstants.TWO, RoundingMode.HALF_UP);
                productSalesAnalysisRespVo.setProfitRate(profitRate);
            } else {
                productSalesAnalysisRespVo.setProfitRate(BigDecimal.ZERO);
            }
            Set<Long> quotationIdSet = new HashSet<>();
            Set<Long> quotationCustomerIdSet = new HashSet<>();
            // 报价相关信息
            List<SaleQuotationPdInfoVo> saleQuotationPdInfoVoList =
                    saleQuotationPdInfoVoMap.getOrDefault(key, Collections.emptyList());
            BigDecimal quoteAmountSum = BigDecimal.ZERO;
            BigDecimal quoteQuantitySum = BigDecimal.ZERO;
            // 处理汇率
            CurrencyRateConvertUtil.batchConvertCurrency(saleQuotationPdInfoVoList, SaleQuotationPdInfoVo::getCurrency,
                    SaleQuotationPdInfoVo::getOrderPrice, SaleQuotationPdInfoVo::getSheetTime,
                    SaleQuotationPdInfoVo::getCurrencyNameDate,
                    SaleQuotationPdInfoVo::setOrderPrice);
            for (SaleQuotationPdInfoVo saleQuotationPdInfoVo : saleQuotationPdInfoVoList) {
                quotationIdSet.add(saleQuotationPdInfoVo.getQuotationId());
                quotationCustomerIdSet.add(saleQuotationPdInfoVo.getCustomerId());
                quoteQuantitySum = quoteQuantitySum.add(ObjectUtils.isEmpty(saleQuotationPdInfoVo.getQuantity()) ?
                        BigDecimal.ZERO : saleQuotationPdInfoVo.getQuantity());
                quoteAmountSum = quoteAmountSum.add(saleQuotationPdInfoVo.getOrderPrice());
            }

            productSalesAnalysisRespVo.setQuoteNumber(quotationIdSet.size());
            productSalesAnalysisRespVo.setQuoteQuantity(quoteQuantitySum);
            productSalesAnalysisRespVo.setQuoteAmount(settingAmountFormat(quoteAmountSum));
            productSalesAnalysisRespVo.setQuoteCustomerNumber(quotationCustomerIdSet.size());
            // 报价转换率 =（该产品成功转化为销售订单的报价数 / 该产品的总报价数）* 100%
            if (NumberConstants.ZERO == productSalesAnalysisRespVo.getQuoteNumber()) {
                productSalesAnalysisRespVo.setQuoteConversionRate(BigDecimal.ZERO);
            } else {
                BigDecimal pdQuotationNum = new BigDecimal(orderPdQuoteNumMap.getOrDefault(key, NumberConstants.ZERO));
                productSalesAnalysisRespVo.setQuoteConversionRate(pdQuotationNum
                        .divide(BigDecimal.valueOf(productSalesAnalysisRespVo.getQuoteNumber()),
                                NumberConstants.FOUR, RoundingMode.HALF_UP)
                        .multiply(new BigDecimal(NumberConstants.ONE_HUNDRED)).setScale(NumberConstants.TWO, RoundingMode.HALF_UP));
            }
            respVoList.add(productSalesAnalysisRespVo);
        });
    }

    private static void sort(ProductSalesAnalysisReqVo reqVo, List<ProductSalesAnalysisRespVo> respVoList) {
        if (reqVo.getSaleAmountSort() != null) {
            if (reqVo.getSaleAmountSort() == 1) {
                respVoList.sort(Comparator.comparing(ProductSalesAnalysisRespVo::getSaleAmount));
            }
            if (reqVo.getSaleAmountSort() == 0) {
                respVoList.sort(Comparator.comparing(ProductSalesAnalysisRespVo::getSaleAmount).reversed());
            }
        }
        if (reqVo.getSaleNumberSort() != null) {
            if (reqVo.getSaleNumberSort() == 1) {
                respVoList.sort(Comparator.comparing(ProductSalesAnalysisRespVo::getSaleNumber));
            }
            if (reqVo.getSaleNumberSort() == 0) {
                respVoList.sort(Comparator.comparing(ProductSalesAnalysisRespVo::getSaleNumber).reversed());
            }
        }
        if (reqVo.getSaleQuantitySort() != null) {
            if (reqVo.getSaleQuantitySort() == 1) {
                respVoList.sort(Comparator.comparing(ProductSalesAnalysisRespVo::getSaleQuantity));
            }
            if (reqVo.getSaleQuantitySort() == 0) {
                respVoList.sort(Comparator.comparing(ProductSalesAnalysisRespVo::getSaleQuantity).reversed());
            }
        }
        if (reqVo.getSaleCustomerNumberSort() != null) {
            if (reqVo.getSaleCustomerNumberSort() == 1) {
                respVoList.sort(Comparator.comparing(ProductSalesAnalysisRespVo::getSaleCustomerNumber));
            }
            if (reqVo.getSaleCustomerNumberSort() == 0) {
                respVoList.sort(Comparator.comparing(ProductSalesAnalysisRespVo::getSaleCustomerNumber).reversed());
            }
        }
        if (reqVo.getQuoteNumberSort() != null) {
            if (reqVo.getQuoteNumberSort() == 1) {
                respVoList.sort(Comparator.comparing(ProductSalesAnalysisRespVo::getQuoteNumber));
            }
            if (reqVo.getQuoteNumberSort() == 0) {
                respVoList.sort(Comparator.comparing(ProductSalesAnalysisRespVo::getQuoteNumber).reversed());
            }
        }
        if (reqVo.getQuoteAmountSort() != null) {
            if (reqVo.getQuoteAmountSort() == 1) {
                respVoList.sort(Comparator.comparing(ProductSalesAnalysisRespVo::getQuoteAmount));
            }
            if (reqVo.getQuoteAmountSort() == 0) {
                respVoList.sort(Comparator.comparing(ProductSalesAnalysisRespVo::getQuoteAmount).reversed());
            }
        }
        if (reqVo.getQuoteConversionRateSort() != null) {
            if (reqVo.getQuoteConversionRateSort() == 1) {
                respVoList.sort(Comparator.comparing(ProductSalesAnalysisRespVo::getQuoteConversionRate));
            }
            if (reqVo.getQuoteConversionRateSort() == 0) {
                respVoList.sort(Comparator.comparing(ProductSalesAnalysisRespVo::getQuoteConversionRate).reversed());
            }
        }
        if (reqVo.getQuoteQuantitySort() != null) {
            if (reqVo.getQuoteQuantitySort() == 1) {
                respVoList.sort(Comparator.comparing(ProductSalesAnalysisRespVo::getQuoteQuantity));
            }
            if (reqVo.getQuoteQuantitySort() == 0) {
                respVoList.sort(Comparator.comparing(ProductSalesAnalysisRespVo::getQuoteQuantity).reversed());
            }
        }
        if (reqVo.getQuoteCustomerNumberSort() != null) {
            if (reqVo.getQuoteCustomerNumberSort() == 1) {
                respVoList.sort(Comparator.comparing(ProductSalesAnalysisRespVo::getQuoteCustomerNumber));
            }
            if (reqVo.getQuoteCustomerNumberSort() == 0) {
                respVoList.sort(Comparator.comparing(ProductSalesAnalysisRespVo::getQuoteCustomerNumber).reversed());
            }
        }
        if (reqVo.getAverageSalePriceSort() != null) {
            if (reqVo.getAverageSalePriceSort() == 1) {
                respVoList.sort(Comparator.comparing(ProductSalesAnalysisRespVo::getAverageSalePrice));
            }
            if (reqVo.getAverageSalePriceSort() == 0) {
                respVoList.sort(Comparator.comparing(ProductSalesAnalysisRespVo::getAverageSalePrice).reversed());
            }
        }
        if (reqVo.getAverageSaleQuantitySort() != null) {
            if (reqVo.getAverageSaleQuantitySort() == 1) {
                respVoList.sort(Comparator.comparing(ProductSalesAnalysisRespVo::getAverageSaleQuantity));
            }
            if (reqVo.getAverageSaleQuantitySort() == 0) {
                respVoList.sort(Comparator.comparing(ProductSalesAnalysisRespVo::getAverageSaleQuantity).reversed());
            }
        }
        if (reqVo.getProfitRateSort() != null) {
            if (reqVo.getProfitRateSort() == 1) {
                respVoList.sort(Comparator.comparing(ProductSalesAnalysisRespVo::getProfitRate));
            }
            if (reqVo.getProfitRateSort() == 0) {
                respVoList.sort(Comparator.comparing(ProductSalesAnalysisRespVo::getProfitRate).reversed());
            }
        }
    }

    /**
     * 产品销量分析报表【分页列表-主】
     *
     * @param reqVo 请求参数
     * @return 产品销量分析报表分页数据
     */
    public Page<ProductSalesAnalysisRespVo> pageMain(ProductSalesAnalysisReqVo reqVo) {
        if (reqVo.getOrderDateEnd() != null) {
            reqVo.setOrderDateEnd(DateUtil.endOfDay(reqVo.getOrderDateEnd()));
        }
        Integer pageNum = reqVo.getPageNum();
        Integer pageSize = reqVo.getPageSize();

        List<ProductSalesAnalysisRespVo> respVoList = getProductSalesAnalysisRespVos(reqVo);
        if (CollectionUtils.isEmpty(respVoList)) {
            return new Page<>(pageNum, pageSize);
        }
        sort(reqVo, respVoList);
        return PageUtil.getPage(respVoList, pageNum, pageSize);
    }

    private List<ProductSalesAnalysisRespVo> getProductSalesAnalysisRespVos(ProductSalesAnalysisReqVo reqVo) {
        // 汇总订单数据
        List<SaleOrderPdInfoVo> allSaleOrderPdInfo = allSaleOrderPdInfo(reqVo);
        if (CollectionUtils.isEmpty(allSaleOrderPdInfo)) {
            return new ArrayList<>();
        }
        // 定义返回数据 List
        List<ProductSalesAnalysisRespVo> respVoList = new ArrayList<>();

        // 根据【产品ID】进行分组
        Map<Long, List<SaleOrderPdInfoVo>> saleOrderPdInfoMap = allSaleOrderPdInfo.stream().collect(Collectors.groupingBy(SaleOrderPdInfoVo::getPdId));

        // 通过【销售订单ID集】查询【出库单】的【拣配包装订单ID集】
        List<Long> saleOrderIds = allSaleOrderPdInfo.stream().map(SaleOrderPdInfoVo::getOrderId).distinct().toList();

        // 通过【销售订单ID集】查询产品的出库总成本
        Map<Long, BigDecimal> pdCostMap = wmsOutboundDeliveryProductSkuService.sumPdTotalCostByPackingIdList(saleOrderIds);
        // 通过【产品ID集】查询销售报价单的产品信息【出口、内销】
        // K：产品ID, V：销售报价单产品信息
        List<Long> pdIds = saleOrderPdInfoMap.keySet().stream().toList();
        Map<Long, List<SaleQuotationPdInfoVo>> saleQuotationPdInfoVoMap =
                querySaleQuotePdInfoByPdIdsForMap(pdIds,
                        reqVo.getOrderDateBegin(), reqVo.getOrderDateEnd());

        // 通过【产品ID集】查询该产品成功转化为销售订单【出口、内销】的报价数
        // K：产品ID, V：报价次数
        Map<Long, Integer> orderPdQuoteNumMap =
                queryOrderPdQuotePdNumByPdIdsForMap(pdIds,
                        reqVo.getOrderDateBegin(), reqVo.getOrderDateEnd());

        // 组装返回数据
        buildResp(respVoList, saleOrderPdInfoMap, pdCostMap, saleQuotationPdInfoVoMap, orderPdQuoteNumMap);
        return respVoList;
    }

    /**
     * 产品销量分析报表【统计数据一】
     *
     * @param reqVo
     */
    public ProductSalesAnalysisStatisticsRespVo statisticData(ProductSalesAnalysisReqVo reqVo) {
        if (reqVo.getOrderDateEnd() != null) {
            reqVo.setOrderDateEnd(DateUtil.endOfDay(reqVo.getOrderDateEnd()));
        }

        Date orderDateBegin = reqVo.getOrderDateBegin();
        Date orderDateEnd = reqVo.getOrderDateEnd();
        // 汇总本期销售订单数据
        List<SaleOrderPdInfoVo> allSaleOrderPdInfo = allSaleOrderPdInfo(reqVo);
        ProductSalesAnalysisStatisticsRespVo statisticsRespVoYear =
                collectSalesAnalysisData(allSaleOrderPdInfo, orderDateBegin, orderDateEnd);
        if (Objects.isNull(orderDateEnd) || Objects.isNull(orderDateBegin)) {
            return statisticsRespVoYear;

        }
        // 汇总上年销售订单数据
        DateTime orderDateBeginLastYear = DateUtil.offset(orderDateBegin, DateField.YEAR, NumberConstants.MINUS_ONE);
        DateTime orderDateEndLastYear = DateUtil.offset(orderDateEnd, DateField.YEAR, NumberConstants.MINUS_ONE);
        reqVo.setOrderDateBegin(orderDateBeginLastYear);
        reqVo.setOrderDateEnd(orderDateEndLastYear);
        List<SaleOrderPdInfoVo> allSaleOrderPdInfoLastYear = allSaleOrderPdInfo(reqVo);
        ProductSalesAnalysisStatisticsRespVo statisticsRespVoLastYear =
                collectSalesAnalysisData(allSaleOrderPdInfoLastYear, orderDateBeginLastYear, orderDateEndLastYear);
        // 汇总上月销售订单数据
        DateTime orderDateBeginLastMonth = DateUtil.offset(orderDateBegin, DateField.MONTH, NumberConstants.MINUS_ONE);
        DateTime orderDateEndLastMonth = DateUtil.offset(orderDateEnd, DateField.MONTH, NumberConstants.MINUS_ONE);
        reqVo.setOrderDateBegin(orderDateBeginLastMonth);
        reqVo.setOrderDateEnd(orderDateEndLastMonth);
        List<SaleOrderPdInfoVo> allSaleOrderPdInfoLastMonth = allSaleOrderPdInfo(reqVo);
        ProductSalesAnalysisStatisticsRespVo statisticsRespVoMonth =
                collectSalesAnalysisData(allSaleOrderPdInfoLastMonth, orderDateBeginLastMonth, orderDateEndLastMonth);
        return calculationYoYMoM(statisticsRespVoYear, statisticsRespVoLastYear, statisticsRespVoMonth);

    }


    /**
     * 收集汇总统计数据
     *
     * @param allSaleOrderPdInfo
     * @param orderDateBegin
     * @param orderDateEnd
     * @return
     */
    private ProductSalesAnalysisStatisticsRespVo collectSalesAnalysisData(List<SaleOrderPdInfoVo> allSaleOrderPdInfo,
                                                                          Date orderDateBegin, Date orderDateEnd) {
        BigDecimal saleQuantitySum = BigDecimal.ZERO;
        BigDecimal saleAmountSum = BigDecimal.ZERO;
        Set<Long> customerIdSet = new HashSet<>();
        Set<Long> brandIdSet = new HashSet<>();
        Set<Long> pdIdSet = new HashSet<>();
        for (SaleOrderPdInfoVo saleOrderPdInfoVo : allSaleOrderPdInfo) {
            saleAmountSum = saleAmountSum.add(ObjectUtils.isEmpty(saleOrderPdInfoVo.getBaseCurrencyAmount()) ?
                    BigDecimal.ZERO : saleOrderPdInfoVo.getBaseCurrencyAmount());
            saleQuantitySum = saleQuantitySum.add(ObjectUtils.isEmpty(saleOrderPdInfoVo.getQuantity()) ? BigDecimal.ZERO : saleOrderPdInfoVo.getQuantity())
                    .add(ObjectUtils.isEmpty(saleOrderPdInfoVo.getGiveawayCount()) ? BigDecimal.ZERO : saleOrderPdInfoVo.getGiveawayCount());
            customerIdSet.add(saleOrderPdInfoVo.getCustomerId());
            if (Objects.nonNull(saleOrderPdInfoVo.getBrandId()) && !saleOrderPdInfoVo.getBrandId().equals(NumberConstants.LONG_ZERO)) {
                brandIdSet.add(saleOrderPdInfoVo.getBrandId());
            }
            pdIdSet.add(saleOrderPdInfoVo.getPdId());
        }


        List<Long> pdIds = new ArrayList<>(pdIdSet);

        // 通过【产品ID集】查询销售报价单的产品信息【出口、内销】
        // K：产品ID, V：销售报价单产品信息
        Map<Long, List<SaleQuotationPdInfoVo>> saleQuotationPdInfoVoMap = querySaleQuotePdInfoByPdIdsForMap(pdIds, orderDateBegin, orderDateEnd);
        // 将 saleQuotationPdInfoVoMap 中所有的 value 中的报价单ID提取出来并去重
        Set<Long> quotationIds = new HashSet<>();
        BigDecimal quoteAmountSum = BigDecimal.ZERO;
        BigDecimal quoteQuantitySum = BigDecimal.ZERO;
        Integer quoteCountSum = 0;
        for (List<SaleQuotationPdInfoVo> list : saleQuotationPdInfoVoMap.values()) {
            for (SaleQuotationPdInfoVo vo : list) {
                quotationIds.add(vo.getQuotationId());
                quoteCountSum++;
                quoteQuantitySum = quoteQuantitySum.add(ObjectUtils.isEmpty(vo.getQuantity()) ?
                        BigDecimal.ZERO : vo.getQuantity());
                quoteAmountSum = quoteAmountSum.add(vo.getOrderPrice());
            }
        }

        // 通过【产品ID集】查询该产品成功转化为销售订单【出口、内销】的报价数
        // K：产品ID, V：报价次数
        Map<Long, Integer> orderPdQuoteNumMap = queryOrderPdQuotePdNumByPdIdsForMap(pdIds, orderDateBegin, orderDateEnd);
        // 将 orderPdQuoteNumMap 中所有的 value 的值进行累加
        BigDecimal pdQuotationNum = new BigDecimal(orderPdQuoteNumMap.values().stream().mapToInt(Integer::intValue).sum());

        // 报价转换率
        BigDecimal quoteConversionRate = BigDecimal.ZERO;
        if (CollectionUtils.isNotEmpty(quotationIds)) {
            quoteConversionRate = pdQuotationNum.divide(new BigDecimal(quotationIds.size()), NumberConstants.FOUR, RoundingMode.HALF_UP)
                    .multiply(new BigDecimal(NumberConstants.ONE_HUNDRED)).setScale(NumberConstants.TWO, RoundingMode.HALF_UP);
        }

        // 组装收集数据
        ProductSalesAnalysisStatisticsRespVo salesAnalysisStatisticsRespVo = new ProductSalesAnalysisStatisticsRespVo();
        salesAnalysisStatisticsRespVo.setTotalNumberOfSales(saleQuantitySum.setScale(NumberConstants.SIX, RoundingMode.HALF_UP));
        salesAnalysisStatisticsRespVo.setTotalNumberOfCustomer(customerIdSet.size());
//        salesAnalysisStatisticsRespVo.setTotalNumberOfBrand(brandIdSet.size());
        if (BigDecimal.ZERO.compareTo(saleQuantitySum) == NumberConstants.ZERO) {
            salesAnalysisStatisticsRespVo.setAverageCustomerPrice(BigDecimal.ZERO);
        } else {
            salesAnalysisStatisticsRespVo.setAverageCustomerPrice(settingAmountFormat(saleAmountSum.divide(saleQuantitySum, NumberConstants.SIX, RoundingMode.HALF_UP)));
        }
        salesAnalysisStatisticsRespVo.setTotalSalesAmount(settingAmountFormat(saleAmountSum));
        salesAnalysisStatisticsRespVo.setQuoteConversionRate(quoteConversionRate);
        salesAnalysisStatisticsRespVo.setTotalQuoteQuantity(quoteQuantitySum);
        salesAnalysisStatisticsRespVo.setTotalQuoteAmount(settingAmountFormat(quoteAmountSum));
        salesAnalysisStatisticsRespVo.setTotalQuoteCount(quoteCountSum);
        return salesAnalysisStatisticsRespVo;
    }

    /**
     * 产品销量分析报表【统计数据一】
     *
     * @param reqVo
     */
    public ProductSalesAnalysisStatisticsRespVo statisticOne(ProductSalesAnalysisReqVo reqVo) {
        if (reqVo.getOrderDateEnd() != null) {
            reqVo.setOrderDateEnd(DateUtil.endOfDay(reqVo.getOrderDateEnd()));
        }

        Date orderDateBegin = reqVo.getOrderDateBegin();
        Date orderDateEnd = reqVo.getOrderDateEnd();

        // 汇总本期订单数据
        List<ProductSalesAnalysisRespVo> productSalesAnalysisRespVo = getProductSalesAnalysisRespVos(reqVo);
        ProductSalesAnalysisStatisticsRespVo statisticsRespVoYear =
                collectProductSalesAnalysisData(productSalesAnalysisRespVo, orderDateBegin, orderDateEnd);

        // 汇总上年订单数据
        DateTime orderDateBeginLastYear = DateUtil.offset(orderDateBegin, DateField.YEAR, NumberConstants.MINUS_ONE);
        DateTime orderDateEndLastYear = DateUtil.offset(orderDateEnd, DateField.YEAR, NumberConstants.MINUS_ONE);
        reqVo.setOrderDateBegin(orderDateBeginLastYear);
        reqVo.setOrderDateEnd(orderDateEndLastYear);
        List<ProductSalesAnalysisRespVo> productSalesAnalysisLastYear = getProductSalesAnalysisRespVos(reqVo);
        ProductSalesAnalysisStatisticsRespVo statisticsRespVoLastYear =
                collectProductSalesAnalysisData(productSalesAnalysisLastYear, orderDateBeginLastYear, orderDateEndLastYear);

        // 汇总上月订单数据
        DateTime orderDateBeginLastMonth = DateUtil.offset(orderDateBegin, DateField.MONTH, NumberConstants.MINUS_ONE);
        DateTime orderDateEndLastMonth = DateUtil.offset(orderDateEnd, DateField.MONTH, NumberConstants.MINUS_ONE);
        reqVo.setOrderDateBegin(orderDateBeginLastMonth);
        reqVo.setOrderDateEnd(orderDateEndLastMonth);
        List<ProductSalesAnalysisRespVo> productSalesAnalysisLastMonth = getProductSalesAnalysisRespVos(reqVo);
        ProductSalesAnalysisStatisticsRespVo statisticsRespVoLastMonth =
                collectProductSalesAnalysisData(productSalesAnalysisLastMonth, orderDateBeginLastMonth, orderDateEndLastMonth);

        // 组装数据
        return calculationYoYMoM(statisticsRespVoYear, statisticsRespVoLastYear, statisticsRespVoLastMonth);
    }

    private static void setQuoteData(ProductSalesAnalysisStatisticsRespVo year,
                                     ProductSalesAnalysisStatisticsRespVo lastYear,
                                     ProductSalesAnalysisStatisticsRespVo lastMonth,
                                     ProductSalesAnalysisStatisticsRespVo statisticsRespVo) {
        // 报价转换率、同比、环比
        BigDecimal quoteConversionRate = year.getQuoteConversionRate();
        BigDecimal quoteConversionRateLastYear = lastYear.getQuoteConversionRate();
        BigDecimal quoteConversionRateLastMonth = lastMonth.getQuoteConversionRate();
        BigDecimal quoteConversionRateYoY = BigDecimal.ZERO.compareTo(quoteConversionRateLastYear) == NumberConstants.ZERO ?
                null : quoteConversionRate.subtract(quoteConversionRateLastYear)
                .divide(quoteConversionRateLastYear, NumberConstants.FOUR, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(NumberConstants.ONE_HUNDRED))
                .setScale(NumberConstants.TWO, RoundingMode.HALF_UP);
        BigDecimal quoteConversionRateMoM = BigDecimal.ZERO.compareTo(quoteConversionRateLastMonth) == NumberConstants.ZERO ?
                null : quoteConversionRate.subtract(quoteConversionRateLastMonth)
                .divide(quoteConversionRateLastMonth, NumberConstants.FOUR, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(NumberConstants.ONE_HUNDRED))
                .setScale(NumberConstants.TWO, RoundingMode.HALF_UP);

        // 报价次数、同比、环比
        Integer totalQuoteCount = year.getTotalQuoteCount();
        Integer totalQuoteCountLastYear = lastYear.getTotalQuoteCount();
        Integer totalQuoteCountLastMonth = lastMonth.getTotalQuoteCount();
        BigDecimal totalQuoteCountYoY = totalQuoteCountLastYear == NumberConstants.ZERO ?
                null : BigDecimal.valueOf(totalQuoteCount - totalQuoteCountLastYear)
                .divide(BigDecimal.valueOf(totalQuoteCountLastYear), NumberConstants.FOUR, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(NumberConstants.ONE_HUNDRED))
                .setScale(NumberConstants.TWO, RoundingMode.HALF_UP);
        BigDecimal totalQuoteCountMoM = totalQuoteCountLastMonth == NumberConstants.ZERO ?
                null : BigDecimal.valueOf(totalQuoteCount - totalQuoteCountLastMonth)
                .divide(BigDecimal.valueOf(totalQuoteCountLastMonth), NumberConstants.FOUR, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(NumberConstants.ONE_HUNDRED))
                .setScale(NumberConstants.TWO, RoundingMode.HALF_UP);
        //报价数量 、同比、环比
        BigDecimal totalQuoteQuantity = year.getTotalQuoteQuantity();
        BigDecimal totalQuoteQuantityLastYear = lastYear.getTotalQuoteQuantity();
        BigDecimal totalQuoteQuantityLastMonth = lastMonth.getTotalQuoteQuantity();
        BigDecimal totalQuoteNumberYoY = totalQuoteQuantityLastYear.compareTo(BigDecimal.ZERO) == NumberConstants.ZERO ?
                null : totalQuoteQuantity.subtract(totalQuoteQuantityLastYear)
                .divide(totalQuoteQuantityLastYear, NumberConstants.FOUR, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(NumberConstants.ONE_HUNDRED))
                .setScale(NumberConstants.TWO, RoundingMode.HALF_UP);
        BigDecimal totalQuoteNumberMoM = totalQuoteQuantityLastMonth.compareTo(BigDecimal.ZERO) == NumberConstants.ZERO
                ? null : totalQuoteQuantity.subtract(totalQuoteQuantityLastMonth)
                .divide(totalQuoteQuantityLastMonth, NumberConstants.FOUR, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(NumberConstants.ONE_HUNDRED))
                .setScale(NumberConstants.TWO, RoundingMode.HALF_UP);
        //报价金额 、同比、环比
        BigDecimal totalQuoteAmount = year.getTotalQuoteAmount();
        BigDecimal totalQuoteAmountLastYear = lastYear.getTotalQuoteAmount();
        BigDecimal totalQuoteAmountLastMonth = lastMonth.getTotalQuoteAmount();
        BigDecimal totalQuoteAmountYoY = BigDecimal.ZERO.compareTo(totalQuoteAmountLastYear) == NumberConstants.ZERO ?
                null : totalQuoteAmount.subtract(totalQuoteAmountLastYear)
                .divide(totalQuoteAmountLastYear, NumberConstants.FOUR, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(NumberConstants.ONE_HUNDRED))
                .setScale(NumberConstants.TWO, RoundingMode.HALF_UP);
        BigDecimal totalQuoteAmountMoM = BigDecimal.ZERO.compareTo(totalQuoteAmountLastMonth) == NumberConstants.ZERO ?
                null : totalQuoteAmount.subtract(totalQuoteAmountLastMonth)
                .divide(totalQuoteAmountLastMonth, NumberConstants.FOUR, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(NumberConstants.ONE_HUNDRED))
                .setScale(NumberConstants.TWO, RoundingMode.HALF_UP);


        statisticsRespVo.setQuoteConversionRate(quoteConversionRate);
        statisticsRespVo.setQuoteConversionRateYoY(quoteConversionRateYoY);
        statisticsRespVo.setQuoteConversionRateMoM(quoteConversionRateMoM);
        statisticsRespVo.setTotalQuoteCount(totalQuoteCount);
        statisticsRespVo.setTotalQuoteCountYoY(totalQuoteCountYoY);
        statisticsRespVo.setTotalQuoteCountMoM(totalQuoteCountMoM);
        statisticsRespVo.setTotalQuoteQuantity(totalQuoteQuantity);
        statisticsRespVo.setTotalQuoteQuantityYoY(totalQuoteNumberYoY);
        statisticsRespVo.setTotalQuoteQuantityMoM(totalQuoteNumberMoM);
        statisticsRespVo.setTotalQuoteAmount(totalQuoteAmount);
        statisticsRespVo.setTotalQuoteAmountYoY(totalQuoteAmountYoY);
        statisticsRespVo.setTotalQuoteAmountMoM(totalQuoteAmountMoM);
    }

    /**
     * 计算同比、环比
     *
     * @param year
     * @param lastYear
     * @param lastMonth
     * @return
     */
    private ProductSalesAnalysisStatisticsRespVo calculationYoYMoM(ProductSalesAnalysisStatisticsRespVo year,
                                                                   ProductSalesAnalysisStatisticsRespVo lastYear,
                                                                   ProductSalesAnalysisStatisticsRespVo lastMonth) {
        ProductSalesAnalysisStatisticsRespVo statisticsRespVo = new ProductSalesAnalysisStatisticsRespVo();
        // 同比：（本期 - 上期） / 上期 * 100% 环比：（本月 - 上月） / 上月 * 100%
        // 销售总数、同比、环比
        BigDecimal totalNumberOfSales = year.getTotalNumberOfSales();
        BigDecimal totalNumberOfSalesLastYear = lastYear.getTotalNumberOfSales();
        BigDecimal totalNumberOfSalesLastMonth = lastMonth.getTotalNumberOfSales();
        BigDecimal totalNumberOfSalesYoY = BigDecimal.ZERO.compareTo(totalNumberOfSalesLastYear) == NumberConstants.ZERO ?
                null : totalNumberOfSales.subtract(totalNumberOfSalesLastYear)
                .divide(totalNumberOfSalesLastYear, NumberConstants.FOUR, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(NumberConstants.ONE_HUNDRED))
                .setScale(NumberConstants.TWO, RoundingMode.HALF_UP);
        BigDecimal totalNumberOfSalesMoM = BigDecimal.ZERO.compareTo(totalNumberOfSalesLastMonth) == NumberConstants.ZERO ?
                null : totalNumberOfSales.subtract(totalNumberOfSalesLastMonth)
                .divide(totalNumberOfSalesLastMonth, NumberConstants.FOUR, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(NumberConstants.ONE_HUNDRED))
                .setScale(NumberConstants.TWO, RoundingMode.HALF_UP);
        // 销售总额、同比、环比
        BigDecimal totalAmountOfSales = year.getTotalSalesAmount();
        BigDecimal totalAmountOfSalesLastYear = lastYear.getTotalSalesAmount();
        BigDecimal totalAmountOfSalesLastMonth = lastMonth.getTotalSalesAmount();
        BigDecimal totalAmountOfSalesYoY = BigDecimal.ZERO.compareTo(totalAmountOfSalesLastYear) == NumberConstants.ZERO ?
                null : totalAmountOfSales.subtract(totalAmountOfSalesLastYear)
                .divide(totalAmountOfSalesLastYear, NumberConstants.FOUR, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(NumberConstants.ONE_HUNDRED))
                .setScale(NumberConstants.TWO, RoundingMode.HALF_UP);
        BigDecimal totalAmountOfSalesMoM = BigDecimal.ZERO.compareTo(totalAmountOfSalesLastMonth) == NumberConstants.ZERO ?
                null : totalAmountOfSales.subtract(totalAmountOfSalesLastMonth)
                .divide(totalAmountOfSalesLastMonth, NumberConstants.FOUR, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(NumberConstants.ONE_HUNDRED))
                .setScale(NumberConstants.TWO, RoundingMode.HALF_UP);

        // 销售客户总数、同比、环比
        Integer totalNumberOfCustomer = year.getTotalNumberOfCustomer();
        BigDecimal totalNumberOfCustomerBigDecimal = BigDecimal.valueOf(totalNumberOfCustomer);
        Integer totalNumberOfCustomerLastYear = lastYear.getTotalNumberOfCustomer();
        BigDecimal totalNumberOfCustomerLastYearBigDecimal = BigDecimal.valueOf(totalNumberOfCustomerLastYear);
        Integer totalNumberOfCustomerLastMonth = lastMonth.getTotalNumberOfCustomer();
        BigDecimal totalNumberOfCustomerLastMoMBigDecimal = BigDecimal.valueOf(totalNumberOfCustomerLastMonth);
        BigDecimal totalNumberOfCustomerYoY = BigDecimal.ZERO.compareTo(totalNumberOfCustomerLastYearBigDecimal) == NumberConstants.ZERO ?
                null : totalNumberOfCustomerBigDecimal.subtract(totalNumberOfCustomerLastYearBigDecimal)
                .divide(totalNumberOfCustomerLastYearBigDecimal, NumberConstants.FOUR, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(NumberConstants.ONE_HUNDRED))
                .setScale(NumberConstants.TWO, RoundingMode.HALF_UP);
        BigDecimal totalNumberOfCustomerMoM = BigDecimal.ZERO.compareTo(totalNumberOfCustomerLastMoMBigDecimal) == NumberConstants.ZERO ?
                null : totalNumberOfCustomerBigDecimal.subtract(totalNumberOfCustomerLastMoMBigDecimal)
                .divide(totalNumberOfCustomerLastMoMBigDecimal, NumberConstants.FOUR, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(NumberConstants.ONE_HUNDRED))
                .setScale(NumberConstants.TWO, RoundingMode.HALF_UP);

//        // 品牌总数、同比、环比
//        Integer totalNumberOfBrand = year.getTotalNumberOfBrand();
//        BigDecimal totalNumberOfBrandBigDecimal = BigDecimal.valueOf(totalNumberOfBrand);
//        Integer totalNumberOfBrandLastYear = lastYear.getTotalNumberOfBrand();
//        BigDecimal totalNumberOfBrandLastYearBigDecimal = BigDecimal.valueOf(totalNumberOfBrandLastYear);
//        Integer totalNumberOfBrandLastMonth = lastMonth.getTotalNumberOfBrand();
//        BigDecimal totalNumberOfBrandLastMonthBigDecimal = BigDecimal.valueOf(totalNumberOfBrandLastMonth);
//        BigDecimal totalNumberOfBrandYoY = BigDecimal.ZERO.compareTo(totalNumberOfBrandLastYearBigDecimal) == NumberConstants.ZERO ?
//                null : totalNumberOfBrandBigDecimal.subtract(totalNumberOfBrandLastYearBigDecimal)
//                .divide(totalNumberOfBrandLastYearBigDecimal, NumberConstants.FOUR, RoundingMode.HALF_UP)
//                .multiply(BigDecimal.valueOf(NumberConstants.ONE_HUNDRED))
//                .setScale(NumberConstants.TWO, RoundingMode.HALF_UP);
//        BigDecimal totalNumberOfBrandMoM = BigDecimal.ZERO.compareTo(totalNumberOfBrandLastMonthBigDecimal) == NumberConstants.ZERO ?
//                null : totalNumberOfBrandBigDecimal.subtract(totalNumberOfBrandLastMonthBigDecimal)
//                .divide(totalNumberOfBrandLastMonthBigDecimal, NumberConstants.FOUR, RoundingMode.HALF_UP)
//                .multiply(BigDecimal.valueOf(NumberConstants.ONE_HUNDRED))
//                .setScale(NumberConstants.TWO, RoundingMode.HALF_UP);

        // 客单价、同比、环比
        BigDecimal averageCustomerPrice = year.getAverageCustomerPrice();
        BigDecimal averageCustomerPriceLastYear = lastYear.getAverageCustomerPrice();
        BigDecimal averageCustomerPriceLastMonth = lastMonth.getAverageCustomerPrice();
        BigDecimal averageCustomerPriceYoY = BigDecimal.ZERO.compareTo(averageCustomerPriceLastYear) == NumberConstants.ZERO ?
                null : averageCustomerPrice.subtract(averageCustomerPriceLastYear)
                .divide(averageCustomerPriceLastYear, NumberConstants.FOUR, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(NumberConstants.ONE_HUNDRED))
                .setScale(NumberConstants.TWO, RoundingMode.HALF_UP);
        BigDecimal averageCustomerPriceMoM = BigDecimal.ZERO.compareTo(averageCustomerPriceLastMonth) == NumberConstants.ZERO ?
                null : averageCustomerPrice.subtract(averageCustomerPriceLastMonth)
                .divide(averageCustomerPriceLastMonth, NumberConstants.FOUR, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(NumberConstants.ONE_HUNDRED))
                .setScale(NumberConstants.TWO, RoundingMode.HALF_UP);

//        // 复购率、同比、环比
//        BigDecimal repeatPurchaseRate = year.getRepeatPurchaseRate();
//        BigDecimal repeatPurchaseRateLastYear = lastYear.getRepeatPurchaseRate();
//        BigDecimal repeatPurchaseRateLastMonth = lastMonth.getRepeatPurchaseRate();
//        BigDecimal repeatPurchaseRateYoY = BigDecimal.ZERO.compareTo(repeatPurchaseRateLastYear) == NumberConstants.ZERO ?
//                null : repeatPurchaseRate.subtract(repeatPurchaseRateLastYear)
//                .divide(repeatPurchaseRateLastYear, NumberConstants.FOUR, RoundingMode.HALF_UP)
//                .multiply(BigDecimal.valueOf(NumberConstants.ONE_HUNDRED))
//                .setScale(NumberConstants.TWO, RoundingMode.HALF_UP);
//        BigDecimal repeatPurchaseRateMoM = BigDecimal.ZERO.compareTo(repeatPurchaseRateLastMonth) == NumberConstants.ZERO ?
//                null : repeatPurchaseRate.subtract(repeatPurchaseRateLastMonth)
//                .divide(repeatPurchaseRateLastMonth, NumberConstants.FOUR, RoundingMode.HALF_UP)
//                .multiply(BigDecimal.valueOf(NumberConstants.ONE_HUNDRED))
//                .setScale(NumberConstants.TWO, RoundingMode.HALF_UP);

        statisticsRespVo.setTotalNumberOfSales(totalNumberOfSales);
        statisticsRespVo.setTotalNumberOfSalesYoY(totalNumberOfSalesYoY);
        statisticsRespVo.setTotalNumberOfSalesMoM(totalNumberOfSalesMoM);
        statisticsRespVo.setTotalSalesAmount(totalAmountOfSales);
        statisticsRespVo.setTotalSalesAmountYoY(totalAmountOfSalesYoY);
        statisticsRespVo.setTotalSalesAmountMoM(totalAmountOfSalesMoM);
        statisticsRespVo.setTotalNumberOfCustomer(totalNumberOfCustomer);
        statisticsRespVo.setTotalNumberOfCustomerYoY(totalNumberOfCustomerYoY);
        statisticsRespVo.setTotalNumberOfCustomerMoM(totalNumberOfCustomerMoM);
//        statisticsRespVo.setTotalNumberOfBrand(totalNumberOfBrand);
//        statisticsRespVo.setTotalNumberOfBrandYoY(totalNumberOfBrandYoY);
//        statisticsRespVo.setTotalNumberOfBrandMoM(totalNumberOfBrandMoM);
        statisticsRespVo.setAverageCustomerPrice(settingAmountFormat(averageCustomerPrice));
        statisticsRespVo.setAverageCustomerPriceYoY(averageCustomerPriceYoY);
        statisticsRespVo.setAverageCustomerPriceMoM(averageCustomerPriceMoM);
//        statisticsRespVo.setRepeatPurchaseRate(repeatPurchaseRate);
//        statisticsRespVo.setRepeatPurchaseRateYoY(repeatPurchaseRateYoY);
//        statisticsRespVo.setRepeatPurchaseRateMoM(repeatPurchaseRateMoM);

        setQuoteData(year, lastYear, lastMonth, statisticsRespVo);
        return statisticsRespVo;
    }

    /**
     * 收集汇总统计数据
     *
     * @param allSaleOrderPdInfo
     * @param orderDateBegin
     * @param orderDateEnd
     * @return
     */
    private ProductSalesAnalysisStatisticsRespVo
    collectProductSalesAnalysisData(List<ProductSalesAnalysisRespVo> allSaleOrderPdInfo,
                                    Date orderDateBegin,
                                    Date orderDateEnd) {
        BigDecimal saleQuantitySum = BigDecimal.ZERO;
        BigDecimal saleAmountSum = BigDecimal.ZERO;
        Integer customerIds = NumberConstants.INTEGER_ZERO;
        Integer quoteCountSum = NumberConstants.INTEGER_ZERO;
        BigDecimal quoteQuantitySum = BigDecimal.ZERO;
        BigDecimal quoteAmountSum = BigDecimal.ZERO;
        Set<Long> pdIdSet = new HashSet<>();
        for (ProductSalesAnalysisRespVo saleOrderPdInfoVo : allSaleOrderPdInfo) {
            saleAmountSum = saleAmountSum.add(ObjectUtils.isEmpty(saleOrderPdInfoVo.getSaleAmount()) ?
                    BigDecimal.ZERO : saleOrderPdInfoVo.getSaleAmount());
            saleQuantitySum = saleQuantitySum.add(ObjectUtils.isEmpty(saleOrderPdInfoVo.getSaleQuantity())
                    ? BigDecimal.ZERO : saleOrderPdInfoVo.getSaleQuantity());
            customerIds += saleOrderPdInfoVo.getSaleCustomerNumber();
            quoteCountSum += saleOrderPdInfoVo.getQuoteNumber();
            quoteQuantitySum = quoteQuantitySum.add(ObjectUtils.isEmpty(saleOrderPdInfoVo.getQuoteQuantity())
                    ? BigDecimal.ZERO : saleOrderPdInfoVo.getQuoteQuantity());
            quoteAmountSum = quoteAmountSum.add(ObjectUtils.isEmpty(saleOrderPdInfoVo.getQuoteAmount())
                    ? BigDecimal.ZERO : saleOrderPdInfoVo.getQuoteAmount());
            pdIdSet.add(saleOrderPdInfoVo.getPdId());
        }

        List<Long> pdIds = new ArrayList<>(pdIdSet);

        // 通过【产品ID集】查询销售报价单的产品信息【出口、内销】
        // K：产品ID, V：销售报价单产品信息
        Map<Long, List<SaleQuotationPdInfoVo>> saleQuotationPdInfoVoMap =
                querySaleQuotePdInfoByPdIdsForMap(pdIds, orderDateBegin, orderDateEnd);
        // 将 saleQuotationPdInfoVoMap 中所有的 value 中的报价单ID提取出来并去重
        Set<Long> quotationIds = new HashSet<>();
        for (List<SaleQuotationPdInfoVo> list : saleQuotationPdInfoVoMap.values()) {
            for (SaleQuotationPdInfoVo vo : list) {
                quotationIds.add(vo.getQuotationId());
            }
        }

        // 通过【产品ID集】查询该产品成功转化为销售订单【出口、内销】的报价数
        // K：产品ID, V：报价次数
        Map<Long, Integer> orderPdQuoteNumMap = queryOrderPdQuotePdNumByPdIdsForMap(pdIds, orderDateBegin, orderDateEnd);
        // 将 orderPdQuoteNumMap 中所有的 value 的值进行累加
        BigDecimal pdQuotationNum = new BigDecimal(orderPdQuoteNumMap.values().stream().mapToInt(Integer::intValue).sum());

        // 报价转换率
        BigDecimal quoteConversionRate = BigDecimal.ZERO;
        if (CollectionUtils.isNotEmpty(quotationIds)) {
            quoteConversionRate = pdQuotationNum.divide(new BigDecimal(quotationIds.size()), NumberConstants.FOUR, RoundingMode.HALF_UP)
                    .multiply(new BigDecimal(NumberConstants.ONE_HUNDRED)).setScale(NumberConstants.TWO, RoundingMode.HALF_UP);
        }

//        // 复购率
//        BigDecimal repeatPurchaseRate = BigDecimal.ZERO;
//        Integer totalNumberOfCustomerExport = bizExportOrderProductService.sumCustomerByPdIds(pdIds, orderDateBegin, SecurityUtil.getUser().getOrgId());
//        Integer totalNumberOfCustomerDomestic = bizDomesticOrderProductService.sumCustomerByPdIds(pdIds, orderDateBegin, SecurityUtil.getUser().getOrgId());
//        BigDecimal totalNumberOfCustomer = new BigDecimal(totalNumberOfCustomerExport + totalNumberOfCustomerDomestic);
//        if (customerIds > 0) {
//            repeatPurchaseRate = totalNumberOfCustomer.divide(BigDecimal.valueOf(customerIds), NumberConstants.FOUR, RoundingMode.HALF_UP)
//                    .multiply(new BigDecimal(NumberConstants.ONE_HUNDRED)).setScale(NumberConstants.TWO, RoundingMode.HALF_UP);
//        }

        // 组装收集数据
        ProductSalesAnalysisStatisticsRespVo salesAnalysisStatisticsRespVo = new ProductSalesAnalysisStatisticsRespVo();
        salesAnalysisStatisticsRespVo.setTotalNumberOfSales(saleQuantitySum.setScale(NumberConstants.SIX, RoundingMode.HALF_UP));
        salesAnalysisStatisticsRespVo.setTotalNumberOfCustomer(customerIds);
        if (BigDecimal.ZERO.compareTo(saleQuantitySum) == NumberConstants.ZERO) {
            salesAnalysisStatisticsRespVo.setAverageCustomerPrice(BigDecimal.ZERO);
        } else {
            salesAnalysisStatisticsRespVo.setAverageCustomerPrice(settingAmountFormat(saleAmountSum.divide(saleQuantitySum, NumberConstants.SIX, RoundingMode.HALF_UP)));
        }
        salesAnalysisStatisticsRespVo.setTotalSalesAmount(saleAmountSum);
//        salesAnalysisStatisticsRespVo.setRepeatPurchaseRate(repeatPurchaseRate);
        salesAnalysisStatisticsRespVo.setQuoteConversionRate(quoteConversionRate);
        salesAnalysisStatisticsRespVo.setTotalQuoteCount(quoteCountSum);
        salesAnalysisStatisticsRespVo.setTotalQuoteQuantity(quoteQuantitySum);
        salesAnalysisStatisticsRespVo.setTotalQuoteAmount(quoteAmountSum);
        return salesAnalysisStatisticsRespVo;
    }

    /**
     * 获取所有的销售订单数据
     *
     * @param reqVo
     * @return
     */
    private List<SaleOrderPdInfoVo> allSaleOrderPdInfo(ProductSalesAnalysisReqVo reqVo) {
        // 获取权限产品ID集
        List<Long> permissionPdIds = pdInfoSpuTwoService.queryPermissionPdIdList();
        if (CollectionUtils.isEmpty(permissionPdIds)) {
            return Collections.emptyList();
        }

        // 汇总订单产品ID集
        AtomicReference<List<Long>> allSaleOrderId = new AtomicReference<>(new ArrayList<>());

        // 通过【产品ID集 + 关键字 + 时间】查询销售订单【执行中、已完成】中的产品信息【出口、内销】
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVo.setOrgId(user.getOrgId());

        // 品牌处理，是否包含值为 null 的品牌数据
        List<Long> brandNameCns = reqVo.getBrandIds();
        if (CollectionUtils.isNotEmpty(brandNameCns)) {
            List<Long> notBlankBrandIds = brandNameCns.stream().filter(Objects::nonNull).toList();
            if (notBlankBrandIds.size() != brandNameCns.size()) {
                reqVo.setBrandIds(notBlankBrandIds);
                reqVo.setContainBrandNameCnNull(NumberConstants.ZERO);
            }
        }

        // 查询出口订单产品ID集
        CompletableFuture<List<Long>> exportOrderIdFuture = CompletableFuture.supplyAsync(() -> {
            try {
                HuakeSecurityContextHolder.setContext(user);
                return bizExportOrderProductService.listPdId(reqVo);
            } finally {
                HuakeSecurityContextHolder.clearContext();
            }
        }, threadPoolTaskExecutor);

        // 查询出口内销产品ID集
        CompletableFuture<List<Long>> domesticOrderIdFuture = CompletableFuture.supplyAsync(() -> {
            try {
                HuakeSecurityContextHolder.setContext(user);
                return bizDomesticOrderProductService.listPdId(reqVo);
            } finally {
                HuakeSecurityContextHolder.clearContext();
            }
        }, threadPoolTaskExecutor);

        // 将 exportOrderIdFuture、domesticOrderIdFuture 的结果去重添加到 allSaleOrderId
        CompletableFuture<Void> combineOrderIdsFuture = CompletableFuture.allOf(exportOrderIdFuture, domesticOrderIdFuture).thenApply(v -> {
            try {
                List<Long> exportOrderIds = exportOrderIdFuture.join();
                List<Long> domesticOrderIds = domesticOrderIdFuture.join();
                if (CollectionUtils.isEmpty(exportOrderIds)) {
                    exportOrderIds = Collections.emptyList();
                }
                if (CollectionUtils.isEmpty(domesticOrderIds)) {
                    domesticOrderIds = Collections.emptyList();
                }

                Set<Long> uniqueOrderIds = new HashSet<>();
                uniqueOrderIds.addAll(exportOrderIds);
                uniqueOrderIds.addAll(domesticOrderIds);
                allSaleOrderId.set(new ArrayList<>(uniqueOrderIds));
            } catch (CompletionException e) {
                allSaleOrderId.set(Collections.emptyList());
            }
            return null;
        });

        // 等待 combineOrderIdsFuture 完成后再执行后续操作
        CompletableFuture<Void> prepareDataFuture = combineOrderIdsFuture.thenRun(() -> {
            // permissionPdIds、allSaleOrderId 取交集组成一个新的 List
            List<Long> pdIds = CollectionUtils.intersection(permissionPdIds, allSaleOrderId.get()).stream().toList();
            reqVo.setPdIds(pdIds);
        });

        // 查询出口订单的订单及商品信息
        CompletableFuture<List<SaleOrderPdInfoVo>> exportOrderPdInfoFuture = prepareDataFuture
                .thenCompose(v -> CompletableFuture.supplyAsync(() -> {
                    try {
                        HuakeSecurityContextHolder.setContext(user);
                        return bizExportOrderProductService.listOrderPdInfo(reqVo);
                    } finally {
                        HuakeSecurityContextHolder.clearContext();
                    }
                }, threadPoolTaskExecutor));

        // 查询内销订单的订单及商品信息
        CompletableFuture<List<SaleOrderPdInfoVo>> domesticOrderPdInfoFuture = prepareDataFuture
                .thenCompose(v -> CompletableFuture.supplyAsync(() -> {
                    try {
                        HuakeSecurityContextHolder.setContext(user);
                        return bizDomesticOrderProductService.listOrderPdInfo(reqVo);
                    } finally {
                        HuakeSecurityContextHolder.clearContext();
                    }
                }, threadPoolTaskExecutor));

        // 汇总订单数据
        List<SaleOrderPdInfoVo> allSaleOrderPdInfo = new CopyOnWriteArrayList<>();
        try {
            CompletableFuture<Void> combineOrderPdInfoFuture = exportOrderPdInfoFuture.thenCombine(domesticOrderPdInfoFuture, (list1, list2) -> {
                allSaleOrderPdInfo.addAll(list1);
                allSaleOrderPdInfo.addAll(list2);
                return null;
            });
            combineOrderPdInfoFuture.join();
            // 回到请求线程后换算，避免异步查询清理身份后无法读取组织本位币。
            CurrencyRateConvertUtil.batchConvertCurrency(allSaleOrderPdInfo, SaleOrderPdInfoVo::getCurrencyType,
                    SaleOrderPdInfoVo::getOrderAmount, SaleOrderPdInfoVo::getOrderDate,
                    SaleOrderPdInfoVo::getCurrencyNameDate,
                    SaleOrderPdInfoVo::setBaseCurrencyAmount);
        } catch (Exception e) {
            log.error("allSaleOrderPdInfo completableFuture error: ", e);
            throw new RuntimeException("allSaleOrderPdInfo completableFuture error", e);
        }
        return allSaleOrderPdInfo;
    }
}
