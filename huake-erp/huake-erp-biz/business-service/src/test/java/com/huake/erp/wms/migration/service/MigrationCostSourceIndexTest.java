package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.wms.migration.model.MigrationCostRepairPlan;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.*;

/** 成本原像索引回归：重复来源必须阻塞，完整原像及写集顺序保持不变。 */
class MigrationCostSourceIndexTest {
    @Test
    void duplicateAndMissingSourcesCannotProvideCasImage() {
        MigrationCostRepairPlan plan = plan("{\"layers\":[{\"id\":1},{\"id\":1},{\"id\":1},{\"id\":2}]}");
        List<Map<String, Object>> writes = List.of(Map.of("id", 1L), Map.of("id", 2L), Map.of("id", 3L));
        var bound = MigrationCostProvenAmountPolicy.bind(plan, writes, "layers", false);
        assertNull(bound.get(0).get("cas"));
        assertEquals(2L, ((JSONObject) bound.get(1).get("cas")).getLong("id"));
        assertNull(bound.get(2).get("cas"));
        assertTrue(writes.stream().noneMatch(row -> row.containsKey("cas")));
    }

    @Test
    void insertUsesSourceIdAndPreservesDecimalImage() {
        MigrationCostRepairPlan plan = plan("{\"pools\":[{\"id\":7,\"amount\":123.456789123456789,\"version\":3}]}");
        String original = plan.getResult().getBeforePayload();
        var bound = MigrationCostProvenAmountPolicy.bind(plan,
                List.of(Map.of("sourceId", 7L, "newId", 8L)), "pools", true);
        JSONObject image = (JSONObject) bound.get(0).get("cas");
        assertEquals(new BigDecimal("123.456789123456789"), image.getBigDecimal("amount"));
        assertEquals(3, image.getInteger("version"));
        assertEquals(original, plan.getResult().getBeforePayload());
        assertFalse(bound.get(0).containsKey("id"));
    }

    @Test
    void largeGroupPreservesEveryImageAndWriteOrder() {
        List<Map<String, Object>> sources = LongStream.rangeClosed(1, 7000)
                .<Map<String, Object>>mapToObj(id -> Map.of("id", id, "version", id + 1)).toList();
        MigrationCostRepairPlan plan = plan(JSON.toJSONString(Map.of("settlements", sources)));
        List<Map<String, Object>> writes = LongStream.iterate(7000, id -> id > 0, id -> id - 1)
                .<Map<String, Object>>mapToObj(id -> Map.of("id", id)).toList();
        var bound = MigrationCostProvenAmountPolicy.bind(plan, writes, "settlements", false);
        assertEquals(writes.size(), bound.size());
        for (int i = 0; i < writes.size(); i++) {
            Long id = (Long) writes.get(i).get("id");
            assertEquals(id, bound.get(i).get("id"));
            JSONObject image = (JSONObject) bound.get(i).get("cas");
            assertEquals(id, image.getLong("id"));
            assertEquals(id + 1, image.getLong("version"));
        }
    }

    @Test
    void indexesKeepTablesSeparateAndRejectDuplicateNullIds() {
        JSONObject before = JSON.parseObject("{\"layers\":[{\"id\":1},{},{},{}],\"pools\":[{\"id\":1,\"version\":9}]}");
        var layers = MigrationCostProvenAmountPolicy.uniqueSources(before, "layers");
        assertFalse(layers.containsKey(null));
        assertEquals(1, layers.size());
        assertEquals(9, MigrationCostProvenAmountPolicy.uniqueSources(before, "pools").get(1L).getInteger("version"));
        assertTrue(MigrationCostProvenAmountPolicy.uniqueSources(before, "missing").isEmpty());
    }

    private MigrationCostRepairPlan plan(String before) {
        MigrationCostRepairPlan plan = new MigrationCostRepairPlan();
        plan.getResult().setBeforePayload(before);
        return plan;
    }
}
