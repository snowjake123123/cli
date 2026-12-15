package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.huake.erp.wms.api.dto.migration.MigrationCostResultDto;
import com.huake.erp.wms.api.dto.migration.MigrationCostResultFragmentAcceptReqDto;
import com.huake.erp.wms.api.dto.migration.MigrationCostResultFragmentAcceptRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationCostResultSealReqDto;
import com.huake.erp.wms.api.dto.migration.MigrationCostResultSealRespDto;
import com.huake.erp.wms.migration.dao.WmsMigrationBatchMapper;
import com.huake.erp.wms.migration.dao.WmsMigrationCostFragmentMapper;
import com.huake.erp.wms.migration.entity.WmsMigrationBatch;
import com.huake.erp.wms.migration.entity.WmsMigrationCostFragment;
import com.huake.erp.wms.migration.model.MigrationCostReplayResult;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * ERP 成本结果分片生成、远程接收和封存服务。
 *
 * <p>本服务不把 WMS 调用放入 ERP 本地事务；每个分片先固化原始请求，再执行远程调用。</p>
 */
@Service
public class MigrationCostResultExchangeService {

    private static final int FRAGMENT_TYPE_RESULT = 1;
    private static final int FRAGMENT_SIZE = 200;

    @Resource
    private WmsMigrationBatchMapper batchMapper;

    @Resource
    private WmsMigrationCostFragmentMapper fragmentMapper;

    @Resource
    private MigrationCostFactPersistenceService persistenceService;

    @Resource
    private MigrationWmsGateway wmsGateway;

    @Resource
    private MigrationDigestService digestService;

    /**
     * 将回放结果按固定分片发送至 WMS，并在全部成功后封存。
     *
     * @param batchId ERP 批次 ID
     * @param replay  回放结果
     * @return WMS 成本结果封存响应
     */
    public MigrationCostResultSealRespDto exchange(Long batchId, MigrationCostReplayResult replay) {
        WmsMigrationBatch batch = batchMapper.selectMigrationBatchById(batchId);
        if (batch == null || batch.getWmsMigrationBatchId() == null
                || batch.getSourceManifestDigest() == null || replay == null || replay.getRecords() == null) {
            throw new IllegalStateException("COST_RESULT_EXCHANGE_PRECONDITION_FAILED:" + batchId);
        }
        List<MigrationCostResultDto> records = replay.getRecords();
        int fragmentCount = Math.max(1, (records.size() + FRAGMENT_SIZE - 1) / FRAGMENT_SIZE);
        List<WmsMigrationCostFragment> fragments = new ArrayList<>(fragmentCount);
        for (int index = 0; index < fragmentCount; index++) {
            int from = index * FRAGMENT_SIZE;
            int to = Math.min(records.size(), from + FRAGMENT_SIZE);
            List<MigrationCostResultDto> part = records.subList(from, to);
            long fragmentNo = index + 1L;
            WmsMigrationCostFragment fragment = prepareFragment(batch, fragmentNo, part,
                    index == fragmentCount - 1);
            fragment = persistenceService.saveFactFragment(fragment);
            fragments.add(fragment);
            if (fragment.getFragmentStatus() != null && fragment.getFragmentStatus() == 2) {
                continue;
            }
            MigrationCostResultFragmentAcceptReqDto request = JSON.parseObject(fragment.getRequestPayload(),
                    MigrationCostResultFragmentAcceptReqDto.class);
            MigrationCostResultFragmentAcceptRespDto response = wmsGateway.acceptCostResultFragment(request);
            validateResponse(batch, fragment, response);
            fragment.setRemoteFragmentId(response.getFragmentId());
            fragment.setFragmentStatus(response.getStatus());
            fragment.setAcceptedAt(response.getAcceptedAt());
            fragment.setUpdateTime(LocalDateTime.now());
            fragment.setVersion(fragment.getVersion() == null ? 1L : fragment.getVersion() + 1L);
            fragmentMapper.updateById(fragment);
        }
        // seal 摘要与 WMS aggregateDigest 逐字节同构（TX-026）：裸 toJSONString（无 MapSortField，
        // 与 WMS 侧 JSON.toJSONString(values) 行为一致）+ sha256，按本地固化结果分片聚合。
        // 键序必须确定性（TX-026）：Map.of 迭代序受 JDK/fastjson2 容器上下文影响，实测同一输入
        // 在独立 Map 与 List<Map> 场景输出键序不同；改用 LinkedHashMap 按字母序插入，
        // fastjson2 对 LinkedHashMap 尊重插入序，与 MapSortField 排序结果也一致，两侧任意组合均同构。
        List<Map<String, Object>> digestItems = fragments.stream().map(value -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("fragmentNo", value.getFragmentNo());
            item.put("payloadDigest", value.getPayloadDigest());
            item.put("recordCount", value.getRecordCount());
            return item;
        }).toList();
        String resultDigest = digestService.digestPayload(
                com.alibaba.fastjson2.JSON.toJSONString(digestItems));
        MigrationCostResultSealReqDto seal = new MigrationCostResultSealReqDto();
        // 操作号摘要入参 key 统一字符串（TX-026）。
        seal.setOperationId(digestService.stableOperationId("MIGCSEAL", Map.of(
                "batchId", batchId, "resultDigest", resultDigest)));
        seal.setMigrationBatchId(batch.getWmsMigrationBatchId());
        seal.setSourceManifestDigest(batch.getSourceManifestDigest());
        // 成本交换与执行受理同用批次全局管控身份（0/0），缺失会被 WMS @NotNull 校验拒绝。
        seal.setOrgId(batch.getOrgId());
        seal.setCostFactDigest(replay.getCostFactDigest() == null ? batch.getCostFactDigest()
                : replay.getCostFactDigest());
        seal.setCostResultFragmentCount(fragmentCount);
        seal.setCostResultDigest(resultDigest);
        seal.setRequestDigest(digestService.digestRequest(seal, "requestDigest"));
        String sealPayload = digestService.canonicalize(seal);
        batch.setCostSealOperationId(seal.getOperationId());
        batch.setCostSealRequestDigest(seal.getRequestDigest());
        batch.setCostSealRequestPayload(sealPayload);
        batch.setCostResultFragmentCount((long) fragmentCount);
        batch.setCostResultDigest(resultDigest);
        batchMapper.updateById(batch);
        MigrationCostResultSealRespDto response = wmsGateway.sealCostResults(seal);
        updateBatchAfterSeal(batch, response);
        return response;
    }

    private WmsMigrationCostFragment prepareFragment(WmsMigrationBatch batch, long fragmentNo,
                                                     List<MigrationCostResultDto> records,
                                                     boolean finalFlag) {
        JSONObject payloadObject = new JSONObject();
        payloadObject.put("records", records);
        String payload = digestService.canonicalize(payloadObject);
        WmsMigrationCostFragment fragment = fragmentMapper.selectByBatchTypeNo(
                batch.getId(), FRAGMENT_TYPE_RESULT, fragmentNo);
        if (fragment != null) {
            if (!digestService.digestPayload(payload).equalsIgnoreCase(fragment.getPayloadDigest())) {
                throw new IllegalStateException("COST_RESULT_FRAGMENT_DIGEST_CONFLICT:" + fragmentNo);
            }
            return fragment;
        }
        MigrationCostResultFragmentAcceptReqDto request = new MigrationCostResultFragmentAcceptReqDto();
        // 操作号摘要入参 key 统一字符串：Long/String 混用 key 会在 canonicalize 排序时 ClassCastException（TX-026）。
        request.setOperationId(digestService.stableOperationId("MIGCFRAG", Map.of(
                "batchId", batch.getId(), "fragmentNo", fragmentNo,
                "payloadDigest", digestService.digestPayload(payload))));
        request.setMigrationBatchId(batch.getWmsMigrationBatchId());
        request.setSourceManifestDigest(batch.getSourceManifestDigest());
        // 成本交换与执行受理同用批次全局管控身份（0/0），缺失会被 WMS @NotNull 校验拒绝。
        request.setOrgId(batch.getOrgId());
        request.setFragmentNo(fragmentNo);
        request.setFinalFragmentFlag(finalFlag);
        request.setRecordCount(records.size());
        request.setPayloadDigest(digestService.digestPayload(payload));
        request.setPayload(payload);
        request.setRequestDigest(digestService.digestRequest(request, "requestDigest"));
        fragment = new WmsMigrationCostFragment();
        fragment.setMigrationBatchId(batch.getId());
        fragment.setFragmentType(FRAGMENT_TYPE_RESULT);
        fragment.setFragmentNo(fragmentNo);
        fragment.setFinalFragmentFlag(finalFlag ? 1 : 0);
        fragment.setRecordCount(records.size());
        fragment.setOperationId(request.getOperationId());
        fragment.setRequestDigest(request.getRequestDigest());
        fragment.setRequestPayload(digestService.canonicalize(request));
        fragment.setPayloadDigest(request.getPayloadDigest());
        fragment.setPayload(payload);
        fragment.setFragmentStatus(0);
        fragment.setRemoteFragmentId(0L);
        fragment.setRetryCount(0);
        fragment.setVersion(0L);
        fragment.setDeleteFlag(0);
        fragment.setCreateTime(LocalDateTime.now());
        fragment.setUpdateTime(fragment.getCreateTime());
        fragment.setCreateBy(batch.getOperatorId());
        fragment.setUpdateBy(batch.getOperatorId());
        // 迁移控制数据固定归属全局租户，显式携带批次归属，避免动态插入省略列后被拦截器补写当前登录租户。
        fragment.setOrgId(batch.getOrgId());
        fragment.setTenantId(batch.getTenantId());
        return fragment;
    }

    private void validateResponse(WmsMigrationBatch batch, WmsMigrationCostFragment fragment,
                                  MigrationCostResultFragmentAcceptRespDto response) {
        if (response == null || !batch.getWmsMigrationBatchId().equals(response.getMigrationBatchId())
                || !fragment.getFragmentNo().equals(response.getFragmentNo())
                || !fragment.getPayloadDigest().equalsIgnoreCase(response.getPayloadDigest())
                || response.getFragmentId() == null || response.getFragmentId() <= 0
                || response.getStatus() == null || response.getAcceptedAt() == null) {
            throw new IllegalStateException("WMS_COST_RESULT_FRAGMENT_RESPONSE_INVALID:" + fragment.getFragmentNo());
        }
    }

    private void updateBatchAfterSeal(WmsMigrationBatch batch, MigrationCostResultSealRespDto response) {
        if (response == null || !batch.getWmsMigrationBatchId().equals(response.getMigrationBatchId())
                || !batch.getCostResultDigest().equalsIgnoreCase(response.getCostResultDigest())
                || response.getReceivedFragmentCount() == null || response.getReceivedFragmentCount() < 0
                || response.getReceivedFragmentCount() > batch.getCostResultFragmentCount()
                || response.getStatus() == null || response.getProcessedReferenceCount() == null
                || response.getProcessedReferenceCount() < 0 || response.getCompletedAt() == null) {
            throw new IllegalStateException("WMS_COST_RESULT_SEAL_RESPONSE_INVALID:" + batch.getId());
        }
        batch.setReceivedCostResultFragmentCount(response.getReceivedFragmentCount().longValue());
        batch.setCheckpoint("COST_RESULT_SEALED");
        batch.setCheckpointPayload(JSON.toJSONString(response));
        batch.setUpdateTime(LocalDateTime.now());
        batchMapper.update(null, new UpdateWrapper<WmsMigrationBatch>()
                .eq("id", batch.getId())
                .set("received_cost_result_fragment_count", batch.getReceivedCostResultFragmentCount())
                .set("cost_result_digest", batch.getCostResultDigest())
                .set("update_time", batch.getUpdateTime()).setSql("version = version + 1"));
    }
}
