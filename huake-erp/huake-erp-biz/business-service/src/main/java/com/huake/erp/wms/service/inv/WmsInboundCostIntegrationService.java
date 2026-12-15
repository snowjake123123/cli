package com.huake.erp.wms.service.inv;

import com.huake.erp.business.util.OrgBaseCurrencyContext;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.system.entity.SysWarehouse;
import com.huake.erp.system.service.SysWarehouseService;
import com.huake.erp.wms.api.dto.ActualReceiptRespDto;
import com.huake.erp.wms.entity.WmsEntryBase;
import com.huake.erp.wms.entity.WmsEntryProduct;
import com.huake.erp.wms.internal.model.EntryConfirmResult;
import com.huake.erp.wms.service.EntryConfirmFactService;
import com.huake.erp.wms.service.inv.model.CostActualFact;
import com.huake.erp.wms.service.inv.model.CostBusinessAmountLine;
import com.huake.erp.wms.service.inv.model.CostEventCommand;
import com.huake.erp.wms.service.inv.model.CostEventType;
import com.huake.erp.wms.service.inv.model.CostExpectedLine;
import com.huake.erp.wms.service.inv.model.CostSettlementResult;
import com.huake.erp.wms.service.wms.WmsEntryRemoteService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 普通入库成本接入服务。
 *
 * <p>本服务只负责将公共入库远程确认结果转换为成本事件，成本算法统一由成本编排服务执行。</p>
 *
 * @author kimi0614
 * @since 2026-08-17
 */
@Slf4j
@Service
public class WmsInboundCostIntegrationService {

    /**
     * 冻结行金额分摊的小数位数：与 wms_inventory_cost_settlement 数量金额列及
     * validateReverseBusinessAmounts 的原值比较口径一致，多冻结行（超收拆行）分摊
     * 必须显式按该位数舍入，否则内存值与落库原值数值不等导致冲销恒被 44936 拒绝（TX-172）。
     */
    private static final int BUSINESS_AMOUNT_SCALE = 6;

    @Resource
    private WmsInventoryCostOrchestrationService costOrchestrationService;
    @Resource
    private SysWarehouseService warehouseService;
    @Resource
    private EntryConfirmFactService entryConfirmFactService;

    /**
     * 使用 WMS 唯一 operationId 结转本次普通入库成本。
     *
     * @param command       ERP 入库请求
     * @param confirmResult WMS 确认结果
     * @return 双账成本结转结果
     */
    public CostSettlementResult settle(WmsEntryRemoteService.EntryInboundCommand command,
                                       EntryConfirmResult confirmResult) {
        return settle(command, confirmResult, null);
    }

    /**
     * 使用 WMS 唯一 operationId 结转本次普通入库成本，并复用已查询的实收明细。
     *
     * <p>operationReceipts 为单据维度原始行时，从中过滤本次确认操作号的事实注入成本命令，
     * 跳过成本编排服务的远程取数；为 null 或未命中操作号时保持原远程取数语义。</p>
     *
     * @param command          ERP 入库请求
     * @param confirmResult    WMS 确认结果
     * @param operationReceipts 单据维度 WMS 实收明细原始行；null 表示未预取
     * @return 双账成本结转结果
     */
    public CostSettlementResult settle(WmsEntryRemoteService.EntryInboundCommand command,
                                       EntryConfirmResult confirmResult,
                                       List<ActualReceiptRespDto> operationReceipts) {
        if (command == null || confirmResult == null || confirmResult.getOperationId() == null) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        SysWarehouse warehouse = warehouseService.getById(command.entryBase().getWarehouseId());
        if (warehouse == null || warehouse.getWarehouseType() == null) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        String currency = baseCurrency();
        CostEventCommand costCommand = new CostEventCommand();
        costCommand.setEventType(CostEventType.INBOUND);
        costCommand.setOperationId(confirmResult.getOperationId());
        // 入库单日期只用于生成 WMS 请求，成本排序时间以后续实际事实查询返回的 WMS 时间为准。
        costCommand.setEffectiveAt(null);
        costCommand.setTenantId(command.entryBase().getTenantId());
        costCommand.setOrgId(command.entryBase().getOrgId());
        costCommand.setCurrency(currency);
        List<CostExpectedLine> expectedLines = new ArrayList<>();
        List<CostBusinessAmountLine> amountLines = new ArrayList<>();
        Map<Long, List<EntryConfirmFactService.FrozenEntryLine>> frozenByProduct =
                frozenLinesByProduct(command.entryBase().getOrgId(), command.entryBillType(),
                        command.entryBase().getEntryId());
        command.products().stream()
                .filter(product -> receivedQuantity(product).signum() > 0)
                .forEach(product -> {
                    if (product.getEntryCost() == null || product.getEntryCost().signum() < 0) {
                        throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
                    }
                    appendExpectedLines(command, product, warehouse.getWarehouseType(), product.getEntryCost(),
                            frozenByProduct.get(product.getId()), expectedLines, amountLines);
                });
        if (expectedLines.isEmpty()) {
            return new CostSettlementResult();
        }
        costCommand.setExpectedLines(expectedLines);
        costCommand.setBusinessAmountLines(amountLines);
        // 复用完成链路的单据维度实收明细：过滤本次确认操作号的事实，跳过 loadFacts 的远程查询
        if (operationReceipts != null) {
            List<ActualReceiptRespDto> operationRows = operationReceipts.stream()
                    .filter(receipt -> Objects.equals(confirmResult.getOperationId(), receipt.getOperationId()))
                    .toList();
            List<CostActualFact> actualFacts = costOrchestrationService.toCostActualFacts(operationRows);
            if (!actualFacts.isEmpty()) {
                costCommand.setActualFacts(actualFacts);
            }
        }
        log.info("开始结转普通入库成本，operationId={}，entryId={}，lineCount={}",
                confirmResult.getOperationId(), command.entryBase().getEntryId(), expectedLines.size());
        return costOrchestrationService.settleInbound(costCommand);
    }

    /**
     * 结转采购入库冲销成本；原入库业务金额按 WMS 实际冲销数量比例分摊。
     *
     * @param entry       入库单
     * @param products    入库产品行
     * @param operationId WMS 逆向操作号
     * @return 双账逆向结转结果
     */
    public CostSettlementResult settlePurchaseReverse(WmsEntryBase entry, List<WmsEntryProduct> products,
                                                      String operationId) {
        return settleOrdinaryReverse(entry, products, operationId,
                BizSourceBillTypeEnum.ENTRY_SHEET.getValue());
    }

    /**
     * 结转生产入库冲销成本；沿用原生产入库金额和 WMS 实际冲销数量。
     *
     * @param entry       入库单
     * @param products    入库产品行
     * @param operationId WMS 逆向操作号
     * @return 双账逆向结转结果
     */
    public CostSettlementResult settleProductionReverse(WmsEntryBase entry, List<WmsEntryProduct> products,
                                                        String operationId) {
        return settleOrdinaryReverse(entry, products, operationId,
                BizSourceBillTypeEnum.PRODUCTION_ENTRY_SHEET.getValue());
    }

    /**
     * 结转委外入库冲销成本；沿用原委外入库金额和 WMS 实际冲销数量。
     *
     * @param entry       入库单
     * @param products    入库产品行
     * @param operationId WMS 逆向操作号
     * @return 双账逆向结转结果
     */
    public CostSettlementResult settleOutsourcingReverse(WmsEntryBase entry, List<WmsEntryProduct> products,
                                                         String operationId) {
        return settleOrdinaryReverse(entry, products, operationId,
                BizSourceBillTypeEnum.OUTSOURCING_ENTRY_SHEET.getValue());
    }

    /**
     * 组装允许冲销的普通入库逆向成本事件。
     */
    private CostSettlementResult settleOrdinaryReverse(WmsEntryBase entry, List<WmsEntryProduct> products,
                                                       String operationId, Integer entryBillType) {
        if (entry == null || products == null || products.isEmpty() || operationId == null
                || operationId.isBlank()) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        SysWarehouse warehouse = warehouseService.getById(entry.getWarehouseId());
        if (warehouse == null || warehouse.getWarehouseType() == null) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        List<CostExpectedLine> expectedLines = new ArrayList<>();
        List<CostBusinessAmountLine> amountLines = new ArrayList<>();
        List<WmsEntryProduct> reversedProducts = products.stream()
                .filter(product -> product.getWarehouseEntryCount() != null
                        && product.getWarehouseEntryCount().signum() > 0)
                .toList();
        if (reversedProducts.isEmpty()) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        // 冲销事实按原确认冻结行携带执行行 ID，预期行按冻结行拆开发射
        Map<Long, List<EntryConfirmFactService.FrozenEntryLine>> frozenByProduct =
                frozenLinesByProduct(entry.getOrgId(), entryBillType, entry.getEntryId());
        for (WmsEntryProduct product : reversedProducts) {
            BigDecimal quantity = positive(product.getWarehouseEntryCount());
            BigDecimal entryCost = product.getEntryCost();
            if (entryCost == null || entryCost.signum() < 0) {
                throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
            }
            List<EntryConfirmFactService.FrozenEntryLine> frozenLines = frozenByProduct.get(product.getId());
            if (frozenLines == null) {
                CostExpectedLine expected = new CostExpectedLine();
                expected.setLineKey(String.valueOf(product.getId()));
                expected.setSourceLineId(0L);
                expected.setExecutionLineId(product.getId());
                expected.setPdId(product.getPdId());
                expected.setSkuPdId(product.getSkuPdId());
                expected.setWarehouseType(warehouse.getWarehouseType());
                expected.setExpectedQuantity(quantity);
                expectedLines.add(expected);
                CostBusinessAmountLine amount = new CostBusinessAmountLine();
                amount.setLineKey(expected.getLineKey());
                amount.setBusinessAmount(entryCost);
                amountLines.add(amount);
                continue;
            }
            BigDecimal allocated = BigDecimal.ZERO;
            for (int i = 0; i < frozenLines.size(); i++) {
                EntryConfirmFactService.FrozenEntryLine frozen = frozenLines.get(i);
                CostExpectedLine expected = new CostExpectedLine();
                expected.setLineKey(frozen.lineKey());
                expected.setSourceLineId(0L);
                expected.setExecutionLineId(frozen.lineId());
                expected.setPdId(product.getPdId());
                expected.setSkuPdId(product.getSkuPdId());
                expected.setWarehouseType(warehouse.getWarehouseType());
                expected.setExpectedQuantity(frozen.receivedQuantity());
                expectedLines.add(expected);
                BigDecimal amount = i == frozenLines.size() - 1 ? entryCost.subtract(allocated)
                        : entryCost.multiply(frozen.receivedQuantity())
                                .divide(quantity, BUSINESS_AMOUNT_SCALE, RoundingMode.HALF_UP);
                allocated = allocated.add(amount);
                CostBusinessAmountLine amountLine = new CostBusinessAmountLine();
                amountLine.setLineKey(frozen.lineKey());
                amountLine.setBusinessAmount(amount);
                amountLines.add(amountLine);
            }
        }
        CostEventCommand command = new CostEventCommand();
        command.setEventType(CostEventType.REVERSE_INBOUND);
        command.setOperationId(operationId);
        command.setExpectedLines(expectedLines);
        command.setBusinessAmountLines(amountLines);
        command.setCurrency(baseCurrency());
        command.setTenantId(entry.getTenantId());
        command.setOrgId(entry.getOrgId());
        return costOrchestrationService.settleReverse(command);
    }

    private BigDecimal positive(BigDecimal quantity) {
        if (quantity == null || quantity.signum() <= 0) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        return quantity;
    }

    private Long sourceLineId(WmsEntryRemoteService.EntryInboundCommand command, Long executionLineId) {
        if (command.sourceContext() == null || command.sourceContext().sourceLineByExecutionLine() == null) {
            return 0L;
        }
        return Objects.requireNonNullElse(command.sourceContext().sourceLineByExecutionLine().get(executionLineId), 0L);
    }

    /**
     * 按确认冻结行生成产品行的成本预期行与金额行。
     *
     * <p>超量入库确认冻结时拆成"计划内 + 超量"两条实收行，超量行是合成行 ID；
     * 成本事实按执行行 ID 严格匹配预期行，因此预期行与金额行都按冻结行拆开发射，
     * 金额按数量比例分摊、末行兜底差额。无冻结记录的单据按原单行发射。</p>
     */
    private void appendExpectedLines(WmsEntryRemoteService.EntryInboundCommand command, WmsEntryProduct product,
                                     Integer warehouseType, BigDecimal entryCost,
                                     List<EntryConfirmFactService.FrozenEntryLine> frozenLines,
                                     List<CostExpectedLine> expectedLines, List<CostBusinessAmountLine> amountLines) {
        if (frozenLines == null) {
            CostExpectedLine expected = new CostExpectedLine();
            expected.setLineKey(String.valueOf(product.getId()));
            expected.setSourceLineId(sourceLineId(command, product.getId()));
            expected.setExecutionLineId(product.getId());
            expected.setPdId(product.getPdId());
            expected.setSkuPdId(product.getSkuPdId());
            expected.setWarehouseType(warehouseType);
            expected.setExpectedQuantity(receivedQuantity(product));
            expectedLines.add(expected);
            CostBusinessAmountLine amount = new CostBusinessAmountLine();
            amount.setLineKey(expected.getLineKey());
            amount.setBusinessAmount(entryCost);
            amountLines.add(amount);
            return;
        }
        BigDecimal totalQuantity = BigDecimal.ZERO;
        for (EntryConfirmFactService.FrozenEntryLine frozen : frozenLines) {
            totalQuantity = totalQuantity.add(frozen.receivedQuantity());
        }
        if (receivedQuantity(product).compareTo(totalQuantity) != 0) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        BigDecimal allocated = BigDecimal.ZERO;
        for (int i = 0; i < frozenLines.size(); i++) {
            EntryConfirmFactService.FrozenEntryLine frozen = frozenLines.get(i);
            CostExpectedLine expected = new CostExpectedLine();
            expected.setLineKey(frozen.lineKey());
            expected.setSourceLineId(frozen.sourceLineId() == null
                    ? sourceLineId(command, product.getId()) : frozen.sourceLineId());
            expected.setExecutionLineId(frozen.lineId());
            expected.setPdId(product.getPdId());
            expected.setSkuPdId(product.getSkuPdId());
            expected.setWarehouseType(warehouseType);
            expected.setExpectedQuantity(frozen.receivedQuantity());
            expectedLines.add(expected);
            BigDecimal amount = i == frozenLines.size() - 1 ? entryCost.subtract(allocated)
                    : entryCost.multiply(frozen.receivedQuantity())
                            .divide(totalQuantity, BUSINESS_AMOUNT_SCALE, RoundingMode.HALF_UP);
            allocated = allocated.add(amount);
            CostBusinessAmountLine amountLine = new CostBusinessAmountLine();
            amountLine.setLineKey(frozen.lineKey());
            amountLine.setBusinessAmount(amount);
            amountLines.add(amountLine);
        }
    }

    /**
     * 按实际入库产品行归并确认冻结行。
     */
    private Map<Long, List<EntryConfirmFactService.FrozenEntryLine>> frozenLinesByProduct(Long orgId,
                                                                                           Integer entryBillType,
                                                                                           Long entryId) {
        List<EntryConfirmFactService.FrozenEntryLine> frozenLines =
                entryConfirmFactService.latestConfirmedLines(orgId, entryBillType, entryId);
        Map<Long, List<EntryConfirmFactService.FrozenEntryLine>> byProduct = new LinkedHashMap<>();
        if (frozenLines == null) {
            return byProduct;
        }
        for (EntryConfirmFactService.FrozenEntryLine frozen : frozenLines) {
            byProduct.computeIfAbsent(frozen.productId(), key -> new ArrayList<>()).add(frozen);
        }
        return byProduct;
    }

    private BigDecimal receivedQuantity(WmsEntryProduct product) {
        return Objects.requireNonNullElse(product.getWarehouseEntryCount(), BigDecimal.ZERO);
    }

    private String baseCurrency() {
        // GGXM-2285：成本以组织本位币计价，随本位币切换（原固定查 CNY 币别资料）
        return OrgBaseCurrencyContext.currentBaseCurrency();
    }
}
