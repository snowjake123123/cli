package com.huake.erp.business.service.wms.common;

import com.huake.erp.business.entity.BizProductionOrderBase;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.wms.api.dto.OriginSourceBillInfoDto;

import java.util.Objects;

/**
 * 生产链路源头单据解析。
 *
 * <p>生产链路分两套源头口径：在途、入库、退料沿用销售四元组口径——销售订单经供货计划
 * 流转生成的生产订单，其源头单据为该销售订单；生产领料链路（辅料占用、分配、释放、
 * 领料拣货出库及冲销）源头单据固定为生产订单自身，不上溯销售订单，与历史流水口径一致。</p>
 */
public final class SaleOriginSourceSupport {

    private SaleOriginSourceSupport() {
    }

    /**
     * 解析生产订单的源头单据身份。
     *
     * @param order 生产订单
     * @return 关联销售订单身份；无销售关联时为生产订单自身身份；订单为空返回 null
     */
    public static OriginSourceBillInfoDto originOf(BizProductionOrderBase order) {
        if (order == null) {
            return null;
        }
        if (isSaleOrder(order.getSaleType()) && order.getSaleId() != null) {
            return of(order.getSaleType(), order.getSaleId(), order.getSaleCode(), order.getSaleCreateBy());
        }
        return of(BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue(),
                order.getId(), order.getOrderCode(), order.getPreparedBy());
    }

    /**
     * 解析生产订单自身的源头单据身份。
     *
     * <p>该方法只构建责任订单自身身份。原料正向链路由 MaterialMovementOriginService
     * 按真实供货计划选择销售根；逆向的旧快照由 WMS 原流水优先覆盖，不能修改本方法的自身语义。</p>
     *
     * @param order 生产订单
     * @return 生产订单自身身份；订单为空返回 null
     */
    public static OriginSourceBillInfoDto selfOf(BizProductionOrderBase order) {
        if (order == null) {
            return null;
        }
        return of(BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue(),
                order.getId(), order.getOrderCode(), order.getPreparedBy());
    }

    /**
     * 按四元组构建源头单据身份。
     *
     * @param type      源头单据类型
     * @param id        源头单据 ID
     * @param code      源头单据编号快照
     * @param creatorId 源头单据制单人 ID 快照
     * @return 源头单据身份
     */
    public static OriginSourceBillInfoDto of(Integer type, Long id, String code, Long creatorId) {
        OriginSourceBillInfoDto origin = new OriginSourceBillInfoDto();
        origin.setOriginSourceBillType(type);
        origin.setOriginSourceBillId(id);
        origin.setOriginSourceBillCode(code);
        origin.setOriginSourceBillCreatorId(creatorId);
        return origin;
    }

    /**
     * 判断单据类型是否内销/出口销售订单。
     *
     * @param type 单据类型
     * @return 是内销或出口销售订单时返回 true
     */
    public static boolean isSaleOrder(Integer type) {
        return Objects.equals(type, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())
                || Objects.equals(type, BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
    }
}
