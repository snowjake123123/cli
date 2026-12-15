package com.huake.erp.hr.service.attendance;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.tools.util.SimpleUserContextHolder;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.hr.dao.attendance.HrAttImportBatchMapper;
import com.huake.erp.hr.dao.attendance.HrAttImportFileMapper;
import com.huake.erp.hr.dao.attendance.HrAttImportMappingMapper;
import com.huake.erp.hr.dao.attendance.HrAttImportRowMapper;
import com.huake.erp.hr.entity.attendance.HrAttImportBatch;
import com.huake.erp.hr.entity.attendance.HrAttImportFile;
import com.huake.erp.hr.entity.attendance.HrAttImportMapping;
import com.huake.erp.hr.entity.attendance.HrAttImportRow;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

/**
 * 清理七天未活动且尚未确认的导入暂存，保留失败批次及所有正式业务数据。
 *
 * @author lwk
 * @since 2026-10-27
 */
@Slf4j
@Service
public class HrAttImportCleanupService {
    @Resource
    private HrAttImportBatchMapper batchMapper;
    @Resource
    private HrAttImportRowMapper rowMapper;
    @Resource
    private HrAttImportMappingMapper mappingMapper;
    @Resource
    private HrAttImportFileMapper fileMapper;
    @Resource
    private SysFileRelatedService fileRelatedService;
    @Resource
    private HrAttImportCleanupService selfService;

    /**
     * 无用户任务按主键分片发现候选，逐批次恢复上下文并执行独立事务，失败留给下次任务重试。
     *
     * @return 删除的暂存批次数
     */
    public int cleanupExpired() {
        Date cutoff = Date.from(Instant.now().minus(7, ChronoUnit.DAYS));
        long lastId = 0;
        int deleted = 0;
        int failed = 0;
        log.info("考勤导入暂存清理开始，cutoff={}", cutoff);
        // 1. 全局身份扫描忽略租户，不加载来源JSON，也不读取当前用户。
        while (true) {
            List<HrAttImportBatch> candidates = batchMapper.selectExpiredDrafts(lastId, cutoff, 100);
            if (candidates.isEmpty()) {
                break;
            }
            for (HrAttImportBatch batch : candidates) {
                try {
                    deleted += cleanupWithContext(batch, cutoff);
                } catch (RuntimeException exception) {
                    failed++;
                    log.error("考勤导入暂存清理失败，tenantId={}，orgId={}，batchId={}",
                            batch.getTenantId(), batch.getOrgId(), batch.getId(), exception);
                }
            }
            lastId = candidates.get(candidates.size() - 1).getId();
            if (candidates.size() < 100) {
                break;
            }
        }
        // 2. 已成功的批次独立提交，失败批次仍保留，任务失败可安全重复执行。
        log.info("考勤导入暂存清理完成，deleted={}，failed={}", deleted, failed);
        if (failed > 0) {
            throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_TASK_FAILED);
        }
        return deleted;
    }

    /**
     * 上传锁保护完整解析及附件上传期间，系统上下文仅在本批次事务调用范围内有效。
     *
     * @param batch 全局扫描的租户组织身份
     * @param cutoff 本轮固定截止时间
     * @return 删除的批次数，正在上传时为0
     */
    private int cleanupWithContext(HrAttImportBatch batch, Date cutoff) {
        String key = HrAttImportService.draftLockKey(batch);
        if (!RedissonUtil.tryLock(key, 0, TimeUnit.SECONDS)) {
            log.debug("导入暂存仍在上传，跳过清理，batchId={}", batch.getId());
            return 0;
        }
        SecurityUserInfo previous = HuakeSecurityContextHolder.getContext();
        SimpleUserInfo previousSimple = SimpleUserContextHolder.getContext();
        try {
            SecurityUserInfo system = new SecurityUserInfo();
            system.setTenantId(batch.getTenantId());
            system.setOrgId(batch.getOrgId());
            system.setUserId(-1L);
            system.setRealName("系统");
            HuakeSecurityContextHolder.setContext(system);
            SimpleUserContextHolder.setContext(SimpleUserInfo.from(system));
            return selfService.cleanupBatch(batch, cutoff);
        } finally {
            if (previous == null) {
                HuakeSecurityContextHolder.clearContext();
            } else {
                HuakeSecurityContextHolder.setContext(previous);
            }
            if (previousSimple == null) {
                SimpleUserContextHolder.clearContext();
            } else {
                SimpleUserContextHolder.setContext(previousSimple);
            }
            RedissonUtil.unlock(key);
        }
    }

    /**
     * 同事务锁内复核并清理源附件关联、来源行、映射、文件与主记录，不触及已导入业务表或OSS。
     *
     * @param batch 可信候选身份
     * @param cutoff 本轮固定截止时间
     * @return 删除的暂存批次数，已确认或近期更新时为0
     */
    @Transactional(rollbackFor = Exception.class)
    public int cleanupBatch(HrAttImportBatch batch, Date cutoff) {
        log.debug("开始锁内复核考勤导入过期暂存，orgId={}，batchId={}，cutoff={}", batch.getOrgId(), batch.getId(), cutoff);
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        if (!Objects.equals(user.getTenantId(), batch.getTenantId()) || !Objects.equals(user.getOrgId(), batch.getOrgId())) {
            throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_BATCH_NOT_FOUND);
        }
        // 1. 与人员保存/确认共用父记录行锁，防止候选扫描后已经发生确认。
        if (!JHLongUtil.isNotNullOrZero(batchMapper.lockExpiredDraft(batch, cutoff))) {
            log.debug("导入暂存不再满足清理条件，跳过，batchId={}", batch.getId());
            return 0;
        }
        // 2. 只清理本租户组织暂存；物理文件由现有无引用文件任务回收。
        deleteStorage(List.of(batch.getId()), batch.getOrgId());
        if (batchMapper.deleteExpiredDraft(batch, cutoff) != 1) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_VERSION_CONFLICT);
        }
        log.info("考勤导入过期暂存已清理，orgId={}，batchId={}", batch.getOrgId(), batch.getId());
        return 1;
    }

    /**
     * 清理已授权批次的来源、映射、文件及附件关联，供过期清理和人工批量删除共用，不删除批次主表。
     *
     * @param batchIds 已由调用方锁定并验证的批次ID
     * @param orgId 当前组织ID
     */
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public void deleteStorage(List<Long> batchIds, Long orgId) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        if (!Objects.equals(simpleUser.getOrgId(), orgId) || batchIds == null || batchIds.isEmpty()) {
            throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_BATCH_NOT_FOUND);
        }
        log.debug("清理导入来源及附件关联开始，orgId={}，batches={}", orgId, batchIds.size());
        // 1. 原附件关联对象是来源文件ID，报告关联对象是批次ID，不能混用。
        List<Long> fileIds = fileMapper.selectList(new LambdaQueryWrapper<HrAttImportFile>()
                        .select(HrAttImportFile::getId).in(HrAttImportFile::getBatchId, batchIds).eq(HrAttImportFile::getOrgId, orgId))
                .stream().map(HrAttImportFile::getId).toList();
        fileRelatedService.deleteFileRelatedByObjIdsAndObjType(fileIds, FileObjTypeEnum.HR_ATT_IMPORT_SOURCE.getObjType());
        fileRelatedService.deleteFileRelatedByObjIdsAndObjType(batchIds, FileObjTypeEnum.HR_ATT_IMPORT_REPORT.getObjType());
        // 2. 各表一次批量物理删除，任一失败由调用方事务整体回滚。
        rowMapper.delete(new LambdaQueryWrapper<HrAttImportRow>().in(HrAttImportRow::getBatchId, batchIds)
                .eq(HrAttImportRow::getOrgId, orgId));
        mappingMapper.delete(new LambdaQueryWrapper<HrAttImportMapping>().in(HrAttImportMapping::getBatchId, batchIds)
                .eq(HrAttImportMapping::getOrgId, orgId));
        fileMapper.delete(new LambdaQueryWrapper<HrAttImportFile>().in(HrAttImportFile::getBatchId, batchIds)
                .eq(HrAttImportFile::getOrgId, orgId));
        log.debug("清理导入来源及附件关联完成，orgId={}，batches={}，files={}", orgId, batchIds.size(), fileIds.size());
    }
}
