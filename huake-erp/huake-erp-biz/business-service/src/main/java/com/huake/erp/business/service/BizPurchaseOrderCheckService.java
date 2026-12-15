package com.huake.erp.business.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizPurchaseOrderBaseMapper;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderFinance;
import com.huake.erp.business.entity.BizPurchaseOrderPayment;
import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import com.huake.erp.business.entity.BizPurchaseOrderTrade;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.annotation.CancelOrderOperateCheck;
import com.huake.erp.common.tools.annotation.OperationPermissionCheck;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 采购订单信息业务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-14
 */
@Slf4j
@Service
public class BizPurchaseOrderCheckService extends ServiceImpl<BizPurchaseOrderBaseMapper, BizPurchaseOrderBase> {

    @Resource
    private BizPurchaseOrderProductService purchaseOrderProductService;
    @Resource
    private BizPurchaseOrderTradeService tradeService;
    @Resource
    private BizPurchaseOrderFinanceService financeService;
    @Resource
    private BizPurchaseOrderPaymentService paymentPlanService;

    /**
     * 校验合并信息的合法性
     *
     * @param ids 采购订单id集合
     * @return 是否成功
     */
    @CancelOrderOperateCheck(objClass = BizPurchaseOrderBase.class, ids = "#ids", statusColumn = "order_status")
    @OperationPermissionCheck(objClass = BizPurchaseOrderBase.class, ids = "#ids")
    public BaseResult<Object> verifyMerge(List<Long> ids) {
        if (ids.size() < NumberConstants.TWO) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_MERGE_SELECT_MORE_THAN_TWO);
        }
        // 获取需要合并的所有订单对象集合
        List<BizPurchaseOrderBase> purchaseOrderBases =
                baseMapper.selectList(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                        .eq(BizPurchaseOrderBase::getOrderStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                        .eq(BizPurchaseOrderBase::getFlowState, PcsFlowStateEnum.NONE_COMMIT.getCode())
                        .in(BizPurchaseOrderBase::getOrderId, ids));
        // 校验单据状态
        if (ids.size() != purchaseOrderBases.size()) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_MERGE_ORDER_STATUS_DISCORD);
        }

        if (purchaseOrderBases.stream().anyMatch(i -> Objects.isNull(i.getPurchaseType()))) {
            return BaseResult.ofFail(BusinessCenterErrorCode.E39590);
        }

        // 所选采购订单中是否都含有产品信息
        List<BizPurchaseOrderProduct> products = purchaseOrderProductService.findProductByOrderIds(ids);
        Set<Long> productsOfPurchase = products.stream().map(BizPurchaseOrderProduct::getPurchaseId)
                .collect(Collectors.toSet());
        if (ids.size() != productsOfPurchase.size()) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_MERGE_SELECT_ORDER_PRODUCT_INFO_EXIST);
        }
        // 校验子单产品数量、单价、金额和计量单位，如果为空不允许合并；提示中附带单号和产品，便于定位缺失数据的单据和行
        Map<Long, String> orderCodeMap = purchaseOrderBases.stream()
                .collect(Collectors.toMap(BizPurchaseOrderBase::getOrderId, BizPurchaseOrderBase::getOrderCode, (k1, k2) -> k1));
        for (BizPurchaseOrderProduct product : products) {
            String orderCode = orderCodeMap.getOrDefault(product.getPurchaseId(), StringUtils.EMPTY);
            String productName = buildMergeCheckProductName(product);
            if (Objects.isNull(product.getPurchaseNum())) {
                return BaseResult.ofFailWithArgs(
                        BusinessCenterErrorCode.THE_QUANTITY_OF_PRODUCTS_IN_THE_SUB_ORDER_IS_EMPTY, orderCode, productName);
            }
            if (Objects.isNull(product.getUnitPrice())) {
                return BaseResult.ofFailWithArgs(
                        BusinessCenterErrorCode.THE_PRODUCT_UNIT_PRICE_OF_MEASUREMENT_IN_THE_SUB_ORDER_IS_EMPTY, orderCode, productName);
            }
            if (Objects.isNull(product.getOrderPrice())) {
                return BaseResult.ofFailWithArgs(
                        BusinessCenterErrorCode.THE_PRODUCT_ORDER_PRICE_OF_MEASUREMENT_IN_THE_SUB_ORDER_IS_EMPTY, orderCode, productName);
            }
            if (Objects.isNull(product.getMeterUnitName())) {
                return BaseResult.ofFailWithArgs(
                        BusinessCenterErrorCode.THE_PRODUCT_UNIT_OF_MEASUREMENT_IN_THE_SUB_ORDER_IS_EMPTY, orderCode, productName);
            }
        }
        // 校验相同产品不同计量单位不允许合并
        Map<Long, Set<String>> unitRepeatMap = products.stream()
                .filter(p -> Objects.nonNull(p.getMeterUnitName()) && Objects.nonNull(p.getMeterUnitEnName()))
                .collect(Collectors.groupingBy(BizPurchaseOrderProduct::getSkuPdId,
                        Collectors.mapping(p -> p.getMeterUnitEnName() + p.getMeterUnitName(), Collectors.toSet())));
        boolean hasUnitRepeat = unitRepeatMap.entrySet().stream().anyMatch(entry -> entry.getValue().size() > 1);
        if (hasUnitRepeat) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_PRODUCT_METER_UNIT_REPEAT);
        }
        verifyMergeInfo(ids, purchaseOrderBases);
        return BaseResult.ofSuccess();
    }

    /**
     * 构建合并校验提示使用的产品名称，按语言环境取中文名或英文名，名称为空时回退另一个名称，并拼接产品编号便于定位
     *
     * @param product 采购订单产品信息
     * @return 产品名称
     */
    private String buildMergeCheckProductName(BizPurchaseOrderProduct product) {
        // 中文环境取中文名，其它环境取英文名
        boolean isZh = Locale.CHINESE.getLanguage().equals(UserLocaleContextHolder.getLocale().getLanguage());
        String productName = isZh ? product.getPdCnName() : product.getPdEnName();
        if (StringUtils.isBlank(productName)) {
            productName = isZh ? product.getPdEnName() : product.getPdCnName();
        }
        if (StringUtils.isNotBlank(product.getPdCode())) {
            productName = StringUtils.isBlank(productName) ? product.getPdCode() : product.getPdCode() + "-" + productName;
        }
        return StringUtils.defaultString(productName);
    }

    /**
     * 校验合并订单信息
     *
     * @param ids                订单id集合
     * @param purchaseOrderBases 订单信息集合
     */
    private void verifyMergeInfo(List<Long> ids, List<BizPurchaseOrderBase> purchaseOrderBases) {
        // 校验是否是母单或已合并过的子单
        long masterAndSubCount = purchaseOrderBases.stream().filter(i -> i.getSubBill().equals(Boolean.TRUE)
                || BizSourceBillTypeEnum.MERGE.getValue().equals(i.getSaleOrderType())).count();
        if (!NumberConstants.LONG_ZERO.equals(masterAndSubCount)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_MERGE_SELECT_ORDER_CONTAINS_SUB_AND_MASTER_ORDER);
        }
        // 校验供货商
        long supplier = purchaseOrderBases.stream().map(BizPurchaseOrderBase::getSupplierId).distinct().count();
        if (!NumberConstants.LONG_ONE.equals(supplier)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_MERGE_SUPPLIER_DISCORD);
        }
        // 校验币别
        Set<Long> currencyIds = new HashSet<>();
        purchaseOrderBases.forEach(i -> {
            if (Objects.isNull(i.getCurrencyId())) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_MERGE_CURRENCY_DISCORD);
            }
            currencyIds.add(i.getCurrencyId());
        });

        if (currencyIds.size() != NumberConstants.ONE) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_MERGE_CURRENCY_DISCORD);
        }

        // 获取交易信息
        List<BizPurchaseOrderTrade> orderTrades = tradeService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<BizPurchaseOrderTrade>()
                        .in(BizPurchaseOrderTrade::getPurchaseId, ids));
        if (ids.size() != orderTrades.size()) {
            throw new ServiceException(BusinessCenterErrorCode.E39589);
        }
        if (orderTrades.stream().anyMatch(i -> Objects.isNull(i.getClauseId()))) {
            throw new ServiceException(BusinessCenterErrorCode.E39585);
        }
        if (orderTrades.stream().anyMatch(i -> Objects.isNull(i.getDeliveryDate()))) {
            throw new ServiceException(BusinessCenterErrorCode.E39586);
        }

        // 付款计划
        List<BizPurchaseOrderPayment> paymentPlans = paymentPlanService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<BizPurchaseOrderPayment>()
                        .in(BizPurchaseOrderPayment::getPurchaseId, ids));
        Map<Long, List<BizPurchaseOrderPayment>> purchaseMap = paymentPlans.stream().collect(Collectors.groupingBy(BizPurchaseOrderPayment::getPurchaseId));
        if (paymentPlans.stream().anyMatch(payment -> Objects.isNull(payment.getPercentage()))) {
            throw new ServiceException(BusinessCenterErrorCode.E39587);
        }
        if (paymentPlans.stream().anyMatch(payment -> Objects.isNull(payment.getAmount()))) {
            throw new ServiceException(BusinessCenterErrorCode.E39588);
        }
        for (Map.Entry<Long, List<BizPurchaseOrderPayment>> entry : purchaseMap.entrySet()) {
            BigDecimal amount = entry.getValue().stream().map(BizPurchaseOrderPayment::getPercentage).reduce(BigDecimal.ZERO, BigDecimal::add);
            if (amount.compareTo(NumberConstants.DECIMAL_ONE_HUNDRED) != 0) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_PAYMENT_RATIO_NOT_100_ERROR);
            }
        }

        // 获取相关财务信息
        List<BizPurchaseOrderFinance> finances = financeService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<BizPurchaseOrderFinance>()
                        .in(BizPurchaseOrderFinance::getPurchaseId, ids));
        if (finances.stream().anyMatch(i -> Objects.isNull(i.getTax()))) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_MERGE_SELECT_ORDER_TAX_EMPTY);
        }
        // 校验是否含税
        long tax = finances.stream().map(BizPurchaseOrderFinance::getTax).distinct().count();
        if (!NumberConstants.LONG_ONE.equals(tax)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_MERGE_TAX_DISCORD);
        }
    }
}
