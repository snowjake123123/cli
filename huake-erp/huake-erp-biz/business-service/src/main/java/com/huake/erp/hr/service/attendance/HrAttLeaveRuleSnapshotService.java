package com.huake.erp.hr.service.attendance;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.hr.dao.attendance.HrAttLeaveBalanceMapper;
import com.huake.erp.hr.dao.attendance.HrAttLeaveHandoverMapper;
import com.huake.erp.hr.entity.attendance.HrAttApply;
import com.huake.erp.hr.entity.attendance.HrAttLeave;
import com.huake.erp.hr.entity.attendance.HrAttLeaveHandover;
import com.huake.erp.hr.entity.attendance.HrAttLeavePrenatalRule;
import com.huake.erp.hr.entity.attendance.HrAttLeaveType;
import com.huake.erp.hr.enums.attendance.HrAttLeaveTemplateTypeEnum;
import com.huake.erp.hr.vo.dto.attendance.HrAttGrantEmployeeDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttLeaveRuleContext;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.system.entity.SysFileRelated;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 请假提交与草稿计算规则快照装载服务。
 *
 * <p>规则版本校验最先执行，冲突时不继续班次、累计或余额等高成本计算。</p>
 *
 * @author sunxk
 * @since 2026-09-28
 */
@Service
public class HrAttLeaveRuleSnapshotService {

    @Resource
    private HrAttLeaveTypeService leaveTypeService;
    @Resource
    private HrAttLeaveEligibilityService eligibilityService;
    @Resource
    private HrAttLeaveHandoverMapper handoverMapper;
    @Resource
    private HrAttLeavePrenatalRuleService prenatalRuleService;
    @Resource
    private HrAttLeaveBalanceMapper leaveBalanceMapper;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;

    /**
     * 装载单次提交所需的当前规则和员工事实。
     */
    public HrAttLeaveRuleContext loadForSubmit(HrAttApply apply, HrAttLeave leave) {
        if (apply == null || leave == null || leave.getLeaveTypeId() == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_DETAIL_NOT_FOUND);
        }
        HrAttLeaveType leaveType = findEnabledLeaveType(apply, leave);
        if (leaveType == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_LEAVE_NOT_APPLICABLE);
        }
        // 版本冲突必须在员工范围、班次、累计和余额查询之前失败。
        if (leave.getRuleVersionNo() == null
                || !Objects.equals(leave.getRuleVersionNo(), leaveType.getVersionNo())) {
            throw new ServiceException(HrErrorCode.HR_ATT_VERSION_CONFLICT);
        }

        return buildContext(apply, leave, leaveType);
    }

    /**
     * 装载草稿计算所需的当前假期规则；草稿阶段不校验规则版本和完整提交条件。
     *
     * @param apply 申请公共主表
     * @param leave 请假明细
     * @return 可用于班次覆盖计算的规则上下文；假期类型不完整或已失效时返回 null
     */
    public HrAttLeaveRuleContext loadForDraft(HrAttApply apply, HrAttLeave leave) {
        if (apply == null || leave == null || leave.getLeaveTypeId() == null) {
            return null;
        }
        HrAttLeaveType leaveType = findEnabledLeaveType(apply, leave);
        return leaveType == null ? null : buildContext(apply, leave, leaveType);
    }

    /**
     * 查询组织内启用的假期类型。
     */
    private HrAttLeaveType findEnabledLeaveType(HrAttApply apply, HrAttLeave leave) {
        return leaveTypeService.getOne(new LambdaQueryWrapper<HrAttLeaveType>()
                .eq(HrAttLeaveType::getId, leave.getLeaveTypeId())
                .eq(HrAttLeaveType::getOrgId, apply.getOrgId())
                .eq(HrAttLeaveType::getStatus, EnableDisableEnum.ENABLE.getValue())
                .last("LIMIT 1"));
    }

    /**
     * 组装提交和草稿计算共用的规则上下文。
     */
    private HrAttLeaveRuleContext buildContext(HrAttApply apply, HrAttLeave leave,
                                               HrAttLeaveType leaveType) {
        HrAttGrantEmployeeDto employee = eligibilityService.findEmployee(apply.getOrgId(), apply.getUserId());
        HrAttLeaveRuleContext context = new HrAttLeaveRuleContext();
        context.setApply(apply);
        context.setLeave(leave);
        context.setLeaveType(leaveType);
        context.setEmployee(employee);
        context.setApplicable(eligibilityService.isApplicable(apply.getOrgId(), leaveType, employee));
        context.setAllowedDateTypes(parseDateTypes(leaveType.getCountDateType()));
        context.setUnitMinutes(unitMinutes(leaveType));
        return context;
    }

    /**
     * 在低成本前置规则通过后，装载覆盖后校验所需事实，避免无效申请读取附件和交接人。
     */
    public void loadAfterCoverageFacts(HrAttLeaveRuleContext context) {
        HrAttApply apply = context.getApply();
        HrAttLeaveType leaveType = context.getLeaveType();
        List<HrAttLeaveHandover> handovers = handoverMapper.selectList(
                new LambdaQueryWrapper<HrAttLeaveHandover>()
                        .eq(HrAttLeaveHandover::getApplyId, apply.getId())
                        .eq(HrAttLeaveHandover::getOrgId, apply.getOrgId())
                        .orderByAsc(HrAttLeaveHandover::getSortNo));
        List<Long> handoverUserIds = handovers.stream().map(HrAttLeaveHandover::getUserId)
                .filter(Objects::nonNull).distinct().toList();
        Map<Long, HrAttGrantEmployeeDto> handoverEmployees = handoverUserIds.isEmpty()
                ? Collections.emptyMap()
                : leaveBalanceMapper.selectGrantEmployeesByUserIds(apply.getOrgId(), handoverUserIds).stream()
                .collect(Collectors.toMap(HrAttGrantEmployeeDto::getUserId, Function.identity(),
                        (left, right) -> left));
        List<HrAttLeavePrenatalRule> prenatalRules = Objects.equals(leaveType.getTemplateType(),
                HrAttLeaveTemplateTypeEnum.PRENATAL.getCode())
                ? prenatalRuleService.list(new LambdaQueryWrapper<HrAttLeavePrenatalRule>()
                .eq(HrAttLeavePrenatalRule::getLeaveTypeId, leaveType.getId())
                .eq(HrAttLeavePrenatalRule::getOrgId, apply.getOrgId())
                .orderByAsc(HrAttLeavePrenatalRule::getSortNo))
                : Collections.emptyList();
        context.setHandovers(handovers);
        context.setHandoverEmployees(handoverEmployees);
        context.setPrenatalRules(prenatalRules);
        context.setAttachmentCount(Objects.equals(leaveType.getProofRequired(), 2)
                ? countAttachments(apply.getId()) : 0);
    }

    private Set<Integer> parseDateTypes(String value) {
        if (StrUtil.isBlank(value)) {
            return Collections.emptySet();
        }
        return StrUtil.splitTrim(value, ',').stream().map(item -> {
            try {
                return Integer.valueOf(item);
            } catch (NumberFormatException ignored) {
                return null;
            }
        }).filter(Objects::nonNull).filter(item -> item >= 1 && item <= 3).collect(Collectors.toSet());
    }

    private int countAttachments(Long applyId) {
        List<SysFileRelated> relations = fileRelatedSearchService.getFileRelatedByObjId(applyId);
        if (CollUtil.isEmpty(relations)) {
            return 0;
        }
        // 同一申请 ID 可能关联其他附件类型，只将请假证明对象计入必传校验。
        Integer objType = FileObjTypeEnum.HR_ATT_LEAVE_APPLY.getObjType();
        return (int) relations.stream().filter(item -> Objects.equals(item.getObjType(), objType)).count();
    }

    private int unitMinutes(HrAttLeaveType leaveType) {
        BigDecimal hours = leaveType.getUnitHours();
        return hours.multiply(BigDecimal.valueOf(60)).intValue();
    }
}
