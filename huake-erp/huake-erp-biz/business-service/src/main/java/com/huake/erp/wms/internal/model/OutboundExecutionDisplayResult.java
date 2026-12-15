package com.huake.erp.wms.internal.model;

import lombok.Getter;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 出库执行事实的详情与打印展示结果。
 *
 * @author kimi0614
 * @since 2026-08-18
 */
@Getter
public class OutboundExecutionDisplayResult {

    private final Map<String, List<String>> warehouseNamesByProductSku;
    private final List<String> errors;

    /**
     * 创建出库执行展示结果。
     *
     * @param warehouseNamesByProductSku 按出库产品行和 SKU 聚合的仓库名称
     * @param errors                     查询或数据完整性错误
     */
    public OutboundExecutionDisplayResult(Map<String, List<String>> warehouseNamesByProductSku,
                                          List<String> errors) {
        this.warehouseNamesByProductSku = warehouseNamesByProductSku == null
                ? Collections.emptyMap() : Map.copyOf(warehouseNamesByProductSku);
        this.errors = errors == null ? Collections.emptyList() : List.copyOf(errors);
    }

    /**
     * 创建不包含执行事实的正常空结果。
     *
     * @return 正常空结果
     */
    public static OutboundExecutionDisplayResult empty() {
        return new OutboundExecutionDisplayResult(Collections.emptyMap(), Collections.emptyList());
    }

    /**
     * 生成出库产品 SKU 稳定键。
     *
     * @param outboundProductId 出库产品行 ID
     * @param skuPdId           SKU 产品 ID
     * @return 产品 SKU 稳定键
     */
    public static String productSkuKey(Long outboundProductId, Long skuPdId) {
        return outboundProductId + ":" + skuPdId;
    }

    /**
     * 判断执行事实是否满足打印要求。
     *
     * @return true 表示可以用于打印
     */
    public boolean isComplete() {
        return errors.isEmpty();
    }

    /**
     * 查询指定出库产品 SKU 的仓库名称。
     *
     * @param outboundProductId 出库产品行 ID
     * @param skuPdId           SKU 产品 ID
     * @return 去重且稳定排序后的仓库名称
     */
    public List<String> warehouseNames(Long outboundProductId, Long skuPdId) {
        return warehouseNamesByProductSku.getOrDefault(productSkuKey(outboundProductId, skuPdId), List.of());
    }
}
