package com.huake.erp.hr.service.attendance;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.hr.dao.attendance.HrAttLeaveBalanceMapper;
import com.huake.erp.hr.entity.attendance.HrAttLeaveScopeCond;
import com.huake.erp.hr.entity.attendance.HrAttLeaveScopeGroup;
import com.huake.erp.hr.entity.attendance.HrAttLeaveType;
import com.huake.erp.hr.enums.attendance.HrAttLeaveScopeTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttLeaveTemplateTypeEnum;
import com.huake.erp.hr.vo.dto.attendance.HrAttGrantEmployeeDto;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.service.SysDeptService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 请假适用人员匹配服务。
 *
 * <p>统一承载组间或、组内不同类型且、同类型多值或、部门含下级的匹配规则，申请选择与余额发放复用同一口径。</p>
 *
 * @author sunxk
 * @since 2026-09-28
 */
@Service
public class HrAttLeaveEligibilityService {

    @Resource
    private HrAttLeaveTypeService leaveTypeService;
    @Resource
    private HrAttLeaveScopeGroupService scopeGroupService;
    @Resource
    private HrAttLeaveScopeCondService scopeCondService;
    @Resource
    private HrAttLeaveBalanceMapper leaveBalanceMapper;
    @Resource
    private SysDeptService sysDeptService;

    /**
     * 查询指定员工适用的启用假期类型，全部类型一次装载条件组、条件和部门树。
     */
    public List<HrAttLeaveType> listApplicableLeaveTypes(Long orgId, Long userId, List<Integer> templateTypes) {
        HrAttGrantEmployeeDto employee = findEmployee(orgId, userId);
        if (employee == null) {
            return Collections.emptyList();
        }
        List<HrAttLeaveType> leaveTypes = leaveTypeService.list(new LambdaQueryWrapper<HrAttLeaveType>()
                .eq(HrAttLeaveType::getOrgId, orgId)
                .eq(HrAttLeaveType::getStatus, EnableDisableEnum.ENABLE.getValue())
                .in(CollUtil.isNotEmpty(templateTypes), HrAttLeaveType::getTemplateType, templateTypes)
                .orderByAsc(HrAttLeaveType::getId));
        validateUniqueTemplates(leaveTypes);
        if (leaveTypes.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> leaveTypeIds = leaveTypes.stream().map(HrAttLeaveType::getId).toList();
        List<HrAttLeaveScopeGroup> groups = scopeGroupService.list(new LambdaQueryWrapper<HrAttLeaveScopeGroup>()
                .eq(HrAttLeaveScopeGroup::getOrgId, orgId)
                .in(HrAttLeaveScopeGroup::getLeaveTypeId, leaveTypeIds));
        List<HrAttLeaveScopeCond> conditions = scopeCondService.list(new LambdaQueryWrapper<HrAttLeaveScopeCond>()
                .eq(HrAttLeaveScopeCond::getOrgId, orgId)
                .in(HrAttLeaveScopeCond::getLeaveTypeId, leaveTypeIds));
        Map<Long, Long> parentMap = loadDepartmentParentMap(orgId, conditions);
        Map<Long, List<HrAttLeaveScopeGroup>> groupByType = groups.stream()
                .collect(Collectors.groupingBy(HrAttLeaveScopeGroup::getLeaveTypeId));
        Map<Long, List<HrAttLeaveScopeCond>> conditionByType = conditions.stream()
                .collect(Collectors.groupingBy(HrAttLeaveScopeCond::getLeaveTypeId));
        return leaveTypes.stream().filter(type -> isApplicable(type, employee,
                groupByType.getOrDefault(type.getId(), Collections.emptyList()),
                conditionByType.getOrDefault(type.getId(), Collections.emptyList()), parentMap)).toList();
    }

    /**
     * 校验并返回指定员工适用的启用假期类型。
     */
    public HrAttLeaveType requireApplicableType(Long orgId, Long userId, Long leaveTypeId) {
        HrAttLeaveType leaveType = leaveTypeService.getOne(new LambdaQueryWrapper<HrAttLeaveType>()
                .eq(HrAttLeaveType::getOrgId, orgId)
                .eq(HrAttLeaveType::getId, leaveTypeId)
                .eq(HrAttLeaveType::getStatus, EnableDisableEnum.ENABLE.getValue())
                .last("LIMIT 1"));
        HrAttGrantEmployeeDto employee = findEmployee(orgId, userId);
        if (leaveType == null || employee == null || !isApplicable(orgId, leaveType, employee)) {
            throw new ServiceException(HrErrorCode.HR_ATT_LEAVE_NOT_APPLICABLE);
        }
        return leaveType;
    }

    /**
     * 对单个规则上下文判断员工是否适用。
     */
    public boolean isApplicable(Long orgId, HrAttLeaveType leaveType, HrAttGrantEmployeeDto employee) {
        if (leaveType == null || employee == null) {
            return false;
        }
        List<HrAttLeaveScopeGroup> groups = scopeGroupService.listByLeaveTypeId(leaveType.getId(), orgId);
        List<HrAttLeaveScopeCond> conditions = scopeCondService.listByLeaveTypeId(leaveType.getId(), orgId);
        Map<Long, Long> parentMap = loadDepartmentParentMap(orgId, conditions);
        return isApplicable(leaveType, employee, groups, conditions, parentMap);
    }

    /**
     * 查询单个组织用户的员工匹配投影。
     */
    public HrAttGrantEmployeeDto findEmployee(Long orgId, Long userId) {
        HrAttGrantEmployeeDto employee = leaveBalanceMapper.selectLeaveRuleEmployee(orgId, userId);
        parseRoleIds(employee);
        return employee;
    }

    private boolean isApplicable(HrAttLeaveType leaveType, HrAttGrantEmployeeDto employee,
                                 List<HrAttLeaveScopeGroup> groups, List<HrAttLeaveScopeCond> conditions,
                                 Map<Long, Long> parentMap) {
        if (Objects.equals(leaveType.getScopeType(), HrAttLeaveScopeTypeEnum.ALL.getCode())) {
            return true;
        }
        if (!Objects.equals(leaveType.getScopeType(), HrAttLeaveScopeTypeEnum.CUSTOM.getCode())
                || groups.isEmpty()) {
            return false;
        }
        Map<Long, List<HrAttLeaveScopeCond>> conditionByGroup = conditions.stream()
                .collect(Collectors.groupingBy(HrAttLeaveScopeCond::getGroupId));
        return groups.stream().anyMatch(group -> {
            List<HrAttLeaveScopeCond> groupConditions = conditionByGroup.getOrDefault(
                    group.getId(), Collections.emptyList());
            return matchesConditionGroup(groupConditions, employee, parentMap);
        });
    }

    /**
     * 匹配一个适用条件组：不同类型取且，同类型多选值取或；空组和非法条件不命中。
     */
    public boolean matchesConditionGroup(List<HrAttLeaveScopeCond> conditions, HrAttGrantEmployeeDto employee,
                                         Map<Long, Long> parentMap) {
        if (CollUtil.isEmpty(conditions) || conditions.stream().anyMatch(condition ->
                condition.getCondType() == null || condition.getCondValue() == null)) {
            return false;
        }
        // 多选值以多行存储，先按条件类型还原，避免把“男或女”误判为“男且女”。
        return conditions.stream().collect(Collectors.groupingBy(HrAttLeaveScopeCond::getCondType))
                .values().stream().allMatch(typeConditions -> typeConditions.stream()
                        .anyMatch(condition -> match(condition, employee, parentMap)));
    }

    private boolean match(HrAttLeaveScopeCond condition, HrAttGrantEmployeeDto employee,
                          Map<Long, Long> parentMap) {
        Long value = condition.getCondValue();
        if (condition.getCondType() == null || value == null) {
            return false;
        }
        return switch (condition.getCondType()) {
            case 1 -> employee.getMainDeptId() != null
                    && isSameOrDescendant(employee.getMainDeptId(), value, parentMap);
            case 2 -> Objects.equals(value, employee.getUserId());
            case 3 -> employee.getRoleIds() != null && employee.getRoleIds().contains(value);
            case 4 -> StrUtil.isNotBlank(employee.getGender())
                    && Objects.equals(String.valueOf(value), employee.getGender());
            default -> false;
        };
    }

    /**
     * 加载组织部门父子关系，供部门含下级匹配与发放圈人共用同一份数据。
     *
     * @param orgId 组织ID
     * @return 部门ID → 上级部门ID，根部门的上级为 null
     */
    public Map<Long, Long> loadDepartmentParentMap(Long orgId) {
        Map<Long, Long> parentMap = new HashMap<>();
        for (SysDept dept : sysDeptService.list(new LambdaQueryWrapper<SysDept>().eq(SysDept::getOrgId, orgId))) {
            if (dept.getDeptId() != null) {
                // 根部门 parentId 允许为空，不能使用 Collectors.toMap（其 value 不接受 null）。
                parentMap.put(dept.getDeptId(), dept.getParentId());
            }
        }
        return parentMap;
    }

    private Map<Long, Long> loadDepartmentParentMap(Long orgId, List<HrAttLeaveScopeCond> conditions) {
        if (conditions.stream().noneMatch(item -> Objects.equals(item.getCondType(), 1))) {
            return Collections.emptyMap();
        }
        return loadDepartmentParentMap(orgId);
    }

    private boolean isSameOrDescendant(Long employeeDeptId, Long selectedDeptId, Map<Long, Long> parentMap) {
        Long current = employeeDeptId;
        Set<Long> visited = new HashSet<>();
        while (current != null && visited.add(current)) {
            if (Objects.equals(current, selectedDeptId)) {
                return true;
            }
            current = parentMap.get(current);
        }
        return false;
    }

    private void parseRoleIds(HrAttGrantEmployeeDto employee) {
        if (employee == null) {
            return;
        }
        if (StrUtil.isBlank(employee.getRoleIdsText())) {
            employee.setRoleIds(Collections.emptyList());
            return;
        }
        List<Long> roleIds = new ArrayList<>();
        for (String value : StrUtil.splitTrim(employee.getRoleIdsText(), ',')) {
            try {
                roleIds.add(Long.valueOf(value));
            } catch (NumberFormatException ignored) {
                // 忽略无法解析的脏角色值，不影响其他合法角色匹配。
            }
        }
        employee.setRoleIds(roleIds);
    }

    private void validateUniqueTemplates(List<HrAttLeaveType> leaveTypes) {
        Set<Integer> limitedTemplates = HrAttLeaveTemplateTypeEnum.getLimitOneTypeSet();
        Map<Integer, Long> counts = leaveTypes.stream().filter(item -> limitedTemplates.contains(item.getTemplateType()))
                .collect(Collectors.groupingBy(HrAttLeaveType::getTemplateType, Collectors.counting()));
        if (counts.values().stream().anyMatch(count -> count > 1)) {
            throw new ServiceException(HrErrorCode.HR_ATT_LEAVE_TYPE_LIMIT_ONE);
        }
    }
}
