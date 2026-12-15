package com.huake.erp.fms.service.filing;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.fms.dao.FmsTaxRefundFilingMapper;
import com.huake.erp.fms.dao.FmsTaxRefundFilingMaterialFileMapper;
import com.huake.erp.fms.dao.FmsTaxRefundFilingMaterialMapper;
import lombok.Getter;
import com.huake.erp.fms.filing.enums.FilingMaterialTypeEnum;
import com.huake.erp.fms.filing.entity.FmsTaxRefundFiling;
import com.huake.erp.fms.filing.entity.FmsTaxRefundFilingMaterial;
import com.huake.erp.fms.filing.entity.FmsTaxRefundFilingMaterialFile;
import com.huake.erp.fms.service.filing.builder.FilingMaterialTarget;
import com.huake.erp.fms.service.filing.builder.FilingMaterialTargetBuilder;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/** 将备案资料行及文件引用与来源单据对齐。 */
@Service
public class FmsTaxRefundFilingMaterialSyncService {

    static final Integer FILE_SOURCE_MANUAL = 1;
    private static final Integer FILE_SOURCE_SYNC = 2;

    static final Integer MANUAL_FLAG_LINKED = 0;
    static final Integer MANUAL_FLAG_UNLINKED = 1;

    @Resource
    private FmsTaxRefundFilingMapper filingMapper;
    @Resource
    private FmsTaxRefundFilingMaterialMapper materialMapper;
    @Resource
    private FmsTaxRefundFilingMaterialFileMapper materialFileMapper;
    @Resource
    private SysFileRelatedService sysFileRelatedService;
    /** 已实现来源关联链的资料构建器。 */
    @Resource
    private List<FilingMaterialTargetBuilder> targetBuilders;

    @Transactional(rollbackFor = Exception.class)
    public RebuildResult rebuild(String customsNo, Long orgId) {
        return reconcile(customsNo, orgId, null, Collections.emptySet(), true);
    }

    @Transactional(rollbackFor = Exception.class)
    public void sync(String customsNo, Long orgId, FilingMaterialTypeEnum type, Collection<Long> documentIds) {
        // 申报表原件可能在批次间改挂，须对齐整票的申报表资料。
        reconcile(customsNo, orgId, type,
                type == FilingMaterialTypeEnum.REFUND_SUMMARY ? Collections.emptySet() : documentIds, false);
    }

    /** 退登记时清理备案资料及其手传文件关联，文件本体继续由文件服务管理。 */
    @Transactional(rollbackFor = Exception.class)
    public void removeFilingMaterials(Long orgId, Collection<Long> filingIds) {
        List<Long> manualFileIds = materialFileMapper.selectList(new LambdaQueryWrapper<FmsTaxRefundFilingMaterialFile>()
                        .select(FmsTaxRefundFilingMaterialFile::getId)
                        .eq(FmsTaxRefundFilingMaterialFile::getOrgId, orgId)
                        .in(FmsTaxRefundFilingMaterialFile::getFilingId, filingIds)
                        .eq(FmsTaxRefundFilingMaterialFile::getFileSource, FILE_SOURCE_MANUAL)
                        .last("FOR UPDATE"))
                .stream().map(FmsTaxRefundFilingMaterialFile::getId).toList();
        sysFileRelatedService.deleteFileRelatedByObjIdsAndObjType(
                manualFileIds, FileObjTypeEnum.TAX_REFUND_FILING_MANUAL_FILE.getObjType());
        materialFileMapper.delete(new LambdaQueryWrapper<FmsTaxRefundFilingMaterialFile>()
                .eq(FmsTaxRefundFilingMaterialFile::getOrgId, orgId)
                .in(FmsTaxRefundFilingMaterialFile::getFilingId, filingIds));
        materialMapper.delete(new LambdaQueryWrapper<FmsTaxRefundFilingMaterial>()
                .eq(FmsTaxRefundFilingMaterial::getOrgId, orgId)
                .in(FmsTaxRefundFilingMaterial::getFilingId, filingIds));
    }

    /** 调用方持有备案主行锁。每类资料始终保留一个无关联单据的上传入口。 */
    List<FmsTaxRefundFilingMaterial> loadAndEnsureUnlinkedRows(FmsTaxRefundFiling filing) {
        List<FmsTaxRefundFilingMaterial> rows = new ArrayList<>(materialMapper.selectList(
                new LambdaQueryWrapper<FmsTaxRefundFilingMaterial>()
                        .eq(FmsTaxRefundFilingMaterial::getOrgId, filing.getOrgId())
                        .eq(FmsTaxRefundFilingMaterial::getFilingId, filing.getId())
                        .last("FOR UPDATE")));
        Set<Integer> existingTypes = rows.stream()
                .filter(row -> MANUAL_FLAG_UNLINKED.equals(row.getManualFlag()))
                .map(FmsTaxRefundFilingMaterial::getMaterialType)
                .collect(Collectors.toSet());
        List<FmsTaxRefundFilingMaterial> missingRows = new ArrayList<>();
        for (FilingMaterialTypeEnum type : FilingMaterialTypeEnum.values()) {
            if (existingTypes.contains(type.getValue())) {
                continue;
            }
            FmsTaxRefundFilingMaterial row = new FmsTaxRefundFilingMaterial();
            row.setId(IdWorker.getId());
            row.setTenantId(filing.getTenantId());
            row.setOrgId(filing.getOrgId());
            row.setFilingId(filing.getId());
            row.setCustomsNo(filing.getCustomsNo());
            row.setMaterialType(type.getValue());
            row.setManualFlag(MANUAL_FLAG_UNLINKED);
            row.setDeleteFlag(0);
            row.setVersion(1);
            missingRows.add(row);
        }
        if (!missingRows.isEmpty()) {
            materialMapper.insertBatchSomeColumn(missingRows);
            rows.addAll(missingRows);
        }
        return rows;
    }

    private RebuildResult reconcile(String customsNo, Long orgId, FilingMaterialTypeEnum type,
                                    Collection<Long> documentIds, boolean manualMatch) {
        if (StrUtil.isBlank(customsNo) || orgId == null) {
            return new RebuildResult();
        }
        FmsTaxRefundFiling filing = filingMapper.selectOne(new LambdaQueryWrapper<FmsTaxRefundFiling>()
                .eq(FmsTaxRefundFiling::getOrgId, orgId)
                .eq(FmsTaxRefundFiling::getCustomsNo, customsNo.trim())
                .last("FOR UPDATE"));
        if (filing == null) {
            // 票未登记(来源导入即登记),无资料可重建
            return new RebuildResult();
        }

        Map<Integer, FmsTaxRefundFilingMaterial> unlinkedRows = new HashMap<>();
        Map<String, FmsTaxRefundFilingMaterial> existingSyncRows = new LinkedHashMap<>();
        for (FmsTaxRefundFilingMaterial row : loadAndEnsureUnlinkedRows(filing)) {
            if (MANUAL_FLAG_UNLINKED.equals(row.getManualFlag())) {
                unlinkedRows.put(row.getMaterialType(), row);
            } else if ((type == null || Objects.equals(type.getValue(), row.getMaterialType()))
                    && (documentIds.isEmpty() || documentIds.contains(row.getRelatedBillId()))) {
                existingSyncRows.put(rowKey(row.getMaterialType(), row.getRelatedBillType(), row.getRelatedBillId()), row);
            }
        }
        // 匹配仅对齐来源文件，保留有效资料行上的手传文件。
        List<Long> allRowIds = existingSyncRows.values().stream()
                .map(FmsTaxRefundFilingMaterial::getId).collect(Collectors.toList());
        Map<Long, List<FmsTaxRefundFilingMaterialFile>> existingFiles = allRowIds.isEmpty()
                ? Collections.emptyMap()
                : materialFileMapper.selectList(new LambdaQueryWrapper<FmsTaxRefundFilingMaterialFile>()
                                .eq(FmsTaxRefundFilingMaterialFile::getOrgId, orgId)
                                .in(FmsTaxRefundFilingMaterialFile::getMaterialId, allRowIds).last("FOR UPDATE"))
                        .stream().collect(Collectors.groupingBy(FmsTaxRefundFilingMaterialFile::getMaterialId));

        Integer refundSummaryType = FilingMaterialTypeEnum.REFUND_SUMMARY.getValue();
        List<Long> rowScopedIds = existingSyncRows.values().stream()
                .filter(row -> !refundSummaryType.equals(row.getMaterialType()))
                .map(FmsTaxRefundFilingMaterial::getId).toList();
        Map<Long, List<FmsTaxRefundFilingMaterialFile>> removedFiles = rowScopedIds.isEmpty() ? Collections.emptyMap()
                : materialFileMapper.selectRemovedSourceFiles(orgId, rowScopedIds).stream()
                        .collect(Collectors.groupingBy(FmsTaxRefundFilingMaterialFile::getMaterialId));

        // 步骤 4:聚合各类型构建器的期望状态
        List<FilingMaterialTarget> targets = new ArrayList<>();
        for (FilingMaterialTargetBuilder builder : targetBuilders) {
            if (type != null && builder.materialType() != type) {
                continue;
            }
            for (FilingMaterialTarget target : builder.buildTargets(filing)) {
                if (documentIds.isEmpty() || documentIds.contains(target.getRelatedBillId())) {
                    targets.add(target);
                }
            }
        }
        Set<String> targetKeys = targets.stream()
                .map(target -> rowKey(target.getMaterialType(), target.getRelatedBillType(), target.getRelatedBillId()))
                .collect(Collectors.toSet());
        Set<Long> removedRefundFiles = type == null || type == FilingMaterialTypeEnum.REFUND_SUMMARY
                ? resolveRemovedRefundFiles(filing, targets, manualMatch) : Collections.emptySet();

        Date now = new Date();
        RebuildResult result = new RebuildResult();
        // 来源失效时，将手传附件引用移到同类未关联行，再删除失效的行和系统引用。
        for (Map.Entry<String, FmsTaxRefundFilingMaterial> entry : existingSyncRows.entrySet()) {
            if (!targetKeys.contains(entry.getKey())) {
                FmsTaxRefundFilingMaterial staleRow = entry.getValue();
                if (existingFiles.getOrDefault(staleRow.getId(), Collections.emptyList()).stream()
                        .anyMatch(file -> FILE_SOURCE_MANUAL.equals(file.getFileSource()))) {
                    Long unlinkedRowId = unlinkedRows.get(staleRow.getMaterialType()).getId();
                    materialFileMapper.update(null, new LambdaUpdateWrapper<FmsTaxRefundFilingMaterialFile>()
                            .eq(FmsTaxRefundFilingMaterialFile::getOrgId, orgId)
                            .eq(FmsTaxRefundFilingMaterialFile::getFilingId, filing.getId())
                            .eq(FmsTaxRefundFilingMaterialFile::getMaterialId, staleRow.getId())
                            .eq(FmsTaxRefundFilingMaterialFile::getFileSource, FILE_SOURCE_MANUAL)
                            .set(FmsTaxRefundFilingMaterialFile::getMaterialId, unlinkedRowId));
                }
                result.deletedFiles += materialFileMapper.delete(new LambdaQueryWrapper<FmsTaxRefundFilingMaterialFile>()
                        .eq(FmsTaxRefundFilingMaterialFile::getOrgId, orgId)
                        .eq(FmsTaxRefundFilingMaterialFile::getMaterialId, staleRow.getId()));
                materialMapper.deleteById(staleRow.getId());
                result.deletedRows++;
            }
        }
        // 补齐关联单据行，并按来源对齐系统引用。
        for (FilingMaterialTarget target : targets) {
            String key = rowKey(target.getMaterialType(), target.getRelatedBillType(), target.getRelatedBillId());
            FmsTaxRefundFilingMaterial row = existingSyncRows.get(key);
            if (row == null) {
                row = insertSyncRow(filing, target);
                result.insertedRows++;
            }
            List<FilingMaterialTarget.TargetFile> targetFiles = target.getFiles();
            if (refundSummaryType.equals(target.getMaterialType()) && !removedRefundFiles.isEmpty()) {
                targetFiles = targetFiles.stream().filter(file -> !removedRefundFiles.contains(file.getFileId())).toList();
            }
            alignFiles(row, targetFiles, existingFiles.getOrDefault(row.getId(), Collections.emptyList()),
                    removedFiles.getOrDefault(row.getId(), Collections.emptyList()), now, result, manualMatch);
        }
        return result;
    }

    /**
     * 单票重建结果统计(资料匹配任务的进度文案用)。
     */
    @Getter
    public static class RebuildResult {
        /** 新增同步行数 */
        private int insertedRows;
        /** 删除同步行数 */
        private int deletedRows;
        /** 新增同步文件数 */
        private int insertedFiles;
        /** 删除同步文件数 */
        private int deletedFiles;
    }

    // ==================== 对齐私有方法 ====================

    /** 按备案票和文件保留退税申报表的人工移除状态，覆盖批次换挂的情况。 */
    private Set<Long> resolveRemovedRefundFiles(FmsTaxRefundFiling filing, List<FilingMaterialTarget> targets,
                                                 boolean manualMatch) {
        Integer refundSummaryType = FilingMaterialTypeEnum.REFUND_SUMMARY.getValue();
        List<FmsTaxRefundFilingMaterialFile> removedFiles = materialFileMapper.selectRemovedFilesByFilingAndType(
                filing.getOrgId(), filing.getId(), refundSummaryType);
        if (removedFiles.isEmpty()) {
            return Collections.emptySet();
        }

        Set<Long> sourceFileIds = targets.stream()
                .filter(target -> refundSummaryType.equals(target.getMaterialType()))
                .flatMap(target -> target.getFiles().stream())
                .map(FilingMaterialTarget.TargetFile::getFileId)
                .collect(Collectors.toSet());
        Set<Long> suppressedFileIds = new HashSet<>();
        List<Long> clearedIds = new ArrayList<>();
        for (FmsTaxRefundFilingMaterialFile removed : removedFiles) {
            if (manualMatch || !sourceFileIds.contains(removed.getFileId())) {
                clearedIds.add(removed.getId());
            } else {
                suppressedFileIds.add(removed.getFileId());
            }
        }
        if (!clearedIds.isEmpty()) {
            materialFileMapper.clearSourceRemovals(filing.getOrgId(), clearedIds);
        }
        return suppressedFileIds;
    }

    private void alignFiles(FmsTaxRefundFilingMaterial row, List<FilingMaterialTarget.TargetFile> targetFiles,
                            List<FmsTaxRefundFilingMaterialFile> existingRowFiles,
                            List<FmsTaxRefundFilingMaterialFile> removedFiles, Date now,
                            RebuildResult result, boolean manualMatch) {
        Map<SourceFileKey, FilingMaterialTarget.TargetFile> pending = new LinkedHashMap<>();
        for (FilingMaterialTarget.TargetFile target : targetFiles) {
            if (target.getFileId() != null) {
                pending.putIfAbsent(new SourceFileKey(target.getSourceRelatedId(), target.getFileId()), target);
            }
        }
        Set<Long> targetIds = targetFiles.stream()
                .map(FilingMaterialTarget.TargetFile::getFileId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Set<SourceFileKey> removedKeys = new HashSet<>();
        for (FmsTaxRefundFilingMaterialFile removed : removedFiles) {
            SourceFileKey key = new SourceFileKey(removed.getSourceRelatedId(), removed.getFileId());
            // 历史移除记录只有 fileId，手动匹配前继续保留原有的移除范围。
            boolean stillAtSource = removed.getSourceRelatedId() == null
                    ? targetIds.contains(removed.getFileId()) : pending.containsKey(key);
            if (manualMatch || !stillAtSource) {
                materialFileMapper.clearSourceRemoval(removed.getId());
            } else {
                removedKeys.add(key);
            }
        }

        for (FmsTaxRefundFilingMaterialFile existing : existingRowFiles) {
            if (!isSourceReference(existing)) {
                continue;
            }
            FilingMaterialTarget.TargetFile target = pending.remove(
                    new SourceFileKey(existing.getSourceRelatedId(), existing.getFileId()));
            if (target == null) {
                materialFileMapper.deleteById(existing.getId());
                result.deletedFiles++;
            } else if (!Objects.equals(existing.getFileName(), target.getFileName())) {
                materialFileMapper.update(null, new LambdaUpdateWrapper<FmsTaxRefundFilingMaterialFile>()
                        .eq(FmsTaxRefundFilingMaterialFile::getId, existing.getId())
                        .set(FmsTaxRefundFilingMaterialFile::getFileName, target.getFileName()));
            }
        }
        for (Map.Entry<SourceFileKey, FilingMaterialTarget.TargetFile> entry : pending.entrySet()) {
            FilingMaterialTarget.TargetFile targetFile = entry.getValue();
            if (removedKeys.contains(entry.getKey()) || removedKeys.contains(new SourceFileKey(null, targetFile.getFileId()))) {
                continue;
            }
            FmsTaxRefundFilingMaterialFile file = new FmsTaxRefundFilingMaterialFile();
            file.setOrgId(row.getOrgId());
            file.setMaterialId(row.getId());
            file.setFilingId(row.getFilingId());
            file.setCustomsNo(row.getCustomsNo());
            file.setMaterialType(row.getMaterialType());
            file.setFileId(targetFile.getFileId());
            file.setSourceRelatedId(targetFile.getSourceRelatedId());
            file.setFileName(targetFile.getFileName());
            file.setFileSource(FILE_SOURCE_SYNC);
            file.setUploadBy(targetFile.getUploadBy());
            file.setUploadTime(targetFile.getUploadTime() != null ? targetFile.getUploadTime() : now);
            file.setVersion(1);
            materialFileMapper.insert(file);
            result.insertedFiles++;
        }
    }

    private record SourceFileKey(Long sourceRelatedId, Long fileId) { }

    static boolean isSourceReference(FmsTaxRefundFilingMaterialFile file) {
        return FILE_SOURCE_SYNC.equals(file.getFileSource());
    }

    /**
     * 插入同步资料行(manual_flag=0)。
     */
    private FmsTaxRefundFilingMaterial insertSyncRow(FmsTaxRefundFiling filing, FilingMaterialTarget target) {
        FmsTaxRefundFilingMaterial row = new FmsTaxRefundFilingMaterial();
        row.setOrgId(filing.getOrgId());
        row.setFilingId(filing.getId());
        row.setCustomsNo(filing.getCustomsNo());
        row.setMaterialType(target.getMaterialType());
        row.setRelatedBillType(target.getRelatedBillType());
        row.setRelatedBillId(target.getRelatedBillId());
        row.setRelatedBillNo(target.getRelatedBillNo());
        row.setManualFlag(MANUAL_FLAG_LINKED);
        row.setVersion(1);
        materialMapper.insert(row);
        return row;
    }

    /**
     * 资料行唯一键:(资料类型, 关联单据类型, 关联单据ID)。
     */
    private String rowKey(Integer materialType, Integer relatedBillType, Long relatedBillId) {
        return materialType + "|" + relatedBillType + "|" + relatedBillId;
    }
}
