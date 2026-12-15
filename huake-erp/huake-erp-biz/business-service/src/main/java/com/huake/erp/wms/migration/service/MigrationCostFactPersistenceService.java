package com.huake.erp.wms.migration.service;

import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.huake.erp.wms.migration.dao.WmsMigrationBatchMapper;
import com.huake.erp.wms.migration.dao.WmsMigrationCostFragmentMapper;
import com.huake.erp.wms.migration.entity.WmsMigrationBatch;
import com.huake.erp.wms.migration.entity.WmsMigrationCostFragment;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDateTime;

/**
 * ERP 历史成本事实分片本地持久化服务。
 *
 * <p>该服务只负责本地不可变分片和批次摘要更新，不执行 WMS 远程调用，避免把远程结果包进 ERP 本地事务。</p>
 *
 * @author kimi0614
 * @since 2026-08-24
 */
@Service
public class MigrationCostFactPersistenceService {

    @Resource
    private WmsMigrationCostFragmentMapper fragmentMapper;

    @Resource
    private WmsMigrationBatchMapper batchMapper;

    /**
     * 保存成本事实分片；同一批次、类型和分片号只允许摘要一致的重复保存。
     *
     * @param fragment 成本事实分片
     * @return 已保存或复用的分片
     */
    @Transactional(rollbackFor = Exception.class)
    public WmsMigrationCostFragment saveFactFragment(WmsMigrationCostFragment fragment) {
        // 成本事实分片按 scope 独立编号（TX-024），幂等查询必须携带 scope 维度；
        // 成本结果分片为全局单序列、无 scope 归属，仍按批次+类型+分片号定位。
        WmsMigrationCostFragment existing = fragment.getScopeTenantId() == null
                ? fragmentMapper.selectByBatchTypeNo(fragment.getMigrationBatchId(),
                fragment.getFragmentType(), fragment.getFragmentNo())
                : fragmentMapper.selectByBatchTypeNoAndScope(fragment.getMigrationBatchId(),
                fragment.getFragmentType(), fragment.getScopeTenantId(),
                fragment.getScopeOrgId(), fragment.getFragmentNo());
        if (existing != null) {
            if (!fragment.getPayloadDigest().equalsIgnoreCase(existing.getPayloadDigest())
                    || !fragment.getRequestDigest().equalsIgnoreCase(existing.getRequestDigest())) {
                throw new IllegalStateException("WMS成本事实分片摘要冲突: " + fragment.getFragmentNo());
            }
            return existing;
        }
        fragmentMapper.insert(fragment);
        return fragment;
    }

    /**
     * 更新 ERP 本地批次的成本事实分片总数和摘要。
     *
     * @param batch         ERP 迁移批次
     * @param fragmentCount 成本事实分片数
     * @param digest        成本事实总摘要
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateFactSummary(WmsMigrationBatch batch, long fragmentCount, String digest) {
        LocalDateTime now = LocalDateTime.now();
        int rows = batchMapper.update(null, new UpdateWrapper<WmsMigrationBatch>()
                .eq("id", batch.getId())
                .set("cost_fact_fragment_count", fragmentCount)
                .set("cost_fact_digest", digest)
                .set("update_time", now)
                .setSql("version = version + 1"));
        if (rows != 1) {
            throw new IllegalStateException("更新ERP成本事实摘要失败: " + batch.getId());
        }
    }
}
