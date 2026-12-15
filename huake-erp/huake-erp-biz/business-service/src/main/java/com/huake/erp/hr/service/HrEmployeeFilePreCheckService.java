package com.huake.erp.hr.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.HrEmployeeFileMapper;
import com.huake.erp.hr.entity.HrEmployeeFileBase;
import com.huake.erp.hr.enums.HrEmploymentStatusEnum;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.service.SysUserRoleService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 员工档案前置校验
 *
 * @author jiangzhongcheng
 * @version 1.0
 * @since 2026-10-23
 */
@Service
public class HrEmployeeFilePreCheckService {

    @Resource
    private HrEmployeeFileMapper employeeFileMapper;
    @Resource
    private HrEmployeeFileJobService employeeFileJobService;
    @Resource
    private HrEmployeeRegularApplyService regularApplyService;
    @Resource
    private HrEmployeeTransferService transferService;
    @Resource
    private HrEmployeeLeaveService leaveService;
    @Resource
    private SysUserRoleService userRoleService;

    public BaseResult<Boolean> preRegularCheck(Long employeeId) {
        // 员工状态
        HrEmployeeFileBase base = employeeFileMapper.selectById(employeeId);
        if (base == null) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_NOT_EXIST);
        }
        Integer employeeStatus = employeeFileJobService.getEmployeeStatusByEmployeeId(employeeId);
        if (ObjectUtil.isNull(employeeStatus) || !ObjectUtil.equals(employeeStatus, HrEmploymentStatusEnum.PROBATION.getVal())) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_NOT_PROBATION_STATUS);
        }
        // 转正申请单校验
        Boolean b = regularApplyService.preRegularCheck(employeeId);
        if (Boolean.FALSE.equals(b)) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_REGULAR_APPLY_EXIST);
        }
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    public BaseResult<Boolean> preTransferCheck(Long employeeId) {
        // 员工状态
        HrEmployeeFileBase base = employeeFileMapper.selectById(employeeId);
        if (base == null) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_NOT_EXIST);
        }
        Integer employeeStatus = employeeFileJobService.getEmployeeStatusByEmployeeId(employeeId);
        if (Objects.nonNull(employeeStatus) && ObjectUtil.equals(employeeStatus, HrEmploymentStatusEnum.RESIGNED.getVal())) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_LEAVE_ALREADY_EXISTS);
        }
        // 调动申请单校验
        Boolean b = transferService.preTransferCheck(employeeId);
        if (Boolean.FALSE.equals(b)) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_TRANSFER_DUPLICATE);
        }
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    public BaseResult<Boolean> preLeaveCheck(Long employeeId) {
        // 员工状态
        HrEmployeeFileBase base = employeeFileMapper.selectById(employeeId);
        if (base == null) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_NOT_EXIST);
        }
        Integer employeeStatus = employeeFileJobService.getEmployeeStatusByEmployeeId(employeeId);
        if (Objects.nonNull(employeeStatus) && ObjectUtil.equals(employeeStatus, HrEmploymentStatusEnum.RESIGNED.getVal())) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_ALREADY_LEFT);
        }
        Boolean b = leaveService.preLeaveCheck(employeeId);
        if (Boolean.FALSE.equals(b)) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_LEAVE_DUPLICATE);
        }
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    /**
     * 删除员工档案 - 前置校验
     * <p>校验员工是否选中、是否存在、在途单据（待生效的转正、调动或离职申请）以及关联用户为总经理的禁用阻断</p>
     *
     * @param employeeIds 选中的员工IDs
     * @return 校验结果
     */
    public BaseResult<Boolean> preDeleteCheck(List<Long> employeeIds) {
        if (CollUtil.isEmpty(employeeIds)) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_NOT_SELECTED);
        }
        Long orgId = SecurityUtil.getUser().getOrgId();
        Set<Long> employeeIdSet = new LinkedHashSet<>(employeeIds);
        List<HrEmployeeFileBase> employees = getCurrentOrgEmployees(employeeIdSet, orgId);
        if (employees.size() != employeeIdSet.size()) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_INFO_NOT_FOUND);
        }

        // 在途单据校验：存在待生效的转正、调动或离职申请时不可删除
        for (HrEmployeeFileBase emp : employees) {
            if (Boolean.FALSE.equals(regularApplyService.preRegularCheck(emp.getId()))
                    || Boolean.FALSE.equals(transferService.preTransferCheck(emp.getId()))
                    || Boolean.FALSE.equals(leaveService.preLeaveCheck(emp.getId()))) {
                return BaseResult.ofFailWithArgs(HrErrorCode.HR_EMPLOYEE_FILE_DELETE_HAS_PENDING_APPLY, emp.getEmployeeName());
            }
        }

        // 用户禁用阻断校验：总经理不能被禁用（与用户启停校验一致），提前定位并提示具体员工
        List<Long> relationUserIds = employees.stream().map(HrEmployeeFileBase::getUserId)
                .filter(Objects::nonNull).collect(Collectors.toList());
        if (CollUtil.isNotEmpty(relationUserIds) && userRoleService.isGeneralManager(relationUserIds)) {
            String employeeName = employees.stream()
                    .filter(emp -> ObjectUtil.isNotNull(emp.getUserId())
                            && userRoleService.isGeneralManager(Collections.singletonList(emp.getUserId())))
                    .map(HrEmployeeFileBase::getEmployeeName)
                    .findFirst().orElse(StrUtil.EMPTY);
            return BaseResult.ofFailWithArgs(HrErrorCode.HR_EMPLOYEE_FILE_DELETE_GENERAL_MANAGER, employeeName);
        }
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    private List<HrEmployeeFileBase> getCurrentOrgEmployees(Set<Long> employeeIds, Long orgId) {
        return employeeFileMapper.selectList(new LambdaQueryWrapper<HrEmployeeFileBase>()
                .in(HrEmployeeFileBase::getId, employeeIds)
                .eq(HrEmployeeFileBase::getOrgId, orgId));
    }
}
