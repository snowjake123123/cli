package com.huake.erp.wms.migration.model;

import java.util.Map;

/**
 * 单行业务字段的原值与目标值，用于批量 CAS。
 *
 * @param before 写入前完整快照
 * @param after  已核实来源的目标字段
 * @author kimi0614
 * @since 2026-10-15
 */
public record DocumentRepairChange(Map<String, Object> before, Map<String, Object> after) {
}
