package com.huake.erp.pm.service.wms;

import com.huake.erp.business.util.OrgBaseCurrencyContext;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.system.entity.SysWarehouse;
import com.huake.erp.pm.entity.PmProductionReturnEntry;
import com.huake.erp.pm.entity.PmProductionReturnEntryProduct;
import com.huake.erp.system.service.SysWarehouseService;
import com.huake.erp.wms.service.inv.WmsInventoryCostOrchestrationService;
import com.huake.erp.wms.service.inv.model.CostBusinessAmountLine;
import com.huake.erp.wms.service.inv.model.CostEventCommand;
import com.huake.erp.wms.service.inv.model.CostEventType;
import com.huake.erp.wms.service.inv.model.CostExpectedLine;
import com.huake.erp.wms.service.inv.model.CostLineResult;
import com.huake.erp.wms.service.inv.model.CostSettlementResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.huake.erp.system.util.AmountUtil.divideSevenPlaces;
import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;

/**
 * 生产、委外退料入库成本接入服务。
 *
 * @author kimi0614
 * @since 2026-08-18
 */
@Slf4j
@Service
public class PmProductionReturnCostIntegrationService {

    @Resource
    private WmsInventoryCostOrchestrationService costOrchestrationService;
    @Resource
    private SysWarehouseService warehouseService;

    /**
     * 按 WMS 实际退料入库事实恢复原生产领料或委外发料成本。
     *
     * @param entry    退料入库单
     * @param products 本次实际退料产品行
     * @return 双账成本结转结果
     */
    public CostSettlementResult settle(PmProductionReturnEntry entry,
                                       List<PmProductionReturnEntryProduct> products) {
        SysWarehouse warehouse = requiredWarehouse(entry);
        List<CostExpectedLine> expectedLines = new ArrayList<>();
        List<CostBusinessAmountLine> amountLines = new ArrayList<>();
        for (PmProductionReturnEntryProduct product : products) {
            BigDecimal quantity = positiveQuantity(product);
            String lineKey = String.valueOf(product.getId());
            CostExpectedLine expected = new CostExpectedLine();
            expected.setLineKey(lineKey);
            expected.setSourceLineId(product.getSourceMaterialLineId());
            expected.setExecutionLineId(product.getId());
            expected.setPdId(product.getPdId());
            expected.setSkuPdId(product.getSkuPdId());
            expected.setWarehouseType(warehouse.getWarehouseType());
            expected.setExpectedQuantity(quantity);
            expectedLines.add(expected);

            CostBusinessAmountLine amount = new CostBusinessAmountLine();
            amount.setLineKey(lineKey);
            // 退料恢复原领料/发料成本，不使用退料单上的历史价格重新计价。
            amount.setBusinessAmount(BigDecimal.ZERO);
            amountLines.add(amount);
        }
        CostEventCommand command = new CostEventCommand();
        command.setEventType(CostEventType.RETURN_INBOUND);
        command.setOperationId(requiredOperationId(entry));
        command.setExpectedLines(expectedLines);
        command.setBusinessAmountLines(amountLines);
        command.setCurrency(requiredCurrency());
        command.setTenantId(entry.getTenantId());
        command.setOrgId(entry.getOrgId());
        CostSettlementResult result = costOrchestrationService.settleReturnInbound(command);
        applyCostResult(products, result);
        log.info("生产/委外退料入库成本结转完成，entryId={}，operationId={}，lineCount={}",
                entry.getEntryId(), command.getOperationId(), expectedLines.size());
        return result;
    }

    /**
     * 退料入库冲销成功后，精确撤销本次退料恢复的双账成本。
     */
    public CostSettlementResult settleReverse(PmProductionReturnEntry entry,
                                              List<PmProductionReturnEntryProduct> products,
                                              String reverseOperationId) {
        SysWarehouse warehouse = requiredWarehouse(entry);
        List<CostExpectedLine> expectedLines = new ArrayList<>();
        List<CostBusinessAmountLine> amountLines = new ArrayList<>();
        for (PmProductionReturnEntryProduct product : products) {
            BigDecimal quantity = positiveQuantity(product);
            CostExpectedLine expected = new CostExpectedLine();
            expected.setLineKey(String.valueOf(product.getId()));
            expected.setSourceLineId(product.getSourceMaterialLineId());
            expected.setExecutionLineId(product.getId());
            expected.setPdId(product.getPdId());
            expected.setSkuPdId(product.getSkuPdId());
            expected.setWarehouseType(warehouse.getWarehouseType());
            expected.setExpectedQuantity(quantity);
            expectedLines.add(expected);

            CostBusinessAmountLine amount = new CostBusinessAmountLine();
            amount.setLineKey(expected.getLineKey());
            amount.setBusinessAmount(BigDecimal.ZERO);
            amountLines.add(amount);
        }
        if (reverseOperationId == null || reverseOperationId.isBlank() || expectedLines.isEmpty()) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        CostEventCommand command = new CostEventCommand();
        command.setEventType(CostEventType.REVERSE_INBOUND);
        command.setOperationId(reverseOperationId);
        command.setExpectedLines(expectedLines);
        command.setBusinessAmountLines(amountLines);
        command.setCurrency(requiredCurrency());
        command.setTenantId(entry.getTenantId());
        command.setOrgId(entry.getOrgId());
        CostSettlementResult result = costOrchestrationService.settleReverse(command);
        log.info("生产/委外退料入库成本冲销完成，entryId={}，operationId={}，lineCount={}",
                entry.getEntryId(), reverseOperationId, expectedLines.size());
        return result;
    }

    private void applyCostResult(List<PmProductionReturnEntryProduct> products, CostSettlementResult result) {
        if (result == null || result.getLineCostResults() == null) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        Map<String, CostLineResult> resultMap = result.getLineCostResults().stream()
                .collect(Collectors.toMap(CostLineResult::getLineKey, Function.identity(), (left, right) -> {
                    throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
                }));
        for (PmProductionReturnEntryProduct product : products) {
            CostLineResult line = resultMap.get(String.valueOf(product.getId()));
            BigDecimal quantity = positiveQuantity(product);
            if (line == null || line.getQuantity() == null || line.getSelectedAmount() == null
                    || line.getQuantity().compareTo(quantity) != 0) {
                throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
            }
            product.setEntryCost(settingAmountFormat(line.getSelectedAmount()));
            product.setEntryUnitPrice(settingAmountFormat(divideSevenPlaces(line.getSelectedAmount(), quantity)));
        }
    }

    private SysWarehouse requiredWarehouse(PmProductionReturnEntry entry) {
        SysWarehouse warehouse = warehouseService.getById(entry.getWarehouseId());
        if (warehouse == null || warehouse.getWarehouseType() == null) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        return warehouse;
    }

    private BigDecimal positiveQuantity(PmProductionReturnEntryProduct product) {
        BigDecimal quantity = product.getEntryCount();
        if (quantity == null || quantity.signum() <= 0 || product.getId() == null
                || product.getSourceMaterialLineId() == null || product.getPdId() == null
                || product.getSkuPdId() == null) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        return quantity;
    }

    private String requiredOperationId(PmProductionReturnEntry entry) {
        if (entry.getWmsInboundOperationId() == null || entry.getWmsInboundOperationId().isBlank()) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        return entry.getWmsInboundOperationId();
    }

    private String requiredCurrency() {
        // GGXM-2285：成本以组织本位币计价，随本位币切换（原固定查 CNY 币别资料）
        return OrgBaseCurrencyContext.currentBaseCurrency();
    }
}
