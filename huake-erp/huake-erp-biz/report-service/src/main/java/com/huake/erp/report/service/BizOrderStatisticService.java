package com.huake.erp.report.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateField;
import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ObjectUtil;
import com.alibaba.fastjson2.JSON;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizReceiptStatusEnum;
import com.huake.erp.business.util.CurrencyRateConvertUtil;
import com.huake.erp.business.vo.req.BizExportOrderStatisticReqVo;
import com.huake.erp.business.vo.resp.report.BizOrderDateStatisticAmountBottomRespVo;
import com.huake.erp.business.vo.resp.report.BizOrderDateStatisticAmountRespVo;
import com.huake.erp.business.vo.resp.report.BizOrderDateStatisticProductMiddleRespVo;
import com.huake.erp.business.vo.resp.report.BizOrderDateStatisticProductRespVo;
import com.huake.erp.business.vo.resp.report.BizOrderDateStatisticReceiveMiddleRespVo;
import com.huake.erp.business.vo.resp.report.BizOrderDateStatisticReceiveRespVo;
import com.huake.erp.business.vo.resp.report.BizOrderDateStatisticRespVo;
import com.huake.erp.business.vo.resp.report.BizOrderDateStatisticStatusMiddleRespVo;
import com.huake.erp.business.vo.resp.report.BizOrderDateStatisticStatusRespVo;
import com.huake.erp.business.vo.resp.report.BizOrderStatisticTopRespVo;
import com.huake.erp.business.vo.resp.report.BizTimeAxisRespVo;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.report.dao.BizDomesticOrderStatisticMapper;
import com.huake.erp.report.dao.BizExportOrderStatisticMapper;
import com.huake.erp.report.util.RateUtil;
import com.huake.erp.system.util.AmountUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;

/**
 * 出口订单分析表服务类
 *
 * @author heyangyang
 * @since 2024-10-31
 */
@Service
@Slf4j
public class BizOrderStatisticService {

    @Resource
    private BizExportOrderStatisticMapper bizExportOrderStatisticMapper;
    @Resource
    private BizDomesticOrderStatisticMapper bizDomesticOrderStatisticMapper;
    @Resource
    private ProductCategoryStatisticService productCategoryStatisticService;

    /**
     * 出口订单分析表时间轴
     *
     * @param reqVo 请求参数
     * @return 时间轴数据
     */
    public BaseResult<BizTimeAxisRespVo> getExportOrderStatisticTimeAxis(BizExportOrderStatisticReqVo reqVo) {
        setDate(reqVo);
        return BaseResult.ofSuccess(bizExportOrderStatisticMapper.getExportOrderStatisticTimeAxis(reqVo));
    }

    /**
     * 出口订单分析表时间轴
     *
     * @param reqVo 请求参数
     * @return 时间轴数据
     */
    public BaseResult<BizTimeAxisRespVo> getDomesticOrderStatisticTimeAxis(BizExportOrderStatisticReqVo reqVo) {
        setDate(reqVo);
        return BaseResult.ofSuccess(bizDomesticOrderStatisticMapper.getDomesticOrderStatisticTimeAxis(reqVo));
    }

    /**
     * 出口订单头部信息
     *
     * @param reqVo 请求参数
     * @return 总金额
     */
    public BaseResult<BizOrderStatisticTopRespVo> getExportOrderStatisticAnalysisTop(BizExportOrderStatisticReqVo reqVo) {
        setDate(reqVo);
        List<BizOrderDateStatisticRespVo> exportOrderList = bizExportOrderStatisticMapper.getExportOrderTopOrder(reqVo);

        // 获取顶部数据处理
        BizOrderStatisticTopRespVo respVo = dealOrderStatisticTopRespVo(exportOrderList, reqVo);

        // 数据占比处理
        handlerRate(respVo);
        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 内销订单头部信息
     *
     * @param reqVo 请求参数
     * @return 总金额
     */
    public BaseResult<BizOrderStatisticTopRespVo> getDomesticOrderStatisticAnalysisTop(BizExportOrderStatisticReqVo reqVo) {
        setDate(reqVo);
        List<BizOrderDateStatisticRespVo> exportOrderList = bizDomesticOrderStatisticMapper.getDomesticOrderTopOrder(reqVo);

        // 获取顶部数据处理
        BizOrderStatisticTopRespVo respVo = dealOrderStatisticTopRespVo(exportOrderList, reqVo);

        // 数据占比处理
        handlerRate(respVo);
        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 出口订单状态及金额分析
     *
     * @param reqVo 请求参数
     * @return 总金额
     */
    public BaseResult<List<BizOrderDateStatisticStatusMiddleRespVo>> getExportOrderStatisticAnalysisStatus(
            BizExportOrderStatisticReqVo reqVo) {
        setCurrentDate(reqVo);
        List<BizOrderDateStatisticStatusRespVo> orderList = bizExportOrderStatisticMapper.getExportOrderStatisticAnalysisStatus(reqVo);
        // 需要按照顺序排序
        return BaseResult.ofSuccess(dealOrderStatisticStatusRespVo(orderList));
    }

    /**
     * 内销订单状态及金额分析
     *
     * @param reqVo 请求参数
     * @return 总金额
     */
    public BaseResult<List<BizOrderDateStatisticStatusMiddleRespVo>> getDomesticOrderStatisticAnalysisStatus(
            BizExportOrderStatisticReqVo reqVo) {
        setCurrentDate(reqVo);
        List<BizOrderDateStatisticStatusRespVo> orderList = bizDomesticOrderStatisticMapper.getDomesticOrderStatisticAnalysisStatus(reqVo);
        // 需要按照顺序排序
        return BaseResult.ofSuccess(dealOrderStatisticStatusRespVo(orderList));
    }

    /**
     * 出口订单收款分析
     *
     * @param reqVo 请求参数
     * @return 收款分析数据
     */
    public BaseResult<List<BizOrderDateStatisticReceiveMiddleRespVo>> getExportOrderStatisticAnalysisReceive(BizExportOrderStatisticReqVo reqVo) {
        setCurrentDate(reqVo);
        List<BizOrderDateStatisticReceiveRespVo> orderList = bizExportOrderStatisticMapper.getExportOrderStatisticAnalysisReceive(reqVo);
        return BaseResult.ofSuccess(dealOrderStatisticReceiveRespVo(orderList));
    }

    /**
     * 出口订单收款分析
     *
     * @param reqVo 请求参数
     * @return 收款分析数据
     */
    public BaseResult<List<BizOrderDateStatisticReceiveMiddleRespVo>> getDomesticOrderStatisticAnalysisReceive(BizExportOrderStatisticReqVo reqVo) {
        setCurrentDate(reqVo);
        List<BizOrderDateStatisticReceiveRespVo> orderList = bizDomesticOrderStatisticMapper.getDomesticOrderStatisticAnalysisReceive(reqVo);
        return BaseResult.ofSuccess(dealOrderStatisticReceiveRespVo(orderList));
    }

    /**
     * 出口订单产品分析
     *
     * @param reqVo 请求参数
     * @return 产品分类分析
     */
    public BaseResult<List<BizOrderDateStatisticProductMiddleRespVo>> getExportOrderStatisticAnalysisProduct(BizExportOrderStatisticReqVo reqVo) {
        setCurrentDate(reqVo);
        List<BizOrderDateStatisticProductRespVo> orderList = bizExportOrderStatisticMapper.getExportOrderStatisticAnalysisProduct(reqVo);
        return BaseResult.ofSuccess(dealOrderStatisticProductRespVo(orderList));
    }

    /**
     * 内销订单产品分析
     *
     * @param reqVo 请求参数
     * @return 产品分类分析
     */
    public BaseResult<List<BizOrderDateStatisticProductMiddleRespVo>> getDomesticOrderStatisticAnalysisProduct(BizExportOrderStatisticReqVo reqVo) {
        setCurrentDate(reqVo);
        List<BizOrderDateStatisticProductRespVo> orderList = bizDomesticOrderStatisticMapper.getDomesticOrderStatisticAnalysisProduct(reqVo);
        return BaseResult.ofSuccess(dealOrderStatisticProductRespVo(orderList));
    }

    /**
     * 出口订单金额分析
     *
     * @param reqVo 请求参数
     * @return 订单金额分析
     */
    public BaseResult<List<BizOrderDateStatisticAmountBottomRespVo>> getExportOrderStatisticAnalysisAmount(BizExportOrderStatisticReqVo reqVo) {
        setBottomDate(reqVo);
        List<BizOrderDateStatisticAmountRespVo> orderList = bizExportOrderStatisticMapper.getExportOrderStatisticAnalysisAmount(reqVo);
        List<BizOrderDateStatisticAmountBottomRespVo> result = handlerBottomTimeAxisData(reqVo);
        if (CollUtil.isEmpty(result)) {
            return BaseResult.ofSuccess(result);
        }
        dealOrderStatisticAmountRespVo(result, orderList);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 内销订单金额分析
     *
     * @param reqVo 请求参数
     * @return 订单金额分析
     */
    public BaseResult<List<BizOrderDateStatisticAmountBottomRespVo>> getDomesticOrderStatisticAnalysisAmount(BizExportOrderStatisticReqVo reqVo) {
        setBottomDate(reqVo);
        List<BizOrderDateStatisticAmountRespVo> orderList = bizDomesticOrderStatisticMapper.getDomesticOrderStatisticAnalysisAmount(reqVo);
        List<BizOrderDateStatisticAmountBottomRespVo> result = handlerBottomTimeAxisData(reqVo);
        if (CollUtil.isEmpty(result)) {
            return BaseResult.ofSuccess(result);
        }
        dealOrderStatisticAmountRespVo(result, orderList);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 设置日期
     *
     * @param reqVo 请求参数
     */
    private void setDate(BizExportOrderStatisticReqVo reqVo) {
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        // 结束日期处理
        if (Objects.nonNull(reqVo.getStartDate())) {
            reqVo.setStartDateChain(DateUtil.offsetMonth(reqVo.getStartDate(), NumberConstants.MINUS_ONE));
            reqVo.setStartDateYear(DateUtil.offset(reqVo.getStartDate(), DateField.YEAR, NumberConstants.MINUS_ONE));
        }

        // 结束日期处理
        if (Objects.nonNull(reqVo.getEndDate())) {
            reqVo.setEndDate(DateUtil.endOfDay(reqVo.getEndDate()));
            reqVo.setEndDateChain(DateUtil.offsetMonth(reqVo.getEndDate(), NumberConstants.MINUS_ONE));
            reqVo.setEndDateYear(DateUtil.offset(reqVo.getEndDate(), DateField.YEAR, NumberConstants.MINUS_ONE));
        }
    }

    /**
     * 设置当前结束时间
     *
     * @param reqVo 请求参数
     */
    private void setCurrentDate(BizExportOrderStatisticReqVo reqVo) {
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        if (Objects.nonNull(reqVo.getEndDate())) {
            reqVo.setEndDate(DateUtil.endOfDay(reqVo.getEndDate()));
        }
    }


    /**
     * 设置底部日期
     *
     * @param reqVo 请求参数
     */

    private void setBottomDate(BizExportOrderStatisticReqVo reqVo) {
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        // 结束日期处理
        if (Objects.nonNull(reqVo.getStartDate())) {
            reqVo.setStartDate(DateUtil.beginOfMonth(reqVo.getStartDate()));
            reqVo.setStartDateChain(DateUtil.offsetMonth(reqVo.getStartDate(), NumberConstants.MINUS_ONE));
            reqVo.setStartDateYear(DateUtil.offset(reqVo.getStartDate(), DateField.YEAR, NumberConstants.MINUS_ONE));
        }

        // 结束日期处理
        if (Objects.nonNull(reqVo.getEndDate())) {
            reqVo.setEndDate(DateUtil.endOfMonth(reqVo.getEndDate()));
            reqVo.setEndDateChain(DateUtil.offsetMonth(reqVo.getEndDate(), NumberConstants.MINUS_ONE));
            reqVo.setEndDateYear(DateUtil.offset(reqVo.getEndDate(), DateField.YEAR, NumberConstants.MINUS_ONE));
        }
    }

    /**
     * 获取订单总金额
     *
     * @param exportOrderList 订单列表
     * @param reqVo           请求参数
     * @return 订单总金额
     */
    private BizOrderStatisticTopRespVo dealOrderStatisticTopRespVo(List<BizOrderDateStatisticRespVo> exportOrderList, BizExportOrderStatisticReqVo reqVo) {
        BizOrderStatisticTopRespVo respVo = new BizOrderStatisticTopRespVo();

        // 多币别处理
        CurrencyRateConvertUtil.batchConvertCurrency(exportOrderList, BizOrderDateStatisticRespVo::getCurrencyName,
                BizOrderDateStatisticRespVo::getOrderAmount, BizOrderDateStatisticRespVo::getSubmitDate,
                BizOrderDateStatisticRespVo::getCurrencyNameDate,
                BizOrderDateStatisticRespVo::setBaseCurrencyOrderAmount);

        // 代收款多币别处理
        CurrencyRateConvertUtil.batchConvertCurrency(exportOrderList, BizOrderDateStatisticRespVo::getCurrencyName,
                BizOrderDateStatisticRespVo::getReceiptAmount, BizOrderDateStatisticRespVo::getSubmitDate,
                BizOrderDateStatisticRespVo::getCurrencyNameDate,
                BizOrderDateStatisticRespVo::setBaseCurrencyReceiptAmount);

        for (BizOrderDateStatisticRespVo orderBase : exportOrderList) {
            // 全部客户调整 无环比 同比数据 只有当前数据
            if (ObjectUtil.hasNull(reqVo.getStartDate(), reqVo.getEndDate())) {
                // 订单总金额
                respVo.setTotalAmount(settingAmountFormat(respVo.getTotalAmount().add(orderBase.getBaseCurrencyOrderAmount())));
                // 订单数量
                respVo.setOrderCount(respVo.getOrderCount() + NumberConstants.ONE);
                // 代收款总额
                respVo.setPendingCollectionAmount(settingAmountFormat(getPendingCollectionAmount(respVo.getPendingCollectionAmount(), orderBase)));
                // 客户数
                respVo.addCustomerIds(orderBase.getCustomerId());
                continue;
            }
            // 当前日期
            if (!orderBase.getDocumentDate().before(reqVo.getStartDate()) && !orderBase.getDocumentDate().after(reqVo.getEndDate())) {
                // 订单总金额
                respVo.setTotalAmount(settingAmountFormat(respVo.getTotalAmount().add(orderBase.getBaseCurrencyOrderAmount())));
                // 订单数量
                respVo.setOrderCount(respVo.getOrderCount() + NumberConstants.ONE);
                // 代收款总额
                respVo.setPendingCollectionAmount(settingAmountFormat(getPendingCollectionAmount(respVo.getPendingCollectionAmount(), orderBase)));
                // 客户数
                respVo.addCustomerIds(orderBase.getCustomerId());
            }
            // 环比日期
            if (!orderBase.getDocumentDate().before(reqVo.getStartDateChain()) && !orderBase.getDocumentDate().after(reqVo.getEndDateChain())) {
                // 环比总金额
                respVo.setTotalAmountChain(BigDecimal.ZERO);
                respVo.setTotalAmountChain(settingAmountFormat(respVo.getTotalAmountChain().add(orderBase.getBaseCurrencyOrderAmount())));
                // 环比订单数量
                respVo.setOrderCountChain(respVo.getOrderCountChain() + NumberConstants.ONE);
                // 代收款总额
                respVo.setPendingCollectionChainAmount(settingAmountFormat(getPendingCollectionAmount(respVo.getPendingCollectionChainAmount(), orderBase)));
                // 环比客户数
                respVo.addCustomerChainIds(orderBase.getCustomerId());
            }
            // 同比日期
            if (!orderBase.getDocumentDate().before(reqVo.getStartDateYear()) && !orderBase.getDocumentDate().after(reqVo.getEndDateYear())) {
                // 同比总金额
                respVo.setTotalAmountYear(BigDecimal.ZERO);
                respVo.setTotalAmountYear(settingAmountFormat(respVo.getTotalAmountYear().add(orderBase.getBaseCurrencyOrderAmount())));
                // 同比订单数量
                respVo.setOrderCountYear(respVo.getOrderCountYear() + NumberConstants.ONE);
                // 代收款总额
                respVo.setPendingCollectionYearAmount(settingAmountFormat(getPendingCollectionAmount(respVo.getPendingCollectionYearAmount(), orderBase)));
                // 同比客户数
                respVo.addCustomerYearIds(orderBase.getCustomerId());
            }
        }
        return respVo;
    }

    /**
     * 获取待收款金额
     *
     * @param pendingCollectionAmount 代收款金额
     * @param order                   订单信息
     * @return 代收款金额
     */
    private BigDecimal getPendingCollectionAmount(BigDecimal pendingCollectionAmount, BizOrderDateStatisticRespVo order) {
        if (Objects.equals(order.getReceiptStatus(), BizReceiptStatusEnum.RECEIPTED.getValue())
                || Objects.equals(order.getReceiptStatus(), BizReceiptStatusEnum.NEED_NOT_RECEIPT.getValue())
                || Lists.newArrayList(BizOrderStatusEnum.CLOSED.getValue(), BizOrderStatusEnum.CLOSED.getValue()).contains(order.getDocumentStatus())) {
            return pendingCollectionAmount;
        }
        if (Objects.isNull(pendingCollectionAmount)) {
            pendingCollectionAmount = BigDecimal.ZERO;
        }
        BigDecimal receiptAmount = Objects.isNull(order.getBaseCurrencyReceiptAmount()) ? BigDecimal.ZERO : order.getBaseCurrencyReceiptAmount();
        // 币别转换
        return pendingCollectionAmount.add(order.getBaseCurrencyOrderAmount().subtract(receiptAmount));
    }

    /**
     * 处理占比
     *
     * @param respVo 返回数据
     */
    private void handlerRate(BizOrderStatisticTopRespVo respVo) {
        // 出口总额同比增长率
        if (Objects.nonNull(respVo.getTotalAmountYear())) {
            respVo.setTotalAmountYearRate(RateUtil.convertSubtractToRate(respVo.getTotalAmount(), respVo.getTotalAmountYear()));
        }
        // 订单数量同比增长率
        if (Objects.nonNull(respVo.getTotalAmountChain())) {
            respVo.setTotalAmountChainRate(RateUtil.convertSubtractToRate(respVo.getTotalAmount(), respVo.getTotalAmountChain()));
        }

        // 出口订单数 增长率
        respVo.setOrderCountYearRate(RateUtil.convertSubtractToRate(respVo.getOrderCount(), respVo.getOrderCountYear()));
        respVo.setOrderCountChainRate(RateUtil.convertSubtractToRate(respVo.getOrderCount(), respVo.getOrderCountChain()));

        // 代收款金额
        respVo.setPendingCollectionAmountYearRate(RateUtil.convertSubtractToRate(respVo.getPendingCollectionAmount(), respVo.getPendingCollectionYearAmount()));
        respVo.setPendingCollectionAmountChainRate(RateUtil.convertSubtractToRate(respVo.getPendingCollectionAmount(), respVo.getPendingCollectionChainAmount()));

        // 成交客户数
        respVo.setCustomerCount(CollUtil.isEmpty(respVo.getCustomerIds()) ? NumberConstants.ZERO : respVo.getCustomerIds().size());
        respVo.setCustomerCountYear(CollUtil.isEmpty(respVo.getCustomerYearIds()) ? NumberConstants.ZERO : respVo.getCustomerYearIds().size());
        respVo.setCustomerCountChain(CollUtil.isEmpty(respVo.getCustomerChainIds()) ? NumberConstants.ZERO : respVo.getCustomerChainIds().size());
        respVo.setCustomerCountYearRate(RateUtil.convertSubtractToRate(respVo.getCustomerCount(), respVo.getCustomerCountYear()));
        respVo.setCustomerCountChainRate(RateUtil.convertSubtractToRate(respVo.getCustomerCount(), respVo.getCustomerCountChain()));

        // 平均客单价处理
        if (respVo.getOrderCount() > 0) {
            respVo.setAverageCustomerPrice(AmountUtil.formatDivide(respVo.getTotalAmount(), BigDecimal.valueOf(respVo.getOrderCount())));
        }
        if (respVo.getOrderCountYear() > 0) {
            respVo.setAverageCustomerPriceYear(AmountUtil.formatDivide(respVo.getTotalAmountYear(), BigDecimal.valueOf(respVo.getOrderCountYear())));
        }
        if (respVo.getOrderCountChain() > 0) {
            respVo.setAverageCustomerPriceChain(AmountUtil.formatDivide(respVo.getTotalAmountChain(), BigDecimal.valueOf(respVo.getOrderCountChain())));
        }
        respVo.setAverageCustomerPriceYearRate(RateUtil.convertSubtractToRate(respVo.getAverageCustomerPrice(), respVo.getAverageCustomerPriceYear()));
        respVo.setAverageCustomerPriceChainRate(RateUtil.convertSubtractToRate(respVo.getAverageCustomerPrice(), respVo.getAverageCustomerPriceChain()));
    }

    /**
     * 处理订单统计状态
     *
     * @param orderList 订单统计集合
     */
    private List<BizOrderDateStatisticStatusMiddleRespVo> dealOrderStatisticStatusRespVo(List<BizOrderDateStatisticStatusRespVo> orderList) {
        List<BizOrderDateStatisticStatusMiddleRespVo> result = Lists.newArrayList();
        if (CollUtil.isEmpty(orderList)) {
            return result;
        }
        // 各状态订单数量
        Map<Integer, Long> statusMap = orderList.stream().collect(Collectors.groupingBy(BizOrderDateStatisticStatusRespVo::getDocumentStatus,
                Collectors.counting()));

        // 未完成无提交时间 设置提交时间为当前时间
        List<Integer> documentStatusList = Lists.newArrayList(BizOrderStatusEnum.UN_COMPLETED.getValue(), BizOrderStatusEnum.CANCELLED.getValue());
        orderList.stream().filter(item -> documentStatusList.contains(item.getDocumentStatus())
                && ObjectUtil.isNull(item.getSubmitDate())).forEach(item -> item.setSubmitDate(new Date()));
        // 设置本位币
        CurrencyRateConvertUtil.batchConvertCurrency(orderList, BizOrderDateStatisticStatusRespVo::getCurrencyName,
                BizOrderDateStatisticStatusRespVo::getOrderAmount, BizOrderDateStatisticStatusRespVo::getSubmitDate,
                BizOrderDateStatisticStatusRespVo::getCurrencyNameDate, BizOrderDateStatisticStatusRespVo::setBaseCurrencyOrderAmount);

        // 使用Stream API进行分组和求和
        Map<Integer, BigDecimal> amountMap = orderList.stream()
                .collect(Collectors.groupingBy(
                        BizOrderDateStatisticStatusRespVo::getDocumentStatus,
                        Collectors.reducing(
                                BigDecimal.ZERO,
                                BizOrderDateStatisticStatusRespVo::getBaseCurrencyOrderAmount,
                                BigDecimal::add
                        )
                ));

        // 返回订单状态排序
        BizOrderStatusEnum[] orderStatus = {BizOrderStatusEnum.COMPLETED, BizOrderStatusEnum.CLOSED,
                BizOrderStatusEnum.EXECUTE, BizOrderStatusEnum.UN_COMPLETED, BizOrderStatusEnum.CANCELLED};

        Set<Integer> allStatus = statusMap.keySet();
        // 订单总数量
        int orderTotal = orderList.size();
        // 排序状态处理
        for (BizOrderStatusEnum status : orderStatus) {
            if (!statusMap.containsKey(status.getValue())) {
                continue;
            }
            BizOrderDateStatisticStatusMiddleRespVo vo = new BizOrderDateStatisticStatusMiddleRespVo();
            vo.setDocumentStatus(status.getValue());
            vo.setOrderAmount(settingAmountFormat(amountMap.get(status.getValue())));
            Long orderQuantity = statusMap.get(status.getValue());
            vo.setOrderQuantity(orderQuantity.intValue());
            vo.setOrderQuantityRate(RateUtil.convertRate(new BigDecimal(orderQuantity), BigDecimal.valueOf(orderTotal)));
            allStatus.remove(status.getValue());
            result.add(vo);
        }

        // 剩余状态判断
        for (Integer status : allStatus) {
            BizOrderDateStatisticStatusMiddleRespVo vo = new BizOrderDateStatisticStatusMiddleRespVo();
            vo.setDocumentStatus(status);
            vo.setOrderAmount(settingAmountFormat(amountMap.getOrDefault(status, BigDecimal.ZERO)));
            Long orderQuantity = statusMap.getOrDefault(status, NumberConstants.LONG_ZERO);
            vo.setOrderQuantity(orderQuantity.intValue());
            vo.setOrderQuantityRate(RateUtil.convertRate(new BigDecimal(orderQuantity), BigDecimal.valueOf(orderTotal)));
            result.add(vo);
        }

        return result;
    }

    /**
     * 收款分析数据处理
     *
     * @param orderList 订单统计集合
     * @return 收款分析数据
     */
    private List<BizOrderDateStatisticReceiveMiddleRespVo> dealOrderStatisticReceiveRespVo(List<BizOrderDateStatisticReceiveRespVo> orderList) {
        List<BizOrderDateStatisticReceiveMiddleRespVo> result = Lists.newArrayList();
        if (CollUtil.isEmpty(orderList)) {
            return result;
        }
        // 本位币处理
        CurrencyRateConvertUtil.batchConvertCurrency(orderList, BizOrderDateStatisticReceiveRespVo::getCurrencyName,
                BizOrderDateStatisticReceiveRespVo::getOrderAmount, BizOrderDateStatisticReceiveRespVo::getSubmitDate,
                BizOrderDateStatisticReceiveRespVo::getCurrencyNameDate, BizOrderDateStatisticReceiveRespVo::setBaseCurrencyOrderAmount);


        // 使用Stream API进行分组和求和
        Map<Integer, List<BizOrderDateStatisticReceiveRespVo>> amountMap = orderList.stream()
                .collect(Collectors.groupingBy(BizOrderDateStatisticReceiveRespVo::getReceiptStatus));

        // 排序
        BizReceiptStatusEnum[] orderStatus = {BizReceiptStatusEnum.UN_RECEIPT, BizReceiptStatusEnum.PART_RECEIPT, BizReceiptStatusEnum.RECEIPTED,
                BizReceiptStatusEnum.NEED_NOT_RECEIPT};

        int size = orderList.size();
        for (BizReceiptStatusEnum status : orderStatus) {
            if (!amountMap.containsKey(status.getValue())) {
                continue;
            }
            BizOrderDateStatisticReceiveMiddleRespVo vo = new BizOrderDateStatisticReceiveMiddleRespVo();
            vo.setReceiptStatus(status.getValue());
            List<BizOrderDateStatisticReceiveRespVo> bizOrderDateStatisticReceiveRespVos = amountMap.get(status.getValue());
            vo.setOrderAmount(BigDecimal.ZERO);
            vo.setOrderQuantity(NumberConstants.ZERO);
            if (CollUtil.isNotEmpty(bizOrderDateStatisticReceiveRespVos)) {
                BigDecimal orderAmount = bizOrderDateStatisticReceiveRespVos.stream()
                        .map(BizOrderDateStatisticReceiveRespVo::getBaseCurrencyOrderAmount)
                        .filter(Objects::nonNull)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                vo.setOrderAmount(settingAmountFormat(orderAmount));
                vo.setOrderQuantity(bizOrderDateStatisticReceiveRespVos.size());
            }
            vo.setOrderQuantityRate(RateUtil.convertRate(new BigDecimal(vo.getOrderQuantity()), BigDecimal.valueOf(size)));
            result.add(vo);
        }
        return result;
    }


    /**
     * 产品分类占比及金额
     *
     * @param orderList 订单统计集合
     * @return 分类及占比
     */
    private List<BizOrderDateStatisticProductMiddleRespVo> dealOrderStatisticProductRespVo(List<BizOrderDateStatisticProductRespVo> orderList) {
        List<BizOrderDateStatisticProductMiddleRespVo> result = Lists.newArrayList();
        if (CollUtil.isEmpty(orderList)) {
            return result;
        }
        log.info("dealOrderStatisticProductRespVo:{}", JSON.toJSONString(orderList));

        CurrencyRateConvertUtil.batchConvertCurrency(orderList, BizOrderDateStatisticProductRespVo::getCurrencyName,
                BizOrderDateStatisticProductRespVo::getOrderAmount, BizOrderDateStatisticProductRespVo::getSubmitDate,
                BizOrderDateStatisticProductRespVo::getCurrencyNameDate, BizOrderDateStatisticProductRespVo::setBaseCurrencyOrderAmount);


        // 获取所有的产品以及分类信息
        List<Long> pdIdList = orderList.stream().map(BizOrderDateStatisticProductRespVo::getPdId).collect(Collectors.toSet()).stream().toList();
        Map<Long, Set<String>> productCategoryMap = productCategoryStatisticService.getProductCategory(pdIdList);

        // 产品分类对应的返回数据
        Map<String, BizOrderDateStatisticProductMiddleRespVo> categoryMap = new HashMap<>();
        for (BizOrderDateStatisticProductRespVo productRespVo : orderList) {
            Set<String> categoryNames = productCategoryMap.get(productRespVo.getPdId());
            if (CollUtil.isEmpty(categoryNames)) {
                continue;
            }

            for (String categoryName : categoryNames) {
                BizOrderDateStatisticProductMiddleRespVo middleRespVo = categoryMap.get(categoryName);
                if (middleRespVo == null) {
                    middleRespVo = new BizOrderDateStatisticProductMiddleRespVo();
                }
                middleRespVo.setCategoryName(categoryName);
                middleRespVo.setProductAmount(settingAmountFormat(middleRespVo.getProductAmount().add(productRespVo.getBaseCurrencyOrderAmount())));
                middleRespVo.setProductNum(middleRespVo.getProductNum().add(productRespVo.getQuantity()));
                categoryMap.put(categoryName, middleRespVo);
            }
        }

        result = categoryMap.values().stream().toList();
        BigDecimal totalNumber = result.stream().map(BizOrderDateStatisticProductMiddleRespVo::getProductNum)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        for (BizOrderDateStatisticProductMiddleRespVo value : result) {
            value.setProductRate(RateUtil.convertRate(value.getProductNum(), totalNumber));
        }
        return result;
    }

    /**
     * 底部时间轴数据处理
     *
     * @param reqVo 请求参数
     * @return 返回结果
     */
    private List<BizOrderDateStatisticAmountBottomRespVo> handlerBottomTimeAxisData(BizExportOrderStatisticReqVo reqVo) {
        List<BizOrderDateStatisticAmountBottomRespVo> result = Lists.newArrayList();
        if (reqVo.getStartDate().compareTo(reqVo.getEndDate()) > 0) {
            return result;
        }

        Date startDate = reqVo.getStartDate();
        while (startDate.compareTo(reqVo.getEndDate()) <= 0) {
            BizOrderDateStatisticAmountBottomRespVo vo = new BizOrderDateStatisticAmountBottomRespVo();
            vo.setDate(startDate);
            vo.setAmount(BigDecimal.ZERO);
            vo.setAmountYear(BigDecimal.ZERO);
            vo.setAmountChain(BigDecimal.ZERO);
            vo.setOrderCount(BigDecimal.ZERO);
            result.add(vo);
            startDate = DateUtil.offsetMonth(startDate, NumberConstants.ONE);
        }
        return result;
    }

    /**
     * 底部订单金额趋势分析表
     *
     * @param result    返回数据数据填充
     * @param orderList 订单数据
     * @return 返回结果
     */
    private void dealOrderStatisticAmountRespVo(List<BizOrderDateStatisticAmountBottomRespVo> result,
                                                List<BizOrderDateStatisticAmountRespVo> orderList) {
        if (CollUtil.isEmpty(orderList)) {
            return;
        }

        CurrencyRateConvertUtil.batchConvertCurrency(orderList, BizOrderDateStatisticAmountRespVo::getCurrencyName,
                BizOrderDateStatisticAmountRespVo::getOrderAmount, BizOrderDateStatisticAmountRespVo::getSubmitDate,
                BizOrderDateStatisticAmountRespVo::getCurrencyNameDate, BizOrderDateStatisticAmountRespVo::setBaseCurrencyOrderAmount);

        // 数据汇总及填充
        Map<Date, BizOrderDateStatisticAmountBottomRespVo> dateMap = Maps.newHashMap();
        // 数据库数据组装
        for (BizOrderDateStatisticAmountRespVo bizOrderDateStatisticAmountRespVo : orderList) {
            Date keyDate = DateUtil.beginOfMonth(bizOrderDateStatisticAmountRespVo.getDocumentDate());
            BizOrderDateStatisticAmountBottomRespVo vo = dateMap.get(keyDate);
            if (vo == null) {
                vo = new BizOrderDateStatisticAmountBottomRespVo();
                vo.setAmount(BigDecimal.ZERO);
                vo.setOrderCount(BigDecimal.ZERO);
            }
            vo.setAmount(settingAmountFormat(vo.getAmount().add(bizOrderDateStatisticAmountRespVo.getBaseCurrencyOrderAmount())));
            vo.setOrderCount(vo.getOrderCount().add(BigDecimal.ONE));
            dateMap.put(keyDate, vo);
        }

        // 返回数据填充
        for (BizOrderDateStatisticAmountBottomRespVo vo : result) {
            DateTime dateTime = DateUtil.beginOfMonth(vo.getDate());
            BizOrderDateStatisticAmountBottomRespVo dateStatisticAmountBottomRespVo = dateMap.get(dateTime);
            if (dateStatisticAmountBottomRespVo != null) {
                vo.setAmount(settingAmountFormat(dateStatisticAmountBottomRespVo.getAmount()));
                vo.setOrderCount(dateStatisticAmountBottomRespVo.getOrderCount());
            }
            // 环比数据设置
            BizOrderDateStatisticAmountBottomRespVo respChainVo = dateMap.get(DateUtil.offsetMonth(dateTime, NumberConstants.MINUS_ONE));
            if (Objects.nonNull(respChainVo)) {
                vo.setAmountChain(settingAmountFormat(respChainVo.getAmount()));
            }
            // 同比数据设置
            BizOrderDateStatisticAmountBottomRespVo respYearVo = dateMap.get(DateUtil.offset(dateTime, DateField.YEAR, NumberConstants.MINUS_ONE));
            if (Objects.nonNull(respYearVo)) {
                vo.setAmountYear(settingAmountFormat(respYearVo.getAmount()));
            }
        }

    }

}
