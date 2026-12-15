package com.huake.erp.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.hr.dao.HrEmployeeFileJobMapper;
import com.huake.erp.hr.entity.HrEmployeeFileJob;
import com.huake.erp.hr.entity.HrEmployeeJobHistory;
import com.huake.erp.hr.enums.HrEmployeeJobHistoryStatusEnum;
import com.huake.erp.hr.enums.HrEmploymentStatusEnum;
import com.huake.erp.hr.event.HrEmployeeStatusChangedEvent;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.HrErrorCode;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 员工档案-工作信息业务层
 *
 * @author jiangzc
 * @since 2026-04-01
 */
@Service
@Slf4j
public class HrEmployeeFileJobService extends ServiceImpl<HrEmployeeFileJobMapper, HrEmployeeFileJob> {
    @Resource
    private HrEmployeeJobHistoryService jobHistoryService;

    @Resource
    private ApplicationEventPublisher applicationEventPublisher;

    public HrEmployeeFileJob getJobByEmployeeId(Long employeeId) {
        return baseMapper.getJobByEmployeeId(employeeId);
    }

    public List<HrEmployeeFileJob> getJobByEmployeeIds(List<Long> employeeIds) {
        return baseMapper.getJobByEmployeeIds(employeeIds);
    }

    /**
     * 按期望状态更新员工任职状态，并同步最新履历。
     *
     * @param employeeId 员工档案ID
     * @param expectedEmployeeStatus 更新前任职状态
     * @param employeeStatus 更新后任职状态
     * @param leaveDate 离职生效日期
     * @return 实际更新行数
     */
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public int updateEmployeeStatus(Long employeeId, Integer expectedEmployeeStatus,
                                    Integer employeeStatus, Date leaveDate) {
        Date jobLeaveDate = HrEmploymentStatusEnum.RESIGNED.getVal().equals(employeeStatus) ? leaveDate : null;
        int updated = baseMapper.updateEmployeeStatus(employeeId, expectedEmployeeStatus, employeeStatus, jobLeaveDate);
        if (updated != 1) {
            return updated;
        }
        updateEmployeeStatusHistory(employeeId, employeeStatus, leaveDate);
        publishStatusChanges(List.of(employeeId));
        return updated;
    }

    /**
     * 用户明确选择同步离职时，批量更新员工状态及最新履历，不创建离职审批申请。
     *
     * @param orgId 可信组织ID
     * @param jobs 已校验且尚未离职的工作信息
     * @param leaveDate 本次离职业务日期
     */
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public void resignEmployees(Long orgId, List<HrEmployeeFileJob> jobs, Date leaveDate) {
        if (jobs.isEmpty()) {
            return;
        }
        // 1. 一次读取最新履历并校验批量CAS，不能覆盖并发办理的任职状态。
        List<Long> employeeIds = jobs.stream().map(HrEmployeeFileJob::getEmployeeId).toList();
        Map<Long, HrEmployeeJobHistory> histories = jobHistoryService.getLatestHistoryByEmployeeIds(employeeIds).stream()
                .collect(Collectors.toMap(HrEmployeeJobHistory::getEmployeeId, Function.identity()));
        if (baseMapper.resignEmployees(orgId, jobs, leaveDate) != jobs.size()) {
            throw new ServiceException(HrErrorCode.DATA_CHANGED);
        }
        // 2. 缺少履历时补当前雇佣周期，已有履历只关闭最新周期，历史周期保持原样。
        List<HrEmployeeJobHistory> inserts = new ArrayList<>();
        List<HrEmployeeJobHistory> updates = new ArrayList<>();
        for (HrEmployeeFileJob job : jobs) {
            HrEmployeeJobHistory history = histories.get(job.getEmployeeId());
            if (history == null) {
                history = new HrEmployeeJobHistory();
                history.setEmployeeId(job.getEmployeeId());
                history.setEntryDate(job.getEntryDate() == null ? leaveDate : job.getEntryDate());
                history.setOrgId(job.getOrgId());
                history.setTenantId(job.getTenantId());
                inserts.add(history);
            } else {
                if (!Objects.equals(history.getOrgId(), orgId) || !Objects.equals(history.getTenantId(), job.getTenantId())) {
                    throw new ServiceException(HrErrorCode.DATA_CHANGED);
                }
                updates.add(history);
            }
            if (history.getEntryDate() != null && HrAttBusinessDate.of(history.getEntryDate()).isAfter(HrAttBusinessDate.of(leaveDate))) {
                throw new ServiceException(HrErrorCode.HR_EMPLOYEE_RELATION_STATUS_ERROR);
            }
            history.setStatus(HrEmployeeJobHistoryStatusEnum.RESIGNED.getVal());
            history.setLeaveDate(leaveDate);
        }
        if ((!inserts.isEmpty() && !jobHistoryService.saveBatch(inserts))
                || (!updates.isEmpty() && !jobHistoryService.updateBatchById(updates))) {
            throw new ServiceException(CommonErrorCode.EDIT_FAIL);
        }
        // 3. 复用原同步状态事件；关联用户已经禁用，不会再次触发反向禁用。
        publishStatusChanges(employeeIds);
        log.info("用户禁用同步员工离职完成，orgId={}，employees={}", orgId, jobs.size());
    }

    /**
     * 批量发布已落账的任职状态变化，不受考勤组是否存在影响。
     *
     * @param employeeIds 已成功更新任职状态的员工档案ID
     */
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public void publishStatusChanges(Collection<Long> employeeIds) {
        if (employeeIds == null || employeeIds.isEmpty()) {
            return;
        }
        // 一次装载组织身份，按真实租户组织发布；同步监听失败由原事务整体回滚。
        Map<String, List<HrEmployeeFileJob>> groups = baseMapper.getJobByEmployeeIds(employeeIds.stream().distinct().toList())
                .stream().collect(Collectors.groupingBy(job -> job.getTenantId() + ":" + job.getOrgId()));
        groups.values().stream().sorted(Comparator.comparing((List<HrEmployeeFileJob> jobs) -> jobs.get(0).getTenantId())
                .thenComparing(jobs -> jobs.get(0).getOrgId())).forEach(jobs -> {
            HrEmployeeFileJob first = jobs.get(0);
            applicationEventPublisher.publishEvent(new HrEmployeeStatusChangedEvent(this, first.getTenantId(),
                    first.getOrgId(), jobs.stream().map(HrEmployeeFileJob::getEmployeeId).distinct().toList()));
        });
        log.info("员工任职状态变更事件已处理，employees={}，organizations={}", employeeIds.size(), groups.size());
    }

    /**
     * 同步任职状态履历；离职状态写入生效日期，撤销当日离职状态时清除当日日期。
     *
     * @param employeeId 员工档案ID
     * @param employeeStatus 当前任职状态
     * @param effectiveDate 任职状态生效日期
     */
    public void updateEmployeeStatusHistory(Long employeeId, Integer employeeStatus, Date effectiveDate) {
        boolean resigned = HrEmploymentStatusEnum.RESIGNED.getVal().equals(employeeStatus);
        HrEmployeeJobHistory history = jobHistoryService.getLatestHistory(employeeId);
        if (history == null) {
            if (!resigned) {
                return;
            }
            HrEmployeeFileJob job = getJobByEmployeeId(employeeId);
            if (job == null) {
                return;
            }
            history = new HrEmployeeJobHistory();
            history.setEmployeeId(employeeId);
            history.setEntryDate(job.getEntryDate() == null ? effectiveDate : job.getEntryDate());
            history.setStatus(HrEmployeeJobHistoryStatusEnum.RESIGNED.getVal());
            history.setLeaveDate(effectiveDate);
            history.setOrgId(job.getOrgId());
            history.setTenantId(job.getTenantId());
            jobHistoryService.save(history);
        } else {
            Date leaveDate = resigned ? effectiveDate : null;
            if (resigned || (history.getLeaveDate() != null && HrAttBusinessDate.of(history.getLeaveDate())
                    .equals(HrAttBusinessDate.of(new Date())))) {
                history.setStatus(resigned ? HrEmployeeJobHistoryStatusEnum.RESIGNED.getVal()
                        : HrEmployeeJobHistoryStatusEnum.ON_JOB.getVal());
                history.setLeaveDate(leaveDate);
                jobHistoryService.updateJobHistory(history);
            }
        }
    }

    public Integer getEmployeeStatusByEmployeeId(Long employeeId) {
        HrEmployeeFileJob hrEmployeeFileJob = baseMapper.selectOne(new LambdaQueryWrapper<>(HrEmployeeFileJob.class)
                .eq(HrEmployeeFileJob::getEmployeeId, employeeId));
        if (hrEmployeeFileJob != null) {
            return hrEmployeeFileJob.getEmployeeStatus();
        }
        return null;
    }

    /**
     * 批量更新员工转正状态和转正日期。
     *
     * @param needUpdateJobs 待转正的工作信息
     */
    public void updateEmployeeRegularBatch(List<HrEmployeeFileJob> needUpdateJobs) {
        baseMapper.updateEmployeeRegularBatch(needUpdateJobs);
    }

    /**
     * 沿用员工导入流程批量更新工作信息。
     *
     * @param jobs 已校验的导入工作信息
     */
    public void updateJobForImport(List<HrEmployeeFileJob> jobs) {
        baseMapper.updateJobForImport(jobs);
    }

    /**
     * 按员工档案ID批量查询工作信息。
     *
     * @param employeeIds 员工档案ID
     * @return 对应工作信息
     */
    public List<HrEmployeeFileJob> selectByEmployeeIds(List<Long> employeeIds) {
        return baseMapper.selectList(new LambdaQueryWrapper<HrEmployeeFileJob>().in(HrEmployeeFileJob::getEmployeeId, employeeIds));
    }
}
