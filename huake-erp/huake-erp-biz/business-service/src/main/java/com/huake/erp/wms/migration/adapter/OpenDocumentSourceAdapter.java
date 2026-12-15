package com.huake.erp.wms.migration.adapter;

import com.huake.erp.wms.api.dto.migration.MigrationOpenDocumentSourceDto;
import com.huake.erp.wms.migration.enums.MigrationSourceKind;
import com.huake.erp.wms.migration.model.MigrationSourceDryRunResult;
import com.huake.erp.wms.migration.model.MigrationSourceScanContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

/**
 * 未完结单据来源适配器。
 *
 * @author kimi0614
 * @since 2026-08-24
 */
@Slf4j
@Component
public class OpenDocumentSourceAdapter implements MigrationSourceStageAdapter {

    private static final String STAGE = "OPEN_DOCUMENT";

    /**
     * 读取已通过完整适配的未完结单据来源。
     *
     * <p>当前版本尚未实现各单据族的完整产品行适配。真实活动单据会在 dry-run 阻断，
     * 因此这里仅返回空集合，禁止把旧库存关系记录伪装成未完结业务单据。</p>
     *
     * @param context 来源扫描上下文
     * @param lastId  上一页游标
     * @param limit   单页数量
     * @return 当前可执行的未完结单据来源
     */
    public List<MigrationOpenDocumentSourceDto> scan(MigrationSourceScanContext context, Long lastId, Integer limit) {
        return List.of();
    }

    @Override
    public MigrationSourceKind sourceKind() {
        return MigrationSourceKind.OPEN_DOCUMENT;
    }

    @Override
    public Set<Integer> supportedBillTypes() {
        return Set.of();
    }

    @Override
    public MigrationSourceDryRunResult dryRun(MigrationSourceScanContext context) {
        MigrationSourceDryRunResult result = new MigrationSourceDryRunResult();
        result.getCandidateCounts().put("OPEN_DOCUMENT_CANDIDATES", 0L);
        return result;
    }
}

