package com.huake.erp.hr.service.attendance;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.attendance.HrAttImportDeleteMapper;
import com.huake.erp.hr.entity.attendance.HrAttDayResult;
import com.huake.erp.hr.entity.attendance.HrAttImportBatch;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.hr.service.attendance.internal.HrAttDayChangeLocks;
import com.huake.erp.hr.service.attendance.internal.HrAttImportDateGuard;
import com.huake.erp.hr.vo.dto.attendance.HrAttConfirmChangeDto;
import com.huake.erp.hr.vo.req.attendance.HrAttImportBatchDeleteReqVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 批量删除已完成导入及当前归属的外部数据，整批事务提交，不恢复已覆盖的历史结果。
 *
 * @author lwk
 * @since 2026-10-27
 */
@Slf4j
@Service
public class HrAttImportDeleteService {
    @Resource
    private HrAttImportDeleteMapper deleteMapper;
    @Resource
    private HrAttImportCleanupService cleanupService;
    @Resource
    private HrAttImportDeleteService selfService;

    /**
     * 在事务外获取现有导入及报告锁，事务代理返回后释放，保证提交期间不会重新落账或生成附件。
     *
     * @param request 非空批次ID集合
     * @return 全部删除成功，响应数据为空
     */
    public BaseResult<Void> delete(HrAttImportBatchDeleteReqVo request) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        if (request == null || request.getBatchIds() == null || request.getBatchIds().isEmpty()
                || request.getBatchIds().stream().anyMatch(id -> !JHLongUtil.isNotNullOrZero(id) || id < 0)) {
            throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_BATCH_NOT_FOUND);
        }
        List<Long> batchIds = request.getBatchIds().stream().distinct().sorted().toList();
        long started = System.nanoTime();
        List<String> locks = new ArrayList<>();
        log.info("批量删除考勤导入开始，orgId={}，batches={}", simpleUser.getOrgId(), batchIds.size());
        try {
            // 1. 与消费者共用组织锁，按批次升序依次保护上传及报告。
            String suffix = simpleUser.getTenantId() + ":" + simpleUser.getOrgId();
            acquire("hr:att:import:" + suffix, locks);
            for (Long batchId : batchIds) {
                acquire("hr:att:import:draft:" + suffix + ":" + batchId, locks);
                acquire("hr:att:import:report:" + suffix + ":" + batchId, locks);
            }
            // 2. 员工业务日锁与组织日期锁在事务外按固定顺序取得，不在已开启的事务内逐把等待。
            List<HrAttDayResult> locked = deleteMapper.selectResults(simpleUser.getOrgId(), batchIds);
            acquireDays(simpleUser, locked, locks);
            // 3. 全部批次进入同一声明式事务，失败不提交任何删除。
            selfService.deleteInTx(batchIds, simpleUser, locked);
        } finally {
            HrAttDayChangeLocks.release(locks);
        }
        log.info("批量删除考勤导入完成，orgId={}，batches={}，totalMs={}", simpleUser.getOrgId(), batchIds.size(),
                TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started));
        return BaseResult.ofSuccess();
    }

    /**
     * 按当前归属一次删除所有选中批次，只允许5成功、6部分成功、7失败。
     *
     * @param batchIds 非空去重批次ID
     * @param operator 当前登录上下文，不接收前端组织或租户
     * @param locked 事务外已取得员工日锁及组织日期锁的日结果身份
     */
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public void deleteInTx(List<Long> batchIds, SimpleUserInfo operator, List<HrAttDayResult> locked) {
        Long orgId = operator.getOrgId();
        log.debug("锁内校验批量删除考勤导入，orgId={}，batches={}", orgId, batchIds.size());
        // 1. 所有批次先校验，绝不边校验边删除。
        List<HrAttImportBatch> batches = deleteMapper.selectBatchesForUpdate(orgId, batchIds);
        if (batches.size() != batchIds.size()) {
            throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_BATCH_NOT_FOUND);
        }
        if (batches.stream().anyMatch(batch -> batch.getStatus() == null || batch.getStatus() < 5 || batch.getStatus() > 7)) {
            throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_BATCH_STATUS_INVALID);
        }
        deleteMapper.lockUsers(orgId, batchIds);
        List<HrAttDayResult> results = deleteMapper.selectResults(orgId, batchIds);
        // 批次已终态，锁外读取范围不应变化；出现未锁定的员工日说明读取期间有写入，整体放弃。
        if (!userDays(locked).containsAll(userDays(results))) {
            throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_CONCURRENT);
        }
        // 2. 同事务登记现有考勤确认变化；日结果及四类申请均按自然月覆盖范围补登。
        recordConfirmChanges(operator, batchIds);
        deleteMapper.deleteNodes(orgId, batchIds);
        deleteMapper.deleteEvents(orgId, batchIds);
        deleteApplications(orgId, batchIds);
        deleteMapper.deleteResults(orgId, batchIds);
        // 3. 共用暂存清理能力，附件关联先解除，批次最后按相同状态条件删除。
        cleanupService.deleteStorage(batchIds, orgId);
        if (deleteMapper.deleteBatches(orgId, batchIds) != batchIds.size()) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_VERSION_CONFLICT);
        }
        Map<Date, List<HrAttDayResult>> days = results.stream().collect(Collectors.groupingBy(HrAttDayResult::getAttendanceDate));
        days.forEach((day, rows) -> HrAttDayCalcService.evictAfterCommit(operator.getTenantId(), orgId,
                rows.stream().map(HrAttDayResult::getUserId).distinct().toList(), day));
        log.debug("批量删除考勤导入已完成事务写入，orgId={}，batches={}，days={}", orgId, batchIds.size(), results.size());
    }

    /**
     * 事务外按用户、日期升序取得员工两锁，再按日期升序取得组织日期锁；无事务时释放立即生效。
     */
    private void acquireDays(SimpleUserInfo operator, List<HrAttDayResult> results, List<String> locks) {
        Set<String> seen = new HashSet<>();
        for (HrAttDayResult result : results) {
            if (seen.add(userDay(result))) {
                locks.addAll(HrAttDayChangeLocks.acquireForImport(operator.getTenantId(), operator.getOrgId(),
                        result.getUserId(), result.getAttendanceDate()));
            }
        }
        TreeSet<LocalDate> days = results.stream().map(result -> HrAttBusinessDate.of(result.getAttendanceDate()))
                .collect(Collectors.toCollection(TreeSet::new));
        if (!days.isEmpty()) {
            locks.addAll(HrAttImportDateGuard.acquire(operator.getTenantId(), operator.getOrgId(),
                    days.first(), days.last()));
        }
    }

    private Set<String> userDays(List<HrAttDayResult> results) {
        return results.stream().map(this::userDay).collect(Collectors.toSet());
    }

    private String userDay(HrAttDayResult result) {
        return result.getUserId() + ":" + HrAttBusinessDate.text(HrAttBusinessDate.of(result.getAttendanceDate()));
    }

    /**
     * 来源ID由服务器一次查询，仅删除导入实际写入的四类副表及出差行程，不执行额度逆向；申请ID按片执行。
     */
    private void deleteApplications(Long orgId, List<Long> batchIds) {
        List<Long> applyIds = deleteMapper.selectApplyIds(orgId, batchIds);
        if (applyIds.isEmpty()) {
            return;
        }
        for (List<Long> part : CollUtil.split(applyIds, NumberConstants.FIVE_HUNDRED)) {
            deleteMapper.deleteLeaves(orgId, part);
            deleteMapper.deleteOuts(orgId, part);
            deleteMapper.deleteTravelSegments(orgId, part);
            deleteMapper.deleteTravels(orgId, part);
            deleteMapper.deleteOvertimes(orgId, part);
        }
        if (deleteMapper.deleteApplies(orgId, batchIds) != applyIds.size()) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_VERSION_CONFLICT);
        }
    }

    /**
     * 批量登记现有确认变化，避免逐员工逐日期查询；同月日期在SQL中聚合，变化按片写入及更新。
     */
    private void recordConfirmChanges(SimpleUserInfo operator, List<Long> batchIds) {
        Long orgId = operator.getOrgId();
        List<HrAttConfirmChangeDto> changes = deleteMapper.selectConfirmChanges(orgId, batchIds);
        if (changes.isEmpty()) {
            return;
        }
        // 批量新增及后续待处理更新共用变化ID，因此在插入前预生成关联主键。
        changes.forEach(change -> change.setId(IdWorker.getId()));
        for (List<HrAttConfirmChangeDto> part : CollUtil.split(changes, NumberConstants.FIVE_HUNDRED)) {
            deleteMapper.insertConfirmChanges(orgId, batchIds, part, operator.getTenantId());
            deleteMapper.markConfirmPending(orgId, part);
        }
    }

    private void acquire(String key, List<String> locks) {
        if (!RedissonUtil.tryLock(key, 5, TimeUnit.SECONDS)) {
            throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_CONCURRENT);
        }
        locks.add(key);
    }
}
