package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 提交日志只保留实际变更行，完整证据仍留审计库；纯内存测试。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
class MigrationCostRepairLogServiceTest {
    @Test
    void projectsChangedAndInsertedRowsWithoutDroppingValues() {
        JSONObject unchanged = JSON.parseObject("{\"id\":1,\"quantity\":10,\"amount\":100}");
        JSONObject original = JSON.parseObject("{\"id\":2,\"quantity\":10,\"amount\":100}");
        JSONObject changed = JSON.parseObject("{\"id\":2,\"quantity\":7,\"amount\":70}");
        JSONObject inserted = JSON.parseObject("{\"id\":3,\"quantity\":3,\"amount\":30,\"orderId\":88}");
        var rows = new MigrationCostRepairLogService().changedRows(Map.of(1L, unchanged, 2L, original),
                List.of(new JSONObject(unchanged), changed, inserted));
        assertEquals(List.of(changed, inserted), rows);
        assertEquals(88, rows.get(1).getInteger("orderId"));
    }
}
