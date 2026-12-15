package com.huake.erp.hr.service;

import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.hr.entity.HrEmployeeFileContract;
import com.huake.erp.hr.entity.HrEmployeeFileEducation;
import com.huake.erp.hr.entity.HrEmployeeFileWorkExp;
import com.huake.erp.hr.vo.req.HrEmployeeImportDataVo;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 员工档案导入重复数据校验
 *
 * @author lwk
 * @since 2026-09-03
 */
@Service
public class HrEmployeeImportDuplicateValidateService {

    @Resource
    private HrEmployeeFileEducationService educationService;
    @Resource
    private HrEmployeeFileWorkExpService workExpService;
    @Resource
    private HrEmployeeFileContractService contractService;

    public void validate(HrEmployeeImportDataVo importDataVo, Integer duplicateHandlingMode) {
        Long employeeId = importDataVo.getExistingEmployeeId();
        if (employeeId == null) {
            return;
        }
        validateEducation(importDataVo, employeeId, duplicateHandlingMode);
        validateWorkExp(importDataVo, employeeId, duplicateHandlingMode);
        validateContract(importDataVo, employeeId, duplicateHandlingMode);
    }

    private void validateEducation(HrEmployeeImportDataVo importDataVo, Long employeeId, Integer duplicateHandlingMode) {
        if (CharSequenceUtil.isBlank(importDataVo.getSchoolName()) || importDataVo.getEducationStartDate() == null
                || importDataVo.getEducationEndDate() == null) {
            return;
        }
        HrEmployeeFileEducation education = new HrEmployeeFileEducation();
        education.setEmployeeId(employeeId);
        education.setSchoolName(importDataVo.getSchoolName());
        education.setStartDate(importDataVo.getEducationStartDate());
        education.setEndDate(importDataVo.getEducationEndDate());
        Long duplicateId = educationService.findDuplicateId(education);
        if (duplicateId != null) {
            if (Integer.valueOf(1).equals(duplicateHandlingMode)) {
                importDataVo.setEducationDuplicateId(duplicateId);
            } else {
                importDataVo.setSkipEducation(true);
            }
        }
    }

    private void validateWorkExp(HrEmployeeImportDataVo importDataVo, Long employeeId, Integer duplicateHandlingMode) {
        if (CharSequenceUtil.isBlank(importDataVo.getBeforeCompanyName()) || importDataVo.getBeforeWorkStartDate() == null
                || importDataVo.getBeforeWorkEndDate() == null) {
            return;
        }
        HrEmployeeFileWorkExp workExp = new HrEmployeeFileWorkExp();
        workExp.setEmployeeId(employeeId);
        workExp.setCompanyName(importDataVo.getBeforeCompanyName());
        workExp.setStartDate(importDataVo.getBeforeWorkStartDate());
        workExp.setEndDate(importDataVo.getBeforeWorkEndDate());
        Long duplicateId = workExpService.findDuplicateId(workExp);
        if (duplicateId != null) {
            if (Integer.valueOf(1).equals(duplicateHandlingMode)) {
                importDataVo.setWorkExpDuplicateId(duplicateId);
            } else {
                importDataVo.setSkipWorkExp(true);
            }
        }
    }

    private void validateContract(HrEmployeeImportDataVo importDataVo, Long employeeId, Integer duplicateHandlingMode) {
        if (CharSequenceUtil.isBlank(importDataVo.getContractCompany()) || importDataVo.getContractStartDate() == null
                || importDataVo.getContractEndDate() == null) {
            return;
        }
        HrEmployeeFileContract contract = new HrEmployeeFileContract();
        contract.setEmployeeId(employeeId);
        contract.setSignCompany(importDataVo.getContractCompany());
        contract.setStartDate(importDataVo.getContractStartDate());
        contract.setEndDate(importDataVo.getContractEndDate());
        Long duplicateId = contractService.findDuplicateId(contract);
        if (duplicateId != null) {
            if (Integer.valueOf(1).equals(duplicateHandlingMode)) {
                importDataVo.setContractDuplicateId(duplicateId);
            } else {
                importDataVo.setSkipContract(true);
            }
        }
    }
}
