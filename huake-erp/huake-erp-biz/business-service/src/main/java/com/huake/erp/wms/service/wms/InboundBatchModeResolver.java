package com.huake.erp.wms.service.wms;

import com.huake.erp.wms.api.enums.InboundBatchResolveMode;
import com.huake.erp.wms.entity.WmsEntryBase;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * ERP 入库业务到 WMS 系统批次模式的统一解析器。
 *
 * <p>2026-09-28 起质检拆分单（次品/赠品）不再继承父入库实收批次（TX-097 契约下线），
 * 与普通入库一致由 WMS 新建系统批次。</p>
 *
 * @author kimi0614
 * @since 2026-08-14
 */
@Component
public class InboundBatchModeResolver {

    public Integer resolve(WmsEntryBase entry, Integer receiptCategory) {
        if (Objects.equals(receiptCategory, WmsEntryRemoteService.RECEIPT_CATEGORY_INVENTORY_PROFIT)) {
            return InboundBatchResolveMode.INHERIT_EXISTING_INVENTORY.getCode();
        }
        if (Objects.equals(receiptCategory, 4)) {
            return InboundBatchResolveMode.INHERIT_OUTBOUND_SHIPMENT.getCode();
        }
        return InboundBatchResolveMode.CREATE.getCode();
    }
}
