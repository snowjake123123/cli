package com.huake.erp.user.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.SysDingTalkErrorCode;
import com.huake.erp.user.dao.SysDingTalkDepartmentMapper;
import com.huake.erp.user.dao.SysDingTalkMemberDeptRelMapper;
import com.huake.erp.user.dao.SysDingTalkMemberMapper;
import com.huake.erp.user.dao.SysDingTalkOrgMapper;
import com.huake.erp.user.dao.SysDingTalkUserBindingMapper;
import com.huake.erp.user.entity.SysDingTalkDepartment;
import com.huake.erp.user.entity.SysDingTalkMember;
import com.huake.erp.user.entity.SysDingTalkMemberDeptRel;
import com.huake.erp.user.entity.SysDingTalkOrg;
import com.huake.erp.user.entity.SysDingTalkUserBinding;
import com.huake.erp.user.enums.SysDingTalkOrgStatusEnum;
import com.huake.erp.user.enums.SysDingTalkSyncStatusEnum;
import com.huake.erp.user.enums.SysDingTalkSyncTriggerEnum;
import com.huake.erp.user.enums.SysDingTalkUserBindingSourceEnum;
import com.huake.erp.user.vo.resp.SysDingTalkAutoMatchDto;
import com.huake.erp.user.vo.resp.SysDingTalkDeptDto;
import com.huake.erp.user.vo.resp.SysDingTalkMemberDto;
import com.huake.erp.user.vo.resp.SysDingTalkMemberListResultDto;
import com.huake.erp.user.vo.resp.SysDingTalkSyncResultDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.DefaultTransactionDefinition;

import javax.annotation.Resource;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * 钉钉通讯录同步服务
 *
 * @author lwk
 * @since 2026-08-03
 */
@Slf4j
@Service
public class SysDingTalkDirectorySyncService {

    private static final Long ROOT_DEPT_ID = 1L;

    private static final Long ROOT_PARENT_DEPT_ID = 0L;

    private static final int UPSERT_BATCH_SIZE = 500;

    private static final int RELATION_BATCH_SIZE = 1000;

    private static final int ERROR_MESSAGE_MAX_LENGTH = 500;

    private static final String DIRECTORY_LOCK_KEY_PREFIX = "DINGTALK:LOCK:SYNC:";

    @Resource
    private SysDingTalkTokenService tokenService;

    @Resource
    private SysDingTalkSdkClient sdkClient;

    @Resource
    private SysDingTalkOrgMapper orgMapper;

    @Resource
    private SysDingTalkDepartmentMapper departmentMapper;

    @Resource
    private SysDingTalkMemberMapper memberMapper;

    @Resource
    private SysDingTalkMemberDeptRelMapper memberDeptRelMapper;

    @Resource
    private SysDingTalkUserBindingMapper userBindingMapper;

    @Resource(name = "virThreadPoolExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;

    @Resource
    private DataSourceTransactionManager transactionManager;

    @Resource
    private DefaultTransactionDefinition transactionDefinition;

    /**
     * 提交通讯录异步同步任务。同一组织重复提交时立即拒绝。
     */
    public CompletableFuture<SysDingTalkSyncResultDto> submitAsync(SysDingTalkOrg org, Long operatorId,
                                                                   SysDingTalkSyncTriggerEnum trigger) {
        CompletableFuture<Void> lockReady = new CompletableFuture<>();
        CompletableFuture<SysDingTalkSyncResultDto> syncFuture = new CompletableFuture<>();
        try {
            threadPoolTaskExecutor.execute(() -> executeAsyncSync(org, operatorId, trigger, lockReady, syncFuture));
        } catch (RuntimeException e) {
            ServiceException submitException = new ServiceException(SysDingTalkErrorCode.DINGTALK_SYNC_FAILED, e);
            recordFailure(org.getId(), org.getTenantId(), org.getOrgId(), operatorId,
                    SysDingTalkErrorCode.DINGTALK_SYNC_FAILED.getCode(), e.getMessage());
            throw submitException;
        }
        awaitDirectoryLock(lockReady);
        return syncFuture;
    }

    private void executeAsyncSync(SysDingTalkOrg org, Long operatorId, SysDingTalkSyncTriggerEnum trigger,
                                  CompletableFuture<Void> lockReady,
                                  CompletableFuture<SysDingTalkSyncResultDto> syncFuture) {
        boolean locked = false;
        SysDingTalkSyncResultDto result = null;
        Throwable taskError = null;
        try {
            lockDirectory(org.getId());
            locked = true;
            lockReady.complete(null);
            result = executeSync(org.getId(), org.getTenantId(), org.getOrgId(), operatorId, trigger);
        } catch (Throwable e) {
            taskError = e;
            lockReady.completeExceptionally(e);
        } finally {
            if (locked) {
                try {
                    unlockDirectory(org.getId());
                } catch (RuntimeException unlockError) {
                    log.error("Release SysDingTalk directory lock failed, tenantId={}, orgId={}",
                            org.getTenantId(), org.getOrgId(), unlockError);
                    if (taskError != null) {
                        taskError.addSuppressed(unlockError);
                    } else if (result == null || !Objects.equals(
                            result.getStatus(), SysDingTalkSyncStatusEnum.FAILED.getValue())) {
                        String errorMessage = getErrorMessage(unlockError);
                        recordFailure(org.getId(), org.getTenantId(), org.getOrgId(), operatorId,
                                SysDingTalkErrorCode.DINGTALK_SYNC_FAILED.getCode(), errorMessage);
                        result = buildResult(org.getId(), org.getTenantId(), org.getOrgId(),
                                SysDingTalkSyncStatusEnum.FAILED, null, errorMessage);
                    }
                }
            }

            if (taskError != null) {
                syncFuture.completeExceptionally(taskError);
            } else {
                syncFuture.complete(result);
            }
        }
    }

    private void awaitDirectoryLock(CompletableFuture<Void> lockReady) {
        try {
            lockReady.join();
        } catch (CompletionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            throw new ServiceException(SysDingTalkErrorCode.DINGTALK_SYNC_FAILED, cause);
        }
    }

    /**
     * 获取组织通讯录操作锁。
     *
     */
    private void lockDirectory(Long dingOrgId) {
        if (!RedissonUtil.tryLock(buildDirectoryLockKey(dingOrgId), 1, 60)) {
            throw new ServiceException(SysDingTalkErrorCode.DINGTALK_SYNC_RUNNING);
        }
    }

    /**
     * 释放组织通讯录操作锁。
     */
    private void unlockDirectory(Long dingOrgId) {
        RedissonUtil.unlock(buildDirectoryLockKey(dingOrgId));
    }

    /**
     * 在组织通讯录锁内执行写操作。业务异常优先抛出，解锁异常作为附加异常保留。
     */
    public void runWithDirectoryLock(Long dingOrgId, Runnable action) {
        lockDirectory(dingOrgId);
        Throwable actionError = null;
        try {
            action.run();
        } catch (RuntimeException | Error e) {
            actionError = e;
            throw e;
        } finally {
            releaseDirectoryLock(dingOrgId, actionError);
        }
    }

    private void releaseDirectoryLock(Long dingOrgId, Throwable primaryError) {
        try {
            unlockDirectory(dingOrgId);
        } catch (RuntimeException unlockError) {
            if (primaryError == null) {
                throw unlockError;
            }
            primaryError.addSuppressed(unlockError);
        }
    }

    private String buildDirectoryLockKey(Long dingOrgId) {
        return DIRECTORY_LOCK_KEY_PREFIX + dingOrgId;
    }

    private SysDingTalkSyncResultDto executeSync(Long dingOrgId, Long tenantId, Long orgId, Long operatorId,
                                                 SysDingTalkSyncTriggerEnum trigger) {
        long startTime = System.currentTimeMillis();
        try {
            SysDingTalkOrg org = orgMapper.selectActiveById(dingOrgId, tenantId, orgId,
                    SysDingTalkOrgStatusEnum.ACTIVE.getValue());
            if (org == null) {
                return buildResult(dingOrgId, tenantId, orgId, SysDingTalkSyncStatusEnum.CANCELLED,
                        null, null);
            }

            SysDingTalkDirectorySnapshot snapshot = pullSnapshot(org);
            boolean applied = applySnapshot(org, operatorId, snapshot);
            if (!applied) {
                return buildResult(dingOrgId, tenantId, orgId, SysDingTalkSyncStatusEnum.CANCELLED,
                        snapshot, null);
            }

            log.info("SysDingTalk directory sync success, tenantId={}, orgId={}, trigger={}, deptCount={}, "
                            + "memberCount={}, relationCount={}, costMs={}", tenantId, orgId, trigger,
                    snapshot.getDepartments().size(), snapshot.getMembers().size(), snapshot.getRelationCount(),
                    System.currentTimeMillis() - startTime);
            return buildResult(dingOrgId, tenantId, orgId, SysDingTalkSyncStatusEnum.SUCCESS, snapshot, null);
        } catch (Exception e) {
            int errorCode = getErrorCode(e);
            String errorMessage = getErrorMessage(e);
            recordFailure(dingOrgId, tenantId, orgId, operatorId, errorCode, errorMessage);
            log.error("SysDingTalk directory sync failed, tenantId={}, orgId={}, trigger={}, costMs={}",
                    tenantId, orgId, trigger, System.currentTimeMillis() - startTime, e);
            return buildResult(dingOrgId, tenantId, orgId, SysDingTalkSyncStatusEnum.FAILED, null, errorMessage);
        }
    }

    /**
     * 远程拉取完整快照。本阶段不启用数据库事务。
     */
    private SysDingTalkDirectorySnapshot pullSnapshot(SysDingTalkOrg org) {
        String accessToken = tokenService.getOrgAccessToken(org);
        SysDingTalkDirectorySnapshot snapshot = new SysDingTalkDirectorySnapshot();

        SysDingTalkDeptDto root = new SysDingTalkDeptDto();
        root.setDeptId(ROOT_DEPT_ID);
        root.setParentId(ROOT_PARENT_DEPT_ID);
        root.setName(CharSequenceUtil.isBlank(org.getDingCorpName()) ? "根部门" : org.getDingCorpName());
        snapshot.addDepartment(root);

        Queue<Long> deptQueue = new ArrayDeque<>();
        Set<Long> visitedDeptIds = new HashSet<>();
        deptQueue.offer(ROOT_DEPT_ID);
        while (!deptQueue.isEmpty()) {
            Long parentDeptId = deptQueue.poll();
            if (!visitedDeptIds.add(parentDeptId)) {
                continue;
            }
            List<SysDingTalkDeptDto> departments = sdkClient.listDepartments(accessToken, parentDeptId);
            if (CollUtil.isEmpty(departments)) {
                continue;
            }
            for (SysDingTalkDeptDto department : departments) {
                if (department == null || department.getDeptId() == null) {
                    throw new ServiceException(SysDingTalkErrorCode.DINGTALK_SYNC_FAILED);
                }
                snapshot.addDepartment(department);
                if (!visitedDeptIds.contains(department.getDeptId())) {
                    deptQueue.offer(department.getDeptId());
                }
            }
        }

        for (Long deptId : snapshot.getDepartments().keySet()) {
            pullDepartmentMembers(accessToken, deptId, snapshot);
        }
        return snapshot;
    }

    private void pullDepartmentMembers(String accessToken, Long deptId, SysDingTalkDirectorySnapshot snapshot) {
        Long cursor = 0L;
        while (true) {
            SysDingTalkMemberListResultDto result =
                    sdkClient.listDeptMembers(accessToken, deptId, cursor, NumberConstants.LONG_FIFTY);
            if (result == null || result.getHasMore() == null || result.getMembers() == null) {
                throw new ServiceException(SysDingTalkErrorCode.DINGTALK_SYNC_FAILED);
            }
            for (SysDingTalkMemberDto member : result.getMembers()) {
                if (member == null || CharSequenceUtil.isBlank(member.getUserId())) {
                    throw new ServiceException(SysDingTalkErrorCode.DINGTALK_SYNC_FAILED);
                }
                snapshot.addMember(member, deptId);
            }
            if (!Boolean.TRUE.equals(result.getHasMore())) {
                return;
            }
            Long nextCursor = result.getNextCursor();
            if (nextCursor == null || Objects.equals(cursor, nextCursor)) {
                throw new ServiceException(SysDingTalkErrorCode.DINGTALK_SYNC_FAILED);
            }
            cursor = nextCursor;
        }
    }

    /**
     * 在 Redis 组织锁保护下应用本地快照。
     */
    private boolean applySnapshot(SysDingTalkOrg org, Long operatorId, SysDingTalkDirectorySnapshot snapshot) {
        TransactionStatus status = transactionManager.getTransaction(transactionDefinition);
        try {
            SysDingTalkOrg currentOrg = orgMapper.selectActiveById(org.getId(), org.getTenantId(),
                    org.getOrgId(), SysDingTalkOrgStatusEnum.ACTIVE.getValue());
            if (currentOrg == null) {
                transactionManager.commit(status);
                return false;
            }

            Date now = new Date();
            batchUpsertDepartments(currentOrg, operatorId, now, snapshot);
            batchUpsertMembers(currentOrg, operatorId, now, snapshot);

            Map<Long, Long> departmentIdMap = departmentMapper
                    .selectByScope(currentOrg.getTenantId(), currentOrg.getOrgId(), currentOrg.getId()).stream()
                    .collect(Collectors.toMap(SysDingTalkDepartment::getDingDeptId, SysDingTalkDepartment::getId));
            Map<String, Long> memberIdMap = memberMapper
                    .selectByScope(currentOrg.getTenantId(), currentOrg.getOrgId(), currentOrg.getId()).stream()
                    .collect(Collectors.toMap(SysDingTalkMember::getDingUserId, SysDingTalkMember::getId));

            memberDeptRelMapper.deleteAllByOrg(currentOrg.getTenantId(), currentOrg.getOrgId(), currentOrg.getId());
            batchInsertRelations(currentOrg, operatorId, now, snapshot, departmentIdMap, memberIdMap);
            deleteMissingMembers(currentOrg, snapshot);
            deleteMissingDepartments(currentOrg, snapshot);
            autoMatchBindings(currentOrg, operatorId, now);
            orgMapper.updateSyncSuccess(currentOrg.getId(), currentOrg.getTenantId(), currentOrg.getOrgId(), now,
                    operatorId);
            transactionManager.commit(status);
            return true;
        } catch (Exception e) {
            if (!status.isCompleted()) {
                transactionManager.rollback(status);
            }
            if (e instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            throw new ServiceException(SysDingTalkErrorCode.DINGTALK_SYNC_FAILED, e);
        }
    }

    private void batchUpsertDepartments(SysDingTalkOrg org, Long operatorId, Date now,
                                        SysDingTalkDirectorySnapshot snapshot) {
        List<SysDingTalkDepartment> departments = snapshot.getDepartments().values().stream()
                .sorted(Comparator.comparing(SysDingTalkDeptDto::getDeptId))
                .map(item -> buildDepartment(org, operatorId, now, item))
                .toList();
        forEachBatch(departments, UPSERT_BATCH_SIZE, departmentMapper::batchUpsert);
    }

    private SysDingTalkDepartment buildDepartment(SysDingTalkOrg org, Long operatorId, Date now,
                                                  SysDingTalkDeptDto item) {
        SysDingTalkDepartment department = new SysDingTalkDepartment();
        department.setId(IdWorker.getId());
        department.setDingOrgId(org.getId());
        department.setDingDeptId(item.getDeptId());
        department.setDingParentDeptId(item.getParentId());
        department.setDeptName(item.getName());
        department.setTenantId(org.getTenantId());
        department.setOrgId(org.getOrgId());
        department.setCreateBy(operatorId);
        department.setCreateTime(now);
        department.setUpdateBy(operatorId);
        department.setUpdateTime(now);
        return department;
    }

    private void batchUpsertMembers(SysDingTalkOrg org, Long operatorId, Date now,
                                    SysDingTalkDirectorySnapshot snapshot) {
        List<SysDingTalkMember> members = snapshot.getMembers().values().stream()
                .sorted(Comparator.comparing(SysDingTalkMemberDto::getUserId))
                .map(item -> buildMember(org, operatorId, now, item))
                .toList();
        forEachBatch(members, UPSERT_BATCH_SIZE, memberMapper::batchUpsert);
    }

    private SysDingTalkMember buildMember(SysDingTalkOrg org, Long operatorId, Date now,
                                          SysDingTalkMemberDto item) {
        SysDingTalkMember member = new SysDingTalkMember();
        member.setId(IdWorker.getId());
        member.setDingOrgId(org.getId());
        member.setDingUserId(item.getUserId());
        member.setUnionId(item.getUnionId());
        member.setMemberName(item.getName());
        member.setTitle(item.getTitle());
        member.setMobile(item.getMobile());
        member.setAvatarUrl(item.getAvatarUrl());
        member.setTenantId(org.getTenantId());
        member.setOrgId(org.getOrgId());
        member.setCreateBy(operatorId);
        member.setCreateTime(now);
        member.setUpdateBy(operatorId);
        member.setUpdateTime(now);
        return member;
    }

    private void batchInsertRelations(SysDingTalkOrg org, Long operatorId, Date now,
                                      SysDingTalkDirectorySnapshot snapshot, Map<Long, Long> departmentIdMap,
                                      Map<String, Long> memberIdMap) {
        List<SysDingTalkMemberDeptRel> relations = new ArrayList<>();
        snapshot.getMemberDeptIds().entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> entry.getValue().stream().sorted().forEach(dingDeptId -> {
                    Long memberId = memberIdMap.get(entry.getKey());
                    Long departmentId = departmentIdMap.get(dingDeptId);
                    if (memberId == null || departmentId == null) {
                        throw new ServiceException(SysDingTalkErrorCode.DINGTALK_SYNC_FAILED);
                    }
                    SysDingTalkMemberDeptRel relation = new SysDingTalkMemberDeptRel();
                    relation.setId(IdWorker.getId());
                    relation.setDingOrgId(org.getId());
                    relation.setMemberId(memberId);
                    relation.setDepartmentId(departmentId);
                    relation.setTenantId(org.getTenantId());
                    relation.setOrgId(org.getOrgId());
                    relation.setCreateBy(operatorId);
                    relation.setCreateTime(now);
                    relation.setUpdateBy(operatorId);
                    relation.setUpdateTime(now);
                    relations.add(relation);
                }));
        forEachBatch(relations, RELATION_BATCH_SIZE, memberDeptRelMapper::batchInsert);
    }

    private void deleteMissingMembers(SysDingTalkOrg org, SysDingTalkDirectorySnapshot snapshot) {
        List<String> dingUserIds = new ArrayList<>(snapshot.getMembers().keySet());
        List<Long> missingMemberIds = memberMapper.selectMissingIds(org.getTenantId(), org.getOrgId(), org.getId(),
                dingUserIds);
        if (CollUtil.isEmpty(missingMemberIds)) {
            return;
        }
        forEachBatch(missingMemberIds, RELATION_BATCH_SIZE, ids -> {
            userBindingMapper.deleteByMemberIdsInScope(org.getTenantId(), org.getOrgId(), org.getId(), ids);
            memberMapper.deleteByIdsInScope(org.getTenantId(), org.getOrgId(), org.getId(), ids);
        });
    }

    private void deleteMissingDepartments(SysDingTalkOrg org, SysDingTalkDirectorySnapshot snapshot) {
        List<Long> dingDeptIds = new ArrayList<>(snapshot.getDepartments().keySet());
        List<Long> missingDepartmentIds = departmentMapper.selectMissingIds(org.getTenantId(), org.getOrgId(),
                org.getId(), dingDeptIds);
        forEachBatch(missingDepartmentIds, RELATION_BATCH_SIZE, ids ->
                departmentMapper.deleteByIdsInScope(org.getTenantId(), org.getOrgId(), org.getId(), ids));
    }

    private void autoMatchBindings(SysDingTalkOrg org, Long operatorId, Date now) {
        List<SysDingTalkAutoMatchDto> candidates = memberMapper.selectAutoMatchCandidates(
                org.getTenantId(), org.getOrgId(), org.getId());
        if (CollUtil.isEmpty(candidates)) {
            return;
        }

        Map<Long, List<SysDingTalkAutoMatchDto>> memberCandidates = candidates.stream()
                .collect(Collectors.groupingBy(SysDingTalkAutoMatchDto::getMemberId));
        Map<Long, List<SysDingTalkAutoMatchDto>> userCandidates = candidates.stream()
                .collect(Collectors.groupingBy(SysDingTalkAutoMatchDto::getUserId));
        List<SysDingTalkUserBinding> bindings = candidates.stream()
                .filter(candidate -> memberCandidates.get(candidate.getMemberId()).size() == 1)
                .filter(candidate -> userCandidates.get(candidate.getUserId()).size() == 1)
                .map(candidate -> buildAutoBinding(org, operatorId, now, candidate))
                .toList();
        forEachBatch(bindings, UPSERT_BATCH_SIZE, userBindingMapper::batchInsert);
        log.info("SysDingTalk auto match completed, tenantId={}, orgId={}, candidateCount={}, matchCount={}",
                org.getTenantId(), org.getOrgId(), candidates.size(), bindings.size());
    }

    private SysDingTalkUserBinding buildAutoBinding(SysDingTalkOrg org, Long operatorId, Date now,
                                                    SysDingTalkAutoMatchDto candidate) {
        SysDingTalkUserBinding binding = new SysDingTalkUserBinding();
        binding.setId(IdWorker.getId());
        binding.setTenantId(org.getTenantId());
        binding.setOrgId(org.getOrgId());
        binding.setDingOrgId(org.getId());
        binding.setMemberId(candidate.getMemberId());
        binding.setDingUserId(candidate.getDingUserId());
        binding.setUnionId(candidate.getUnionId());
        binding.setAccountId(candidate.getAccountId());
        binding.setUserId(candidate.getUserId());
        binding.setBindingSource(SysDingTalkUserBindingSourceEnum.AUTO_MATCH.getValue());
        binding.setBindBy(operatorId);
        binding.setBindTime(now);
        binding.setCreateBy(operatorId);
        binding.setCreateTime(now);
        binding.setUpdateBy(operatorId);
        binding.setUpdateTime(now);
        return binding;
    }

    /**
     * 解绑组织时物理删除该组织下全部钉钉快照和绑定数据。
     */
    public void deleteAllByOrgId(SysDingTalkOrg org) {
        memberDeptRelMapper.deleteAllByOrg(org.getTenantId(), org.getOrgId(), org.getId());
        userBindingMapper.deleteAllByOrg(org.getTenantId(), org.getOrgId(), org.getId());
        memberMapper.deleteAllByOrg(org.getTenantId(), org.getOrgId(), org.getId());
        departmentMapper.deleteAllByOrg(org.getTenantId(), org.getOrgId(), org.getId());
        log.info("SysDingTalk all data deleted for org, tenantId={}, orgId={}, dingOrgId={}",
                org.getTenantId(), org.getOrgId(), org.getId());
    }

    private void recordFailure(Long dingOrgId, Long tenantId, Long orgId, Long operatorId, int errorCode,
                               String errorMessage) {
        TransactionStatus status = transactionManager.getTransaction(transactionDefinition);
        try {
            orgMapper.updateSyncFailed(dingOrgId, tenantId, orgId, String.valueOf(errorCode),
                    truncateErrorMessage(errorMessage), operatorId);
            transactionManager.commit(status);
        } catch (Exception e) {
            if (!status.isCompleted()) {
                transactionManager.rollback(status);
            }
            log.error("SysDingTalk update sync failure status failed, tenantId={}, orgId={}", tenantId, orgId, e);
        }
    }

    private int getErrorCode(Exception e) {
        if (e instanceof ServiceException serviceException && serviceException.getResultCode() != null) {
            return serviceException.getResultCode().getCode();
        }
        return SysDingTalkErrorCode.DINGTALK_SYNC_FAILED.getCode();
    }

    private String getErrorMessage(Exception e) {
        String message = e.getMessage();
        return CharSequenceUtil.isBlank(message) ? SysDingTalkErrorCode.DINGTALK_SYNC_FAILED.getMessage() : message;
    }

    private String truncateErrorMessage(String message) {
        if (CharSequenceUtil.isBlank(message)) {
            return SysDingTalkErrorCode.DINGTALK_SYNC_FAILED.getMessage();
        }
        return message.length() <= ERROR_MESSAGE_MAX_LENGTH
                ? message : message.substring(0, ERROR_MESSAGE_MAX_LENGTH);
    }

    private SysDingTalkSyncResultDto buildResult(Long dingOrgId, Long tenantId, Long orgId,
                                                 SysDingTalkSyncStatusEnum status,
                                                 SysDingTalkDirectorySnapshot snapshot, String errorMessage) {
        SysDingTalkSyncResultDto result = new SysDingTalkSyncResultDto();
        result.setDingOrgId(dingOrgId);
        result.setTenantId(tenantId);
        result.setOrgId(orgId);
        result.setStatus(status.getValue());
        result.setDepartmentCount(snapshot == null ? 0 : snapshot.getDepartments().size());
        result.setMemberCount(snapshot == null ? 0 : snapshot.getMembers().size());
        result.setRelationCount(snapshot == null ? 0 : snapshot.getRelationCount());
        result.setErrorMessage(errorMessage);
        return result;
    }

    private <T> void forEachBatch(List<T> items, int batchSize, Consumer<List<T>> consumer) {
        if (CollUtil.isEmpty(items)) {
            return;
        }
        for (int start = 0; start < items.size(); start += batchSize) {
            int end = Math.min(start + batchSize, items.size());
            consumer.accept(items.subList(start, end));
        }
    }
}
