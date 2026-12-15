package com.huake.erp.wms.service.wms;

import cn.hutool.core.bean.BeanUtil;
import com.alibaba.fastjson2.JSON;
import com.huake.erp.business.service.wms.common.MaterialMovementOriginService;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.wms.dao.WmsOtherInOrderMapper;
import com.huake.erp.wms.entity.WmsEntryBase;
import com.huake.erp.wms.entity.WmsEntryPositionSel;
import com.huake.erp.wms.entity.WmsEntryProduct;
import com.huake.erp.wms.entity.WmsOtherInOrder;
import com.huake.erp.wms.entity.WmsOtherInPositionSel;
import com.huake.erp.wms.entity.WmsOtherInProduct;
import com.huake.erp.wms.enums.WmsActionTypeEnum;
import com.huake.erp.wms.enums.WmsOtherBusinessEnum;
import com.huake.erp.wms.internal.model.EntryConfirmResult;
import com.huake.erp.wms.service.EntryInboundSagaService;
import com.huake.erp.wms.service.EntrySagaContext;
import com.huake.erp.wms.service.OtherInEntryCompletionSagaHandler;
import com.huake.erp.wms.service.WmsOtherInProductService;
import com.huake.erp.wms.service.inv.WmsActualReceiptPositionPersistenceService;
import com.huake.erp.wms.service.inv.WmsInboundCostIntegrationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 其它入库单到通用 WMS 入库接口的适配层。
 *
 * <p>其它入库不参与采购补占，只发送普通入库确认请求（动作 3）；请求组装与回执消费
 * 分离为登记与完成两段，登记在审核事务内冻结报文，完成由 Saga 完成步骤重放。
 * 盘盈转单行按 receiptCategory=3 冻结。</p>
 */
@Service
@Slf4j
public class WmsOtherInEntryRemoteAdapterService {
    @Resource
    private WmsEntryRemoteService entryRemoteService;
    @Resource
    private WmsInboundCostIntegrationService inboundCostIntegrationService;
    @Resource
    private WmsOtherInProductService productService;
    @Resource
    private WmsActualReceiptPositionPersistenceService wmsActualReceiptPositionPersistenceService;
    @Resource
    private EntryInboundSagaService entryInboundSagaService;
    @Resource
    private WmsOtherInOrderMapper otherInOrderMapper;
    @Resource
    private MaterialMovementOriginService materialMovementOriginService;


    /**
     * 在其它入库审核事务内登记确认 Saga：确认入库（动作 3）-> ERP 完成处理器。
     *
     * @param order 其它入库单
     * @param products 入库产品行
     * @return true 已登记派发；无可入库产品行时返回 false，由调用方保持同步完成
     */
    public boolean registerConfirm(WmsOtherInOrder order, List<WmsOtherInProduct> products) {
        List<WmsOtherInProduct> inboundProducts = positiveProducts(products);
        if (inboundProducts.isEmpty()) {
            return false;
        }
        // 单据日期被编辑回传截断为零点时补齐时分秒并回写，库存生效时间不再落在零点
        stampOtherInEffectiveTime(order);
        log.debug("登记其他入库及冻结源头，billId={}，lineCount={}", order.getOtherId(), inboundProducts.size());
        WmsEntryRemoteService.EntryInboundCommand command = inboundCommand(order, inboundProducts);
        // 只在首次登记时解析并冻结源头；WMS 成功后的完成步骤不重新查上游或重建源头。
        WmsEntryRemoteService.EntrySourceContext sourceContext = new WmsEntryRemoteService.EntrySourceContext(
                null, Map.of(), materialMovementOriginService.other(order, BizSourceBillTypeEnum.OTHER_ENTRY_ORDER.getValue()));
        command = new WmsEntryRemoteService.EntryInboundCommand(command.entryBase(), command.products(),
                command.entryBillType(), command.reservationContext(), sourceContext, command.receiptCategory(),
                command.transitRemainingByExecutionLine());
        entryInboundSagaService.registerConfirm(command, OtherInEntryCompletionSagaHandler.HANDLER_KEY,
                JSON.toJSONString(entrySagaContext(order)));
        log.info("其他入库源头及确认请求已冻结，billId={}", order.getOtherId());
        return true;
    }

    /**
     * 确认入库成功后的其它入库 ERP 完成链路：成本结转、实收仓位持久化、系统批次回写。
     *
     * @param order 其它入库单
     * @param products 入库产品行
     * @param action 冻结的确认动作类型
     * @param resultData 固化回执还原对象
     */
    public void completeOtherInbound(WmsOtherInOrder order, List<WmsOtherInProduct> products,
                                     WmsActionTypeEnum action, Object resultData) {
        List<WmsOtherInProduct> inboundProducts = positiveProducts(products);
        WmsEntryRemoteService.EntryInboundCommand command = inboundCommand(order, inboundProducts);
        EntryConfirmResult confirmResult = entryRemoteService.toConfirmResult(command, action, resultData);
        inboundCostIntegrationService.settle(command, confirmResult);
        Map<Long, String> batches = confirmResult.getSystemBatchNos();
        wmsActualReceiptPositionPersistenceService.persistOtherIn(order, inboundProducts);
        List<WmsOtherInProduct> updates = products.stream()
                .filter(product -> batches.containsKey(product.getId()))
                .map(product -> {
                    WmsOtherInProduct update = new WmsOtherInProduct();
                    update.setId(product.getId());
                    update.setSystemBatchNo(batches.get(product.getId()));
                    return update;
                }).toList();
        if (!updates.isEmpty()) {
            productService.updateBatchById(updates);
        }
    }

    /**
     * 组装其它入库基础命令；完成步骤仅消费原回执，不重新查询登记时冻结的源头。
     */
    private WmsEntryRemoteService.EntryInboundCommand inboundCommand(WmsOtherInOrder order,
                                                                     List<WmsOtherInProduct> inboundProducts) {
        Integer receiptCategory = Objects.equals(order.getBusinessType(),
                WmsOtherBusinessEnum.INVENTORY_PROFIT_ENTRY.getOtherBusinessType())
                ? WmsEntryRemoteService.RECEIPT_CATEGORY_INVENTORY_PROFIT : null;
        return new WmsEntryRemoteService.EntryInboundCommand(
                toRemoteBase(order), inboundProducts.stream().map(this::toRemoteProduct).toList(),
                BizSourceBillTypeEnum.OTHER_ENTRY_ORDER.getValue(), receiptCategory);
    }

    /**
     * 组装其它入库 Saga 冻结上下文。
     */
    private EntrySagaContext entrySagaContext(WmsOtherInOrder order) {
        EntrySagaContext context = new EntrySagaContext();
        context.setEntryId(order.getOtherId());
        context.setBillCode(order.getBillCode());
        context.setTenantId(order.getTenantId());
        context.setOrgId(order.getOrgId());
        context.setEntryBillType(BizSourceBillTypeEnum.OTHER_ENTRY_ORDER.getValue());
        return context;
    }

    /**
     * 其它入库单单据日期补齐时分秒并回写：新增时单据日期取当前时刻本已带时分秒，
     * 编辑保存会把前端日期粒度回传值落回零点；零点单据日期按“业务日期当天 +
     * 当前时分秒”回写单据，本次与后续重复组装报文读取同一落库值。
     *
     * @param order 其它入库单
     */
    private void stampOtherInEffectiveTime(WmsOtherInOrder order) {
        Date stamped = WmsEntryRemoteService.ensureTimeOfDay(order.getBillDate());
        if (stamped == order.getBillDate()) {
            return;
        }
        order.setBillDate(stamped);
        otherInOrderMapper.update(null, new LambdaUpdateWrapper<WmsOtherInOrder>()
                .eq(WmsOtherInOrder::getOtherId, order.getOtherId())
                .set(WmsOtherInOrder::getBillDate, stamped));
    }

    private WmsEntryBase toRemoteBase(WmsOtherInOrder order) {
        WmsEntryBase base = new WmsEntryBase();
        base.setEntryId(order.getOtherId());
        base.setBillCode(order.getBillCode());
        base.setEntryDate(order.getBillDate());
        base.setPreparedBy(order.getPreparedBy());
        base.setTenantId(order.getTenantId());
        base.setOrgId(order.getOrgId());
        base.setWarehouseId(order.getWarehouseId());
        base.setSourceBillId(order.getSourceBillId());
        base.setSourceBillCode(order.getSourceBillCode());
        return base;
    }

    private WmsEntryProduct toRemoteProduct(WmsOtherInProduct product) {
        WmsEntryProduct target = new WmsEntryProduct();
        BeanUtil.copyProperties(product, target);
        target.setWarehouseEntryCount(product.getArrivalCount());
        List<WmsOtherInPositionSel> positions = product.getPositionSelList();
        if (positions == null || positions.isEmpty()) {
            positions = List.of();
        }
        target.setFreightSpaceList(positions.stream().map(this::toRemotePosition).toList());
        return target;
    }

    private WmsEntryPositionSel toRemotePosition(WmsOtherInPositionSel position) {
        WmsEntryPositionSel target = new WmsEntryPositionSel();
        BeanUtil.copyProperties(position, target);
        target.setOrderRelatedId(position.getOrderRelatedId());
        target.setPositionId(position.getPositionId());
        target.setSystemBatchNo(position.getSystemBatchNo());
        target.setSystemBatchType(position.getSystemBatchType());
        return target;
    }

    private List<WmsOtherInProduct> positiveProducts(List<WmsOtherInProduct> products) {
        return products.stream()
                .filter(product -> positive(product.getArrivalCount()))
                .toList();
    }

    private boolean positive(BigDecimal quantity) {
        return Objects.nonNull(quantity) && quantity.compareTo(BigDecimal.ZERO) > 0;
    }
}
