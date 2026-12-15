package com.huake.erp.wms.migration.service;

import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.wms.api.dto.migration.InventoryRepairScopeReqDto;
import com.huake.erp.wms.api.dto.migration.InventoryRepairScopeRespDto;
import com.huake.erp.wms.migration.client.MigrationWmsClient;
import com.huake.erp.wms.migration.dao.HistoricalInventoryRepairScopeMapper;
import com.huake.erp.wms.migration.model.InventoryRepairScope;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.TreeMap;

/**
 * 合并 ERP 与 WMS 的全库范围快照；任一端失败或超限时禁止部分启动。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class HistoricalInventoryRepairScopeService {
    private static final int PAGE_SIZE = 100;
    private static final int MAX_SCOPES = 10000;
    private final HistoricalInventoryRepairScopeMapper mapper;
    private final MigrationWmsClient wmsClient;

    /**
     * 数据库逐页读取全部范围，按租户组织合并为有界快照。
     *
     * @return 完整的范围快照；超过一万个范围或任一端异常时抛错
     */
    public List<InventoryRepairScope> listScopes() {
        long started = System.currentTimeMillis();
        // 1. 先完整发现两端范围，调用方只在成功返回后创建业务子任务。
        TreeMap<String, InventoryRepairScope> merged = new TreeMap<>();
        collectScopes(merged, false);
        collectScopes(merged, true);
        // 2. 只排序完整范围快照，不做内存分页或静默截断。
        List<InventoryRepairScope> result = new ArrayList<>(merged.values());
        result.sort(Comparator.comparing(InventoryRepairScope::getTenantId).thenComparing(InventoryRepairScope::getOrgId));
        log.info("全库补修范围发现完成 count={}, elapsedMs={}", result.size(), System.currentTimeMillis() - started);
        return result;
    }

    private void collectScopes(TreeMap<String, InventoryRepairScope> merged, boolean remote) {
        long tenantCursor = 0;
        long orgCursor = 0;
        // 按数据库页读取而非逐对象查询，每页必须严格推进游标且受总范围数上限约束。
        while (true) {
            List<InventoryRepairScope> page = remote ? remotePage(tenantCursor, orgCursor)
                    : mapper.selectScopes(tenantCursor, orgCursor, PAGE_SIZE);
            if (page == null || page.size() > PAGE_SIZE) {
                throw new IllegalStateException("REPAIR_SCOPE_PAGE_INVALID");
            }
            if (page.isEmpty()) {
                return;
            }
            for (InventoryRepairScope scope : page) {
                if (scope == null || scope.getTenantId() == null || scope.getOrgId() == null
                        || scope.getTenantId() <= 0 || scope.getOrgId() <= 0
                        || scope.getTenantId() < tenantCursor
                        || scope.getTenantId() == tenantCursor && scope.getOrgId() <= orgCursor) {
                    throw new IllegalStateException("REPAIR_SCOPE_CURSOR_INVALID");
                }
                tenantCursor = scope.getTenantId();
                orgCursor = scope.getOrgId();
                merged.put(tenantCursor + ":" + orgCursor, scope);
                if (merged.size() > MAX_SCOPES) {
                    throw new IllegalStateException("REPAIR_SCOPE_LIMIT_EXCEEDED");
                }
            }
            // 不依赖不足一页推定结束，继续请求直到数据库明确返回空页。
        }
    }

    private List<InventoryRepairScope> remotePage(long tenantCursor, long orgCursor) {
        InventoryRepairScopeReqDto request = new InventoryRepairScopeReqDto();
        request.setAfterTenantId(tenantCursor);
        request.setAfterOrgId(orgCursor);
        request.setPageSize(PAGE_SIZE);
        BaseResult<List<InventoryRepairScopeRespDto>> result = wmsClient.listInventoryRepairScopes(request);
        if (result == null || !result.isSuccess() || result.getData() == null) {
            throw new IllegalStateException("REPAIR_REMOTE_SCOPE_UNAVAILABLE");
        }
        return result.getData().stream().map(row -> {
            if (row == null) {
                throw new IllegalStateException("REPAIR_SCOPE_PAGE_INVALID");
            }
            InventoryRepairScope scope = new InventoryRepairScope();
            scope.setTenantId(row.getTenantId());
            scope.setOrgId(row.getOrgId());
            return scope;
        }).toList();
    }
}
