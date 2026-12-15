package com.huake.erp.wms.migration.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.plugins.InterceptorIgnoreHelper;
import com.huake.erp.wms.migration.dao.InventoryRepairItemMapper;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 问题分类SQL绑定与租户豁免校验，不连接业务数据库。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
class InventoryRepairIssueStatsSqlTest {
    @Test
    void statisticsExpandOnlySmallPageMetadataAndBindMasterIdentity() {
        MybatisConfiguration configuration = configuration();
        String sql = configuration.getMappedStatement(InventoryRepairItemMapper.class.getName() + ".selectReasonStats")
                .getBoundSql(Map.of("masterId", 100L)).getSql().replaceAll("\\s+", "");
        assertTrue(sql.contains("JSON_TABLE(i.after_payload,'$.reasonStats[*]'"));
        assertTrue(sql.contains("i.target_id<0ANDi.status=0"));
        assertTrue(sql.contains("s.summaryObjectCount=c.scanned_count"));
        assertTrue(sql.contains("c.covered=0ANDi.target_id>0"));
        assertTrue(sql.contains("GROUPBYmode,repair_type,step,status,code"));
        assertFalse(sql.contains("$.issues[*]"));
        assertTrue(sql.contains("CONCAT('global-',?,'-%')"));
    }

    @Test
    void blockedAndFailedTotalsStaySeparateFromClassificationMultiplicity() {
        String sql = configuration().getMappedStatement(InventoryRepairItemMapper.class.getName() + ".selectModeStats")
                .getBoundSql(Map.of("masterId", 100L)).getSql().replaceAll("\\s+", "");
        assertTrue(sql.contains("SUM(i.status=3)blockedObjectCount"));
        assertTrue(sql.contains("SUM(i.status=4)failedObjectCount"));
        assertTrue(sql.contains("incompleteTaskCount"));
        assertTrue(sql.contains("scannedObjectCount"));
        InterceptorIgnoreHelper.initSqlParserInfoCache(InventoryRepairItemMapper.class);
        assertTrue(InterceptorIgnoreHelper.willIgnoreTenantLine(InventoryRepairItemMapper.class.getName() + ".selectReasonStats"));
        assertTrue(InterceptorIgnoreHelper.willIgnoreTenantLine(InventoryRepairItemMapper.class.getName() + ".selectModeStats"));
    }

    private MybatisConfiguration configuration() {
        String resource = "com/huake/erp/wms/migration/dao/mapper/InventoryRepairItemMapper.xml";
        MybatisConfiguration configuration = new MybatisConfiguration();
        try (InputStream stream = getClass().getClassLoader().getResourceAsStream(resource)) {
            new XMLMapperBuilder(stream, configuration, resource, configuration.getSqlFragments()).parse();
        } catch (Exception exception) {
            throw new IllegalStateException("Mock SQL binding failed", exception);
        }
        return configuration;
    }
}
