package com.huake.erp.business.util.serializer;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.NumberUtil;
import com.huake.erp.business.enums.BizOrderProductEnum;
import com.huake.erp.business.enums.SalesOrderProductTypeEnum;
import com.huake.erp.model.base.enums.BizOrderSaleTypeEnum;
import com.huake.erp.model.system.entity.SysParamSetting;
import org.apache.commons.math3.util.Pair;
import org.apache.fory.util.StringUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * 销售订单的公用方法
 *
 * @author heyangyang
 * @since 2026-02-04
 */

public class BizSaleOrderCommonUtil {

    /**
     * 获取销售类型
     * 1、如果没有过购买销售订单的记录则是新签订单
     * 2、必须存在币别信息之后才确定销售类型
     * 2.1、本位币订单金额 < 系统设置的金额 则是新签订单
     * 2.2、已存在产品金额 > 新签订单产品金额 则是复购订单
     * 2.3、已存在产品金额 <= 新签订单产品金额 则是新签订单
     *
     * @param baseCurrencyOrderAmount 订单本位币金额
     * @param currencyName            币种名称
     * @param salePdIds               已查询出的产品id集合
     * @param saleTypeOrderAmount     系统设置的销售订单金额数据
     * @param oldProductAmount        已存在销售订单产品的产品金额
     * @param newProductAmount        不存在销售订单产品的产品金额
     * @return
     */
    public static Integer getCommonSaleTyp(BigDecimal baseCurrencyOrderAmount, String currencyName, List<Long> salePdIds,
                                           SysParamSetting saleTypeOrderAmount, BigDecimal oldProductAmount, BigDecimal newProductAmount) {
        Integer saleType = null;
        if (CollUtil.isEmpty(salePdIds)) {
            return BizOrderSaleTypeEnum.NEWLY_SIGNED_ORDERS.getValue();
        }

        // 如果没有币别的情况下，只校验客户是否存在订单，没有则为新签，有了则不确定销售类型
        if (StringUtils.isBlank(currencyName)) {
            return saleType;
        }

        if (Objects.nonNull(baseCurrencyOrderAmount) && Objects.nonNull(saleTypeOrderAmount)
                && NumberUtil.isNumber(saleTypeOrderAmount.getParamValue())
                && baseCurrencyOrderAmount.compareTo(new BigDecimal(saleTypeOrderAmount.getParamValue())) < 0) {
            saleType = BizOrderSaleTypeEnum.NEWLY_SIGNED_ORDERS.getValue();
        } else if (oldProductAmount.compareTo(BigDecimal.ZERO) > 0 && oldProductAmount.compareTo(newProductAmount) > 0) {
            saleType = BizOrderSaleTypeEnum.REPURCHASE_ORDER.getValue();
        } else if (newProductAmount.compareTo(BigDecimal.ZERO) > 0 && newProductAmount.compareTo(oldProductAmount) >= 0) {
            saleType = BizOrderSaleTypeEnum.NEWLY_SIGNED_ORDERS.getValue();
        }
        return saleType;
    }

    /**
     * 获取复购、新增产品的订单金额
     *
     * @param salePdIds            已存在的产品id集合
     * @param products             传入的产品id
     * @param continuationTypeFunc 设置产品新续类型
     * @param <T>                  泛型
     * @return 存在销售订单产品的产品金额和不存在销售订单产品的产品金额
     */
    public static <T> Pair<BigDecimal, BigDecimal> getOldAndNewProductAmount(List<Long> salePdIds, List<T> products,
                                                                             Function<T, Long> pdIdFunc, Function<T, Integer> productTypeFunc,
                                                                             Function<T, BigDecimal> orderAmountFunc,
                                                                             BiConsumer<T, Integer> continuationTypeFunc) {
        BigDecimal newProductAmount = BigDecimal.ZERO;
        BigDecimal oldProductAmount = BigDecimal.ZERO;
        if (CollUtil.isEmpty(products)) {
            return Pair.create(oldProductAmount, newProductAmount);
        }
        for (T t : products) {
            Long pdId = pdIdFunc.apply(t);
            Integer productType = productTypeFunc.apply(t);
            BigDecimal orderAmount = orderAmountFunc.apply(t);
            boolean isStandard = SalesOrderProductTypeEnum.STANDARD.getCode().equals(productType);
            boolean hasOrderAmount = orderAmount != null;

            if (salePdIds.contains(pdId)) {
                if (continuationTypeFunc != null) {
                    continuationTypeFunc.accept(t, BizOrderProductEnum.OLD_CUSTOM_OLD_PRODUCT.getValue());
                }
                if (isStandard && hasOrderAmount) {
                    oldProductAmount = oldProductAmount.add(orderAmount);
                }
                continue;
            }
            if (continuationTypeFunc != null) {
                continuationTypeFunc.accept(t, BizOrderProductEnum.OLD_CUSTOM_NEW_PRODUCT.getValue());
            }
            if (isStandard && hasOrderAmount) {
                newProductAmount = newProductAmount.add(orderAmount);
            }
        }
        return Pair.create(oldProductAmount, newProductAmount);
    }
}
