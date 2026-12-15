package com.huake.erp.follower.enums;

import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 跟单范围单据类型枚举
 *
 * @author system
 * @since 2026-04-10
 */
@Getter
@AllArgsConstructor
public enum FollowerScopeEnum {

    // ============= 销售订单 =============
    DOMESTIC_ORDER("DOMESTIC_ORDER", "salesOrder", "内销订单", "follower.scope.domestic_order", BizSourceBillTypeEnum.DOMESTIC_ORDER),
    EXPORT_ORDER("EXPORT_ORDER", "salesOrder", "出口订单", "follower.scope.export_order", BizSourceBillTypeEnum.EXPORT_ORDER),

    // ============= 供应链 =============
    SUPPLY_PLAN("SUPPLY_PLAN", "supplyChain", "供货计划单", "follower.scope.supply_plan", BizSourceBillTypeEnum.SUPPLY_PLAN),
    PURCHASE_ORDER("PURCHASE_ORDER", "supplyChain", "采购订单", "follower.scope.purchase_order", BizSourceBillTypeEnum.PURCHASE_ORDER),
    ENTRY_REMIND("ENTRY_REMIND", "supplyChain", "入库提醒单", "follower.scope.entry_remind", BizSourceBillTypeEnum.WAREHOUSING_REMINDER_SHEET),
    FACTORY_SHIP("FACTORY_SHIP", "supplyChain", "工厂发货单", "follower.scope.factory_ship", BizSourceBillTypeEnum.FACTORY_INVOICE_SHEET),
    PURCHASE_ENTRY("PURCHASE_ENTRY", "supplyChain", "采购入库单", "follower.scope.purchase_entry", BizSourceBillTypeEnum.ENTRY_SHEET),

    // ============= 物流报关 =============
    SHIPMENT_PLAN("SHIPMENT_PLAN", "logistics", "出运计划单", "follower.scope.shipment_plan", BizSourceBillTypeEnum.WMS_INVOICE_SHEET),
    CUSTOMS_DOC("CUSTOMS_DOC", "logistics", "报关单证", "follower.scope.customs_doc", BizSourceBillTypeEnum.DECLARATION_DOCUMENTS),
    PICKING_PACKING("PICKING_PACKING", "logistics", "拣配包装单", "follower.scope.picking_packing", BizSourceBillTypeEnum.PACKING_SHEET),
    SALE_OUTBOUND("SALE_OUTBOUND", "logistics", "销售出库单", "follower.scope.sale_outbound", BizSourceBillTypeEnum.OUTBOUND_SHEET),
    LOGISTICS_SETTLEMENT("LOGISTICS_SETTLEMENT", "logistics", "物流结算单", "follower.scope.logistics_settlement", BizSourceBillTypeEnum.WMS_SETTLEMENT);

    private final String code;
    private final String category;
    private final String desc;
    private final String i18nKey;
    private final BizSourceBillTypeEnum billTypeEnum;

    private static final Map<String, FollowerScopeEnum> CODE_MAP = Arrays.stream(values())
            .collect(Collectors.toMap(FollowerScopeEnum::getCode, Function.identity()));

    public static FollowerScopeEnum getByCode(String code) {
        return CODE_MAP.get(code);
    }

    public static List<FollowerScopeEnum> getByCategory(String category) {
        return Arrays.stream(values())
                .filter(e -> e.getCategory().equals(category))
                .collect(Collectors.toList());
    }

    public static List<FollowerScopeEnum> getSupplyChainScopes() {
        return getByCategory("supplyChain");
    }

    public static List<FollowerScopeEnum> getLogisticsScopes() {
        return getByCategory("logistics");
    }

    public static List<FollowerScopeEnum> getSalesOrderScopes() {
        return getByCategory("salesOrder");
    }

    /**
     * 根据订单类型获取物流报关选项
     * 内销（orderType=1）时过滤掉报关单证
     *
     * @param orderType 订单类型：1-内销，2-出口
     * @return 物流报关选项列表
     */
    public static List<FollowerScopeEnum> getLogisticsScopesForOrderType(Integer orderType) {
        List<FollowerScopeEnum> logisticsScopes = getLogisticsScopes();
        if (orderType != null && orderType == 1) {
            // 内销：过滤掉报关单证
            return logisticsScopes.stream()
                    .filter(e -> !CUSTOMS_DOC.equals(e))
                    .collect(Collectors.toList());
        }
        return logisticsScopes;
    }
}
