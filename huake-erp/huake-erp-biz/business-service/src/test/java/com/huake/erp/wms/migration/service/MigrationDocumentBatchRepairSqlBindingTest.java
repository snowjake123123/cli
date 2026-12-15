package com.huake.erp.wms.migration.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.huake.erp.wms.migration.entity.InventoryRepairTask;
import com.huake.erp.wms.migration.model.DocumentRepairChange;
import com.huake.erp.wms.vo.req.InventoryRepairSubmitReqVo;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.executor.parameter.ParameterHandler;
import org.apache.ibatis.executor.resultset.DefaultResultSetHandler;
import org.apache.ibatis.io.Resources;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.reflection.MetaObject;
import org.apache.ibatis.session.RowBounds;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.sql.Types;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 新 Mapper 的真实 MyBatis XML 参数投影和动态分支测试，不连接数据库。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
class MigrationDocumentBatchRepairSqlBindingTest {
    private static final String RESOURCE = "com/huake/erp/wms/migration/dao/mapper/MigrationDocumentBatchRepairMapper.xml";
    private static final String NAMESPACE = "com.huake.erp.wms.migration.dao.MigrationDocumentBatchRepairMapper.";
    private MybatisConfiguration configuration;

    @BeforeEach
    void setUp() throws Exception {
        configuration = new MybatisConfiguration();
        try (InputStream input = Resources.getResourceAsStream(RESOURCE)) {
            new XMLMapperBuilder(input, configuration, RESOURCE, configuration.getSqlFragments()).parse();
        }
    }

    @Test
    void allReadBranchesBindForEmptySingleAndMultipleScopesWithoutEmptyIn() {
        InventoryRepairTask task = task();
        for (List<Long> ids : List.of(List.<Long>of(), List.of(1L), List.of(1L, 2L))) {
            InventoryRepairSubmitReqVo scope = new InventoryRepairSubmitReqVo();
            scope.setBillIds(ids);
            scope.setSkuPdIds(ids);
            Map<String, Object> arguments = Map.of("task", task, "scope", scope, "ids", ids);
            for (String name : List.of("pageCompleted", "pagePending", "pageTransfer", "completedTargets", "pendingTargets",
                    "transferTargets", "returnEntries", "returnProducts", "returnSkus", "returnBatches", "transferDetails",
                    "transferDownstream", "transferDrafts", "saleScopes")) {
                BoundSql bound = configuration.getMappedStatement(NAMESPACE + name).getBoundSql(arguments);
                assertFalse(bound.getSql().matches("(?s).*IN\\s*\\(\\s*\\).*"));
                assertTrue(bound.getSql().contains("tenant_id"));
                assertTrue(bound.getSql().contains("org_id"));
                bind(bound, arguments);
            }
        }
    }

    @Test
    void allDmlBindsRealRecordAccessorsForOneAndMultipleRows() {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", 1L);
        row.put("orderId", 2L);
        row.put("billId", 3L);
        row.put("systemBatchNo", "SYS");
        DocumentRepairChange change = new DocumentRepairChange(row, new LinkedHashMap<>(row));
        for (int size : List.of(1, 2)) {
            for (String name : List.of("updateBatches", "updateProducts", "updateTransfers", "insertBatches", "insertTransfers", "deleteDrafts")) {
                Object rows = name.startsWith("update") ? size == 1 ? List.of(change) : List.of(change, change)
                        : size == 1 ? List.of(row) : List.of(row, row);
                Map<String, Object> arguments = Map.of("task", task(), "rows", rows);
                BoundSql bound = configuration.getMappedStatement(NAMESPACE + name).getBoundSql(arguments);
                assertNotNull(bound);
                bind(bound, arguments);
            }
        }
    }

    @Test
    void legacyTinyintEnumsAreProjectedNumericallyAndParentStatusThreeSurvivesMapMapping() throws Exception {
        Map<String, Object> arguments = Map.of("task", task(), "ids", List.of(1L));
        for (String name : List.of("completedTargets", "pendingTargets")) {
            String sql = configuration.getMappedStatement(NAMESPACE + name).getBoundSql(arguments).getSql().replaceAll("\\s+", " ");
            assertTrue(sql.contains("CAST(r.sale_type AS SIGNED) saleType"));
            assertTrue(sql.contains("CAST(r.source_bill_type AS SIGNED) sourceBillType"));
            assertTrue(sql.contains("CAST(r.bill_status AS SIGNED) billStatus"));
        }
        var statement = configuration.getMappedStatement(NAMESPACE + "returnBatches");
        BoundSql bound = statement.getBoundSql(arguments);
        assertTrue(bound.getSql().replaceAll("\\s+", " ").contains("CAST(r.bill_status AS SIGNED) parentStatus"));
        String scopes = configuration.getMappedStatement(NAMESPACE + "saleScopes").getBoundSql(arguments).getSql().replaceAll("\\s+", " ");
        assertTrue(scopes.contains("CAST(r.sale_type AS SIGNED) businessBillType"));
        assertTrue(scopes.contains("SELECT r.id,CAST(r.sale_type AS SIGNED),r.sale_id"));

        // Mock CAST 后的 JDBC 元数据，走真实 MyBatis Map 映射；不连接业务库。
        Statement jdbcStatement = mock(Statement.class);
        ResultSet resultSet = mock(ResultSet.class);
        ResultSetMetaData metadata = mock(ResultSetMetaData.class);
        when(jdbcStatement.getResultSet()).thenReturn(resultSet);
        when(jdbcStatement.getUpdateCount()).thenReturn(-1);
        when(resultSet.getMetaData()).thenReturn(metadata);
        when(metadata.getColumnCount()).thenReturn(1);
        when(metadata.getColumnLabel(1)).thenReturn("parentStatus");
        when(metadata.getColumnType(1)).thenReturn(Types.BIGINT);
        when(metadata.getColumnClassName(1)).thenReturn(Long.class.getName());
        when(resultSet.next()).thenReturn(true, false);
        when(resultSet.getLong("parentStatus")).thenReturn(3L);
        var handler = new DefaultResultSetHandler(mock(Executor.class), statement,
                mock(ParameterHandler.class), null, bound, RowBounds.DEFAULT);
        List<Object> mapped = handler.handleResultSets(jdbcStatement);
        assertEquals(3L, ((Map<?, ?>) mapped.get(0)).get("parentStatus"));
    }

    private void bind(BoundSql sql, Map<String, Object> arguments) {
        MetaObject values = configuration.newMetaObject(arguments);
        sql.getParameterMappings().forEach(mapping -> {
            String property = mapping.getProperty();
            if (sql.hasAdditionalParameter(property)) {
                sql.getAdditionalParameter(property);
            } else {
                values.getValue(property);
            }
        });
    }

    private InventoryRepairTask task() {
        InventoryRepairTask task = new InventoryRepairTask();
        task.setTenantId(10L);
        task.setOrgId(20L);
        task.setCreateBy(30L);
        task.setCursorId(0L);
        return task;
    }
}
