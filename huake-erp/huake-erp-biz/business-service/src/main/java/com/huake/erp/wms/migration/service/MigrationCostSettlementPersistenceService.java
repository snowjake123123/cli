package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.wms.api.dto.migration.MigrationCostResultDto;
import com.huake.erp.wms.migration.dao.MigrationCostSettlementMapper;
import com.huake.erp.wms.migration.entity.WmsMigrationBatch;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;

/**
 * ERP 历史成本结转结果本地物化服务。
 *
 * @author kimi0614
 * @since 2026-08-24
 */
@Service
@Slf4j
public class MigrationCostSettlementPersistenceService {

    private static final int BATCH_SIZE = 200;

    private static final int COST_METHOD_FIFO = 1;

    @Resource
    private MigrationCostSettlementMapper settlementMapper;

    @Resource
    private SysParamSettingService sysParamSettingService;

    /**
     * 将已完成回放的 FIFO/MWAM 结果幂等保存到 ERP 成本结转表。
     *
     * <p>selected_flag 与在线成本编排同口径：按记录归属组织的 COST_CAL_TYPE 参数标记
     * 选中的成本方法（true=FIFO，否则 MWAM）；全 0 会让 fms 库存对账的成本聚合查不到
     * 迁移结算行（INV_RECON_COST_QUANTITY_MISMATCH）。</p>
     *
     * @param batch   ERP 迁移批次
     * @param records 成本结果
     */
    @Transactional(rollbackFor = Exception.class)
    public void persist(WmsMigrationBatch batch, List<MigrationCostResultDto> records) {
        if (batch == null || records == null || records.isEmpty()) {
            return;
        }
        log.info("开始固化历史成本结转，batchId={}，recordCount={}", batch.getId(), records.size());
        // 1. 先校验全部来源身份，按组织分组后切有界批次；跨组织混片不能沿用首行的核算方法。
        records.forEach(this::validateSourceIdentity);
        List<List<MigrationCostResultDto>> chunks = buildOrganizationChunks(records);
        // 2. 保持同一ERP事务及每条结转原身份、数量、金额、摘要，仅校正组织选用标记。
        for (List<MigrationCostResultDto> chunk : chunks) {
            Integer selectedMethod = resolveSelectedMethod(chunk);
            settlementMapper.insertBatch(chunk, batch.getId(), batch.getOperatorId(), selectedMethod);
        }
        log.info("历史成本结转固化完成，batchId={}，recordCount={}，chunkCount={}",
                batch.getId(), records.size(), chunks.size());
    }

    /**
     * 每个写入批次只包含一个组织，同组织内保留原顺序，不修改回放结果及其摘要。
     */
    private List<List<MigrationCostResultDto>> buildOrganizationChunks(List<MigrationCostResultDto> records) {
        Map<Long, List<MigrationCostResultDto>> organizations = records.stream().collect(
                Collectors.groupingBy(this::payloadOrgId, LinkedHashMap::new, Collectors.toList()));
        List<List<MigrationCostResultDto>> chunks = new ArrayList<>();
        for (List<MigrationCostResultDto> organization : organizations.values()) {
            for (int from = 0; from < organization.size(); from += BATCH_SIZE) {
                chunks.add(organization.subList(from, Math.min(organization.size(), from + BATCH_SIZE)));
            }
        }
        return chunks;
    }

    private Integer resolveSelectedMethod(List<MigrationCostResultDto> chunk) {
        for (MigrationCostResultDto record : chunk) {
            Long orgId = payloadOrgId(record);
            if (orgId == null) {
                continue;
            }
            return Boolean.TRUE.equals(sysParamSettingService.getBooleanValue(
                    SysParamKeyEnum.COST_CAL_TYPE, orgId)) ? COST_METHOD_FIFO : 0;
        }
        return 0;
    }

    private Long payloadOrgId(MigrationCostResultDto record) {
        var payload = record.getResultPayload() == null ? null : JSON.parseObject(record.getResultPayload());
        return payload == null ? null : payload.getLong("orgId");
    }

    private void validateSourceIdentity(MigrationCostResultDto record) {
        var payload = record.getResultPayload() == null ? null : JSON.parseObject(record.getResultPayload());
        Long tenantId = payload == null ? null : payload.getLong("tenantId");
        Long orgId = payload == null ? null : payload.getLong("orgId");
        if (tenantId == null || tenantId <= 0 || orgId == null || orgId <= 0) {
            throw new IllegalStateException("COST_RESULT_SOURCE_SCOPE_MISSING:" + record.getCostFactKey());
        }
    }
}
