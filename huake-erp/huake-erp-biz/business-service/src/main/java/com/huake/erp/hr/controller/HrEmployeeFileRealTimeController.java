package com.huake.erp.hr.controller;

import com.huake.erp.business.vo.req.inq.EditPartialVo;
import com.huake.erp.hr.entity.HrEmployeeFileDeptPost;
import com.huake.erp.hr.entity.HrEmployeeFileFamily;
import com.huake.erp.hr.entity.HrEmployeeFileWorkExp;
import com.huake.erp.hr.service.HrEmployeeFileRealTimeService;
import com.huake.erp.hr.vo.req.HrEmployeeFileAttachRealTimeVo;
import com.huake.erp.hr.vo.req.HrEmployeeFileCertificateVo;
import com.huake.erp.hr.vo.req.HrEmployeeFileContractVo;
import com.huake.erp.hr.vo.req.HrEmployeeFileEducationVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * @author jiangzc
 * @since 2026-04-02
 */
@Api(tags = "员工档案实时保存接口")
@RestController
@RequestMapping(ApiUrlConstant.HR + "employee/file/realtime")
public class HrEmployeeFileRealTimeController {

    @Resource
    private HrEmployeeFileRealTimeService hrEmployeeFileRealTimeService;

    @ApiOperation("修改-基础信息")
    @PostMapping("/base/update")
    public BaseResult<Boolean> updateBase(@Validated @RequestBody EditPartialVo partialVo) {
        return hrEmployeeFileRealTimeService.updateBase(partialVo);
    }

    @ApiOperation("修改-工作信息")
    @PostMapping("/job/update/{employeeId}")
    public BaseResult<Boolean> updateJob(@PathVariable("employeeId") Long employeeId, @Validated @RequestBody EditPartialVo partialVo) {
        return hrEmployeeFileRealTimeService.updateJob(employeeId, partialVo);
    }

    @ApiOperation("修改-部门岗位信息")
    @PostMapping("/job/dept/update/{employeeId}")
    public BaseResult<Boolean> updateDeptPost(@PathVariable("employeeId") Long employeeId, @Validated @RequestBody EditPartialVo partialVo) {
        return hrEmployeeFileRealTimeService.updateDeptPost(employeeId, partialVo);
    }

    @PostMapping("/job/dept/add")
    @SysLog(value = "新增-部门岗位信息", logType = LogEnumType.INSERT)
    @ApiOperation("新增-部门岗位信息")
    public BaseResult<Long> addDeptPost(@RequestBody HrEmployeeFileDeptPost deptPost) {
        return hrEmployeeFileRealTimeService.addDeptPost(deptPost);
    }

    @PostMapping("/job/dept/delete")
    @SysLog(value = "删除部门岗位信息", logType = LogEnumType.DEL)
    @ApiOperation("删除部门岗位信息")
    public BaseResult<Void> deleteDeptPost(@RequestBody List<Long> ids) {
        return hrEmployeeFileRealTimeService.deleteDeptPost(ids);
    }

    // ===================== 3. 家庭信息 =====================
    @ApiOperation("修改-家庭信息")
    @PostMapping("/family/update/{employeeId}")
    public BaseResult<Boolean> updateFamily(@PathVariable("employeeId") Long employeeId, @Validated @RequestBody EditPartialVo partialVo) {
        return hrEmployeeFileRealTimeService.updateFamily(employeeId, partialVo);
    }

    @PostMapping("/family/add")
    @SysLog(value = "新增-家庭信息", logType = LogEnumType.INSERT)
    @ApiOperation("新增-家庭信息")
    public BaseResult<Long> addFamily(@RequestBody HrEmployeeFileFamily family) {
        return hrEmployeeFileRealTimeService.addFamily(family);
    }

    @PostMapping("/family/delete")
    @SysLog(value = "删除家庭信息", logType = LogEnumType.DEL)
    @ApiOperation("删除家庭信息")
    public BaseResult<Void> deleteFamily(@RequestBody List<Long> ids) {
        return hrEmployeeFileRealTimeService.deleteFamily(ids);
    }


    // ===================== 4. 紧急联系人 =====================
    @ApiOperation("保存-紧急联系人")
    @PostMapping("/emergency/update/{employeeId}")
    public BaseResult<Boolean> updateEmergency(@PathVariable("employeeId") Long employeeId, @Validated @RequestBody EditPartialVo partialVo) {
        return hrEmployeeFileRealTimeService.updateEmergency(employeeId, partialVo);
    }

    // ===================== 5. 教育背景 =====================
    @ApiOperation("保存-教育背景")
    @PostMapping("/education/update/{employeeId}")
    public BaseResult<Boolean> updateEducation(@PathVariable("employeeId") Long employeeId, @Validated @RequestBody EditPartialVo partialVo) {
        return hrEmployeeFileRealTimeService.updateEducation(employeeId, partialVo);
    }

    @PostMapping("/education/add")
    @SysLog(value = "新增-教育背景", logType = LogEnumType.INSERT)
    @ApiOperation("新增-教育背景")
    public BaseResult<Long> addEducation(@RequestBody HrEmployeeFileEducationVo education) {
        return hrEmployeeFileRealTimeService.addEducation(education);
    }

    @PostMapping("/education/delete")
    @SysLog(value = "删除教育背景", logType = LogEnumType.DEL)
    @ApiOperation("删除教育背景")
    public BaseResult<Void> deleteEducation(@RequestBody List<Long> ids) {
        return hrEmployeeFileRealTimeService.deleteEducation(ids);
    }

    // ===================== 6. 工作经历 =====================
    @ApiOperation("保存-工作经历")
    @PostMapping("/workExp/update/{employeeId}")
    public BaseResult<Boolean> updateWorkExp(@PathVariable("employeeId") Long employeeId, @Validated @RequestBody EditPartialVo partialVo) {
        return hrEmployeeFileRealTimeService.updateWorkExp(employeeId, partialVo);
    }

    @PostMapping("/workExp/add")
    @SysLog(value = "新增-工作经历", logType = LogEnumType.INSERT)
    @ApiOperation("新增-工作经历")
    public BaseResult<Long> addWorkExp(@RequestBody HrEmployeeFileWorkExp workExp) {
        return hrEmployeeFileRealTimeService.addWorkExp(workExp);
    }

    @PostMapping("/workExp/delete")
    @SysLog(value = "删除工作经历", logType = LogEnumType.DEL)
    @ApiOperation("删除工作经历")
    public BaseResult<Void> deleteWorkExp(@RequestBody List<Long> ids) {
        return hrEmployeeFileRealTimeService.deleteWorkExp(ids);
    }

    // ===================== 7. 资格证书 =====================
    @ApiOperation("保存-资格证书")
    @PostMapping("/certificate/update/{employeeId}")
    public BaseResult<Boolean> updateCertificate(@PathVariable("employeeId") Long employeeId, @Validated @RequestBody EditPartialVo partialVo) {
        return hrEmployeeFileRealTimeService.updateCertificate(employeeId, partialVo);
    }

    @PostMapping("/certificate/add")
    @SysLog(value = "新增-资格证书", logType = LogEnumType.INSERT)
    @ApiOperation("新增-资格证书")
    public BaseResult<Long> addCertificate(@RequestBody HrEmployeeFileCertificateVo certificate) {
        return hrEmployeeFileRealTimeService.addCertificate(certificate);
    }

    @PostMapping("/certificate/delete")
    @SysLog(value = "删除资格证书", logType = LogEnumType.DEL)
    @ApiOperation("删除资格证书")
    public BaseResult<Void> deleteCertificate(@RequestBody List<Long> ids) {
        return hrEmployeeFileRealTimeService.deleteCertificate(ids);
    }

    // ===================== 8. 合同信息 =====================
    @ApiOperation("保存-合同信息")
    @PostMapping("/contract/update/{employeeId}")
    public BaseResult<Boolean> updateContract(@PathVariable("employeeId") Long employeeId, @Validated @RequestBody EditPartialVo partialVo) {
        return hrEmployeeFileRealTimeService.updateContract(employeeId, partialVo);
    }

    @PostMapping("/contract/add")
    @SysLog(value = "新增-合同信息", logType = LogEnumType.INSERT)
    @ApiOperation("新增-合同信息")
    public BaseResult<Long> addContract(@RequestBody HrEmployeeFileContractVo contract) {
        return hrEmployeeFileRealTimeService.addContract(contract);
    }

    @PostMapping("/contract/delete")
    @SysLog(value = "删除合同信息", logType = LogEnumType.DEL)
    @ApiOperation("删除合同信息")
    public BaseResult<Void> deleteContract(@RequestBody List<Long> ids) {
        return hrEmployeeFileRealTimeService.deleteContract(ids);
    }

    // ===================== 9. 银行账户 =====================
    @ApiOperation("保存-银行账户")
    @PostMapping("/bank/update/{employeeId}")
    public BaseResult<Boolean> updateBank(@PathVariable("employeeId") Long employeeId, @Validated @RequestBody EditPartialVo partialVo) {
        return hrEmployeeFileRealTimeService.updateBank(employeeId, partialVo);
    }

    // ===================== 10. 证件信息 =====================
    @ApiOperation("保存-证件信息")
    @PostMapping("/credential/update/{employeeId}")
    public BaseResult<Boolean> updateCredential(@PathVariable("employeeId") Long employeeId, @Validated @RequestBody EditPartialVo partialVo) {
        return hrEmployeeFileRealTimeService.updateCredential(employeeId, partialVo);
    }

    // ===================== 11. 个人资料 =====================
    @ApiOperation("保存-附件信息")
    @PostMapping("/attach/update")
    public BaseResult<List<BizFileResp>> updatePersonalData(@RequestBody HrEmployeeFileAttachRealTimeVo attrVo) {
        return hrEmployeeFileRealTimeService.updatePersonalData(attrVo);
    }
}
