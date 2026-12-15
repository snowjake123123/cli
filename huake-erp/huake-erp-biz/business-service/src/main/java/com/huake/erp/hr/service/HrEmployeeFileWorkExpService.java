package com.huake.erp.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.hr.dao.HrEmployeeFileWorkExpMapper;
import com.huake.erp.hr.entity.HrEmployeeFileWorkExp;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 员工管理-工作经历信息业务层
 *
 * @author jiangzc
 * @since 2026-04-01
 */
@Service
public class HrEmployeeFileWorkExpService extends ServiceImpl<HrEmployeeFileWorkExpMapper,
        HrEmployeeFileWorkExp> {
    public List<HrEmployeeFileWorkExp> getWorkExpListByEmployeeId(Long employeeId) {
        return baseMapper.selectList(new LambdaQueryWrapper<>(HrEmployeeFileWorkExp.class)
                .eq(HrEmployeeFileWorkExp::getEmployeeId, employeeId)
                .orderByAsc(HrEmployeeFileWorkExp::getId));
    }

    public boolean existsDuplicate(HrEmployeeFileWorkExp entity, Long excludeId) {
        LambdaQueryWrapper<HrEmployeeFileWorkExp> wrapper = new LambdaQueryWrapper<HrEmployeeFileWorkExp>()
                .eq(HrEmployeeFileWorkExp::getEmployeeId, entity.getEmployeeId())
                .eq(HrEmployeeFileWorkExp::getCompanyName, entity.getCompanyName())
                .eq(HrEmployeeFileWorkExp::getStartDate, entity.getStartDate())
                .eq(HrEmployeeFileWorkExp::getEndDate, entity.getEndDate());
        if (excludeId != null) {
            wrapper.ne(HrEmployeeFileWorkExp::getId, excludeId);
        }
        return count(wrapper) > 0;
    }

    public Long findDuplicateId(HrEmployeeFileWorkExp entity) {
        HrEmployeeFileWorkExp result = getOne(new LambdaQueryWrapper<HrEmployeeFileWorkExp>()
                .eq(HrEmployeeFileWorkExp::getEmployeeId, entity.getEmployeeId())
                .eq(HrEmployeeFileWorkExp::getCompanyName, entity.getCompanyName())
                .eq(HrEmployeeFileWorkExp::getStartDate, entity.getStartDate())
                .eq(HrEmployeeFileWorkExp::getEndDate, entity.getEndDate())
                .select(HrEmployeeFileWorkExp::getId), false);
        return result == null ? null : result.getId();
    }
}
