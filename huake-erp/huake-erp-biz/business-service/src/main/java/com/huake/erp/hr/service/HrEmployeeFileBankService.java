package com.huake.erp.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.hr.dao.HrEmployeeFileBankMapper;
import com.huake.erp.hr.entity.HrEmployeeFileBank;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 员工管理-银行账户业务层
 *
 * @author jiangzc
 * @since 2026-04-01
 */
@Service
public class HrEmployeeFileBankService extends ServiceImpl<HrEmployeeFileBankMapper, HrEmployeeFileBank> {
    public HrEmployeeFileBank getBankByEmployeeId(Long employeeId) {
        return baseMapper.selectOne(new LambdaQueryWrapper<>(HrEmployeeFileBank.class).eq(HrEmployeeFileBank::getEmployeeId, employeeId));
    }

    public List<HrEmployeeFileBank> selectByEmployeeIds(List<Long> employeeIds) {
        return baseMapper.selectList(new LambdaQueryWrapper<HrEmployeeFileBank>().in(HrEmployeeFileBank::getEmployeeId, employeeIds));
    }

    public void updateBankForImport(List<HrEmployeeFileBank> entitys) {
        baseMapper.updateBankForImport(entitys);
    }
}
