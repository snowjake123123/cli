package com.huake.erp.wms.service.inv;

import com.huake.erp.business.entity.BizSupplyReturn;
import com.huake.erp.business.entity.BizSupplyReturnBatch;
import com.huake.erp.business.entity.BizSupplyReturnProduct;
import com.huake.erp.business.service.BizSupplyReturnProductService;
import com.huake.erp.business.util.OrgBaseCurrencyContext;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.pm.entity.PmProductionEntryProduct;
import com.huake.erp.pm.service.PmProductionEntryProductService;
import com.huake.erp.wms.api.dto.CostResultSyncReqDto;
import com.huake.erp.wms.api.dto.ExecutionBillInfoDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.entity.WmsReturnOutboundDelivery;
import com.huake.erp.wms.entity.WmsReturnOutboundDeliveryProduct;
import com.huake.erp.wms.internal.model.SupplyReturnOutboundProductCost;
import com.huake.erp.wms.service.WmsReturnOutboundDeliveryProductService;
import com.huake.erp.wms.service.inv.model.CostBusinessAmountLine;
import com.huake.erp.wms.service.inv.model.CostEventCommand;
import com.huake.erp.wms.service.inv.model.CostEventType;
import com.huake.erp.wms.service.inv.model.CostExpectedLine;
import com.huake.erp.wms.service.inv.model.CostLineResult;
import com.huake.erp.wms.service.inv.model.CostSettlementResult;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 供应退货出库成本结转服务。
 *
 * <p>供应退货是新的出库事件，必须按 WMS 实际出库事实结转当前公共或专项成本，
 * 不能沿用原入库单的旧冻结成本记录。</p>
 *
 * @author kimi0614
 * @since 2026-08-18
 */
@Service
public class WmsSupplyReturnOutboundCostIntegrationService {

    /**
     * 成本金额换算单价时保留的小数位数。
     */
    private static final int SCALE = 6;

    @Resource
    private BizSupplyReturnProductService supplyReturnProductService;
    @Resource
    private WmsInventoryCostOrchestrationService costOrchestrationService;
    @Resource
    private WmsReturnOutboundDeliveryProductService outboundProductService;
    @Resource
    private WmsCostResultSyncService costResultSyncService;
    @Resource
    private PmProductionEntryProductService productionEntryProductService;

    /**
     * 按 WMS 实际出库事实结转双账成本并组装动作 21 报文（新四步链路步骤 2 使用）。
     *
     * <p>报文交回 Saga 步骤服务固化后由独立远程步骤派发，重试只重放固化报文，
     * 不会重复计算成本结果。</p>
     *
     * @param sourceOrder      供应退货单
     * @param outbound         退货出库单
     * @param rows             退货批次行
     * @param outboundProducts 退货出库产品行
     * @param operationId      WMS 实际出库操作号
     * @return 已固化的 WMS 动作 21 成本同步请求
     */
    public WarehouseOperationReqDto<CostResultSyncReqDto> settleForSync(BizSupplyReturn sourceOrder,
                                                                        WmsReturnOutboundDelivery outbound,
                                                                        List<BizSupplyReturnBatch> rows,
                                                                        List<WmsReturnOutboundDeliveryProduct> outboundProducts,
                                                                        String operationId) {
        CostOutcome outcome = settleCost(sourceOrder, outbound, rows, outboundProducts, operationId);
        return costResultSyncService.buildRequest(outcome.command(), outcome.result(), executionBill(outbound));
    }

    /**
     * 按 WMS 实际出库事实完成供应退货出库的双方法成本结转并直调动作 21。
     *
     * <p>仅供存量两步链路完成事务兼容使用：成本结转与动作 21 直调在同一事务内完成。</p>
     *
     * @param sourceOrder      供应退货单
     * @param outbound         退货出库单
     * @param rows             退货批次行
     * @param outboundProducts 退货出库产品行
     * @param operationId      WMS 实际出库操作号
     */
    public void settle(BizSupplyReturn sourceOrder, WmsReturnOutboundDelivery outbound,
                       List<BizSupplyReturnBatch> rows,
                       List<WmsReturnOutboundDeliveryProduct> outboundProducts, String operationId) {
        CostOutcome outcome = settleCost(sourceOrder, outbound, rows, outboundProducts, operationId);
        costResultSyncService.sync(outcome.command(), outcome.result(), executionBill(outbound));
    }

    /**
     * 结转双账成本并回写退货出库产品行成本，结转按操作号幂等。
     */
    private CostOutcome settleCost(BizSupplyReturn sourceOrder, WmsReturnOutboundDelivery outbound,
                                   List<BizSupplyReturnBatch> rows,
                                   List<WmsReturnOutboundDeliveryProduct> outboundProducts, String operationId) {
        if (rows == null || rows.isEmpty() || outboundProducts == null || outboundProducts.isEmpty()
                || operationId == null || operationId.isBlank()) {
            throw invalid();
        }
        Map<Long, BizSupplyReturnProduct> sourceProducts = supplyReturnProductService
                .listBusinessUnitPrices(sourceOrder.getId())
                .stream().collect(Collectors.toMap(BizSupplyReturnProduct::getId, item -> item,
                        (left, right) -> {
                            throw invalid();
                        }));
        Map<Long, WmsReturnOutboundDeliveryProduct> outboundBySku = outboundProducts.stream()
                .collect(Collectors.toMap(WmsReturnOutboundDeliveryProduct::getSkuPdId, item -> item,
                        (left, right) -> {
                            throw invalid();
                        }));
        CostEventCommand command = new CostEventCommand();
        command.setEventType(CostEventType.OUTBOUND);
        command.setOperationId(operationId);
        // 库存成本池与动作 21 均使用组织本位币，不能沿用退货单原币标签。
        command.setCurrency(OrgBaseCurrencyContext.currentBaseCurrency());
        command.setTenantId(sourceOrder.getTenantId());
        command.setOrgId(sourceOrder.getOrgId());
        command.setBusinessSourceType(sourceOrder.getBillType());
        Map<String, CostExpectedLine> expectedByLine = new LinkedHashMap<>();
        Map<String, CostBusinessAmountLine> amountByLine = new LinkedHashMap<>();
        Map<String, WmsReturnOutboundDeliveryProduct> productsByLine = new HashMap<>();
        // 生产退货按原入库本位币单价计算业务金额，不读取未随换币重述的废弃生产单价。
        Map<Long, BigDecimal> entryUnitPriceByProductRowId = loadProductionEntryUnitPrices(rows, sourceProducts);
        for (BizSupplyReturnBatch row : rows) {
            BizSupplyReturnProduct sourceProduct = sourceProducts.get(row.getProductId());
            WmsReturnOutboundDeliveryProduct outboundProduct = outboundBySku.get(row.getSkuPdId());
            if (sourceProduct == null || outboundProduct == null
                    || row.getReturnQty() == null || row.getReturnQty().signum() <= 0) {
                throw invalid();
            }
            String lineKey = lineKey(row, outboundProduct);
            CostExpectedLine expected = expectedByLine.computeIfAbsent(lineKey, ignored ->
                    expectedLine(lineKey, row, outboundProduct));
            expected.setExpectedQuantity(expected.getExpectedQuantity().add(row.getReturnQty()));
            CostBusinessAmountLine amount = amountByLine.computeIfAbsent(lineKey, ignored ->
                    businessAmountLine(lineKey));
            amount.setBusinessAmount(amount.getBusinessAmount().add(
                    businessUnitPrice(sourceProduct, row, entryUnitPriceByProductRowId).multiply(row.getReturnQty())));
            WmsReturnOutboundDeliveryProduct previous = productsByLine.putIfAbsent(lineKey, outboundProduct);
            if (previous != null && !Objects.equals(previous.getId(), outboundProduct.getId())) {
                throw invalid();
            }
        }
        command.setExpectedLines(new ArrayList<>(expectedByLine.values()));
        command.setBusinessAmountLines(new ArrayList<>(amountByLine.values()));
        CostSettlementResult result = costOrchestrationService.settleOutbound(command);
        updateProductCosts(result, productsByLine);
        return new CostOutcome(command, result);
    }

    private void updateProductCosts(CostSettlementResult result,
                                    Map<String, WmsReturnOutboundDeliveryProduct> productsByLine) {
        if (result == null || result.getLineCostResults() == null
                || result.getLineCostResults().size() != productsByLine.size()) {
            throw invalid();
        }
        Map<Long, SupplyReturnOutboundProductCost> costs = new HashMap<>();
        for (CostLineResult line : result.getLineCostResults()) {
            WmsReturnOutboundDeliveryProduct product = productsByLine.get(line.getLineKey());
            if (product == null || line.getQuantity() == null || line.getQuantity().signum() <= 0) {
                throw invalid();
            }
            SupplyReturnOutboundProductCost cost = costs.computeIfAbsent(product.getId(), ignored ->
                    new SupplyReturnOutboundProductCost());
            cost.setQuantity(cost.getQuantity().add(line.getQuantity()));
            cost.setFifoAmount(cost.getFifoAmount().add(
                    Objects.requireNonNullElse(line.getFifoAmount(), BigDecimal.ZERO)));
            cost.setMwamAmount(cost.getMwamAmount().add(
                    Objects.requireNonNullElse(line.getMwamAmount(), BigDecimal.ZERO)));
            cost.setSelectedAmount(cost.getSelectedAmount().add(
                    Objects.requireNonNullElse(line.getSelectedAmount(), BigDecimal.ZERO)));
        }
        List<WmsReturnOutboundDeliveryProduct> updates = new ArrayList<>();
        for (Map.Entry<Long, SupplyReturnOutboundProductCost> entry : costs.entrySet()) {
            WmsReturnOutboundDeliveryProduct product = productsByLine.values().stream()
                    .filter(item -> Objects.equals(item.getId(), entry.getKey())).findFirst().orElseThrow(this::invalid);
            SupplyReturnOutboundProductCost cost = entry.getValue();
            if (product.getReturnNum() == null || product.getReturnNum().compareTo(cost.getQuantity()) != 0) {
                throw invalid();
            }
            product.setCostFIFO(cost.getFifoAmount());
            product.setCostMWAM(cost.getMwamAmount());
            product.setUnitPriceFIFO(unitPrice(cost.getFifoAmount(), cost.getQuantity()));
            product.setUnitPriceMWAM(unitPrice(cost.getMwamAmount(), cost.getQuantity()));
            product.setOutboundCost(cost.getSelectedAmount());
            product.setOutboundUnitPrice(unitPrice(cost.getSelectedAmount(), cost.getQuantity()));
            updates.add(product);
        }
        if (!outboundProductService.updateCost(updates)) {
            throw invalid();
        }
    }

    private ExecutionBillInfoDto executionBill(WmsReturnOutboundDelivery outbound) {
        ExecutionBillInfoDto result = new ExecutionBillInfoDto();
        result.setExecutionBillType(BizSourceBillTypeEnum.RETURN_OUTBOUND_DELIVERY.getValue());
        result.setExecutionBillId(outbound.getBillId());
        result.setExecutionBillCode(outbound.getBillCode());
        result.setExecutionBillCreatorId(Objects.requireNonNullElse(outbound.getPreparedBy(),
                outbound.getSourceOrderPreparedBy()));
        return result;
    }

    private BigDecimal unitPrice(BigDecimal amount, BigDecimal quantity) {
        return amount.divide(quantity, SCALE, RoundingMode.HALF_UP);
    }

    private CostExpectedLine expectedLine(String lineKey, BizSupplyReturnBatch row,
                                          WmsReturnOutboundDeliveryProduct product) {
        CostExpectedLine expected = new CostExpectedLine();
        expected.setLineKey(lineKey);
        expected.setSourceLineId(row.getProductId());
        expected.setExecutionLineId(product.getId());
        expected.setPdId(row.getPdId());
        expected.setSkuPdId(row.getSkuPdId());
        expected.setWarehouseType(row.getWarehouseType());
        expected.setExpectedQuantity(BigDecimal.ZERO);
        return expected;
    }

    private CostBusinessAmountLine businessAmountLine(String lineKey) {
        CostBusinessAmountLine amount = new CostBusinessAmountLine();
        amount.setLineKey(lineKey);
        amount.setBusinessAmount(BigDecimal.ZERO);
        return amount;
    }

    private String lineKey(BizSupplyReturnBatch row, WmsReturnOutboundDeliveryProduct product) {
        return "SUPPLY_RETURN:" + row.getProductId() + ":" + product.getId() + ":" + row.getSkuPdId()
                + ":" + row.getWarehouseType();
    }

    /**
     * 解析批次行参与退货业务金额的本位币单价。
     *
     * <p>采购退货(42)沿用已保存的采购本位币单价，缺失时按数据不完整阻断；
     * 生产退货(43)使用批次行引用的原生产入库本位币单价，
     * 仍取不到时保留既有按 0 参与的兼容规则，不再阻断结转。</p>
     *
     * @param sourceProduct                退货单产品行（含采购本位币单价）
     * @param row                          退货批次行
     * @param entryUnitPriceByProductRowId 原生产入库产品行 id -> 入库单价
     * @return 本行参与业务金额计算的本位币单价
     */
    private BigDecimal businessUnitPrice(BizSupplyReturnProduct sourceProduct, BizSupplyReturnBatch row,
                                         Map<Long, BigDecimal> entryUnitPriceByProductRowId) {
        if (sourceProduct.getUnitPrice() != null) {
            return sourceProduct.getUnitPrice();
        }
        if (!Objects.equals(row.getBillType(), BizSourceBillTypeEnum.PRODUCTION_RETURN_ORDER.getValue())) {
            throw invalid();
        }
        return entryUnitPriceByProductRowId.getOrDefault(row.getInboundBillProductId(), BigDecimal.ZERO);
    }

    /**
     * 加载生产退货批次行引用的原生产入库产品行本位币单价。
     *
     * <p>生产退货不再使用废弃的生产订单单价，查询统一返回空值并从原入库取本位币单价；
     * 入库单价也缺失时不进入映射，业务金额按 0 参与。采购退货(42)不触发本查询。</p>
     *
     * @param rows           退货批次行
     * @param sourceProducts 退货单产品行（含采购本位币单价）
     * @return 原生产入库产品行 id -> 入库单价
     */
    private Map<Long, BigDecimal> loadProductionEntryUnitPrices(List<BizSupplyReturnBatch> rows,
                                                                Map<Long, BizSupplyReturnProduct> sourceProducts) {
        List<Long> entryProductRowIds = rows.stream()
                .filter(row -> Objects.equals(row.getBillType(), BizSourceBillTypeEnum.PRODUCTION_RETURN_ORDER.getValue())
                        && sourceProducts.containsKey(row.getProductId())
                        && sourceProducts.get(row.getProductId()).getUnitPrice() == null)
                .map(BizSupplyReturnBatch::getInboundBillProductId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (entryProductRowIds.isEmpty()) {
            return Map.of();
        }
        return productionEntryProductService.listByIds(entryProductRowIds).stream()
                .filter(item -> item.getEntryUnitPrice() != null)
                .collect(Collectors.toMap(PmProductionEntryProduct::getId,
                        PmProductionEntryProduct::getEntryUnitPrice));
    }

    private ServiceException invalid() {
        return new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
    }

    /**
     * 一次结转产出的成本事件命令与双账结转结果。
     *
     * @param command 成本事件命令
     * @param result 双账结转结果
     */
    private record CostOutcome(CostEventCommand command, CostSettlementResult result) {
    }

}
