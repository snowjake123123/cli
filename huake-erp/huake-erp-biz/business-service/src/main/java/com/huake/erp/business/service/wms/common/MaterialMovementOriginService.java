package com.huake.erp.business.service.wms.common;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.business.dao.BizAfterSalesOrderMapper;
import com.huake.erp.business.dao.BizProductionOrderBaseMapper;
import com.huake.erp.business.dao.BizPurchaseOrderBaseMapper;
import com.huake.erp.business.dao.BizSupplyPlanMapper;
import com.huake.erp.business.entity.BizAfterSalesOrder;
import com.huake.erp.business.entity.BizProductionOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.supply.BizSupplyPlanBase;
import com.huake.erp.business.enums.PurchaseTypeEnum;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.pm.dao.PmOutsourcingOrderMapper;
import com.huake.erp.pm.entity.PmOutsourcingOrder;
import com.huake.erp.wms.api.dto.OriginSourceBillInfoDto;
import com.huake.erp.wms.dao.WmsOrderTraceMapper;
import com.huake.erp.wms.dao.WmsTakeStockBillMapper;
import com.huake.erp.wms.entity.WmsInventoryCheckBillBase;
import com.huake.erp.wms.entity.WmsOrderTrace;
import com.huake.erp.wms.entity.WmsOtherOrder;
import com.huake.erp.wms.enums.WmsOtherBusinessEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;

/**
 * 原料、供应退货及其他出入库流水源头解析，不改变库存匹配身份。
 *
 * @author kimi0614
 * @since 2026-10-19
 */
@Slf4j
@Service
public class MaterialMovementOriginService {

    @Resource
    private BizSupplyPlanMapper supplyPlanMapper;
    @Resource
    private WmsOrderTraceMapper orderTraceMapper;
    @Resource
    private BizProductionOrderBaseMapper productionOrderMapper;
    @Resource
    private BizPurchaseOrderBaseMapper purchaseOrderMapper;
    @Resource
    private PmOutsourcingOrderMapper outsourcingOrderMapper;
    @Resource
    private BizAfterSalesOrderMapper afterSalesOrderMapper;
    @Resource
    private WmsTakeStockBillMapper takeStockBillMapper;

    /**
     * 盈亏处理的其他出入库指向真实盘点单，普通其他出入库显式指向自身。
     *
     * @param order 其他出入库单
     * @param billType 其他入库或其他出库类型
     * @return 流水源头
     */
    public OriginSourceBillInfoDto other(WmsOtherOrder order, Integer billType) {
        log.debug("解析其他出入库源头，billType={}，billId={}，businessType={}", billType, order.getOtherId(), order.getBusinessType());
        boolean stocktake = Objects.equals(billType, BizSourceBillTypeEnum.OTHER_ENTRY_ORDER.getValue())
                && Objects.equals(order.getBusinessType(), WmsOtherBusinessEnum.INVENTORY_PROFIT_ENTRY.getOtherBusinessType())
                || Objects.equals(billType, BizSourceBillTypeEnum.OTHER_OUT_ORDER.getValue())
                && Objects.equals(order.getBusinessType(), WmsOtherBusinessEnum.INVENTORY_LOSSES_OUTBOUND.getOtherBusinessType());
        if (!stocktake) {
            return SaleOriginSourceSupport.of(billType, order.getOtherId(), order.getBillCode(), order.getPreparedBy());
        }
        WmsInventoryCheckBillBase check = JHLongUtil.isNotNullOrZero(order.getSourceBillId())
                ? takeStockBillMapper.selectById(order.getSourceBillId()) : null;
        if (check == null || !Objects.equals(check.getOrgId(), order.getOrgId())
                || !Objects.equals(check.getCheckCode(), order.getSourceBillCode())) {
            log.warn("盈亏转单缺少同组织真实盘点来源，billId={}，checkId={}", order.getOtherId(), order.getSourceBillId());
            throw new ServiceException(WmsErrorCode.WMS_SOURCE_BILL_NOT_FOUND, order.getSourceBillId());
        }
        // 盘点计划16不参与源头；真实盘点单17的制单人取盘点单创建人。
        return SaleOriginSourceSupport.of(BizSourceBillTypeEnum.INVENTORY_CHECK_SHEET.getValue(),
                check.getCheckId(), check.getCheckCode(), check.getCreateBy());
    }

    /**
     * 生产订单经真实供货计划下发时取销售根；独立生产保留生产订单。
     *
     * @param order 生产订单
     * @return 流水源头
     */
    public OriginSourceBillInfoDto production(BizProductionOrderBase order) {
        OriginSourceBillInfoDto self = SaleOriginSourceSupport.selfOf(order);
        if (order == null) {
            return self;
        }
        return resolve(self, order.getOrgId(), order.getSourceOrderId(),
                SaleOriginSourceSupport.of(order.getFreezeRelOrderType(), order.getFreezeRelOrderId(),
                        order.getFreezeRelOrderCode(), order.getFreezeRelCreateBy()));
    }

    /**
     * 委外订单经供货计划或生产、委外中间节点下发时取销售根。
     *
     * @param order 委外订单
     * @return 流水源头
     */
    public OriginSourceBillInfoDto outsourcing(PmOutsourcingOrder order) {
        if (order == null) {
            return null;
        }
        OriginSourceBillInfoDto self = SaleOriginSourceSupport.of(BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue(),
                order.getOrderId(), order.getBillCode(), order.getPreparedBy());
        Long planId = Objects.equals(order.getSourceOrderType(), BizSourceBillTypeEnum.SUPPLY_PLAN.getValue())
                ? order.getSourceOrderId() : null;
        return resolve(self, order.getOrgId(), planId,
                SaleOriginSourceSupport.of(order.getFreezeRelOrderType(), order.getFreezeRelOrderId(),
                        order.getFreezeRelOrderCode(), order.getFreezeRelCreateBy()));
    }

    /**
     * 退料、采购退货及生产退货复用责任订单来源，缺失订单时保留原快照。
     * 合并采购按本次确认保持采购订单身份，不读取首子单残留的销售关联。
     *
     * @param source 责任订单快照
     * @param orgId 单据组织
     * @return 流水源头
     */
    public OriginSourceBillInfoDto responsibility(OriginSourceBillInfoDto source, Long orgId) {
        if (source == null || !JHLongUtil.isNotNullOrZero(source.getOriginSourceBillId())) {
            return source;
        }
        Integer type = source.getOriginSourceBillType();
        Long id = source.getOriginSourceBillId();
        log.debug("解析退料及供应退货责任订单，type={}，id={}，orgId={}", type, id, orgId);
        // 1. 生产和委外复用各自下发来源解析，不改变退料先出先退的责任订单身份。
        if (Objects.equals(type, BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue())) {
            BizProductionOrderBase order = productionOrderMapper.selectById(id);
            return order != null && Objects.equals(order.getOrgId(), orgId) ? production(order) : source;
        }
        if (Objects.equals(type, BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue())) {
            PmOutsourcingOrder order = outsourcingOrderMapper.selectById(id);
            return order != null && Objects.equals(order.getOrgId(), orgId) ? outsourcing(order) : source;
        }
        // 2. 采购排除合并母单，避免把首子单冻结关联当成唯一销售根。
        if (Objects.equals(type, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue())) {
            BizPurchaseOrderBase order = purchaseOrderMapper.selectById(id);
            if (order != null && Objects.equals(order.getOrgId(), orgId)
                    && !Objects.equals(order.getPurchaseType(), PurchaseTypeEnum.MERGE.getVal())
                    && !JHLongUtil.isNotNullOrZero(order.getMasterOrderId())) {
                // 采购主表的 sourceOrderId 历史上可能存销售 ID，使用实际下发溯源找供货计划。
                return resolve(source, orgId, null,
                        SaleOriginSourceSupport.of(order.getFreezeRelOrderType(), order.getFreezeRelOrderId(),
                                order.getFreezeRelOrderCode(), order.getFreezeRelCreateBy()));
            }
        }
        log.debug("责任订单源头沿用原快照，type={}，id={}", type, id);
        return source;
    }

    /**
     * 唯一且完整的上游链才能提升到销售；不以 saleId、SKU 或编号猜测来源。
     */
    private OriginSourceBillInfoDto resolve(OriginSourceBillInfoDto self, Long orgId, Long directPlanId,
                                            OriginSourceBillInfoDto frozen) {
        log.debug("解析原料责任订单源头，type={}，id={}，orgId={}",
                self.getOriginSourceBillType(), self.getOriginSourceBillId(), orgId);
        if (!JHLongUtil.isNotNullOrZero(orgId)) {
            return self;
        }
        List<WmsOrderTrace> leaves = orderTraceMapper.selectMaterialOriginLeaves(
                self.getOriginSourceBillType(), self.getOriginSourceBillId(), orgId);
        List<Long> planIds = leaves.stream()
                .filter(trace -> Objects.equals(trace.getOrderType(), BizSourceBillTypeEnum.SUPPLY_PLAN.getValue()))
                .map(WmsOrderTrace::getOrderId).distinct().toList();
        if (!JHLongUtil.isNotNullOrZero(directPlanId) && !JHLongUtil.isNotNullOrZero(frozen.getOriginSourceBillId())
                && leaves.stream().allMatch(trace -> Objects.equals(trace.getOrderId(), self.getOriginSourceBillId())
                && !JHLongUtil.isNotNullOrZero(trace.getPreOrderId()))) {
            // 独立业务只有自身根记录，不将正常手工单当作断链告警。
            return self;
        }
        if (!leaves.isEmpty() && (planIds.size() != 1 || leaves.stream()
                .anyMatch(trace -> !Objects.equals(trace.getOrderType(), BizSourceBillTypeEnum.SUPPLY_PLAN.getValue())))) {
            log.warn("原料流水来源存在断链、环路或多供货计划，保留责任订单，type={}，id={}",
                    self.getOriginSourceBillType(), self.getOriginSourceBillId());
            return self;
        }
        Long planId = planIds.isEmpty() ? directPlanId : planIds.get(0);
        if (!JHLongUtil.isNotNullOrZero(planId)) {
            if (JHLongUtil.isNotNullOrZero(frozen.getOriginSourceBillId())) {
                log.warn("原料订单有关联快照但无真实供货计划证据，保留责任订单，id={}", self.getOriginSourceBillId());
            }
            return self;
        }
        if (JHLongUtil.isNotNullOrZero(directPlanId) && !Objects.equals(planId, directPlanId)) {
            log.warn("原料流水下发溯源与主表计划不一致，保留责任订单，id={}", self.getOriginSourceBillId());
            return self;
        }
        BizSupplyPlanBase plan = supplyPlanMapper.selectById(planId);
        if (plan == null || !Objects.equals(plan.getOrgId(), orgId) || !matchesFrozen(plan, frozen)) {
            log.warn("原料流水供货计划缺失、跨组织或冻结源单冲突，保留责任订单，id={}，planId={}",
                    self.getOriginSourceBillId(), planId);
            return self;
        }
        OriginSourceBillInfoDto origin = saleRoot(plan, orgId);
        if (!complete(origin) || !matchesSaleSnapshot(plan, origin)) {
            log.warn("原料流水供货计划无完整销售根，保留责任订单，id={}，planId={}", self.getOriginSourceBillId(), planId);
            return self;
        }
        return origin;
    }

    /**
     * 供货计划冗余销售快照与真实销售根冲突时不任选其一。
     */
    private boolean matchesSaleSnapshot(BizSupplyPlanBase plan, OriginSourceBillInfoDto origin) {
        return !JHLongUtil.isNotNullOrZero(plan.getSaleOrderId())
                || Objects.equals(plan.getSaleOrderType(), origin.getOriginSourceBillType())
                && Objects.equals(plan.getSaleOrderId(), origin.getOriginSourceBillId())
                && (StrUtil.isBlank(plan.getSaleOrderCode()) || Objects.equals(plan.getSaleOrderCode(), origin.getOriginSourceBillCode()))
                && (!JHLongUtil.isNotNullOrZero(plan.getSaleOrderBy())
                || Objects.equals(plan.getSaleOrderBy(), origin.getOriginSourceBillCreatorId()));
    }

    /**
     * 已冻结的源单身份存在时必须与供货计划一致；缺省快照不代替真实计划证明。
     */
    private boolean matchesFrozen(BizSupplyPlanBase plan, OriginSourceBillInfoDto frozen) {
        return !JHLongUtil.isNotNullOrZero(frozen.getOriginSourceBillId())
                || Objects.equals(plan.getSourceOrderType(), frozen.getOriginSourceBillType())
                && Objects.equals(plan.getSourceOrderId(), frozen.getOriginSourceBillId());
    }

    /**
     * 售后只穿透同组织的原销售订单，禁止把售后单本身当销售订单。
     */
    private OriginSourceBillInfoDto saleRoot(BizSupplyPlanBase plan, Long orgId) {
        if (SaleOriginSourceSupport.isSaleOrder(plan.getSourceOrderType())) {
            return SaleOriginSourceSupport.of(plan.getSourceOrderType(), plan.getSourceOrderId(),
                    plan.getSourceOrderCode(), plan.getSourceOrderBy());
        }
        if (!Objects.equals(plan.getSourceOrderType(), BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue())
                || !JHLongUtil.isNotNullOrZero(plan.getSourceOrderId())) {
            return null;
        }
        BizAfterSalesOrder afterSales = afterSalesOrderMapper.selectOne(new LambdaQueryWrapper<BizAfterSalesOrder>()
                .eq(BizAfterSalesOrder::getId, plan.getSourceOrderId()).eq(BizAfterSalesOrder::getOrgId, orgId));
        return afterSales != null && SaleOriginSourceSupport.isSaleOrder(afterSales.getSourceBillType())
                ? SaleOriginSourceSupport.of(afterSales.getSourceBillType(), afterSales.getSourceBillId(),
                afterSales.getSourceBillCode(), afterSales.getSourceCreateBy()) : null;
    }

    private boolean complete(OriginSourceBillInfoDto origin) {
        return origin != null && SaleOriginSourceSupport.isSaleOrder(origin.getOriginSourceBillType())
                && JHLongUtil.isNotNullOrZero(origin.getOriginSourceBillId())
                && StrUtil.isNotBlank(origin.getOriginSourceBillCode())
                && JHLongUtil.isNotNullOrZero(origin.getOriginSourceBillCreatorId());
    }
}
