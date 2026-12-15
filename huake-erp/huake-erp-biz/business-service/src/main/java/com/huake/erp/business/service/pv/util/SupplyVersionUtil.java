package com.huake.erp.business.service.pv.util;

import cn.hutool.core.collection.CollUtil;
import com.google.common.collect.Maps;
import com.huake.erp.business.entity.supply.BizSupplyPlanProduct;
import com.huake.erp.business.entity.supply.BizSupplyPlanProductSku;
import com.huake.erp.business.enums.BizPdStockUpEnum;
import com.huake.erp.model.base.enums.PvEnum;
import com.huake.erp.security.model.SecurityUserInfo;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * 版本工具类
 *
 * @author heyangyang
 * @since 2026-04-23
 */


public class SupplyVersionUtil {

    /**
     * 供货计划单获取库存数据
     *
     * @param supplyPlanProducts 供货计划单的产品信息
     * @return 库存数据
     */
    public static Map<Long, BigDecimal> getInventory(List<BizSupplyPlanProduct> supplyPlanProducts) {
        Map<Long, BigDecimal> result = Maps.newHashMap();
        if (CollUtil.isEmpty(supplyPlanProducts)) {
            return result;
        }

        for (BizSupplyPlanProduct supplyPlanProduct : supplyPlanProducts) {
            BigDecimal receiptQuantity = supplyPlanProduct.getSkuList().stream().filter(sku -> BizPdStockUpEnum.REPERTORY.getStockUp().equals(sku.getStockUp()))
                    .map(BizSupplyPlanProductSku::getReceiptQuantity)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            if (receiptQuantity.compareTo(BigDecimal.ZERO) > 0) {
                result.put(supplyPlanProduct.getPdId(), receiptQuantity);
            }
        }
        return result;
    }

    /**
     * 判断是否包含库存
     *
     * @param supplyPlanProducts 供货计划单的产品信息
     * @return 是否有库存
     */
    public static boolean containInventory(List<BizSupplyPlanProduct> supplyPlanProducts) {
        return supplyPlanProducts.stream().flatMap(p -> p.getSkuList().stream()).anyMatch(p -> BizPdStockUpEnum.REPERTORY.getStockUp().equals(p.getStockUp()));
    }

    /**
     * 判断是否全部是库存备货
     *
     * @param supplyPlanProducts 供货计划单的产品信息
     * @return 是否有库存
     */
    public static boolean allInventory(List<BizSupplyPlanProduct> supplyPlanProducts) {
        return Stream.ofNullable(supplyPlanProducts)
                .flatMap(List::stream)
                .map(BizSupplyPlanProduct::getSkuList)
                .flatMap(Collection::stream)
                .allMatch(sku -> BizPdStockUpEnum.REPERTORY.getStockUp().equals(sku.getStockUp()));
    }

    /**
     * 判断当前登录用户所属租户是否为 SAAS 基础版。
     *
     * <p>基础版组织不启用 WMS 库存（无库存余额与占用承诺事实），供货计划提交、
     * 审核与销售变更链路上的可占量预检和占用族登记需整体跳过：备货方式为库存时
     * 提交不做库存拦截，也避免对无库存事实的组织发起注定失败的 WMS 占用。</p>
     *
     * @param user 当前登录用户
     * @return 是否 SAAS 基础版
     */
    public static boolean isSaasBaseVersion(SecurityUserInfo user) {
        return user != null && PvEnum.SAAS_BASE.getValue().equals(user.getPvId());
    }
}
