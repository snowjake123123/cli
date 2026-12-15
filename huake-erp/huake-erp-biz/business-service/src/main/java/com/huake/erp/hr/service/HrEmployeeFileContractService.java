package com.huake.erp.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.hr.dao.HrEmployeeFileContractMapper;
import com.huake.erp.hr.entity.HrEmployeeFileContract;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @author jiangzc
 * @since 2026-04-09
 */
@Service
public class HrEmployeeFileContractService extends ServiceImpl<HrEmployeeFileContractMapper,
        HrEmployeeFileContract> {
    public List<HrEmployeeFileContract> getContractListByEmployeeId(Long employeeId) {
        return baseMapper.selectList(new LambdaQueryWrapper<>(HrEmployeeFileContract.class)
                .eq(HrEmployeeFileContract::getEmployeeId, employeeId)
                .orderByAsc(HrEmployeeFileContract::getId));
    }

    public boolean existsDuplicate(HrEmployeeFileContract entity, Long excludeId) {
        LambdaQueryWrapper<HrEmployeeFileContract> wrapper = new LambdaQueryWrapper<HrEmployeeFileContract>()
                .eq(HrEmployeeFileContract::getEmployeeId, entity.getEmployeeId())
                .eq(HrEmployeeFileContract::getSignCompany, entity.getSignCompany())
                .eq(HrEmployeeFileContract::getStartDate, entity.getStartDate())
                .eq(HrEmployeeFileContract::getEndDate, entity.getEndDate());
        if (excludeId != null) {
            wrapper.ne(HrEmployeeFileContract::getId, excludeId);
        }
        return count(wrapper) > 0;
    }

    public Long findDuplicateId(HrEmployeeFileContract entity) {
        HrEmployeeFileContract result = getOne(new LambdaQueryWrapper<HrEmployeeFileContract>()
                .eq(HrEmployeeFileContract::getEmployeeId, entity.getEmployeeId())
                .eq(HrEmployeeFileContract::getSignCompany, entity.getSignCompany())
                .eq(HrEmployeeFileContract::getStartDate, entity.getStartDate())
                .eq(HrEmployeeFileContract::getEndDate, entity.getEndDate())
                .select(HrEmployeeFileContract::getId), false);
        return result == null ? null : result.getId();
    }
}
