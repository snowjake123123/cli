package com.huake.erp.hr.service.attendance;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.hr.dao.attendance.HrAttLeaveBalanceMapper;
import com.huake.erp.hr.dao.attendance.HrAttOvertimeRuleMapper;
import com.huake.erp.hr.entity.attendance.HrAttOvertimeRule;
import com.huake.erp.hr.entity.attendance.HrAttOvertimeScope;
import com.huake.erp.hr.enums.attendance.HrAttOvertimeIsDefaultEnum;
import com.huake.erp.hr.enums.attendance.HrAttOvertimeScopeObjectTypeEnum;
import com.huake.erp.hr.vo.dto.attendance.HrAttGrantEmployeeDto;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.service.SysDeptService;
import lombok.extern.slf4j.Slf4j;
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
 * 加班规则唯一匹配服务。
 *
 * <p>按"直接人员 &gt; 部门（含下级在职人员）&gt; 全公司默认规则"解析员工当前唯一加班规则；
 * 部门维度以申请时传入的部门为匹配起点（未传时回退员工档案主部门），传入部门必须属于当前组织。
 * 同一优先级命中多条自定义规则时抛出规则待确认错误，阻断新增加班申请
 * （不回退其他规则，也不按名称或创建时间猜测优先级）——保证一人同一时点只有一条适用规则。
 * 自定义规则内各范围行之间为"或"关系；未关联员工档案且未传部门的用户只能通过直接人员范围或默认规则命中。</p>
 *
 * <p>人员范围行的 {@code object_id} 语义为员工档案ID（{@code hr_employee_file_base.id}），
 * 与考勤组范围明细层一致（见 {@code HrAttGroupScopeMapper.listEmployees}）。</p>
 *
 * @author xiaokang
 * @since 2026-09-30
 */
@Slf4j
@Service
public class HrAttOvertimeEligibilityService {

    @Resource
    private HrAttOvertimeRuleMapper hrAttOvertimeRuleMapper;
    @Resource
    private HrAttOvertimeScopeService hrAttOvertimeScopeService;
    @Resource
    private HrAttLeaveBalanceMapper hrAttLeaveBalanceMapper;
    @Resource
    private SysDeptService sysDeptService;

    /**
     * 解析员工当前唯一适用的加班规则。
     *
     * @param tenantId 租户ID
     * @param orgId    组织ID
     * @param userId   组织用户ID
     * @param deptId   申请部门ID（规则匹配的部门维度起点）；为空时回退员工档案主部门
     * @return 唯一命中规则
     */
    public HrAttOvertimeRule resolveRule(Long tenantId, Long orgId, Long userId, Long deptId) {
        // 默认规则与自定义规则只有 is_default 不同，合并为一条查询后在内存分流，省一次数据库往返
        List<HrAttOvertimeRule> allRules = hrAttOvertimeRuleMapper.selectList(new LambdaQueryWrapper<HrAttOvertimeRule>()
                .eq(HrAttOvertimeRule::getOrgId, orgId)
                .in(HrAttOvertimeRule::getIsDefault, HrAttOvertimeIsDefaultEnum.DEFAULT.getCode(),
                        HrAttOvertimeIsDefaultEnum.CUSTOM.getCode()));
        HrAttOvertimeRule defaultRule = null;
        List<HrAttOvertimeRule> customRules = new ArrayList<>();
        for (HrAttOvertimeRule rule : allRules) {
            if (HrAttOvertimeIsDefaultEnum.CUSTOM.getCode().equals(rule.getIsDefault())) {
                customRules.add(rule);
            } else if (defaultRule == null) {
                defaultRule = rule;
            } else {
                // 数据异常：组织内出现多条默认规则。原查询带 LIMIT 1 只取一条，此处保持同一取值语义并告警
                log.warn("加班默认规则在组织内存在多条，tenantId={}，orgId={}，userId={}，保留ruleId={}，忽略ruleId={}",
                        tenantId, orgId, userId, defaultRule.getId(), rule.getId());
            }
        }
        if (customRules.isEmpty()) {
            return requireDefault(defaultRule);
        }
        // 命中行即视为规则适用；人员行与部门行分别归入对应优先级（人员优先）
        List<Long> ruleIds = customRules.stream().map(HrAttOvertimeRule::getId).toList();
        List<HrAttOvertimeScope> scopes = hrAttOvertimeScopeService.listByRuleIdList(ruleIds, orgId);
        Map<Long, List<HrAttOvertimeScope>> scopeByRule = scopes.stream()
                .filter(item -> item.getRuleId() != null)
                .collect(Collectors.groupingBy(HrAttOvertimeScope::getRuleId));
        boolean hasDeptScope = scopes.stream()
                .anyMatch(item -> Objects.equals(item.getObjectType(), HrAttOvertimeScopeObjectTypeEnum.DEPT.getCode()));
        boolean hasPersonScope = scopes.stream()
                .anyMatch(item -> Objects.equals(item.getObjectType(), HrAttOvertimeScopeObjectTypeEnum.USER.getCode()));
        // 人员范围行按员工档案ID比对、部门范围行未传部门时需回退主部门，两类都依赖同一条员工查询，只查一次
        boolean needEmployee = hasPersonScope || (hasDeptScope && deptId == null);
        HrAttGrantEmployeeDto employee = needEmployee
                ? hrAttLeaveBalanceMapper.selectLeaveRuleEmployee(orgId, userId) : null;
        Long employeeId = employee == null ? null : employee.getEmployeeId();
        // 部门维度惰性求值容器：含部门型范围行时才按需解析匹配起点与部门树，且容器内各至多解析一次，
        // 同一次裁决的多条规则共享结果；完全没有部门型范围行时两个维度都不产生任何查询
        DeptMatchContext deptContext = new DeptMatchContext(orgId, deptId, employee, hasDeptScope);

        List<HrAttOvertimeRule> personRules = new ArrayList<>();
        List<HrAttOvertimeRule> deptRules = new ArrayList<>();
        for (HrAttOvertimeRule rule : customRules) {
            List<HrAttOvertimeScope> ruleScopes = scopeByRule.getOrDefault(rule.getId(), Collections.emptyList());
            boolean hitPerson = ruleScopes.stream().anyMatch(item -> matchPerson(item, employeeId));
            boolean hasDeptScopeInRule = ruleScopes.stream()
                    .anyMatch(item -> Objects.equals(item.getObjectType(), HrAttOvertimeScopeObjectTypeEnum.DEPT.getCode()));
            // 短路顺序有意义：本规则没有部门型范围行时直接跳过，部门维度零查询
            boolean hitDept = hasDeptScopeInRule && ruleScopes.stream()
                    .anyMatch(item -> matchDept(item, matchDeptId(deptContext), deptParentMap(deptContext)));
            if (hitPerson) {
                personRules.add(rule);
            } else if (hitDept) {
                deptRules.add(rule);
            }
        }
        if (personRules.size() == 1) {
            return personRules.get(0);
        }
        if (personRules.isEmpty() && deptRules.size() == 1) {
            return deptRules.get(0);
        }
        // 前两级（直接人员 > 部门含下级）全部未命中：回落全公司默认规则（默认规则缺失仍属无法唯一确定）
        if (personRules.isEmpty() && deptRules.isEmpty()) {
            return requireDefault(defaultRule);
        }
        // 同优先级命中多条自定义规则，无法唯一确定；不回退默认规则也不猜测优先级
        log.warn("加班规则无法唯一确定，tenantId={}，orgId={}，userId={}，deptId={}，personRules={}，deptRules={}，hasDefault={}",
                tenantId, orgId, userId, deptId, personRules.size(), deptRules.size(), defaultRule != null);
        throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_RULE_AMBIGUOUS);
    }

    /**
     * 部门维度匹配起点（惰性解析，同一次裁决内只解析一次）。
     *
     * @param context 部门维度匹配上下文
     * @return 部门匹配起点，无部门型范围行时返回 null
     */
    private Long matchDeptId(DeptMatchContext context) {
        if (context.matchDeptId == null && !context.matchDeptIdResolved) {
            context.matchDeptId = loadMatchDeptId(context);
            context.matchDeptIdResolved = true;
        }
        return context.matchDeptId;
    }

    /**
     * 部门匹配起点解析：优先使用申请传入部门（校验属于当前组织，防跨组织伪造），
     * 未传时回退员工档案主部门；无部门型范围行时不做任何装载与查询。
     *
     * @param context 部门维度匹配上下文
     * @return 部门匹配起点，无部门型范围行时返回 null
     */
    private Long loadMatchDeptId(DeptMatchContext context) {
        if (!context.isDeptScopeExists()) {
            return null;
        }
        if (context.getDeptId() != null) {
            validateDeptInOrg(context.getOrgId(), context.getDeptId());
            return context.getDeptId();
        }
        // 无员工档案的用户没有主部门，仅能命中人员范围行或默认规则
        HrAttGrantEmployeeDto employeeRow = context.getEmployee();
        return employeeRow == null ? null : employeeRow.getMainDeptId();
    }

    /**
     * 校验部门属于当前组织，防止跨组织伪造规则匹配入口。
     */
    private void validateDeptInOrg(Long orgId, Long deptId) {
        SysDept dept = sysDeptService.getById(deptId);
        if (dept == null || !Objects.equals(dept.getOrgId(), orgId)) {
            throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_DEPT_ORG_MISMATCH);
        }
    }

    /**
     * 部门ID到父部门ID的映射（惰性装载，同一次裁决内只装载一次）。
     *
     * <p>无部门型范围行、或部门匹配起点为空（部门维度整体不参与裁决）时直接返回空映射，
     * 不触发部门树查询。</p>
     *
     * @param context 部门维度匹配上下文
     * @return 部门ID到父部门ID的映射，无需装载时返回空映射
     */
    private Map<Long, Long> deptParentMap(DeptMatchContext context) {
        if (context.parentMap == null && !context.parentMapResolved) {
            context.parentMap = loadDeptParentMap(context);
            context.parentMapResolved = true;
        }
        return context.parentMap;
    }

    /**
     * 装载组织部门父子关系表，用于"部门含下级"匹配。
     *
     * @param context 部门维度匹配上下文
     * @return 部门ID到父部门ID的映射，无需装载时返回空映射
     */
    private Map<Long, Long> loadDeptParentMap(DeptMatchContext context) {
        if (!context.isDeptScopeExists() || matchDeptId(context) == null) {
            return Collections.emptyMap();
        }
        Map<Long, Long> parentMap = new HashMap<>();
        for (SysDept dept : sysDeptService.list(new LambdaQueryWrapper<SysDept>()
                .eq(SysDept::getOrgId, context.getOrgId()))) {
            if (dept.getDeptId() != null) {
                // 根部门 parentId 允许为空，不能使用 Collectors.toMap（其 value 不接受 null）。
                parentMap.put(dept.getDeptId(), dept.getParentId());
            }
        }
        return parentMap;
    }

    /**
     * 校验默认规则存在；缺失视同无法唯一确定。
     */
    private HrAttOvertimeRule requireDefault(HrAttOvertimeRule defaultRule) {
        if (defaultRule == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_RULE_AMBIGUOUS);
        }
        return defaultRule;
    }

    /**
     * 人员范围行匹配：对象类型为人员且对象ID等于当前用户的员工档案ID。
     *
     * <p>{@code hr_att_overtime_scope.object_id} 在对象类型为 2 时统一存员工档案ID
     * （{@code hr_employee_file_base.id}），与考勤组范围明细层一致；未关联员工档案的用户
     * employeeId 为 null，任何人员范围行都不会命中。</p>
     *
     * @param scope      范围声明行
     * @param employeeId 当前用户的员工档案ID，可为 null
     * @return true 表示命中
     */
    private boolean matchPerson(HrAttOvertimeScope scope, Long employeeId) {
        return Objects.equals(scope.getObjectType(), HrAttOvertimeScopeObjectTypeEnum.USER.getCode())
                && employeeId != null
                && Objects.equals(scope.getObjectId(), employeeId);
    }

    /**
     * 部门范围行匹配：匹配起点部门为范围部门或其下级部门。
     */
    private boolean matchDept(HrAttOvertimeScope scope, Long matchDeptId, Map<Long, Long> deptParentMap) {
        if (!Objects.equals(scope.getObjectType(), HrAttOvertimeScopeObjectTypeEnum.DEPT.getCode())
                || scope.getObjectId() == null || matchDeptId == null) {
            return false;
        }
        Long current = matchDeptId;
        Set<Long> visited = new HashSet<>();
        while (current != null && visited.add(current)) {
            if (Objects.equals(current, scope.getObjectId())) {
                return true;
            }
            current = deptParentMap.get(current);
        }
        return false;
    }

    /**
     * 部门维度匹配的一次性状态载体：承载本次裁决的部门维度入参，并对匹配起点与部门父子关系表
     * 做「惰性解析 + 记忆」，保证同一次 {@link #resolveRule} 内每个值至多解析一次。
     *
     * <p>取值语义与改造前逐方法早退完全一致：无部门型范围行时两个值都不解析；
     * 匹配起点为空时部门维度整体不参与裁决，父子关系表不会被读取，故也不必装载。</p>
     *
     * <p>之所以用私有静态内部类而非 Map/数组：这两个值需要「未解析 / 已解析出null / 已解析出值」
     * 三态区分，用Map/数组要引入无意义的字符串键与装箱，且无法承载 {@code isDeptScopeExists} 之外的
     * 判定逻辑；内部类是纯内部状态载体，不对外暴露，也不参与跨请求复用。</p>
     */
    private static final class DeptMatchContext {

        /** 组织ID */
        private final Long orgId;
        /** 申请传入部门ID，未传时为 null */
        private final Long deptId;
        /** 员工档案行（已含主部门），可为 null */
        private final HrAttGrantEmployeeDto employee;
        /** 是否存在部门型范围行；由已查回的 scopes 内存判定，不额外查询 */
        private final boolean deptScopeExists;
        /** 部门匹配起点，null 表示未解析 */
        private Long matchDeptId;
        /** 匹配起点是否已解析（区分「未解析」与「已解析出 null」） */
        private boolean matchDeptIdResolved;
        /** 部门ID到父部门ID的映射，null 表示未解析 */
        private Map<Long, Long> parentMap;
        /** 父子关系映射是否已解析 */
        private boolean parentMapResolved;

        private DeptMatchContext(Long orgId, Long deptId, HrAttGrantEmployeeDto employee, boolean deptScopeExists) {
            this.orgId = orgId;
            this.deptId = deptId;
            this.employee = employee;
            this.deptScopeExists = deptScopeExists;
        }

        private Long getOrgId() {
            return orgId;
        }

        private Long getDeptId() {
            return deptId;
        }

        private HrAttGrantEmployeeDto getEmployee() {
            return employee;
        }

        private boolean isDeptScopeExists() {
            return deptScopeExists;
        }
    }
}
