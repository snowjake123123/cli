package com.huake.erp.wms.migration.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 迁移规范化摘要和稳定操作号测试。
 *
 * @author kimi0614
 * @since 2026-09-01
 */
class MigrationDigestServiceTest {

    private final MigrationDigestService digestService = new MigrationDigestService();

    @Test
    void canonicalizeProducesStableMapOrderAndDecimalRepresentation() {
        Map<String, Object> left = new LinkedHashMap<>();
        left.put("b", new BigDecimal("1.00"));
        left.put("a", Map.of("value", new BigDecimal("2.5000")));
        Map<String, Object> right = new LinkedHashMap<>();
        right.put("a", Map.of("value", new BigDecimal("2.5")));
        right.put("b", BigDecimal.ONE);

        assertThat(digestService.digest(left)).isEqualTo(digestService.digest(right)).hasSize(64);
    }

    @Test
    void digestRequestExcludesItsOwnDigestField() {
        Map<String, Object> first = new LinkedHashMap<>();
        first.put("requestDigest", "old");
        first.put("batchId", 1L);
        Map<String, Object> second = new LinkedHashMap<>(first);
        second.put("requestDigest", "new");

        assertThat(digestService.digestRequest(first, "requestDigest"))
                .isEqualTo(digestService.digestRequest(second, "requestDigest"));
        assertThat(digestService.digestPayload("payload")).hasSize(64);
    }

    @Test
    void stableOperationIdIsDeterministicAndValidatesPrefix() {
        String first = digestService.stableOperationId("MIG-PRE", Map.of("batch", 1L));
        String second = digestService.stableOperationId("MIG-PRE", Map.of("batch", 1L));

        assertThat(first).isEqualTo(second).startsWith("MIG-PRE:").hasSize(60);
        assertThatThrownBy(() -> digestService.stableOperationId("", Map.of()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> digestService.stableOperationId("12345678901", Map.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
