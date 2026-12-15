package com.huake.erp.wms.service.inv;

import com.huake.erp.business.util.OrgBaseCurrencyContext;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.system.entity.SysWarehouse;
import com.huake.erp.system.service.SysWarehouseService;
import com.huake.erp.wms.entity.WmsSaleReturnEntry;
import com.huake.erp.wms.entity.WmsSaleReturnEntryProduct;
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
 * 销售退货入库成本接入服务。
 *
 * @author kimi0614
 * @since 2026-08-18
 */
@Slf4j
@Service
public class WmsSaleReturnCostIntegrationService {

    @Resource
    private WmsInventoryCostOrchestrationService costOrchestrationService;
    @Resource
    private SysWarehouseService warehouseService;

    /**
     * 按 WMS 实际退货入库事实恢复原销售出库成本。
     *
     * @param entry    销售退货入库单
     * @param products 本次实际入库产品行
     * @return 双账成本结转结果
     */
    public CostSettlementResult settle(WmsSaleReturnEntry entry,
                                       List<WmsSaleReturnEntryProduct> products) {
        SysWarehouse warehouse = requiredWarehouse(entry);
        List<CostExpectedLine> expectedLines = new ArrayList<>();
        List<CostBusinessAmountLine> amountLines = new ArrayList<>();
        for (WmsSaleReturnEntryProduct product : products) {
            BigDecimal quantity = positiveQuantity(product);
            String lineKey = String.valueOf(product.getId());
            CostExpectedLine expected = new CostExpectedLine();
            expected.setLineKey(lineKey);
            expected.setSourceLineId(0L);
            expected.setExecutionLineId(product.getId());
            expected.setPdId(product.getPdId());
            expected.setSkuPdId(product.getSkuPdId());
            expected.setWarehouseType(warehouse.getWarehouseType());
            expected.setExpectedQuantity(quantity);
            expectedLines.add(expected);

            CostBusinessAmountLine amount = new CostBusinessAmountLine();
            amount.setLineKey(lineKey);
            // 退货入库不产生新的采购业务金额，成本金额由原出库成本事实恢复。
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
        log.info("销售退货入库成本结转完成，entryId={}，operationId={}，lineCount={}",
                entry.getEntryId(), command.getOperationId(), expectedLines.size());
        return result;
    }

    private void applyCostResult(List<WmsSaleReturnEntryProduct> products, CostSettlementResult result) {
        if (result == null || result.getLineCostResults() == null) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        Map<String, CostLineResult> resultMap = result.getLineCostResults().stream()
                .collect(Collectors.toMap(CostLineResult::getLineKey, Function.identity(), (left, right) -> {
                    throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
                }));
        for (WmsSaleReturnEntryProduct product : products) {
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

    private SysWarehouse requiredWarehouse(WmsSaleReturnEntry entry) {
        SysWarehouse warehouse = warehouseService.getById(entry.getWarehouseId());
        if (warehouse == null || warehouse.getWarehouseType() == null) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        return warehouse;
    }

    private BigDecimal positiveQuantity(WmsSaleReturnEntryProduct product) {
        BigDecimal quantity = product.getWarehouseEntryCount();
        if (quantity == null || quantity.signum() <= 0 || product.getId() == null
                || product.getPdId() == null || product.getSkuPdId() == null) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        return quantity;
    }

    private String requiredOperationId(WmsSaleReturnEntry entry) {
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
