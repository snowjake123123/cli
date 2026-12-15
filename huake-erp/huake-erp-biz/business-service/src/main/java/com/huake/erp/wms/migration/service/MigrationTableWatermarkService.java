package com.huake.erp.wms.migration.service;

import com.huake.erp.wms.api.dto.migration.MigrationTableWatermarkDto;
import com.huake.erp.wms.migration.dao.MigrationTableWatermarkMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 历史迁移来源表水位采集服务。
 *
 * <p>水位只描述本次迁移读取范围，不修改业务数据。表名使用固定白名单，避免动态 SQL 引入任意表访问。</p>
 *
 * @author kimi0614
 * @since 2026-08-31
 */
@Service
@RequiredArgsConstructor
public class MigrationTableWatermarkService {

    private static final Set<String> SOURCE_TABLES = Set.of(
            "wms_inv_base", "wms_inv_ibd_record", "wms_inv_obd_record", "wms_inv_frz_record",
            "wms_inv_rls_record", "wms_inv_bd_record", "wms_inv_relation_order", "wms_outbound_delivery_base",
            "wms_outbound_delivery_product", "wms_packing_base", "wms_packing_product", "wms_sale_return_entry",
            "wms_sale_return_entry_product", "wms_return_outbound_delivery", "wms_return_outbound_delivery_product",
            "wms_transfer_in_order", "wms_transfer_out_order", "wms_transfer_in_product_detail",
            "wms_transfer_out_product_detail", "wms_other_in_order", "wms_other_in_product", "wms_other_out_order",
            "wms_other_out_product", "pm_production_requisition", "pm_production_requisition_material",
            "pm_production_return_entry", "pm_production_return_entry_product", "pm_production_entry",
            "pm_production_entry_product", "pm_outsourcing_order", "pm_outsourcing_order_material",
            "pm_outsourcing_entry", "pm_outsourcing_entry_product", "biz_product_spu_snapshot",
            "biz_product_sku_snapshot", "pd_info_spu", "pd_info_sku", "pd_info_inventory", "sys_warehouse",
            "sys_warehouse_position", "wms_legacy_system_batch", "wms_legacy_batch_detail");

    private final MigrationTableWatermarkMapper watermarkMapper;

    /**
     * 按迁移截止时间采集所有来源表水位。
     *
     * @param cutoffAt          来源截止时间
     * @param snapshotReference 快照或备份引用
     * @return 固定排序的水位清单
     */
    public List<MigrationTableWatermarkDto> capture(LocalDateTime cutoffAt, String snapshotReference) {
        List<MigrationTableWatermarkDto> result = new ArrayList<>();
        for (String table : SOURCE_TABLES.stream().sorted().toList()) {
            if (!tableExists(table)) {
                continue;
            }
            String primaryKey = primaryKey(table);
            if (primaryKey == null) {
                continue;
            }
            boolean hasCreateTime = hasColumn(table, "create_time");
            Map<String, Object> aggregate = watermarkMapper.aggregate(table, primaryKey, hasCreateTime, cutoffAt);
            Long count = ((Number) aggregate.get("physicalRecordCount")).longValue();
            String min = String.valueOf(aggregate.get("minPrimaryKey"));
            String max = String.valueOf(aggregate.get("maxPrimaryKey"));
            String metadata = table + "|" + primaryKey + "|" + min + "|" + max + "|" + count;
            MigrationTableWatermarkDto watermark = new MigrationTableWatermarkDto();
            watermark.setSourceTable(table);
            watermark.setMinPrimaryKey(min);
            watermark.setMaxPrimaryKey(max);
            watermark.setPhysicalRecordCount(count == null ? 0L : count);
            watermark.setQuantityDigest(sha256(metadata));
            watermark.setTableDigest(sha256(metadata));
            watermark.setSnapshotOrBackupReference(snapshotReference);
            result.add(watermark);
        }
        if (result.isEmpty()) {
            throw new IllegalStateException("MIGRATION_TABLE_WATERMARK_EMPTY");
        }
        return result;
    }

    private boolean tableExists(String table) {
        Integer count = watermarkMapper.countTable(table);
        return count != null && count > 0;
    }

    private String primaryKey(String table) {
        return watermarkMapper.selectPrimaryKey(table);
    }

    private boolean hasColumn(String table, String column) {
        Integer count = watermarkMapper.countColumn(table, column);
        return count != null && count > 0;
    }

    private String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(digest.length * 2);
            for (byte item : digest) {
                hex.append(String.format("%02x", item));
            }
            return "sha256:" + hex;
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("MIGRATION_WATERMARK_DIGEST_UNAVAILABLE", exception);
        }
    }
}
