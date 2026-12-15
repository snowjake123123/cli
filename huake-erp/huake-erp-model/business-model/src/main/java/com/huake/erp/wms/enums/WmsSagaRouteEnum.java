package com.huake.erp.wms.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * WMS Saga 参与者路由键。
 *
 * <p>路由键属于 ERP 与 WMS 的稳定适配契约，统一由枚举维护，避免 Saga 登记服务散落
 * 字符串魔法值。通用 Saga 核心仍使用字符串字段，以便未来接入其他微服务参与者。</p>
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Getter
@AllArgsConstructor
public enum WmsSagaRouteEnum {

    /**
     * WMS 参与服务名称。
     */
    TARGET_SERVICE("WMS"),

    /**
     * 通用 WMS 动作路由。
     */
    ACTION("WMS.ACTION"),

    /**
     * WMS 操作结果查询路由。
     */
    OPERATION_RESULT("WMS.OPERATION_RESULT"),

    /**
     * 库存分配路由。
     */
    ALLOCATE("WMS.ALLOCATE"),

    /**
     * 拣货确认路由。
     */
    PICK("WMS.PICK"),

    /**
     * 拣货并出库路由。
     */
    PICK_AND_OUTBOUND("WMS.PICK_AND_OUTBOUND"),

    /**
     * 成本结果同步路由。
     */
    COST_SYNC("WMS.COST_SYNC"),

    /**
     * 在途形成路由。
     */
    TRANSIT("WMS.TRANSIT"),

    /**
     * 供应退货占用并按批次分配路由。
     */
    RESERVE_AND_BATCH_ALLOCATE("WMS.RESERVE_AND_BATCH_ALLOCATE"),

    /**
     * SKU 修改同步路由。
     */
    SKU_MODIFIED("WMS.SKU_MODIFIED");

    private final String value;

    /**
     * 判断路由是否属于 WMS 参与者。
     *
     * @param routeKey 路由键
     * @return 是否为 WMS 路由
     */
    public static boolean isWmsRoute(String routeKey) {
        return routeKey != null && routeKey.startsWith(TARGET_SERVICE.value + ".");
    }
}
