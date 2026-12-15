package com.huake.erp.hr.service.attendance;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.hr.dao.attendance.HrAttGroupScopeMapper;
import com.huake.erp.hr.entity.attendance.HrAttGroupScope;
import com.huake.erp.hr.entity.attendance.HrAttGroupScopeItem;
import com.huake.erp.hr.enums.attendance.HrAttScopeModeEnum;
import com.huake.erp.hr.enums.attendance.HrAttScopeObjectTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttScopeUsageEnum;
import com.huake.erp.hr.service.attendance.internal.model.HrAttGroupSnapshot;
import com.huake.erp.hr.vo.req.attendance.HrAttGroupSaveReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttGroupScopeItemReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttActiveUserVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttGroupScopeVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.service.SysDeptService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 行政考勤组人员范围服务：两套范围（需要打卡/无需打卡）的声明行与展开明细项读写。
 *
 * @author lwk
 * @since 2026-09-04
 */
@Slf4j
@Service
public class HrAttGroupScopeService extends ServiceImpl<HrAttGroupScopeMapper, HrAttGroupScope> {

    /**
     * 人员声明匹配级别，用于主动选人和冲突预检，不参与自动回落。
     */
    public static final Integer LEVEL_USER = 1;

    /**
     * 回落命中级别：部门声明的基准值，实际级别为基准值加祖先跳数，跳数越小越优先。
     */
    public static final Integer LEVEL_DEPT_BASE = 10;

    /**
     * 回落命中级别：全部声明，优先级最低。
     */
    public static final Integer LEVEL_ALL = 1000;

    @Resource
    private HrAttGroupScopeItemService hrAttGroupScopeItemService;

    @Resource
    private SysDeptService sysDeptService;

    /**
     * 按考勤组查询范围声明行。
     *
     * @param groupId 考勤组行ID
     * @param orgId   组织ID
     * @return 声明行列表
     */
    public List<HrAttGroupScope> listByGroupId(Long groupId, Long orgId) {
        return list(new LambdaQueryWrapper<HrAttGroupScope>()
                .eq(HrAttGroupScope::getGroupVersionId, groupId)
                .eq(HrAttGroupScope::getOrgId, orgId)
                .orderByAsc(HrAttGroupScope::getScopeUsage)
                .orderByAsc(HrAttGroupScope::getId));
    }

    /**
     * 按考勤组ID集合批量查询范围声明行。
     *
     * @param groupIds 考勤组行ID集合
     * @param orgId    组织ID
     * @return 声明行列表
     */
    public List<HrAttGroupScope> listByGroupIds(List<Long> groupIds, Long orgId) {
        return list(new LambdaQueryWrapper<HrAttGroupScope>()
                .in(HrAttGroupScope::getGroupVersionId, groupIds)
                .eq(HrAttGroupScope::getOrgId, orgId)
                .orderByAsc(HrAttGroupScope::getScopeUsage)
                .orderByAsc(HrAttGroupScope::getId));
    }

    /**
     * 按考勤组删除范围声明行。
     *
     * @param groupId 考勤组行ID
     * @param orgId   组织ID
     */
    public void removeByGroupId(Long groupId, Long orgId) {
        remove(new LambdaQueryWrapper<HrAttGroupScope>()
                .eq(HrAttGroupScope::getGroupVersionId, groupId)
                .eq(HrAttGroupScope::getOrgId, orgId));
    }

    /**
     * 保存两套范围的声明行与展开明细项（无/未传跳过；全部落虚拟声明行展开全员，自定义逐条展开；
     * 同用途同一员工只落一条明细）。
     *
     * @param groupId  考勤组行ID
     * @param reqVo    保存请求
     * @param orgId    组织ID
     * @param tenantId 租户ID
     * @param userId   操作人ID
     * @param now      当前时间
     */
    public void saveScopeItems(Long groupId, HrAttGroupSaveReqVo reqVo,
                               Long orgId, Long tenantId, Long userId, Date now) {
        // 1. 分别构建两套范围的声明行（范围模式是这套范围是否存在的唯一判据）
        List<HrAttGroupScope> needDeclares = buildDeclares(groupId, HrAttScopeUsageEnum.NEED_PUNCH.getCode(),
                reqVo.getNeedPunchScopeMode(), reqVo.getNeedPunchScope(), userId, orgId, tenantId, now);
        List<HrAttGroupScope> noPunchDeclares = buildDeclares(groupId, HrAttScopeUsageEnum.NO_PUNCH.getCode(),
                reqVo.getNoPunchScopeMode(), reqVo.getNoPunchScope(), userId, orgId, tenantId, now);
        if (CollUtil.isEmpty(needDeclares) && CollUtil.isEmpty(noPunchDeclares)) {
            return;
        }

        // 2. 声明级裁剪：需要打卡中与无需打卡「全等」的声明不参与展开（声明行仍保存，保证页面回显完整）。
        //    部门上下级覆盖不做声明级判断，由员工级排除兜底
        List<HrAttGroupScope> needExpand = filterFullEqual(needDeclares, noPunchDeclares);

        // 3. 一次部门子树映射，两套展开共用（有部门声明才加载）
        List<HrAttGroupScope> expandDeclares = new ArrayList<>();
        if (CollUtil.isNotEmpty(needExpand)) {
            expandDeclares.addAll(needExpand);
        }
        if (CollUtil.isNotEmpty(noPunchDeclares)) {
            expandDeclares.addAll(noPunchDeclares);
        }
        Map<Long, Set<Long>> subDepts = hasDeptDeclare(expandDeclares) ? loadSubDeptMap(orgId)
                : Collections.emptyMap();

        // 4. 无需打卡优先：先展开无需打卡，需要打卡展开时剔除重叠员工（按员工档案ID去重）
        List<HrAttGroupScopeItem> noPunchItems = expandScopeItems(groupId, HrAttScopeUsageEnum.NO_PUNCH.getCode(),
                noPunchDeclares, Collections.emptySet(), subDepts, orgId, tenantId, userId, now);
        Set<Long> noPunchEmployeeIds = noPunchItems.stream()
                .map(HrAttGroupScopeItem::getEmployeeId)
                .collect(Collectors.toSet());
        List<HrAttGroupScopeItem> needItems = expandScopeItems(groupId, HrAttScopeUsageEnum.NEED_PUNCH.getCode(),
                needExpand, noPunchEmployeeIds, subDepts, orgId, tenantId, userId, now);

        // 5. 落库：声明行两套原样全存，明细分套合并后一次批量保存
        List<HrAttGroupScope> allDeclares = new ArrayList<>();
        if (CollUtil.isNotEmpty(needDeclares)) {
            allDeclares.addAll(needDeclares);
        }
        if (CollUtil.isNotEmpty(noPunchDeclares)) {
            allDeclares.addAll(noPunchDeclares);
        }
        baseMapper.insert(allDeclares);
        List<HrAttGroupScopeItem> saveItems = new ArrayList<>();
        if (CollUtil.isNotEmpty(noPunchItems)) {
            saveItems.addAll(noPunchItems);
        }
        if (CollUtil.isNotEmpty(needItems)) {
            saveItems.addAll(needItems);
        }
        if (CollUtil.isNotEmpty(saveItems)) {
            hrAttGroupScopeItemService.saveBatch(saveItems);
        }
    }

    /**
     * 按范围模式构建一套范围的声明行。
     *
     * @param groupId    考勤组行ID
     * @param scopeUsage 范围用途：1需要打卡 2无需打卡
     * @param scopeMode  范围模式：1全部 2自定义 3无
     * @param itemReqs   明细请求（自定义范围时非空）
     * @param userId     操作人ID
     * @param orgId      组织ID
     * @param tenantId   租户ID
     * @param now        当前时间
     * @return 声明行列表，可为空
     */
    private List<HrAttGroupScope> buildDeclares(Long groupId, Integer scopeUsage, Integer scopeMode,
                                                List<HrAttGroupScopeItemReqVo> itemReqs,
                                                Long userId, Long orgId, Long tenantId, Date now) {
        if (scopeMode == null || HrAttScopeModeEnum.NONE.getCode().equals(scopeMode)) {
            return Collections.emptyList();
        }
        if (HrAttScopeModeEnum.ALL.getCode().equals(scopeMode)) {
            return List.of(newScopeDeclare(groupId, scopeUsage,
                    HrAttScopeObjectTypeEnum.ALL.getCode(), NumberConstants.LONG_ZERO,
                    userId, orgId, tenantId, now));
        }
        if (CollUtil.isEmpty(itemReqs)) {
            return Collections.emptyList();
        }
        List<HrAttGroupScope> declares = new ArrayList<>(itemReqs.size());
        for (HrAttGroupScopeItemReqVo itemReq : itemReqs) {
            // 自定义模式下声明行必须指明对象。原实现静默丢弃会让请求成功但「配了范围却没人」，
            // 且回显出声明行却无明细、无报错，排障成本高，故改为入口拦截。
            if (itemReq.getObjectType() == null || itemReq.getObjectId() == null) {
                throw new ServiceException(HrErrorCode.HR_ATT_GROUP_SCOPE_ITEM_INVALID,
                        "范围对象类型与对象ID不能为空");
            }
            declares.add(newScopeDeclare(groupId, scopeUsage,
                    itemReq.getObjectType(), itemReq.getObjectId(), userId, orgId, tenantId, now));
        }
        return declares;
    }

    /**
     * 全等剔除：需要打卡声明与任一无需打卡声明「对象类型+对象ID」完全相同则视为整段被覆盖，
     * 不参与员工展开（声明行仍保存）。部门上下级覆盖不做声明级判断，由员工级排除兜底。
     *
     * @param needDeclares    需要打卡声明行
     * @param noPunchDeclares 无需打卡声明行
     * @return 需要打卡中仍需展开的声明行
     */
    private List<HrAttGroupScope> filterFullEqual(List<HrAttGroupScope> needDeclares,
                                                  List<HrAttGroupScope> noPunchDeclares) {
        if (CollUtil.isEmpty(needDeclares) || CollUtil.isEmpty(noPunchDeclares)) {
            return needDeclares;
        }
        Set<String> noPunchKeys = noPunchDeclares.stream()
                .map(d -> d.getObjectType() + ":" + d.getObjectId())
                .collect(Collectors.toSet());
        return needDeclares.stream()
                .filter(d -> !noPunchKeys.contains(d.getObjectType() + ":" + d.getObjectId()))
                .collect(Collectors.toList());
    }

    /**
     * 展开一套范围的员工明细：候选员工加载 + 声明定向配对 + 排除已覆盖员工 + 同用途去重（按员工档案ID）。
     *
     * @param groupId            考勤组行ID
     * @param scopeUsage         范围用途：1需要打卡 2无需打卡
     * @param declares           该套范围的声明行（已做声明级裁剪）
     * @param excludeEmployeeIds 需排除的员工档案ID（无需打卡优先：需要打卡展开时传无需打卡员工集合）
     * @param subDepts           部门→自身及全部后代 映射（两套共用，一次加载）
     * @param orgId              组织ID
     * @param tenantId           租户ID
     * @param userId             操作人ID
     * @param now                当前时间
     * @return 员工明细列表
     */
    private List<HrAttGroupScopeItem> expandScopeItems(Long groupId, Integer scopeUsage,
                                                       List<HrAttGroupScope> declares,
                                                       Set<Long> excludeEmployeeIds,
                                                       Map<Long, Set<Long>> subDepts,
                                                       Long orgId, Long tenantId, Long userId, Date now) {
        if (CollUtil.isEmpty(declares)) {
            return Collections.emptyList();
        }
        List<HrAttActiveUserVo> candidates = loadScopeCandidates(declares, orgId);
        Map<Long, HrAttActiveUserVo> employeeById = new HashMap<>();
        Map<Long, List<HrAttActiveUserVo>> mainDeptIndex = new HashMap<>();
        for (HrAttActiveUserVo employee : candidates) {
            if (employee.getEmployeeId() != null) {
                employeeById.put(employee.getEmployeeId(), employee);
            }
            if (employee.getDeptId() != null) {
                mainDeptIndex.computeIfAbsent(employee.getDeptId(), k -> new ArrayList<>()).add(employee);
            }
        }
        List<HrAttGroupScopeItem> scopeItems = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        for (HrAttGroupScope declare : declares) {
            for (HrAttActiveUserVo employee : matchDeclare(declare, candidates, employeeById, mainDeptIndex, subDepts)) {
                Long employeeId = employee.getEmployeeId();
                if (employeeId == null || (excludeEmployeeIds != null && excludeEmployeeIds.contains(employeeId))
                        || !seen.add(employeeId)) {
                    continue;
                }
                HrAttGroupScopeItem item = new HrAttGroupScopeItem();
                item.setId(IdWorker.getId());
                item.setGroupScopeId(declare.getId());
                item.setGroupVersionId(groupId);
                item.setScopeUsage(scopeUsage);
                item.setObjectType(declare.getObjectType());
                item.setUserId(employee.getUserId());
                item.setEmployeeId(employeeId);
                item.setDeptId(employee.getDeptId());
                item.setCreateBy(userId);
                item.setCreateTime(now);
                item.setOrgId(orgId);
                item.setTenantId(tenantId);
                scopeItems.add(item);
            }
        }
        return scopeItems;
    }

    /**
     * 取出声明行应命中的候选员工：全部→全部候选；人员→档案ID单点命中；
     * 部门→该部门自身及全部下级主部门的员工集合。
     *
     * @param declare       声明行
     * @param candidates    全部候选员工
     * @param employeeById  员工档案ID→员工 索引
     * @param mainDeptIndex 主部门→员工列表 索引
     * @param subDepts      部门→自身及全部后代部门 映射
     * @return 应命中的候选员工
     */
    private List<HrAttActiveUserVo> matchDeclare(HrAttGroupScope declare,
                                                 List<HrAttActiveUserVo> candidates,
                                                 Map<Long, HrAttActiveUserVo> employeeById,
                                                 Map<Long, List<HrAttActiveUserVo>> mainDeptIndex,
                                                 Map<Long, Set<Long>> subDepts) {
        if (HrAttScopeObjectTypeEnum.ALL.getCode().equals(declare.getObjectType())) {
            return candidates;
        }
        if (HrAttScopeObjectTypeEnum.USER.getCode().equals(declare.getObjectType())) {
            HrAttActiveUserVo hit = employeeById.get(declare.getObjectId());
            return hit == null ? Collections.emptyList() : List.of(hit);
        }
        List<HrAttActiveUserVo> matched = new ArrayList<>();
        Set<Long> deptIds = subDepts.get(declare.getObjectId());
        if (CollUtil.isNotEmpty(deptIds)) {
            for (Long deptId : deptIds) {
                List<HrAttActiveUserVo> members = mainDeptIndex.get(deptId);
                if (CollUtil.isNotEmpty(members)) {
                    matched.addAll(members);
                }
            }
        }
        return matched;
    }

    // ==================== 人员回落支撑 ====================

    /**
     * 查询组织内除指定组外的全部当前生效考勤组声明行，供人员回落判定使用。
     *
     * @param orgId          组织ID
     * @param excludeGroupId 需排除的考勤组ID，为空表示不排除
     * @return 声明行列表
     */
    public List<HrAttGroupScope> listFallbackDeclares(Long orgId, Long excludeGroupId) {
        return baseMapper.selectFallbackDeclares(orgId, excludeGroupId);
    }

    /**
     * 构建部门祖先距离映射，供回落时比较「子部门优先于父部门」。
     *
     * <p>员工主部门固定，因此比较的是声明部门距主部门的祖先跳数：距离越近越优先。
     * 部门树一次全量建图，无 N+1。</p>
     *
     * @param orgId 组织ID
     * @return 部门ID → 该部门全部祖先（含自身）集合
     */
    public Map<Long, Set<Long>> loadDeptAncestors(Long orgId) {
        // 1. 一次加载组织部门，不在逐级遍历中访问数据库。
        List<SysDept> depts = sysDeptService.list(new LambdaQueryWrapper<SysDept>()
                .eq(SysDept::getOrgId, orgId));
        Map<Long, Long> parents = new HashMap<>();
        depts.forEach(dept -> parents.put(dept.getDeptId(), dept.getParentId()));
        // 2. 按员工部门向上建立祖先链，匹配时比较真实祖先距离。
        Map<Long, Set<Long>> result = new HashMap<>();
        for (SysDept dept : depts) {
            Set<Long> ancestors = new LinkedHashSet<>();
            Long current = dept.getDeptId();
            // 按自身、父部门逐级保存；异常循环父链也不能阻塞组保存。
            while (current != null && parents.containsKey(current) && ancestors.add(current)) {
                current = parents.get(current);
            }
            result.put(dept.getDeptId(), ancestors);
        }
        log.debug("考勤部门祖先映射加载完成，orgId={}，departmentCount={}", orgId, result.size());
        return result;
    }

    /**
     * 按优先级判定单条声明对单个员工的命中级别。
     *
     * <p>主动选人的匹配保留人员声明；自动回落由调用方排除人员声明。
     * 部门声明按「声明部门距员工主部门的祖先跳数」排序，跳数越小越优先。</p>
     *
     * @param declare       声明行
     * @param target        目标员工
     * @param deptAncestors 部门ID → 自身及全部祖先集合
     * @return 命中级别；未命中时为空
     */
    public Integer matchDeclareLevel(HrAttGroupScope declare, HrAttActiveUserVo target,
                                     Map<Long, Set<Long>> deptAncestors) {
        Integer objectType = declare.getObjectType();
        if (HrAttScopeObjectTypeEnum.ALL.getCode().equals(objectType)) {
            // 全部声明命中任何有主部门的在职员工，级别最低
            return target != null && target.getDeptId() != null ? LEVEL_ALL : null;
        }
        if (HrAttScopeObjectTypeEnum.USER.getCode().equals(objectType)) {
            // 人员声明的 object_id 是员工档案ID
            return target != null && Objects.equals(declare.getObjectId(), target.getEmployeeId())
                    ? LEVEL_USER : null;
        }
        if (!HrAttScopeObjectTypeEnum.DEPT.getCode().equals(objectType)
                || target == null || target.getDeptId() == null) {
            return null;
        }
        // 声明部门必须是员工主部门的祖先或自身，否则不命中
        Set<Long> ancestors = deptAncestors.get(target.getDeptId());
        if (CollUtil.isEmpty(ancestors) || !ancestors.contains(declare.getObjectId())) {
            return null;
        }
        // 两条同根祖先链的长度差即向上跳数，不依赖Set迭代顺序。
        return LEVEL_DEPT_BASE + ancestors.size()
                - deptAncestors.getOrDefault(declare.getObjectId(), Collections.emptySet()).size();
    }

    /**
     * 只裁剪已迁出成员的指定人员声明，部门和全部声明独立于当前人数。
     *
     * @param snapshot 待写入新版本或用于预览的独立聚合，不传入历史原聚合
     */
    public void synchronizeMemberScopes(HrAttGroupSnapshot snapshot) {
        // 1. 分别收集需卡和免卡成员，以员工档案 ID 核对指定人员声明。
        Map<Integer, Set<Long>> employees = new HashMap<>();
        for (HrAttGroupScopeItem item : snapshot.getScopeItems()) {
            employees.computeIfAbsent(item.getScopeUsage(), ignored -> new HashSet<>()).add(item.getEmployeeId());
        }
        // 2. 部门和全部声明可用于后续成员落组，即使本次迁移后人数为零。
        snapshot.getScopes().removeIf(scope -> HrAttScopeObjectTypeEnum.USER.getCode().equals(scope.getObjectType())
                && !employees.getOrDefault(scope.getScopeUsage(), Collections.emptySet()).contains(scope.getObjectId()));
        snapshot.getGroup().setNeedPunchScopeMode(memberScopeMode(snapshot, HrAttScopeUsageEnum.NEED_PUNCH.getCode()));
        snapshot.getGroup().setNoPunchScopeMode(memberScopeMode(snapshot, HrAttScopeUsageEnum.NO_PUNCH.getCode()));
        log.debug("考勤范围声明同步完成，groupId={}，scopeCount={}，needPunchScopeMode={}，noPunchScopeMode={}",
                snapshot.getGroup().getId(), snapshot.getScopes().size(), snapshot.getGroup().getNeedPunchScopeMode(),
                snapshot.getGroup().getNoPunchScopeMode());
    }

    /**
     * 按裁剪后仍存在的声明确定范围模式，不将部门范围转换为人员名单。
     */
    private Integer memberScopeMode(HrAttGroupSnapshot snapshot, Integer usage) {
        List<HrAttGroupScope> remaining = snapshot.getScopes().stream()
                .filter(scope -> Objects.equals(scope.getScopeUsage(), usage)).toList();
        if (remaining.isEmpty()) {
            return HrAttScopeModeEnum.NONE.getCode();
        }
        return remaining.stream().anyMatch(scope -> HrAttScopeObjectTypeEnum.ALL.getCode().equals(scope.getObjectType()))
                ? HrAttScopeModeEnum.ALL.getCode() : HrAttScopeModeEnum.CUSTOM.getCode();
    }

    /**
     * 加载声明可能覆盖的在职员工，按对象类型各查一次库。
     *
     * @param declares 声明行列表
     * @param orgId    组织ID
     * @return 候选员工（按组织用户ID去重）
     */
    private List<HrAttActiveUserVo> loadScopeCandidates(List<HrAttGroupScope> declares, Long orgId) {
        Map<Long, HrAttActiveUserVo> candidates = new LinkedHashMap<>();
        Set<Long> deptIds = new HashSet<>();
        List<Long> employeeIds = new ArrayList<>();
        boolean hasAll = false;
        for (HrAttGroupScope declare : declares) {
            if (HrAttScopeObjectTypeEnum.ALL.getCode().equals(declare.getObjectType())) {
                hasAll = true;
            } else if (HrAttScopeObjectTypeEnum.DEPT.getCode().equals(declare.getObjectType())) {
                deptIds.add(declare.getObjectId());
            } else if (HrAttScopeObjectTypeEnum.USER.getCode().equals(declare.getObjectType())) {
                employeeIds.add(declare.getObjectId());
            }
        }
        if (hasAll) {
            putCandidates(candidates, listAllEmployees(orgId));
        }
        if (CollUtil.isNotEmpty(deptIds)) {
            // 一次递归取全部下级，省 N-1 次递归 CTE
            Set<Long> allDeptIds = sysDeptService.getDeptIdsWithSubByDeptIds(new ArrayList<>(deptIds));
            putCandidates(candidates, listEmployeeByMainDeptIds(allDeptIds, orgId));
        }
        if (CollUtil.isNotEmpty(employeeIds)) {
            // 人员声明的 object_id 是前端回传的员工档案ID
            putCandidates(candidates, listEmployeeByEmployeeIds(employeeIds, orgId));
        }
        return new ArrayList<>(candidates.values());
    }

    /**
     * 按组织用户ID去重并入候选集合。
     *
     * @param target    候选集合
     * @param employees 查询结果
     */
    private void putCandidates(Map<Long, HrAttActiveUserVo> target, List<HrAttActiveUserVo> employees) {
        if (CollUtil.isEmpty(employees)) {
            return;
        }
        for (HrAttActiveUserVo employee : employees) {
            if (employee.getUserId() != null) {
                target.putIfAbsent(employee.getUserId(), employee);
            }
        }
    }

    /**
     * 声明中是否含部门类型，决定要不要加载部门子树映射。
     *
     * @param declares 声明行列表
     * @return 是否含部门声明
     */
    private boolean hasDeptDeclare(List<HrAttGroupScope> declares) {
        for (HrAttGroupScope declare : declares) {
            if (HrAttScopeObjectTypeEnum.DEPT.getCode().equals(declare.getObjectType())) {
                return true;
            }
        }
        return false;
    }

    /**
     * 加载组织内部门「自身+全部后代」映射（选部门含全部下级，组装明细时一次查全量部门内存构建）。
     *
     * @param orgId 组织ID
     * @return 部门ID → 自身及全部后代部门ID
     */
    private Map<Long, Set<Long>> loadSubDeptMap(Long orgId) {
        List<SysDept> depts = sysDeptService.list(new LambdaQueryWrapper<SysDept>()
                .eq(SysDept::getOrgId, orgId));
        Map<Long, Long> parents = new HashMap<>(depts.size());
        for (SysDept dept : depts) {
            parents.put(dept.getDeptId(), dept.getParentId());
        }
        Map<Long, Set<Long>> subDepts = new HashMap<>();
        for (SysDept dept : depts) {
            Long current = dept.getDeptId();
            while (current != null) {
                subDepts.computeIfAbsent(current, k -> new HashSet<>()).add(dept.getDeptId());
                current = parents.get(current);
            }
        }
        return subDepts;
    }

    /**
     * 构建一条声明行。主键显式生成——明细项要立刻引用它，等不到 saveBatch 回填。
     *
     * @param groupId    考勤组行ID
     * @param scopeUsage 范围用途：1需要打卡 2无需打卡
     * @param objectType 对象类型：1部门 2人员 3全部
     * @param objectId   对象ID，3全部时固定 0
     * @param userId     操作人ID
     * @param orgId      组织ID
     * @param tenantId   租户ID
     * @param now        当前时间
     * @return 声明行实体
     */
    private HrAttGroupScope newScopeDeclare(Long groupId, Integer scopeUsage,
                                            Integer objectType, Long objectId, Long userId,
                                            Long orgId, Long tenantId, Date now) {
        HrAttGroupScope declare = new HrAttGroupScope();
        declare.setId(IdWorker.getId());
        declare.setGroupVersionId(groupId);
        declare.setScopeUsage(scopeUsage);
        declare.setObjectType(objectType);
        declare.setObjectId(objectId);
        declare.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        declare.setCreateBy(userId);
        declare.setCreateTime(now);
        declare.setOrgId(orgId);
        declare.setTenantId(tenantId);
        return declare;
    }

    /**
     * 按考勤组ID集合批量查询含对象名称的声明行（详情与冲突检测共用）。
     *
     * @param groupIds 考勤组行ID集合
     * @param orgId    组织ID
     * @return 含对象名称的声明行列表
     */
    public List<HrAttGroupScopeVo> listVoByGroupIds(Collection<Long> groupIds, Long orgId) {
        if (CollUtil.isEmpty(groupIds)) {
            return Collections.emptyList();
        }
        return baseMapper.selectVoByGroupIds(groupIds, orgId);
    }

    /**
     * 查询组织内全部在职员工及主部门（范围模式=全部的展开口径）。
     *
     * @param orgId 组织ID
     * @return 员工及主部门列表
     */
    public List<HrAttActiveUserVo> listAllEmployees(Long orgId) {
        return baseMapper.listEmployees(null, null, null, orgId);
    }

    /**
     * 按主部门集合展开在职员工，调用方先递归取好全部下级。
     *
     * @param deptIds 部门ID集合
     * @param orgId   组织ID
     * @return 员工及主部门列表
     */
    public List<HrAttActiveUserVo> listEmployeeByMainDeptIds(Collection<Long> deptIds, Long orgId) {
        if (CollUtil.isEmpty(deptIds)) {
            return Collections.emptyList();
        }
        return baseMapper.listEmployees(deptIds, null, null, orgId);
    }

    /**
     * 按员工档案ID集合查询在职员工，object_id 即档案ID。
     *
     * @param employeeIds 员工档案ID集合
     * @param orgId       组织ID
     * @return 员工及主部门列表
     */
    public List<HrAttActiveUserVo> listEmployeeByEmployeeIds(Collection<Long> employeeIds, Long orgId) {
        if (CollUtil.isEmpty(employeeIds)) {
            return Collections.emptyList();
        }
        return baseMapper.listEmployees(null, employeeIds, null, orgId);
    }
}
