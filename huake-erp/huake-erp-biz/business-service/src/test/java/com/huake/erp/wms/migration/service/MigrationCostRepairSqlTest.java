package com.huake.erp.wms.migration.service;

import com.huake.erp.wms.api.dto.migration.InventoryRepairBatchReqDto;
import com.huake.erp.wms.migration.entity.InventoryRepairTask;
import com.huake.erp.wms.vo.req.InventoryRepairSubmitReqVo;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 正式Mapper动态SQL分支及参数绑定测试；不建立数据库连接。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
class MigrationCostRepairSqlTest {
    @Test
    void ownershipSourceSqlBindsBoundedIbdIdsAndExplicitIdentity() {
        Configuration config = new Configuration();
        String resource = "com/huake/erp/wms/migration/dao/mapper/MigrationOwnershipSourceRepairMapper.xml";
        InputStream stream = getClass().getClassLoader().getResourceAsStream(resource);
        new XMLMapperBuilder(stream, config, resource, config.getSqlFragments()).parse();
        InventoryRepairBatchReqDto request = new InventoryRepairBatchReqDto();
        request.setTenantId(10L);
        request.setOrgId(20L);
        for (List<Long> ids : List.of(List.of(1L), List.of(1L, 2L))) {
            var bound = config.getMappedStatement("com.huake.erp.wms.migration.dao.MigrationOwnershipSourceRepairMapper.sources")
                    .getBoundSql(Map.of("request", request, "ibdIds", ids));
            assertTrue(bound.getSql().contains("i.tenant_id=?"));
            assertTrue(bound.getSql().contains("v.org_id=?"));
            assertTrue(bound.getParameterMappings().size() == ids.size() + 2);
            assertFalse(bound.getSql().matches("(?s).*IN\\s*\\(\\s*\\).*"));
        }
    }

    @Test
    void previewCandidateHandlesEmptySingleAndMultipleScopes() {
        Configuration config = configuration();
        InventoryRepairSubmitReqVo scope = new InventoryRepairSubmitReqVo();
        for (List<Long> ids : List.of(List.<Long>of(), List.of(1L), List.of(1L, 2L))) {
            scope.setSkuPdIds(ids);
            scope.setBillIds(ids);
            String sql = config.getMappedStatement(namespace() + "evidencePage")
                    .getBoundSql(Map.of("task", new InventoryRepairTask(), "scope", scope)).getSql();
            assertFalse(sql.matches("(?s).*IN\\s*\\(\\s*\\).*"));
            assertTrue(sql.contains("LIMIT 100"));
            assertTrue(sql.contains("tenant_id=?"));
            assertTrue(sql.contains("org_id=?"));
        }
    }

    @Test
    void casAndInsertRenderSingleAndMultipleRows() {
        Configuration config = configuration();
        for (String statement : List.of("insertLayers", "insertPools", "updateLayers", "updatePools", "updateEvidence")) {
            for (int count : List.of(1, 2)) {
                List<Map<String, Object>> rows = count == 1 ? List.of(Map.of()) : List.of(Map.of(), Map.of());
                var bound = config.getMappedStatement(namespace() + statement)
                        .getBoundSql(Map.of("task", new InventoryRepairTask(), "rows", rows));
                assertTrue(bound.getParameterMappings().size() > 2);
                assertTrue(bound.getSql().contains("UNION ALL") == (count == 2));
                assertTrue(bound.getSql().contains("s.tenant_id=?"));
                assertTrue(bound.getSql().contains("s.org_id=?"));
            }
        }
    }

    @Test
    void frozenFactsUseBusinessScopeAndNonemptyBindings() {
        Configuration config = configuration();
        for (List<Long> ids : List.of(List.of(1L), List.of(1L, 2L))) {
            String sql = config.getMappedStatement(namespace() + "frozenFacts")
                    .getBoundSql(Map.of("task", new InventoryRepairTask(), "skuPdIds", ids)).getSql();
            assertTrue(sql.contains("JSON_TABLE"));
            assertTrue(sql.contains("f.scope_tenant_id=?"));
            assertTrue(sql.contains("f.scope_org_id=?"));
            assertFalse(sql.contains("IN ()"));
        }
    }

    private String namespace() {
        return "com.huake.erp.wms.migration.dao.MigrationCostRepairTaskMapper.";
    }

    private Configuration configuration() {
        Configuration config = new Configuration();
        String resource = "com/huake/erp/wms/migration/dao/mapper/MigrationCostRepairTaskMapper.xml";
        InputStream stream = getClass().getClassLoader().getResourceAsStream(resource);
        XMLMapperBuilder builder = new XMLMapperBuilder(stream, config, resource, config.getSqlFragments());
        builder.parse();
        return config;
    }
}
