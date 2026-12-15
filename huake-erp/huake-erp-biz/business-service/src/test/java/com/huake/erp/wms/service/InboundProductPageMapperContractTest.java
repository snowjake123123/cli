package com.huake.erp.wms.service;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 入库产品分页 SQL 契约测试。
 *
 * @author kimi0614
 * @since 2026-08-14
 */
class InboundProductPageMapperContractTest {

    private static final List<String> MAPPER_RESOURCES = List.of(
            "/com/huake/erp/wms/dao/mapper/WmsEntryProductMapper.xml",
            "/com/huake/erp/pm/dao/mapper/PmProductionEntryProductMapper.xml",
            "/com/huake/erp/pm/dao/mapper/PmOutsourcingEntryProductMapper.xml",
            "/com/huake/erp/wms/dao/mapper/WmsOtherInProductMapper.xml",
            "/com/huake/erp/wms/dao/mapper/WmsSaleReturnEntryProductMapper.xml");
    private static final List<String> ZERO_POSITION_MAPPER_RESOURCES = List.of(
            "/com/huake/erp/wms/dao/mapper/WmsEntryPositionSelMapper.xml",
            "/com/huake/erp/wms/dao/mapper/WmsSaleReturnEntryPositionSelMapper.xml");

    @Test
    void pageQueriesShouldNotJoinPositionOrCategoryTables() throws IOException {
        for (String resource : MAPPER_RESOURCES) {
            String pageSql = pageSql(resource);
            assertThat(pageSql).contains("order by");
            assertThat(pageSql).doesNotContain("position_sel", "pd_base_category");
        }
    }

    @Test
    void pagePositionQueriesShouldRetainZeroPositionRows() throws IOException {
        for (String resource : ZERO_POSITION_MAPPER_RESOURCES) {
            String pageSql = selectSql(resource, "selectProductPagePositions");
            assertThat(pageSql).contains("left join sys_warehouse_position");
            assertThat(pageSql).doesNotContain("inner join sys_warehouse_position");
        }
    }

    private String pageSql(String resource) throws IOException {
        return selectSql(resource, "pageByOrderId");
    }

    private String selectSql(String resource, String selectId) throws IOException {
        try (InputStream input = InboundProductPageMapperContractTest.class.getResourceAsStream(resource)) {
            assertThat(input).as("mapper resource %s", resource).isNotNull();
            String xml = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            String startTag = "<select id=\"" + selectId + "\"";
            int start = xml.indexOf(startTag);
            int end = xml.indexOf("</select>", start);
            assertThat(start).as("%s in %s", selectId, resource).isGreaterThanOrEqualTo(0);
            assertThat(end).as("%s end in %s", selectId, resource).isGreaterThan(start);
            return xml.substring(start, end).toLowerCase();
        }
    }
}
