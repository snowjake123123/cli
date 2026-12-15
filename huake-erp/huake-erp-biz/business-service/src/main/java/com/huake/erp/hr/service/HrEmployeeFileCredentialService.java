package com.huake.erp.hr.service;

import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.vo.req.inq.EditPartialVo;
import com.huake.erp.hr.dao.HrEmployeeFileCredentialMapper;
import com.huake.erp.hr.entity.HrEmployeeFileCredential;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.ErrorCodeModel;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @author jiangzc
 * @since 2026-04-09
 */
@Service
public class HrEmployeeFileCredentialService extends ServiceImpl<HrEmployeeFileCredentialMapper, HrEmployeeFileCredential> {
    public HrEmployeeFileCredential getCredentialByEmployeeId(Long employeeId) {
        return baseMapper.selectOne(new LambdaQueryWrapper<>(HrEmployeeFileCredential.class).eq(HrEmployeeFileCredential::getEmployeeId, employeeId));
    }

    public ErrorCodeModel check(EditPartialVo partialVo) {
        HrEmployeeFileCredential credential = baseMapper.selectById(partialVo.getId());
        if (ObjectUtil.isNull(credential)) {
            return HrErrorCode.HR_EMPLOYEE_ALREADY_EXISTS;
        }

//        // 证件类型和证件号码不能重复
//        Map<String, Object> fieldMap = partialVo.getFieldMap();
//        // 同时修改 证件类型和证件号码
//        if (fieldMap.containsKey("idType") && fieldMap.containsKey("idNo")) {
//            try {
//                Integer idType = (Integer) fieldMap.get("idType");
//                String idNo = (String) fieldMap.get("idNo");
//                Long phoneCount = baseMapper.selectCount(new LambdaQueryWrapper<>(HrEmployeeFileCredential.class)
//                        .ne(HrEmployeeFileCredential::getId, partialVo.getId())
//                        .eq(HrEmployeeFileCredential::getIdType, idType)
//                        .eq(HrEmployeeFileCredential::getIdNo, idNo)
//                        .eq(HrEmployeeFileCredential::getOrgId, credential.getOrgId()));
//                if (phoneCount > 0) {
//                    return HrErrorCode.HR_EMPLOYEE_ALREADY_EXISTS;
//                }
//            } catch (Exception e) {
//                return HrErrorCode.HR_EMPLOYEE_UPDATE_PARAM_ERROR;
//            }
//        }
//        // 只修改 证件类型
//        if (fieldMap.containsKey("idType") && !fieldMap.containsKey("idNo")) {
//            try {
//                Integer idType = (Integer) fieldMap.get("idType");
//                String idNo = (String) fieldMap.get("idNo");
//                Long phoneCount = baseMapper.selectCount(new LambdaQueryWrapper<>(HrEmployeeFileCredential.class)
//                        .ne(HrEmployeeFileCredential::getId, partialVo.getId())
//                        .eq(HrEmployeeFileCredential::getIdType, idType)
//                        .eq(HrEmployeeFileCredential::getIdNo, credential.getIdNo())
//                        .eq(HrEmployeeFileCredential::getOrgId, credential.getOrgId()));
//                if (phoneCount > 0) {
//                    return HrErrorCode.HR_EMPLOYEE_ALREADY_EXISTS;
//                }
//            } catch (Exception e) {
//                return HrErrorCode.HR_EMPLOYEE_UPDATE_PARAM_ERROR;
//            }
//        }
//        // 只修改 证件号码
//        if (fieldMap.containsKey("idNo") && !fieldMap.containsKey("idType")) {
//            String idNo = (String) fieldMap.get("idNo");
//            Long phoneCount = baseMapper.selectCount(new LambdaQueryWrapper<>(HrEmployeeFileCredential.class)
//                    .ne(HrEmployeeFileCredential::getId, partialVo.getId())
//                    .eq(HrEmployeeFileCredential::getIdType, credential.getIdType())
//                    .eq(HrEmployeeFileCredential::getIdNo, idNo)
//                    .eq(HrEmployeeFileCredential::getOrgId, credential.getOrgId()));
//            if (phoneCount > 0) {
//                return HrErrorCode.HR_EMPLOYEE_ALREADY_EXISTS;
//            }
//        }
        return null;
    }

    public List<HrEmployeeFileCredential> selectByEmployeeIds(List<Long> employeeIds) {
        return baseMapper.selectList(new LambdaQueryWrapper<HrEmployeeFileCredential>().in(HrEmployeeFileCredential::getEmployeeId, employeeIds));
    }

    public void updateCredentialForImport(List<HrEmployeeFileCredential> entitys) {
        baseMapper.updateCredentialForImport(entitys);
    }
}
