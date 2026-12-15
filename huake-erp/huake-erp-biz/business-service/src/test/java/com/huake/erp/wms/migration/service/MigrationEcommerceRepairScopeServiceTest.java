package com.huake.erp.wms.migration.service;

import com.huake.erp.wms.api.dto.migration.InventoryRepairBatchReqDto;
import com.huake.erp.wms.migration.dao.MigrationEcommerceRepairScopeMapper;
import com.huake.erp.wms.migration.model.MigrationEcommerceAnchorRow;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

/**
 * 电商范围映射测试，所有查询使用Mock，不连接业务库。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@ExtendWith(MockitoExtension.class)
class MigrationEcommerceRepairScopeServiceTest {
    @Mock
    private MigrationEcommerceRepairScopeMapper mapper;
    private MigrationEcommerceRepairScopeService service;
    private InventoryRepairBatchReqDto request;

    @BeforeEach
    void setUp() {
        service = new MigrationEcommerceRepairScopeService(mapper);
        request = new InventoryRepairBatchReqDto();
        request.setTenantId(10L);
        request.setOrgId(20L);
        request.setCursorId(0L);
    }

    @Test
    void absentIdentityCannotQueryMappings() {
        request.setTenantId(null);
        assertThrows(IllegalArgumentException.class, () -> service.load(request));
    }

    @Test
    void uniqueMappingIsPassedThrough() {
        when(mapper.selectPageMappings(request)).thenReturn(List.of(row(1L, 2L, 3L)));
        var item = service.load(request).get(0);
        assertEquals(2L, item.getProductLineId());
        assertEquals(3L, item.getEckSkuLineId());
    }

    @Test
    void ambiguousProductIsRetainedAsBlockedCandidate() {
        when(mapper.selectPageMappings(request)).thenReturn(List.of(row(1L, 2L, 3L), row(1L, 4L, 3L)));
        var items = service.load(request);
        assertEquals(1, items.size());
        assertEquals(1L, items.get(0).getSkuLineId());
        assertNull(items.get(0).getProductLineId());
    }

    @Test
    void ambiguousOutboundDoesNotChooseMinimumId() {
        when(mapper.selectPageMappings(request)).thenReturn(List.of(row(1L, 2L, 3L), row(1L, 2L, 4L)));
        assertNull(service.load(request).get(0).getEckSkuLineId());
    }

    @Test
    void missingSnapshotAndProductRemainVisibleForAudit() {
        MigrationEcommerceAnchorRow row = row(1L, null, null);
        row.setSkuPdId(null);
        when(mapper.selectPageMappings(request)).thenReturn(List.of(row));
        var items = service.load(request);
        assertEquals(1, items.size());
        assertNull(items.get(0).getSkuPdId());
        assertNull(items.get(0).getProductLineId());
    }

    @Test
    void resultsAreOrderedBySkuCursorWithoutDroppingAmbiguity() {
        when(mapper.selectPageMappings(request)).thenReturn(List.of(row(5L, 2L, 3L), row(1L, 2L, 3L)));
        assertEquals(List.of(1L, 5L), service.load(request).stream().map(i -> i.getSkuLineId()).toList());
    }

    private MigrationEcommerceAnchorRow row(Long sku, Long product, Long outboundSku) {
        MigrationEcommerceAnchorRow row = new MigrationEcommerceAnchorRow();
        row.setTenantId(10L);
        row.setOrgId(20L);
        row.setOrderId(99L);
        row.setOrderType(135);
        row.setOrderCode("test");
        row.setSkuLineId(sku);
        row.setSkuPdId(40L);
        row.setProductLineId(product);
        row.setEckBillId(outboundSku == null ? null : 50L);
        row.setEckSkuLineId(outboundSku);
        return row;
    }
}
