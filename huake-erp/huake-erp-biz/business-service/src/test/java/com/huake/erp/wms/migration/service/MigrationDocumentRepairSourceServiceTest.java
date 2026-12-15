package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.wms.api.dto.ActualReceiptRespDto;
import com.huake.erp.wms.api.dto.AllocatedInventoryRespDto;
import com.huake.erp.wms.api.dto.ExternalBatchSystemBatchDto;
import com.huake.erp.wms.migration.entity.InventoryRepairTask;
import com.huake.erp.wms.migration.model.DocumentRepairDiagnosticException;
import com.huake.erp.wms.service.inv.WmsActualReceiptPositionAssembler;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.when;

/**
 * 实收来源净量和反向事实的计算测试，Mapper 和 WMS 都不真实调用。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@ExtendWith(MockitoExtension.class)
class MigrationDocumentRepairSourceServiceTest {
    @Mock
    private WmsInvRemoteQueryService queries;
    @Mock
    private WmsActualReceiptPositionAssembler assembler;

    @Test
    void receiptAndReverseAggregateNetQuantityByFullIdentity() {
        when(assembler.queryActualReceipts(any())).thenReturn(List.of(fact(3, "7", "A"), fact(4, "2", "A")));
        var result = query();
        assertEquals(1, result.size());
        assertEquals(new BigDecimal("5"), result.get(0).get("quantity"));
        assertEquals("A", result.get(0).get("receiptBatchKey"));
    }

    @Test
    void zeroNetReceiptIsExcluded() {
        when(assembler.queryActualReceipts(any())).thenReturn(List.of(fact(3, "2", "A"), fact(4, "2", "A")));
        assertEquals(0, query().size());
    }

    @Test
    void negativeNetReceiptIsBlocked() {
        when(assembler.queryActualReceipts(any())).thenReturn(List.of(fact(3, "1", "A"), fact(4, "2", "A")));
        assertThrows(DocumentRepairDiagnosticException.class, () -> DocumentRepairDiagnostics.requireValidSources(query()));
    }

    @Test
    void incompatibleReceiptBatchKeysAreNotArbitrarilyMerged() {
        when(assembler.queryActualReceipts(any())).thenReturn(List.of(fact(3, "1", "A"), fact(3, "2", "B")));
        IllegalStateException exception = assertThrows(DocumentRepairDiagnosticException.class,
                () -> DocumentRepairDiagnostics.requireValidSources(query()));
        assertEquals("SALE_RETURN_RECEIPT_BATCH_AMBIGUOUS", exception.getMessage());
    }

    @Test
    void sourceOrderDoesNotChangeCanonicalAuditOrLoseDuplicateFacts() {
        ActualReceiptRespDto first = fact(3, "7", "A");
        ActualReceiptRespDto reverse = fact(4, "2", "A");
        when(assembler.queryActualReceipts(any())).thenReturn(List.of(first, reverse, first))
                .thenReturn(List.of(reverse, first, first));
        var original = query();
        assertEquals(new BigDecimal("12"), original.get(0).get("quantity"));
        assertEquals(3, ((List<?>) original.get(0).get("sourceFacts")).size());
        MigrationDigestService digest = new MigrationDigestService();
        assertEquals(digest.digest(original), digest.digest(query()));
    }

    @Test
    void replacingSourceFactAtEqualNetQuantityChangesAuditDigest() {
        ActualReceiptRespDto first = fact(3, "5", "A");
        first.setOperationId("MIG-FIRST");
        ActualReceiptRespDto replaced = fact(3, "5", "A");
        replaced.setOperationId("MIG-REPLACED");
        when(assembler.queryActualReceipts(any())).thenReturn(List.of(first)).thenReturn(List.of(replaced));
        MigrationDigestService digest = new MigrationDigestService();
        assertNotEquals(digest.digest(query()), digest.digest(query()));
    }

    @Test
    void allInvalidReceiptFactsAndFieldsRemainVisibleAsBlockedEvidence() {
        ActualReceiptRespDto first = fact(9, "-1", "A");
        first.setPositionId(null);
        ActualReceiptRespDto second = fact(8, "-2", "B");
        second.setRequestKey("52");
        when(assembler.queryActualReceipts(any())).thenReturn(List.of(first, second));
        var result = query();
        var error = assertThrows(DocumentRepairDiagnosticException.class,
                () -> DocumentRepairDiagnostics.requireValidSources(result));
        assertEquals(5, error.getIssues().size());
        assertEquals(List.of("actionType", "actionType", "positionId", "quantity", "quantity"),
                error.getIssues().stream().map(issue -> issue.get("field").toString()).sorted().toList());
    }

    @Test
    void transferCollectsEveryIdentityMismatchWithRealReservationLineAnchor() {
        AllocatedInventoryRespDto allocation = new AllocatedInventoryRespDto();
        allocation.setReservationBillLineId(11L);
        allocation.setExternalBatchId(100L);
        allocation.setPdId(30L);
        allocation.setSkuPdId(40L);
        allocation.setSystemBatchNo("SYS-A");
        allocation.setExternalBatchNo("EXT-A");
        ExternalBatchSystemBatchDto batch = new ExternalBatchSystemBatchDto();
        batch.setExternalBatchId(100L);
        batch.setPdId(31L);
        batch.setSkuPdId(41L);
        batch.setSystemBatchNo("SYS-B");
        batch.setExternalBatchNo("EXT-B");
        when(queries.allocatedInventoryBatchQuery(any())).thenReturn(List.of(allocation));
        when(queries.externalBatchSystemBatchBatchQuery(anyList())).thenReturn(List.of(batch));
        InventoryRepairTask task = new InventoryRepairTask();
        task.setOrgId(20L);
        var result = new MigrationDocumentRepairSourceService(queries, assembler).transfer(task,
                Map.of("id", 1L), List.of(Map.of("skuPdId", 40L)));
        var error = assertThrows(DocumentRepairDiagnosticException.class,
                () -> DocumentRepairDiagnostics.requireValidSources(result));
        assertEquals(List.of("pdId", "skuPdId", "systemBatchNo", "externalBatchNo"),
                error.getIssues().stream().map(issue -> issue.get("field")).toList());
        assertEquals(List.of(11L, 11L, 11L, 11L), error.getIssues().stream()
                .map(issue -> new JSONObject(issue).getLong("sourceId")).toList());
    }

    private List<Map<String, Object>> query() {
        InventoryRepairTask task = new InventoryRepairTask();
        task.setOrgId(20L);
        return new MigrationDocumentRepairSourceService(queries, assembler).completed(task,
                Map.of("id", 1L, "billCode", "TEST", "createBy", 30L), List.of(Map.of("id", 51L, "pdId", 30L, "skuPdId", 40L)));
    }

    private ActualReceiptRespDto fact(int action, String amount, String key) {
        ActualReceiptRespDto row = new ActualReceiptRespDto();
        row.setFound(true);
        row.setRequestKey("51");
        row.setActionType(action);
        row.setPdId(30L);
        row.setSkuPdId(40L);
        row.setWarehouseId(50L);
        row.setPositionId(60L);
        row.setReceiptBatchKey(key);
        row.setSystemBatchNo("SYS-A");
        row.setSystemBatchType(1);
        row.setExternalBatchNo("EXT");
        row.setQuantity(new BigDecimal(amount));
        return row;
    }
}
