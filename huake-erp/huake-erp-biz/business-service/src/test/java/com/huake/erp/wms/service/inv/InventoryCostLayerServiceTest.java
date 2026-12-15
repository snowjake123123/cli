package com.huake.erp.wms.service.inv;

import com.huake.erp.wms.entity.WmsInventoryCostLayer;
import org.junit.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

public class InventoryCostLayerServiceTest {

    private final WmsInventoryCostLayerService service = new WmsInventoryCostLayerService();

    @Test
    public void shouldSelectProfitPriceByConfirmedFallbackOrder() {
        ProfitCostPriceKey exactKey = key(100L, 3, "B1");
        ProfitCostPriceKey sameTypeKey = key(100L, 3, "MISSING");
        ProfitCostPriceKey standardFallbackKey = key(200L, 3, "MISSING");
        ProfitCostPriceQueryCommand command = new ProfitCostPriceQueryCommand(1L, 2L, 3,
                List.of(exactKey, sameTypeKey, standardFallbackKey));

        List<WmsInventoryCostLayer> layers = List.of(
                layer(1L, 100L, 3, "B2", "12.00", LocalDateTime.of(2026, 8, 14, 11, 0)),
                layer(2L, 100L, 3, "B1", "8.00", LocalDateTime.of(2026, 8, 14, 10, 0)),
                layer(3L, 100L, 1, "S1", "20.00", LocalDateTime.of(2026, 8, 14, 12, 0)),
                layer(4L, 200L, 1, "S2", "15.00", LocalDateTime.of(2026, 8, 14, 9, 0)));

        Map<ProfitCostPriceKey, ProfitCostPriceResult> result = service.selectLatestProfitPrices(command, layers);

        assertEquals(new BigDecimal("8.00"), result.get(exactKey).unitCost());
        assertEquals(new BigDecimal("12.00"), result.get(sameTypeKey).unitCost());
        assertEquals(new BigDecimal("15.00"), result.get(standardFallbackKey).unitCost());
        assertEquals(Integer.valueOf(1), result.get(standardFallbackKey).matchedWarehouseType());
    }

    @Test
    public void shouldNotFallbackBeyondStandardInventory() {
        ProfitCostPriceKey key = key(300L, 1, "MISSING");
        ProfitCostPriceQueryCommand command = new ProfitCostPriceQueryCommand(1L, 2L, 1, List.of(key));

        Map<ProfitCostPriceKey, ProfitCostPriceResult> result = service.selectLatestProfitPrices(command,
                List.of(layer(1L, 300L, 3, "B1", "9.00", LocalDateTime.of(2026, 8, 14, 10, 0))));

        assertFalse(result.containsKey(key));
    }

    private ProfitCostPriceKey key(Long skuPdId, Integer warehouseType, String systemBatchNo) {
        return new ProfitCostPriceKey(skuPdId, warehouseType, systemBatchNo, 1, "E1");
    }

    private WmsInventoryCostLayer layer(Long id, Long skuPdId, Integer warehouseType, String systemBatchNo,
                                        String unitCost, LocalDateTime effectiveAt) {
        WmsInventoryCostLayer layer = new WmsInventoryCostLayer();
        layer.setId(id);
        layer.setSkuPdId(skuPdId);
        layer.setWarehouseType(warehouseType);
        layer.setSystemBatchNo(systemBatchNo);
        layer.setBatchSourceType(1);
        layer.setExternalBatchNo("E1");
        layer.setUnitCost(new BigDecimal(unitCost));
        layer.setEffectiveAt(effectiveAt);
        return layer;
    }
}
