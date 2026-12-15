package com.huake.erp.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.hr.dao.HrEmployeeFileEducationMapper;
import com.huake.erp.hr.entity.HrEmployeeFileEducation;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 员工档案- 教育背景业务层
 *
 * @author jiangzc
 * @since 2026-04-01
 */
@Service
public class HrEmployeeFileEducationService extends ServiceImpl<HrEmployeeFileEducationMapper,
        HrEmployeeFileEducation> {
    public List<HrEmployeeFileEducation> getEducationListByEmployeeId(Long employeeId) {
        return baseMapper.selectList(new LambdaQueryWrapper<>(HrEmployeeFileEducation.class)
                .eq(HrEmployeeFileEducation::getEmployeeId, employeeId)
                .orderByAsc(HrEmployeeFileEducation::getId));
    }

    public boolean existsDuplicate(HrEmployeeFileEducation entity, Long excludeId) {
        LambdaQueryWrapper<HrEmployeeFileEducation> wrapper = new LambdaQueryWrapper<HrEmployeeFileEducation>()
                .eq(HrEmployeeFileEducation::getEmployeeId, entity.getEmployeeId())
                .eq(HrEmployeeFileEducation::getSchoolName, entity.getSchoolName())
                .eq(HrEmployeeFileEducation::getStartDate, entity.getStartDate())
                .eq(HrEmployeeFileEducation::getEndDate, entity.getEndDate());
        if (excludeId != null) {
            wrapper.ne(HrEmployeeFileEducation::getId, excludeId);
        }
        return count(wrapper) > 0;
    }

    public Long findDuplicateId(HrEmployeeFileEducation entity) {
        HrEmployeeFileEducation result = getOne(new LambdaQueryWrapper<HrEmployeeFileEducation>()
                .eq(HrEmployeeFileEducation::getEmployeeId, entity.getEmployeeId())
                .eq(HrEmployeeFileEducation::getSchoolName, entity.getSchoolName())
                .eq(HrEmployeeFileEducation::getStartDate, entity.getStartDate())
                .eq(HrEmployeeFileEducation::getEndDate, entity.getEndDate())
                .select(HrEmployeeFileEducation::getId), false);
        return result == null ? null : result.getId();
    }
}
