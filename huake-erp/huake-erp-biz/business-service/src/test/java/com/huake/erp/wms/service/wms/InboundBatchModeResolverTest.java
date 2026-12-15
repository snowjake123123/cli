package com.huake.erp.wms.service.wms;

import com.huake.erp.wms.api.enums.InboundBatchResolveMode;
import com.huake.erp.wms.entity.WmsEntryBase;
import com.huake.erp.wms.enums.WmsEntrySplitReasonEnum;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class InboundBatchModeResolverTest {

    private final InboundBatchModeResolver resolver = new InboundBatchModeResolver();

    @Test
    void qualitySplitCreatesOwnBatch() {
        // 2026-09-28 起 TX-097 继承契约下线：质检拆分单（次品/赠品）不再继承父实收批次，改由 WMS 新建系统批次
        WmsEntryBase gift = new WmsEntryBase();
        gift.setSourceEntryId(1L);
        gift.setSplitReason(WmsEntrySplitReasonEnum.QUALITY_GIFT.name());
        assertEquals(InboundBatchResolveMode.CREATE.getCode(), resolver.resolve(gift, 1));

        WmsEntryBase defective = new WmsEntryBase();
        defective.setSourceEntryId(1L);
        defective.setSplitReason(WmsEntrySplitReasonEnum.QUALITY_DEFECTIVE.name());
        assertEquals(InboundBatchResolveMode.CREATE.getCode(), resolver.resolve(defective, 1));
    }

    @Test
    void generatedStandardStillCreatesBatch() {
        WmsEntryBase entry = new WmsEntryBase();
        entry.setSourceEntryId(1L);
        entry.setSplitReason(WmsEntrySplitReasonEnum.REMAINING_STANDARD.name());

        assertEquals(InboundBatchResolveMode.CREATE.getCode(), resolver.resolve(entry, 1));
    }

    @Test
    void inventoryProfitAndReturnUseDedicatedInheritance() {
        WmsEntryBase entry = new WmsEntryBase();

        assertEquals(InboundBatchResolveMode.INHERIT_EXISTING_INVENTORY.getCode(),
                resolver.resolve(entry, WmsEntryRemoteService.RECEIPT_CATEGORY_INVENTORY_PROFIT));
        assertEquals(InboundBatchResolveMode.INHERIT_OUTBOUND_SHIPMENT.getCode(), resolver.resolve(entry, 4));
    }
}
