package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.huake.erp.wms.api.dto.migration.MigrationCostResultSealRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationInboundSourceDto;
import com.huake.erp.wms.api.dto.migration.MigrationOutboundSourceDto;
import com.huake.erp.wms.migration.dao.WmsMigrationBatchMapper;
import com.huake.erp.wms.migration.dao.WmsMigrationSourceFragmentMapper;
import com.huake.erp.wms.migration.entity.WmsMigrationBatch;
import com.huake.erp.wms.migration.entity.WmsMigrationSourceFragment;
import com.huake.erp.wms.migration.model.MigrationCostEvidence;
import com.huake.erp.wms.migration.model.MigrationCostReplayResult;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.List;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;
import java.util.Objects;


/**
 * ERP 成本回放完整编排入口。
 */
@Slf4j
@Service
public class MigrationCostOrchestrationService {

    @Resource
    private WmsMigrationBatchMapper batchMapper;

    @Resource
    private WmsMigrationSourceFragmentMapper sourceFragmentMapper;

    @Resource
    private MigrationCostFactExchangeService factExchangeService;

    @Resource
    private MigrationCostReplayService replayService;

    @Resource
    private MigrationCostResultExchangeService resultExchangeService;

    @Resource
    private MigrationCostSettlementPersistenceService settlementPersistenceService;

    @Resource
    private MigrationCostStatePersistenceService costStatePersistenceService;

    /**
     * 拉取成本事实、回放成本并将结果分片回写 WMS。
     *
     * @param batchId ERP 批次 ID
     * @return WMS 成本结果封存响应
     */
    public MigrationCostResultSealRespDto replayAndExchange(Long batchId) {
        WmsMigrationBatch batch = batchMapper.selectMigrationBatchById(batchId);
        if (batch == null) {
            throw new IllegalStateException("COST_REPLAY_BATCH_NOT_FOUND:" + batchId);
        }
        factExchangeService.fetchAll(batchId);
        MigrationCostReplayResult replay = replayService.replay(batchId,
                factExchangeService.loadFacts(batchId), loadCostEvidence(batch));
        settlementPersistenceService.persist(batch, replay.getRecords());
        costStatePersistenceService.persist(batch, replay.getRecords(), batch.getSourceCutoffAt());
        return resultExchangeService.exchange(batchId, replay);
    }

    private Map<String, MigrationCostEvidence> loadCostEvidence(WmsMigrationBatch batch) {
        List<WmsMigrationSourceFragment> fragments = sourceFragmentMapper.selectList(
                Wrappers.<WmsMigrationSourceFragment>lambdaQuery()
                        .eq(WmsMigrationSourceFragment::getMigrationBatchId, batch.getId())
                        .eq(WmsMigrationSourceFragment::getStageCode, "LEGACY_INBOUND")
                        .eq(WmsMigrationSourceFragment::getDeleteFlag, 0)
                        .orderByAsc(WmsMigrationSourceFragment::getFragmentNo));
        Map<String, MigrationCostEvidence> evidence = new HashMap<>();
        for (WmsMigrationSourceFragment fragment : fragments) {
            JSONObject root = JSON.parseObject(fragment.getPayload());
            JSONArray records = root == null ? null : root.getJSONArray("records");
            if (records == null) {
                continue;
            }
            appendInboundEvidence(fragment, records, evidence);
        }
        appendOutboundEvidence(batch, evidence);
        return evidence;
    }

    /**
     * 将旧入库来源金额加入成本证据索引。
     *
     * <p>来源身份残缺（sourceTable/sourcePrimaryKey 为空）的记录没有可登记的成本证据，
     * 跳过并记数：历史迁移的空组织分片（records 为空数组）与部分来源身份残缺行曾因
     * 此处直接抛异常导致成本回放整体中断、批次滞留 COST_PENDING（uat 2026-10-13 实测）。
     * 跳过不影响其余记录的证据登记；身份残缺行的存在由来源生成侧治理。</p>
     */
    private void appendInboundEvidence(WmsMigrationSourceFragment fragment, JSONArray records,
                                       Map<String, MigrationCostEvidence> evidence) {
        int skipped = 0;
        for (int index = 0; index < records.size(); index++) {
            MigrationInboundSourceDto source = records.getJSONObject(index).to(MigrationInboundSourceDto.class);
            if (source.getSourceTable() == null || source.getSourcePrimaryKey() == null) {
                skipped++;
                continue;
            }
            MigrationCostEvidence value = new MigrationCostEvidence();
            value.setTenantId(fragment.getTenantId());
            value.setOrgId(fragment.getOrgId());
            value.setSourceCostAmount(source.getSourceCostAmount());
            value.setDocumentCostAmount(source.getDocumentCostAmount());
            value.setUnitPrice(source.getUnitPrice());
            value.setCurrency(source.getCurrency());
            value.setModifiedBy(source.getSourceModifiedBy());
            value.setModifiedAt(source.getSourceModifiedAt());
            registerEvidence(evidence, source.getSourceTable(), source.getSourcePrimaryKey(),
                    source.getSourceSubKey(), value);
        }
        if (skipped > 0) {
            log.warn("成本证据登记跳过来源身份残缺记录，fragmentNo={}，skipped={}",
                    fragment.getFragmentNo(), skipped);
        }
    }

    /**
     * 将旧出库来源金额加入成本证据索引，覆盖出库和冲回来源键。
     */
    private void appendOutboundEvidence(WmsMigrationBatch batch,
                                        Map<String, MigrationCostEvidence> evidence) {
        List<WmsMigrationSourceFragment> fragments = sourceFragmentMapper.selectList(
                Wrappers.<WmsMigrationSourceFragment>lambdaQuery()
                        .eq(WmsMigrationSourceFragment::getMigrationBatchId, batch.getId())
                        .eq(WmsMigrationSourceFragment::getStageCode, "LEGACY_OUTBOUND")
                        .eq(WmsMigrationSourceFragment::getDeleteFlag, 0)
                        .orderByAsc(WmsMigrationSourceFragment::getFragmentNo));
        for (WmsMigrationSourceFragment fragment : fragments) {
            JSONObject root = JSON.parseObject(fragment.getPayload());
            JSONArray records = root == null ? null : root.getJSONArray("records");
            if (records == null) {
                continue;
            }
            for (int index = 0; index < records.size(); index++) {
                MigrationOutboundSourceDto source = records.getJSONObject(index).to(MigrationOutboundSourceDto.class);
                if (source.getSourceTable() == null || source.getSourcePrimaryKey() == null) {
                    throw new IllegalStateException("LEGACY_OUTBOUND_COST_SOURCE_ID_MISSING:" + fragment.getFragmentNo());
                }
                MigrationCostEvidence value = new MigrationCostEvidence();
                value.setTenantId(fragment.getTenantId());
                value.setOrgId(fragment.getOrgId());
                value.setSourceCostAmount(source.getSourceCostAmount());
                value.setDocumentCostAmount(source.getDocumentCostAmount());
                value.setUnitPrice(source.getUnitPrice());
                value.setCurrency("CNY");
                value.setModifiedBy(source.getSourceModifiedBy());
                value.setModifiedAt(source.getSourceModifiedAt());
                registerEvidence(evidence, source.getSourceTable(), source.getSourcePrimaryKey(),
                        source.getSourceSubKey(), value);
            }
        }
    }

    /**
     * 登记成本证据：同时写入完整来源键与无子键前缀键。
     *
     * <p>WMS 冻结成本事实经“来源→动作明细”映射回溯，来源键携带动作子键（如
     * REVERSE_OUTBOUND:MOVEMENT_DETAIL）；ERP 证据以来源记录本身登记，前缀键
     * 供任意动作子键的事实回退命中（TX-025）。</p>
     */
    private void registerEvidence(Map<String, MigrationCostEvidence> evidence, String table, String primaryKey,
                                  String subKey, MigrationCostEvidence value) {
        evidence.put(sourceKey(table, primaryKey, subKey), value);
        evidence.putIfAbsent(sourceKey(table, primaryKey, null), value);
    }

    private String sourceKey(String table, String primaryKey, String subKey) {
        return table + ":" + primaryKey + ":" + Objects.toString(subKey, "");
    }
}
