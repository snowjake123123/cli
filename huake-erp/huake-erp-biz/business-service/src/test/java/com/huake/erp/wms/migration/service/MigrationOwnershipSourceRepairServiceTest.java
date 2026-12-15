package com.huake.erp.wms.migration.service;

import com.huake.erp.wms.api.dto.migration.InventoryRepairBatchReqDto;
import com.huake.erp.wms.migration.dao.MigrationOwnershipSourceRepairMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 原 IBD 标记核实的纯 Mock 测试，不启动应用、不连接或写入业务库。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@ExtendWith(MockitoExtension.class)
class MigrationOwnershipSourceRepairServiceTest {
    @Mock
    private MigrationOwnershipSourceRepairMapper mapper;

    @Test
    void explicitPublicMarkerWinsOverBeneficiaryAndPreservesContext() {
        Map<String, Object> evidence = source();
        evidence.put("saleOrderCode", "—");
        var result = resolve(List.of(evidence));
        assertEquals(0, result.get("originStatus"));
        for (String field : List.of("costScopeType", "orderType", "orderId", "orderLineId", "stockUpType")) {
            assertEquals(0L, result.get(field));
        }
        assertEquals(900L, result.get("targetId"));
        assertEquals(901L, result.get("receiptMovementDetailId"));
        assertEquals("SYS", result.get("systemBatchNo"));
        assertEquals(List.of(evidence), result.get("originCandidates"));
    }

    @Test
    void resolvesAllSupportedOrdersAndInboundStockUpWithoutReallocatingQuantity() {
        for (long orderType : List.of(12L, 13L, 40L)) {
            Map<String, Object> evidence = source();
            evidence.put("orderType", orderType);
            evidence.put("sourceQuantity", -2);
            evidence.put("recordStatus", 7);
            assertEquals(0, resolve(List.of(evidence)).get("originStatus"));
            assertEquals(502L, resolve(List.of(evidence)).get("orderLineId"));
        }
        for (long billType : List.of(11L, 12L, 108L, 111L)) {
            Map<String, Object> evidence = source();
            evidence.put("sourceBillType", billType);
            int expected = billType == 11 ? 1 : billType == 111 ? 5 : 2;
            assertEquals(expected, resolve(List.of(evidence)).get("stockUpType"));
        }
    }

    @Test
    void nullAndBlankMarkersNeverBecomePublicAndUnknownCodeIsInvalid() {
        Map<String, Object> missing = source();
        missing.put("saleOrderCode", null);
        assertEquals(1, resolve(List.of(missing)).get("originStatus"));
        missing.put("saleOrderCode", "  ");
        assertEquals(1, resolve(List.of(missing)).get("originStatus"));
        missing.put("saleOrderCode", "NO-SUCH-ORDER");
        missing.put("orderId", null);
        assertEquals(4, resolve(List.of(missing)).get("originStatus"));
        assertEquals(1, resolve(List.of()).get("originStatus"));
    }

    @Test
    void everyIdentityDimensionIsExplicitlyChecked() {
        for (String field : List.of("tenantId", "orgId", "pdId", "skuPdId")) {
            Map<String, Object> mismatch = source();
            mismatch.put(field, 999L);
            assertEquals(3, resolve(List.of(mismatch)).get("originStatus"));
        }
    }

    @Test
    void multipleOrdersOrRealProductLinesAreAmbiguousAndAllEvidenceSurvives() {
        Map<String, Object> first = source();
        Map<String, Object> second = source();
        second.put("orderId", 888L);
        assertEquals(2, resolve(List.of(first, second)).get("originStatus"));
        second.put("orderId", 500L);
        second.put("legacyOrderLineId", 889L);
        assertEquals(2, resolve(List.of(first, second)).get("originStatus"));
        assertEquals(0, resolve(List.of(first, first)).get("originStatus"));
        first.put("legacyOrderLineId", null);
        assertEquals(1, resolve(List.of(first)).get("originStatus"));
    }

    @Test
    void missingOrUnknownOriginalInboundSourceBlocksDedicated() {
        Map<String, Object> evidence = source();
        evidence.put("sourceBillType", null);
        assertEquals(1, resolve(List.of(evidence)).get("originStatus"));
        evidence.put("sourceBillType", 999);
        assertEquals("OWNERSHIP_INBOUND_SOURCE_UNSUPPORTED", resolve(List.of(evidence)).get("originCode"));
    }

    @Test
    void emptyDoesNotQueryAndOversizedPageIsRejected() {
        var service = new MigrationOwnershipSourceRepairService(mapper);
        assertEquals(List.of(), service.resolve(request(), List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> service.resolve(request(), IntStream.range(0, 1001).mapToObj(index -> {
                    Map<String, Object> row = origin();
                    row.put("legacyIbdId", (long) index + 1);
                    return row;
                }).toList()));
        assertThrows(IllegalArgumentException.class,
                () -> service.resolve(request(), IntStream.range(0, 1001).mapToObj(index -> {
                    Map<String, Object> row = origin();
                    row.put("targetId", (long) index + 1);
                    return row;
                }).toList()));
        verifyNoInteractions(mapper);
    }

    @Test
    void repeatedMappingCandidatesDoNotExpandOneReceiptIntoOversizedPage() {
        when(mapper.sources(any(), anyList())).thenReturn(List.of(source()));
        var request = request();
        List<Map<String, Object>> mappings = IntStream.range(0, 1001).mapToObj(index -> {
            Map<String, Object> row = origin();
            row.put("mapId", (long) index + 1);
            return row;
        }).toList();
        var result = new MigrationOwnershipSourceRepairService(mapper).resolve(request, mappings);
        assertEquals(1001, result.size());
        assertEquals(1001, result.stream().map(row -> row.get("mapId")).distinct().count());
        assertEquals(0, result.get(1000).get("originStatus"));
        verify(mapper).sources(request, List.of(100L));
    }

    @Test
    void onePageUsesOneBoundedBatchQueryEvenForRepeatedIbd() {
        when(mapper.sources(any(), anyList())).thenReturn(List.of(source()));
        var request = request();
        var result = new MigrationOwnershipSourceRepairService(mapper).resolve(request, List.of(origin(), origin()));
        assertEquals(2, result.size());
        verify(mapper).sources(request, List.of(100L));
    }

    private Map<String, Object> resolve(List<Map<String, Object>> sources) {
        when(mapper.sources(any(), anyList())).thenReturn(sources);
        return new MigrationOwnershipSourceRepairService(mapper).resolve(request(), List.of(origin())).get(0);
    }

    private InventoryRepairBatchReqDto request() {
        var request = new InventoryRepairBatchReqDto();
        request.setTenantId(1L);
        request.setOrgId(2L);
        return request;
    }

    private Map<String, Object> origin() {
        return new LinkedHashMap<>(Map.of("tenantId", 1L, "orgId", 2L, "pdId", 3L, "skuPdId", 4L,
                "legacyIbdId", 100L, "targetId", 900L, "receiptMovementDetailId", 901L, "systemBatchNo", "SYS"));
    }

    private Map<String, Object> source() {
        Map<String, Object> row = new LinkedHashMap<>(origin());
        row.putAll(Map.of("ibdId", 100L, "saleOrderCode", "EO-TEST", "orderType", 13,
                "orderId", 500L, "orderLineId", 501L, "legacyOrderLineId", 502L, "sourceBillType", 11));
        return row;
    }
}
