package com.huake.erp.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.hr.dao.HrEmployeeFileCertificateMapper;
import com.huake.erp.hr.entity.HrEmployeeFileCertificate;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 员工 资格证书信息
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-07-04
 */
@Service
public class HrEmployeeFileCertificateService extends ServiceImpl<HrEmployeeFileCertificateMapper, HrEmployeeFileCertificate> {
    public List<HrEmployeeFileCertificate> getCertificateListByEmployeeId(Long employeeId) {
        return baseMapper.selectList(new LambdaQueryWrapper<HrEmployeeFileCertificate>()
                .eq(HrEmployeeFileCertificate::getEmployeeId, employeeId)
                .orderByAsc(HrEmployeeFileCertificate::getId));
    }
}
