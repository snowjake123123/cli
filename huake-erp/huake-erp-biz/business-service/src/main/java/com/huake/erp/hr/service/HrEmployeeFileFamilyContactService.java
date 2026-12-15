package com.huake.erp.hr.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.HrEmployeeFileFamilyContactMapper;
import com.huake.erp.hr.entity.HrEmployeeFileFamily;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 员工家庭联系人信息业务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-07-04
 */
@Service
public class HrEmployeeFileFamilyContactService extends ServiceImpl<HrEmployeeFileFamilyContactMapper,
        HrEmployeeFileFamily> {

    /**
     * 新增家庭联系人信息
     *
     * @param id             员工档案id
     * @param familyContacts 家庭联系人信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void insertBatch(Long id, List<HrEmployeeFileFamily> familyContacts) {
        if (CollUtil.isNotEmpty(familyContacts)) {
            Long orgId = SecurityUtil.getUser().getOrgId();
            familyContacts.forEach(e -> {
                e.setEmployeeId(id);
                e.setOrgId(orgId);
            });
            saveBatch(familyContacts);
        }
    }

    /**
     * 更新员工家庭联系人信息
     *
     * @param id             员工档案id
     * @param familyContacts 家庭联系人信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void editBatch(Long id, List<HrEmployeeFileFamily> familyContacts) {
        baseMapper.delete(new LambdaQueryWrapper<HrEmployeeFileFamily>()
                .eq(HrEmployeeFileFamily::getEmployeeId, id));
        insertBatch(id, familyContacts);
    }

    public List<HrEmployeeFileFamily> getFamilyContactList(Long employeeId) {
        return baseMapper.selectList(new LambdaQueryWrapper<>(HrEmployeeFileFamily.class)
                .eq(HrEmployeeFileFamily::getEmployeeId, employeeId)
                .orderByAsc(HrEmployeeFileFamily::getId));
    }
}
