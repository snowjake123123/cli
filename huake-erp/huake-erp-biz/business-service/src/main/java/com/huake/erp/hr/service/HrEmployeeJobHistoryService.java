package com.huake.erp.hr.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.hr.dao.HrEmployeeJobHistoryMapper;
import com.huake.erp.hr.entity.HrEmployeeFileJob;
import com.huake.erp.hr.entity.HrEmployeeJobHistory;
import com.huake.erp.hr.enums.HrEmployeeJobHistoryStatusEnum;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @author jiangzc
 * @since 2026-04-03
 */
@Service
public class HrEmployeeJobHistoryService extends ServiceImpl<HrEmployeeJobHistoryMapper, HrEmployeeJobHistory> {
    public void addEmployeeJobHistory(HrEmployeeFileJob job) {
        HrEmployeeJobHistory jobHistory = new HrEmployeeJobHistory();
        jobHistory.setEmployeeId(job.getEmployeeId());
        jobHistory.setEntryDate(job.getEntryDate());
        jobHistory.setLeaveDate(null);
        jobHistory.setStatus(HrEmployeeJobHistoryStatusEnum.ON_JOB.getVal());
        jobHistory.setOrgId(job.getOrgId());
        jobHistory.setTenantId(job.getTenantId());
        save(jobHistory);
    }

    public HrEmployeeJobHistory getLatestHistory(Long employeeId) {
        return baseMapper.getLatestHistory(employeeId);
    }

    public void updateJobHistory(HrEmployeeJobHistory history) {
        baseMapper.updateJobHistory(history);
    }

    public List<HrEmployeeJobHistory> getLatestHistoryByEmployeeIds(List<Long> employeeIds) {
        return baseMapper.getLatestHistoryByEmployeeIds(employeeIds);
    }

    public void updateJobHistoryForImport(List<HrEmployeeJobHistory> entitys) {
        baseMapper.updateJobHistoryForImport(entitys);
    }
}
