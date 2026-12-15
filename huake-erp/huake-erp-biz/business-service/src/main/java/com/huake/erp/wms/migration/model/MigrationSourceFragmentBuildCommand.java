package com.huake.erp.wms.migration.model;

import java.util.List;

/**
 * ERP 来源分片构造命令。
 *
 * @param stageCode         来源阶段编码
 * @param fragmentNo        阶段内分片号
 * @param finalFragmentFlag 是否阶段最后分片
 * @param sourceCursorStart 来源游标起点
 * @param sourceCursorEnd   来源游标终点
 * @param records           阶段来源记录
 * @param childRecordCount  子记录数量
 * @param tenantId          空阶段分片所属租户；非空阶段可由记录解析
 * @param orgId             空阶段分片所属组织；非空阶段可由记录解析
 * @author kimi0614
 * @since 2026-08-24
 */
public record MigrationSourceFragmentBuildCommand(
        String stageCode,
        Long fragmentNo,
        boolean finalFragmentFlag,
        String sourceCursorStart,
        String sourceCursorEnd,
        List<?> records,
        Integer childRecordCount,
        Long tenantId,
        Long orgId) {

    /**
     * 构造可从来源记录解析 scope 的普通分片命令。
     *
     * @param stageCode         来源阶段编码
     * @param fragmentNo        阶段内分片号
     * @param finalFragmentFlag 是否阶段最后分片
     * @param sourceCursorStart 来源游标起点
     * @param sourceCursorEnd   来源游标终点
     * @param records           阶段来源记录
     * @param childRecordCount  子记录数量
     */
    public MigrationSourceFragmentBuildCommand(String stageCode, Long fragmentNo, boolean finalFragmentFlag,
                                               String sourceCursorStart, String sourceCursorEnd, List<?> records,
                                               Integer childRecordCount) {
        this(stageCode, fragmentNo, finalFragmentFlag, sourceCursorStart, sourceCursorEnd, records,
                childRecordCount, null, null);
    }
}

