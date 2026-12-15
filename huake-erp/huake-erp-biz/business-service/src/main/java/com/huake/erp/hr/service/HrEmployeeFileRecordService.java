package com.huake.erp.hr.service;

import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.entity.HrEmployeeFileBase;
import com.huake.erp.hr.entity.HrEmployeeFileCredential;
import com.huake.erp.hr.entity.HrEmployeeLeaveApply;
import com.huake.erp.hr.entity.HrEmployeeOnboardBase;
import com.huake.erp.hr.entity.HrEmployeeRegularApplyBase;
import com.huake.erp.hr.entity.HrEmployeeTransferApply;
import com.huake.erp.hr.enums.HrEmployeeEffectStatusEnum;
import com.huake.erp.hr.enums.HrEmployeeLeaveStatusEnum;
import com.huake.erp.hr.enums.HrEmployeeOnboardStatusEnum;
import com.huake.erp.hr.enums.HrEmployeeRegularStatusEnum;
import com.huake.erp.hr.vo.resp.HrEmployeeChangeRecordRespVo;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 员工档案记录：异动记录、绩效记录、培训记录等
 *
 * @author jiangzc
 * @since 2026-10-20
 */
@Slf4j
@Service
public class HrEmployeeFileRecordService {

    @Resource
    private HrEmployeeFileService employeeFileService;
    @Resource
    private HrEmployeeOnboardService onboardService;
    @Resource
    private HrEmployeeRegularApplyService regularApplyService;
    @Resource
    private HrEmployeeTransferService transferService;
    @Resource
    private HrEmployeeLeaveService leaveService;
    @Resource
    private HrEmployeeFileCredentialService credentialService;

    /**
     * 员工异动记录：已入职的入职申请单、已转正的转正申请单、已生效的调动申请单、已离职的离职申请单
     *
     * @param employeeId 员工ID
     * @return 异动记录，按异动日期倒序
     */
    public BaseResult<List<HrEmployeeChangeRecordRespVo>> changeRecords(Long employeeId) {
        HrEmployeeFileBase employee = employeeFileService.getOne(new LambdaQueryWrapper<HrEmployeeFileBase>()
                .eq(HrEmployeeFileBase::getId, employeeId)
                .eq(HrEmployeeFileBase::getOrgId, SecurityUtil.getUser().getOrgId()), false);
        if (employee == null) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_INFO_NOT_FOUND);
        }
        List<HrEmployeeChangeRecordRespVo> records = new ArrayList<>();
        collectOnboardRecords(employee, records);
        collectRegularRecords(employeeId, records);
        collectTransferRecords(employeeId, records);
        collectLeaveRecords(employeeId, records);
        // 按异动日期倒序
        records.sort(Comparator.comparing(HrEmployeeChangeRecordRespVo::getChangeDate,
                Comparator.nullsLast(Comparator.reverseOrder())));
        for (int i = 0; i < records.size(); i++) {
            records.get(i).setRowNum(i + 1);
        }
        return BaseResult.ofSuccess(records);
    }

    /**
     * 已入职的入职申请单：入职单与员工档案无ID关联，按证件号、手机号匹配
     */
    private void collectOnboardRecords(HrEmployeeFileBase employee, List<HrEmployeeChangeRecordRespVo> records) {
        HrEmployeeFileCredential credential = credentialService.getOne(new LambdaQueryWrapper<HrEmployeeFileCredential>()
                .eq(HrEmployeeFileCredential::getEmployeeId, employee.getId()), false);
        boolean hasIdMatch = credential != null && CharSequenceUtil.isNotBlank(credential.getIdNo());
        boolean hasPhoneMatch = CharSequenceUtil.isNotBlank(employee.getPhone());
        if (!hasIdMatch && !hasPhoneMatch) {
            return;
        }
        List<HrEmployeeOnboardBase> onboards = onboardService.list(new LambdaQueryWrapper<HrEmployeeOnboardBase>()
                .eq(HrEmployeeOnboardBase::getOnboardStatus, HrEmployeeOnboardStatusEnum.EMPLOYED.getVal())
                .and(w -> {
                    if (hasIdMatch) {
                        w.eq(HrEmployeeOnboardBase::getIdType, credential.getIdType())
                                .eq(HrEmployeeOnboardBase::getIdNo, credential.getIdNo());
                    }
                    if (hasPhoneMatch) {
                        if (hasIdMatch) {
                            w.or();
                        }
                        w.eq(HrEmployeeOnboardBase::getPhone, employee.getPhone());
                    }
                }));
        for (HrEmployeeOnboardBase onboard : onboards) {
            HrEmployeeChangeRecordRespVo record = new HrEmployeeChangeRecordRespVo();
            record.setChangeDate(onboard.getOnboardTime());
            record.setChangeType("入职");
            record.setRemark(onboard.getRemark());
            record.setApplyCode(onboard.getOnboardCode());
            record.setApplyUserName(onboard.getCreateName());
            records.add(record);
        }
    }

    private void collectRegularRecords(Long employeeId, List<HrEmployeeChangeRecordRespVo> records) {
        List<HrEmployeeRegularApplyBase> applies = regularApplyService.list(new LambdaQueryWrapper<HrEmployeeRegularApplyBase>()
                .eq(HrEmployeeRegularApplyBase::getEmployeeId, employeeId)
                .eq(HrEmployeeRegularApplyBase::getRegularStatus, HrEmployeeRegularStatusEnum.REGULARIZATION.getVal()));
        for (HrEmployeeRegularApplyBase apply : applies) {
            HrEmployeeChangeRecordRespVo record = new HrEmployeeChangeRecordRespVo();
            record.setChangeDate(apply.getApplyRegularDate());
            record.setChangeType("转正");
            record.setRemark(apply.getRegularReason());
            record.setApplyCode(apply.getRegularCode());
            record.setApplyUserName(apply.getCreateName());
            records.add(record);
        }
    }

    private void collectTransferRecords(Long employeeId, List<HrEmployeeChangeRecordRespVo> records) {
        List<HrEmployeeTransferApply> applies = transferService.list(new LambdaQueryWrapper<HrEmployeeTransferApply>()
                .eq(HrEmployeeTransferApply::getEmployeeId, employeeId)
                .eq(HrEmployeeTransferApply::getEffectStatus, HrEmployeeEffectStatusEnum.EFFECTED.getVal()));
        for (HrEmployeeTransferApply apply : applies) {
            HrEmployeeChangeRecordRespVo record = new HrEmployeeChangeRecordRespVo();
            record.setChangeDate(apply.getEffectDate());
            Integer transferType = apply.getTransferType();
            record.setChangeType(resolveTransferChangeType(transferType));
            record.setTransferType(transferType);
            record.setBeforeDeptName(apply.getDeptName());
            record.setBeforePostName(apply.getPostName());
            record.setAfterDeptName(apply.getAfterDeptName());
            record.setAfterPostName(apply.getAfterPostName());
            record.setRemark(apply.getReason());
            record.setApplyCode(apply.getCode());
            record.setApplyUserName(apply.getCreateName());
            records.add(record);
        }
    }

    private String resolveTransferChangeType(Integer transferType) {
        if (transferType == null) {
            return "调动";
        }
        return switch (transferType) {
            case 1 -> "调岗";
            case 2 -> "晋升";
            case 3 -> "降级";
            default -> "调动";
        };
    }

    private void collectLeaveRecords(Long employeeId, List<HrEmployeeChangeRecordRespVo> records) {
        List<HrEmployeeLeaveApply> applies = leaveService.list(new LambdaQueryWrapper<HrEmployeeLeaveApply>()
                .eq(HrEmployeeLeaveApply::getEmployeeId, employeeId)
                .eq(HrEmployeeLeaveApply::getLeaveStatus, HrEmployeeLeaveStatusEnum.LEFT.getVal()));
        for (HrEmployeeLeaveApply apply : applies) {
            HrEmployeeChangeRecordRespVo record = new HrEmployeeChangeRecordRespVo();
            record.setChangeDate(apply.getLeaveDate());
            record.setChangeType("离职");
            record.setRemark(apply.getRemark());
            record.setApplyCode(apply.getCode());
            record.setApplyUserName(apply.getCreateName());
            records.add(record);
        }
    }
}
