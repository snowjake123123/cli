package com.huake.erp.wms.migration.model;

import lombok.Getter;
import lombok.Setter;

/**
 * 全库补修中一个明确的租户组织范围。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@Getter
@Setter
public class InventoryRepairScope {
    /**
     * 数据所属租户。
     */
    private Long tenantId;
    /**
     * 数据所属组织。
     */
    private Long orgId;
    /**
     * 创建新根时固定的算法纠正流程版本；旧根缺省为0，保持原11阶段。
     */
    private Integer costValuationVersion;
    /**
     * 新库存根固定九阶段的流程版本；旧范围保持缺省不变。
     */
    private Integer inventoryOnlyVersion;
    /**
     * 独立成本根的流程版本，1表示6/2、6/1、7/1。
     */
    private Integer costOnlyVersion;
    /**
     * 成本根唯一绑定的已完成库存根，不参与重新发现库存范围。
     */
    private Long sourceRootId;
    /**
     * 原库存根未改变的请求摘要。
     */
    private String sourceScopeDigest;
    /**
     * 旧库存根显式移交证书摘要；新九阶段库存根使用原范围摘要。
     */
    private String sourceHandoffDigest;

}
