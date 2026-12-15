package com.huake.erp.wms.service.inv;

import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.wms.dao.WmsEntryPositionSelMapper;
import com.huake.erp.wms.dao.WmsOtherInPositionSelMapper;
import com.huake.erp.wms.entity.WmsEntryBase;
import com.huake.erp.wms.entity.WmsEntryPositionSel;
import com.huake.erp.wms.entity.WmsEntryProduct;
import com.huake.erp.wms.vo.resp.WmsActualReceiptPositionRespVo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * WMS 实际入库仓位批次持久化测试。
 *
 * @author kimi0614
 * @since 2026-08-14
 */
@ExtendWith(MockitoExtension.class)
class WmsActualReceiptPositionPersistenceServiceTest {

    @Mock
    private WmsActualReceiptPositionAssembler wmsActualReceiptPositionAssembler;
    @Mock
    private WmsEntryPositionSelMapper wmsEntryPositionSelMapper;
    @Mock
    private WmsOtherInPositionSelMapper wmsOtherInPositionSelMapper;
    @Captor
    private ArgumentCaptor<List<WmsEntryPositionSel>> purchasePositionsCaptor;
    @InjectMocks
    private WmsActualReceiptPositionPersistenceService persistenceService;

    @Test
    void shouldReplacePurchaseDraftPositionWithCompleteWmsReceiptSnapshot() {
        WmsEntryBase entry = entry();
        WmsEntryProduct product = product();
        when(wmsActualReceiptPositionAssembler.queryNetPositionsWithFrozenOverLines(any()))
                .thenReturn(Map.of(product.getId(), List.of(actualPosition())));

        persistenceService.persistPurchase(entry, List.of(product));

        verify(wmsEntryPositionSelMapper).deleteByRelatedIds(List.of(product.getId()));
        verify(wmsEntryPositionSelMapper).insertAll(purchasePositionsCaptor.capture());
        assertThat(purchasePositionsCaptor.getValue()).singleElement().satisfies(position -> {
            assertThat(position.getOrderRelatedId()).isEqualTo(product.getId());
            assertThat(position.getTenantId()).isEqualTo(product.getTenantId());
            assertThat(position.getPositionId()).isEqualTo(301L);
            assertThat(position.getSystemBatchNo()).isEqualTo("SB-20260814-1");
            assertThat(position.getSystemBatchType()).isEqualTo(1);
            assertThat(position.getExternalBatchNo()).isEqualTo("EXT-1");
            assertThat(position.getProductionDate()).isEqualTo(LocalDate.of(2026, 8, 1));
            assertThat(position.getExpiryDate()).isEqualTo(LocalDate.of(2027, 8, 1));
            assertThat(position.getCount()).isEqualByComparingTo("8");
        });
    }

    @Test
    void shouldKeepDraftPositionsWhenWmsResultMissesProductLine() {
        WmsEntryBase entry = entry();
        WmsEntryProduct product = product();
        when(wmsActualReceiptPositionAssembler.queryNetPositionsWithFrozenOverLines(any()))
                .thenReturn(Collections.emptyMap());

        assertThatThrownBy(() -> persistenceService.persistPurchase(entry, List.of(product)))
                .isInstanceOf(ServiceException.class);

        verify(wmsEntryPositionSelMapper, never()).deleteByRelatedIds(any());
        verify(wmsEntryPositionSelMapper, never()).insertAll(any());
    }

    @Test
    void shouldIgnoreZeroInboundQuantityWithoutQueryingOrDeletingDraftPosition() {
        WmsEntryProduct product = product();
        product.setWarehouseEntryCount(BigDecimal.ZERO);

        persistenceService.persistPurchase(entry(), List.of(product));

        verify(wmsActualReceiptPositionAssembler, never()).queryNetPositionsWithFrozenOverLines(any());
        verify(wmsEntryPositionSelMapper, never()).deleteByRelatedIds(any());
        verify(wmsEntryPositionSelMapper, never()).insertAll(any());
    }

    private WmsEntryBase entry() {
        WmsEntryBase entry = new WmsEntryBase();
        entry.setEntryId(101L);
        entry.setOrgId(1L);
        entry.setBillCode("RK-20260814-001");
        entry.setPreparedBy(9L);
        return entry;
    }

    private WmsEntryProduct product() {
        WmsEntryProduct product = new WmsEntryProduct();
        product.setId(201L);
        product.setPdId(401L);
        product.setSkuPdId(501L);
        product.setTenantId(2L);
        product.setWarehouseEntryCount(new BigDecimal("8"));
        return product;
    }

    private WmsActualReceiptPositionRespVo actualPosition() {
        WmsActualReceiptPositionRespVo position = new WmsActualReceiptPositionRespVo();
        position.setProductId(201L);
        position.setPositionId(301L);
        position.setSystemBatchNo("SB-20260814-1");
        position.setSystemBatchType(1);
        position.setExternalBatchNo("EXT-1");
        position.setProductionDate(LocalDate.of(2026, 8, 1));
        position.setExpiryDate(LocalDate.of(2027, 8, 1));
        position.setQuantity(new BigDecimal("8"));
        return position;
    }
}
