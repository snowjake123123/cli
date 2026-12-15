package com.huake.erp.wms.migration.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.wms.migration.dao.MigrationMasterDataMapper;
import com.huake.erp.wms.migration.model.MigrationMasterDataRepairCandidate;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 历史库存迁移主数据修复服务。
 *
 * @author kimi0614
 * @since 2026-08-27
 */
@Slf4j
@Service
public class MigrationMasterDataRepairService {

    private static final int WRITE_BATCH_SIZE = 500;

    @Resource
    private MigrationMasterDataMapper migrationMasterDataMapper;

    /**
     * 在短事务内补齐可唯一恢复的 SKU 和默认库存设置。
     *
     * @return 修复后用于同步到 WMS 的全量候选
     * @throws ServiceException 候选存在冲突、必填字段不足或补建后仍未闭合时抛出
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public List<MigrationMasterDataRepairCandidate> repair() {
        List<MigrationMasterDataRepairCandidate> candidates =
                migrationMasterDataMapper.selectMasterDataRepairCandidates();
        List<MigrationMasterDataRepairCandidate> pending = candidates.stream()
                .filter(MigrationMasterDataRepairCandidate::needsRepair)
                .toList();
        List<MigrationMasterDataRepairCandidate> blocking = pending.stream()
                .filter(candidate -> !candidate.isAutoRepairable())
                .toList();
        if (!blocking.isEmpty()) {
            throw new ServiceException(new ErrorCodeModel(400,
                    "历史迁移主数据存在无法唯一恢复的 SKU、产品或引用关系"));
        }
        List<MigrationMasterDataRepairCandidate> skuCandidates = pending.stream()
                .filter(candidate -> !Boolean.TRUE.equals(candidate.getSkuExists()))
                .toList();
        insertInChunks(skuCandidates, migrationMasterDataMapper::insertRecoveredSkus);
        List<MigrationMasterDataRepairCandidate> inventoryCandidates = pending.stream()
                .filter(candidate -> !Boolean.TRUE.equals(candidate.getInventoryExists()))
                .collect(Collectors.toMap(candidate -> candidate.getTenantId() + ":" + candidate.getPdId(),
                        Function.identity(), (left, right) -> left, LinkedHashMap::new))
                .values().stream()
                .toList();
        if (!inventoryCandidates.isEmpty()) {
            inventoryCandidates.forEach(candidate -> candidate.setInventoryId(IdWorker.getId()));
            insertInChunks(inventoryCandidates, migrationMasterDataMapper::insertDefaultInventories);
        }
        List<MigrationMasterDataRepairCandidate> repairedCandidates =
                migrationMasterDataMapper.selectMasterDataRepairCandidates();
        if (repairedCandidates.stream().anyMatch(MigrationMasterDataRepairCandidate::needsRepair)) {
            throw new ServiceException(new ErrorCodeModel(400,
                    "历史迁移主数据补建后仍存在未闭合的 SKU、产品或库存设置"));
        }
        log.info("历史迁移主数据修复完成，引用SKU数={}，待修复数={}，SKU补建数={}，库存设置补建数={}",
                candidates.size(), pending.size(), skuCandidates.size(), inventoryCandidates.size());
        return repairedCandidates;
    }

    private void insertInChunks(List<MigrationMasterDataRepairCandidate> candidates,
                                Function<List<MigrationMasterDataRepairCandidate>, Integer> writer) {
        for (int from = 0; from < candidates.size(); from += WRITE_BATCH_SIZE) {
            int to = Math.min(from + WRITE_BATCH_SIZE, candidates.size());
            writer.apply(candidates.subList(from, to));
        }
    }
}
