package com.huake.erp.saga.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Saga 业务事件类型，登记时写入实例 business_event_type。
 *
 * <p>事件类型只表达业务语义，不参与活动门禁键。活动门禁统一按业务单据类型和根单 ID
 * 计算，使同一根单的分配、拣货、出库和撤回流程互斥。</p>
 *
 * @author 杨海生
 * @since 2026-08-22
 */
@Getter
@AllArgsConstructor
public enum SagaBusinessEventTypeEnum {

    /**
     * 库存分配。
     */
    ALLOCATE("ALLOCATE", "库存分配"),

    /**
     * 拣配包装单整单确认拣货。
     */
    PICK("PICK", "确认拣货"),

    /**
     * 业务单据提交（供应退货、采购在途等）。
     */
    SUBMIT("SUBMIT", "提交"),

    /**
     * 出库类单据审核出库（供应退货出库、调拨出库）。
     */
    SHIP("SHIP", "审核出库"),

    /**
     * 撤回已提交的库存业务。
     */
    REVOKE("REVOKE", "撤回"),

    /**
     * 生产、委外整链作废，依次等待下游库存及成本成功后再清理订单占用。
     */
    MATERIAL_CANCEL("MATERIAL_CANCEL", "物料链作废"),

    /**
     * 订单作废、关闭、撤回驱动的未实存在途关闭（动作 13）。
     */
    TRANSIT_CLOSE("TRANSIT_CLOSE", "在途关闭"),

    /**
     * 销售变更驱动的库存目标调整（如供货计划占用变更）。
     */
    CHANGE("CHANGE", "销售变更"),

    /**
     * 产品档案修改触发的批次档案同步。
     */
    SKU_MODIFY("SKU_MODIFY", "产品档案修改"),

    /**
     * 仓库档案同步。
     */
    WAREHOUSE_SYNC("WAREHOUSE_SYNC", "仓库同步"),

    /**
     * 仓库启用停用同步。
     */
    WAREHOUSE_STATUS("WAREHOUSE_STATUS", "仓库启停"),

    /**
     * 仓库删除同步。
     */
    WAREHOUSE_DELETE("WAREHOUSE_DELETE", "仓库删除"),

    /**
     * 仓位档案同步。
     */
    POSITION_SYNC("POSITION_SYNC", "仓位同步"),

    /**
     * 仓位启用停用同步。
     */
    POSITION_STATUS("POSITION_STATUS", "仓位启停"),

    /**
     * 仓位删除同步。
     */
    POSITION_DELETE("POSITION_DELETE", "仓位删除");

    /**
     * 事件类型编码，落库表达业务语义。
     */
    private final String eventType;

    /**
     * 事件类型中文描述。
     */
    private final String desc;
}
