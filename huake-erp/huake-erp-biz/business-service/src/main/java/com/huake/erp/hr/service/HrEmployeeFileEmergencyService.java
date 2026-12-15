package com.huake.erp.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.hr.dao.HrEmployeeFileEmergencyMapper;
import com.huake.erp.hr.entity.HrEmployeeFileEmergency;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 员工档案-紧急联系人信息业务层
 *
 * @author jiangzc
 * @since 2026-04-01
 */
@Service
public class HrEmployeeFileEmergencyService extends ServiceImpl<HrEmployeeFileEmergencyMapper, HrEmployeeFileEmergency> {
    public HrEmployeeFileEmergency getEmergencyContactByEmployeeId(Long employeeId) {
        return baseMapper.selectOne(new LambdaQueryWrapper<>(HrEmployeeFileEmergency.class)
                .eq(HrEmployeeFileEmergency::getEmployeeId, employeeId)
                .orderByAsc(HrEmployeeFileEmergency::getId));
    }

    public List<HrEmployeeFileEmergency> selectByEmployeeIds(List<Long> employeeIds) {
        return baseMapper.selectList(new LambdaQueryWrapper<HrEmployeeFileEmergency>().in(HrEmployeeFileEmergency::getEmployeeId, employeeIds));
    }

    public void updateEmergencyForImport(List<HrEmployeeFileEmergency> entitys) {
        baseMapper.updateEmergencyForImport(entitys);
    }
}
