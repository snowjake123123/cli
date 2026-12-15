package com.huake.erp.business.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizEcommerceOrderBaseMapper;
import com.huake.erp.business.entity.BizCost;
import com.huake.erp.business.entity.BizEcommerceOrderBase;
import com.huake.erp.business.entity.BizEcommerceOrderProduct;
import com.huake.erp.business.enums.BizEcommerceOrderTypeEnum;
import com.huake.erp.business.util.CurrencyRateConvertUtil;
import com.huake.erp.business.vo.req.BizCostManageVo;
import com.huake.erp.business.vo.req.BizEcommerceOrderCostItemReqVo;
import com.huake.erp.business.vo.resp.BizEcommerceOrderCostItemRespVo;
import com.huake.erp.business.vo.resp.BizEcommerceOrderCostRespVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;

/**
 * 电商订单金额费用服务
 *
 * @author 杨海生
 * @since 2026-04-28
 */
@Service
public class BizEcommerceOrderAmountService extends ServiceImpl<BizEcommerceOrderBaseMapper, BizEcommerceOrderBase> {

    @Resource
    private BizCostService bizCostService;
    @Resource
    private BizEcommerceOrderProductService bizEcommerceOrderProductService;
    @Resource
    private BizEcommerceOrderLogService bizEcommerceOrderLogService;


    /**
     * 组装费用返回信息
     *
     * @param orderId      订单id
     * @param currencyName 币别
     * @return 费用返回信息
     */
    public BizEcommerceOrderCostRespVo buildCostResp(Long orderId, String currencyName) {
        BizEcommerceOrderCostRespVo respVo = new BizEcommerceOrderCostRespVo();
        List<BizCost> costList = bizCostService.getDetailCostListByBillId(orderId);
        if (CollUtil.isEmpty(costList)) {
            respVo.setTotalCostAmount(BigDecimal.ZERO);
            return respVo;
        }
        List<BizEcommerceOrderCostItemRespVo> respList = new ArrayList<>(costList.size());
        for (BizCost cost : costList) {
            BizEcommerceOrderCostItemRespVo itemRespVo = new BizEcommerceOrderCostItemRespVo();
            BeanUtil.copyProperties(cost, itemRespVo);
            if (CharSequenceUtil.isBlank(itemRespVo.getCurrencyName())) {
                itemRespVo.setCurrencyName(currencyName);
            }
            respList.add(itemRespVo);
        }
        respVo.setCostList(respList);
        respVo.setTotalCostAmount(costList.stream()
                .map(BizCost::getCostAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        return respVo;
    }


    /**
     * 构建费用维护入参
     *
     * @param orderId    订单id
     * @param orderType  订单类型
     * @param orderCosts 费用入参
     * @param dbCosts    修改前费用
     * @return 费用维护对象
     */
    private BizCostManageVo buildCostManageVo(Long orderId,
                                              Integer orderType,
                                              List<BizEcommerceOrderCostItemReqVo> orderCosts,
                                              List<BizCost> dbCosts) {
        if (!JHLongUtil.isNotNullOrZero(orderId) || Objects.isNull(orderType)) {
            return null;
        }
        List<BizEcommerceOrderCostItemReqVo> costReqVos = CollUtil.isNotEmpty(orderCosts)
                ? orderCosts
                : Collections.emptyList();
        List<BizCost> existsCosts = Objects.nonNull(dbCosts) ? dbCosts : Collections.emptyList();
        Map<Long, BizCost> dbCostMap = existsCosts.stream()
                .filter(cost -> JHLongUtil.isNotNullOrZero(cost.getId()))
                .collect(Collectors.toMap(BizCost::getId, Function.identity(), (v1, v2) -> v1));
        Set<Long> incomingIds = costReqVos.stream()
                .map(BizEcommerceOrderCostItemReqVo::getId)
                .filter(JHLongUtil::isNotNullOrZero)
                .collect(Collectors.toSet());

        BizCostManageVo costManageVo = new BizCostManageVo();
        costManageVo.setBillId(orderId);
        costManageVo.setBillType(getOrderBillType(orderType).getValue());
        costManageVo.setAddCosts(costReqVos.stream()
                .filter(Objects::nonNull)
                .filter(item -> !JHLongUtil.isNotNullOrZero(item.getId()))
                .map(item -> buildCostEntity(item, null))
                .toList());
        costManageVo.setEditCosts(costReqVos.stream()
                .filter(Objects::nonNull)
                .filter(item -> JHLongUtil.isNotNullOrZero(item.getId()))
                .map(item -> buildCostEntity(item, dbCostMap.get(item.getId())))
                .toList());
        costManageVo.setDeleteCostIds(existsCosts.stream()
                .map(BizCost::getId)
                .filter(JHLongUtil::isNotNullOrZero)
                .filter(id -> !incomingIds.contains(id))
                .toList());
        return costManageVo;
    }


    /**
     * 转换费用实体
     *
     * @param reqVo  费用入参
     * @param dbCost 原费用
     * @return 费用实体
     */
    private BizCost buildCostEntity(BizEcommerceOrderCostItemReqVo reqVo, BizCost dbCost) {
        BizCost cost = new BizCost();
        if (Objects.nonNull(dbCost)) {
            BeanUtil.copyProperties(dbCost, cost);
        }
        BeanUtil.copyProperties(reqVo, cost);
        return cost;
    }


    /**
     * 保存后同步费用与金额
     *
     * @param orderId             订单id
     * @param orderCosts          费用信息
     * @param recordCostChangeLog 是否记录费用行变更日志
     */
    public void refreshOrderCostAndAmount(Long orderId,
                                           List<BizEcommerceOrderCostItemReqVo> orderCosts,
                                           boolean recordCostChangeLog) {
        if (!JHLongUtil.isNotNullOrZero(orderId)) {
            return;
        }
        BizEcommerceOrderBase orderBase = getCostRefreshOrderBase(orderId);
        if (Objects.isNull(orderBase)) {
            return;
        }
        handleOrderCosts(orderId, orderBase.getOrderType(), orderCosts, orderBase, recordCostChangeLog);
        refreshOrderAmounts(orderId, orderBase.getCurrencyName(), orderBase.getSubmitDateRate());
    }


    /**
     * 处理费用信息
     *
     * @param orderId             订单id
     * @param orderType           订单类型
     * @param orderCosts          费用信息
     * @param recordCostChangeLog 是否记录费用行变更日志
     * @param orderBase 原订单币别及汇率快照
     */
    private void handleOrderCosts(Long orderId, Integer orderType, List<BizEcommerceOrderCostItemReqVo> orderCosts,
                                  BizEcommerceOrderBase orderBase, boolean recordCostChangeLog) {
        List<BizCost> dbCosts = bizCostService.getCostListByBillId(orderId);
        BizCostManageVo costManageVo = buildCostManageVo(orderId, orderType, orderCosts, dbCosts);
        if (Objects.nonNull(costManageVo)) {
            bizCostService.costManage(costManageVo);
            if (recordCostChangeLog) {
                bizEcommerceOrderLogService.recordOrderCostChangeLogs(orderId, dbCosts, costManageVo);
            }
        }
        refreshCostBaseCurrency(orderId, orderBase.getCurrencyName(), orderBase.getSubmitDateRate(),
                ObjectUtil.defaultIfNull(orderBase.getSubmitDate(), orderBase.getCreateTime()));
    }


    /**
     * 回写费用本位币金额
     *
     * @param orderId        订单id
     * @param currencyName   币别
     * @param submitDateRate 提交汇率
     * @param rateDate 原单估值日期，用于不同币别费用取率
     */
    private void refreshCostBaseCurrency(Long orderId, String currencyName, BigDecimal submitDateRate, Date rateDate) {
        if (CharSequenceUtil.isBlank(currencyName)) {
            return;
        }
        List<BizCost> costList = bizCostService.getCurrencyRefreshCostListByBillId(orderId);
        if (CollUtil.isEmpty(costList)) {
            return;
        }
        Set<String> costCurrencies = costList.stream().map(cost -> CharSequenceUtil.isNotBlank(cost.getCurrencyName())
                ? cost.getCurrencyName() : currencyName).collect(Collectors.toSet());
        Map<String, BigDecimal> rates = CurrencyRateConvertUtil.getFixedCurrencyRates(
                costCurrencies, currencyName, submitDateRate, rateDate);
        for (BizCost bizCost : costList) {
            String costCurrencyName = CharSequenceUtil.isNotBlank(bizCost.getCurrencyName()) ? bizCost.getCurrencyName() : currencyName;
            bizCost.setBaseCurrencyCostAmount(convertBaseCurrencyAmount(costCurrencyName, bizCost.getCostAmount(),
                    CurrencyRateConvertUtil.getFixedCurrencyRate(rates, costCurrencyName)));
        }
        bizCostService.updateBaseCurrencyCostAmountBatch(costList);
    }


    /**
     * 汇总订单金额
     *
     * @param orderId        订单id
     * @param currencyName   币别
     * @param submitDateRate 提交汇率
     */
    private void refreshOrderAmounts(Long orderId, String currencyName, BigDecimal submitDateRate) {
        List<BizEcommerceOrderProduct> productList = bizEcommerceOrderProductService.listFlowFieldsByOrderId(orderId);
        BigDecimal totalProductAmount = CollUtil.isEmpty(productList)
                ? BigDecimal.ZERO
                : productList.stream()
                .map(product -> defaultBigDecimal(product.getOrderAmount()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        List<BizCost> costList = bizCostService.getAmountSummaryCostListByBillId(orderId);
        BigDecimal totalExpensesAmount = CollUtil.isEmpty(costList)
                ? BigDecimal.ZERO
                : costList.stream()
                .map(BizCost::getCostAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal baseCurrencyTotalExpensesAmount = CollUtil.isEmpty(costList)
                ? BigDecimal.ZERO
                : costList.stream()
                .map(BizCost::getBaseCurrencyCostAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalOrderAmount = totalProductAmount.add(totalExpensesAmount);
        BigDecimal baseCurrencyTotalProductAmount = convertBaseCurrencyAmount(currencyName, totalProductAmount, submitDateRate);
        BigDecimal baseCurrencyTotalOrderAmount = defaultBigDecimal(baseCurrencyTotalProductAmount).add(baseCurrencyTotalExpensesAmount);
        update(new LambdaUpdateWrapper<BizEcommerceOrderBase>()
                .set(BizEcommerceOrderBase::getTotalProductAmount, settingAmountFormat(totalProductAmount))
                .set(BizEcommerceOrderBase::getTotalExpensesAmount, settingAmountFormat(totalExpensesAmount))
                .set(BizEcommerceOrderBase::getTotalOrderAmount, settingAmountFormat(totalOrderAmount))
                .set(BizEcommerceOrderBase::getBaseCurrencyTotalProductAmount, baseCurrencyTotalProductAmount)
                .set(BizEcommerceOrderBase::getBaseCurrencyTotalExpensesAmount, settingAmountFormat(baseCurrencyTotalExpensesAmount))
                .set(BizEcommerceOrderBase::getBaseCurrencyTotalOrderAmount, settingAmountFormat(baseCurrencyTotalOrderAmount))
                .eq(BizEcommerceOrderBase::getOrderId, orderId));
    }


    /**
     * 本位币换算
     *
     * @param currencyName   币别
     * @param amount         金额
     * @param submitDateRate 提交汇率
     * @return 本位币金额
     */
    public BigDecimal convertBaseCurrencyAmount(String currencyName, BigDecimal amount, BigDecimal submitDateRate) {
        if (CharSequenceUtil.isBlank(currencyName)) {
            return BigDecimal.ZERO;
        }
        return settingAmountFormat(CurrencyRateConvertUtil.newRuleConvertByFixedRate(currencyName, defaultBigDecimal(amount), submitDateRate));
    }


    /**
     * 刷新本位币金额汇总
     *
     * @param orderId        订单id
     * @param currencyName   币别
     * @param submitDateRate 提交汇率
     * @param rateDate 与提交汇率对应的原换算日期
     */
    public void refreshBaseCurrencyAmounts(Long orderId, String currencyName, BigDecimal submitDateRate, Date rateDate) {
        refreshCostBaseCurrency(orderId, currencyName, submitDateRate, rateDate);
        refreshOrderAmounts(orderId, currencyName, submitDateRate);
    }


    /**
     * 查询费用重算所需主表字段
     *
     * @param orderId 订单id
     * @return 订单主表
     */
    private BizEcommerceOrderBase getCostRefreshOrderBase(Long orderId) {
        return baseMapper.selectOne(new LambdaQueryWrapper<BizEcommerceOrderBase>()
                .select(BizEcommerceOrderBase::getOrderId,
                        BizEcommerceOrderBase::getOrderType,
                        BizEcommerceOrderBase::getCurrencyName,
                        BizEcommerceOrderBase::getSubmitDateRate,
                        BizEcommerceOrderBase::getSubmitDate,
                        BizEcommerceOrderBase::getCreateTime)
                .eq(BizEcommerceOrderBase::getOrderId, orderId));
    }


    private BizSourceBillTypeEnum getOrderBillType(Integer orderType) {
        return getOrderTypeEnum(orderType).getBillTypeEnum();
    }


    /**
     * 获取电商订单类型枚举
     *
     * @param orderType 订单类型
     * @return 电商订单类型枚举
     */
    private BizEcommerceOrderTypeEnum getOrderTypeEnum(Integer orderType) {
        BizEcommerceOrderTypeEnum orderTypeEnum = BizEcommerceOrderTypeEnum.getByValue(orderType);
        if (Objects.isNull(orderTypeEnum)) {
            throw new ServiceException(BusinessCenterErrorCode.E39571);
        }
        return orderTypeEnum;
    }

    private BigDecimal defaultBigDecimal(BigDecimal value) {
        return Objects.nonNull(value) ? value : BigDecimal.ZERO;
    }
}
