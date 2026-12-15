package com.huake.erp.hr.service.attendance;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.hr.entity.attendance.HrAttGroupScope;
import com.huake.erp.hr.entity.attendance.HrAttGroupScopeItem;
import com.huake.erp.hr.enums.attendance.HrAttScopeObjectTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttScopeUsageEnum;
import com.huake.erp.hr.vo.resp.attendance.HrAttActiveUserVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttScopeFallbackResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 考勤组人员回落服务。
 *
 * <p>考勤组删除、改为「无」或范围变更导致人员失去当前有效考勤组时，按
 * 「所在部门 &gt; 逐级父部门 &gt; 全部」的优先级重新推导其归属，
 * 并把结果写入胜出组的人员明细。</p>
 *
 * <p>自动回落排除直接人员声明；版本协调链路同步裁剪迁出组的空声明，历史版本不回写。</p>
 *
 * <p>先比较部门精度确定组，再在该组内应用无需打卡优先。
 * 回落失败不影响保存或删除主流程，无命中人员由基础设置「未加入考勤组」风险卡展示。</p>
 *
 * @author lwk
 * @since 2026-10-08
 */
@Slf4j
@Service
public class HrAttScopeFallbackService {

    @Resource
    private HrAttGroupScopeService scopeService;

    @Resource
    private HrAttGroupScopeItemService scopeItemService;

    /**
     * 对失去当前有效考勤组的人员执行回落。
     *
     * <p>必须在变更事务提交后调用，保证读到的是变更后的明细状态。</p>
     *
     * @param tenantId    租户ID
     * @param orgId       组织ID
     * @param selfGroupId 本次变更的考勤组ID，会从候选组中剔除
     * @param lostUserIds 失去当前有效考勤组的人员
     * @return 回落结果；无人员失去归属时返回空结果
     */
    @Transactional(rollbackFor = Exception.class)
    public HrAttScopeFallbackResult fallback(Long tenantId, Long orgId, Long selfGroupId,
                                             Collection<Long> lostUserIds) {
        HrAttScopeFallbackResult result = new HrAttScopeFallbackResult();
        if (CollUtil.isEmpty(lostUserIds)) {
            return result;
        }
        // 候选组声明取一次、员工列表取一次、部门树建图一次，避免逐人查询
        List<HrAttGroupScope> declares = scopeService.listFallbackDeclares(orgId, selfGroupId);
        if (CollUtil.isEmpty(declares)) {
            result.setUnassignedUserIds(List.copyOf(lostUserIds));
            log.info("考勤组人员回落：无候选考勤组声明，人员转为未归组，orgId={}，人数={}",
                    orgId, lostUserIds.size());
            return result;
        }
        Map<Long, Set<Long>> deptAncestors = scopeService.loadDeptAncestors(orgId);
        Map<Long, HrAttActiveUserVo> employees = loadEmployees(orgId, lostUserIds);

        Map<Long, Long> fallbackMap = new LinkedHashMap<>();
        List<Long> succeeded = new ArrayList<>();
        List<Long> unassigned = new ArrayList<>();
        List<HrAttGroupScopeItem> insertItems = new ArrayList<>();
        Date now = new Date();
        for (Long userId : lostUserIds) {
            HrAttActiveUserVo target = employees.get(userId);
            HrAttGroupScope winner = pickWinnerGroup(declares, target, deptAncestors);
            if (winner == null) {
                unassigned.add(userId);
                continue;
            }
            fallbackMap.put(userId, winner.getGroupId());
            succeeded.add(userId);
            insertItems.add(buildFallbackItem(winner, target, orgId, tenantId, now));
        }
        scopeItemService.insertFallbackItems(insertItems);
        result.setSucceededUserIds(succeeded);
        result.setFallbackMap(fallbackMap);
        result.setUnassignedUserIds(unassigned);
        log.info("考勤组人员回落完成，orgId={}，失去归属={}，回落成功={}，未归组={}",
                orgId, lostUserIds.size(), succeeded.size(), unassigned.size());
        return result;
    }

    /**
     * 按「所在部门 &gt; 逐级父部门 &gt; 全部」择出唯一回落组，不恢复旧的直接人员声明。
     *
     * @param declares      候选声明行
     * @param target        目标员工
     * @param deptAncestors 部门ID → 自身及全部祖先集合
     * @return 胜出声明；无命中时为空
     */
    public HrAttGroupScope pickWinnerGroup(List<HrAttGroupScope> declares, HrAttActiveUserVo target,
                                            Map<Long, Set<Long>> deptAncestors) {
        if (target == null) {
            return null;
        }
        // 1. 只比较部门或全部范围，按员工所在部门向上选择最精确的组。
        HrAttGroupScope best = null;
        Integer bestLevel = null;
        for (HrAttGroupScope declare : declares) {
            if (HrAttScopeObjectTypeEnum.USER.getCode().equals(declare.getObjectType())) {
                continue;
            }
            Integer level = scopeService.matchDeclareLevel(declare, target, deptAncestors);
            if (level == null) {
                continue;
            }
            if (bestLevel == null || level < bestLevel) {
                best = declare;
                bestLevel = level;
            } else if (level.equals(bestLevel) && preferOnTie(declare, best)) {
                // 跨组同级沿用原有组ID兜底；同组同级仅决定需卡或免卡属性。
                if (!Objects.equals(declare.getGroupId(), best.getGroupId())) {
                    log.warn("考勤组人员回落出现同级并列，按组ID升序兜底，userId={}，命中组={}",
                            target.getUserId(), declare.getGroupId());
                }
                best = declare;
            }
        }
        if (best == null) {
            return null;
        }
        // 2. 组内免卡仍优先，但其他组的宽泛免卡声明不能压过更精确的部门组。
        Long winnerGroupId = best.getGroupId();
        return declares.stream()
                .filter(scope -> Objects.equals(scope.getGroupId(), winnerGroupId)
                        && HrAttScopeUsageEnum.NO_PUNCH.getCode().equals(scope.getScopeUsage())
                        && !HrAttScopeObjectTypeEnum.USER.getCode().equals(scope.getObjectType()))
                .filter(scope -> scopeService.matchDeclareLevel(scope, target, deptAncestors) != null)
                .min(Comparator.comparing(scope -> scopeService.matchDeclareLevel(scope, target, deptAncestors)))
                .orElse(best);
    }

    /**
     * 同级并列时跨组沿用组ID升序；同组则无需打卡优先。
     *
     * @param candidate 候选声明
     * @param current   当前胜出声明
     * @return 是否替换
     */
    private boolean preferOnTie(HrAttGroupScope candidate, HrAttGroupScope current) {
        Long candidateGroupId = candidate.getGroupId();
        Long currentGroupId = current.getGroupId();
        if (Objects.equals(candidateGroupId, currentGroupId)) {
            return HrAttScopeUsageEnum.NO_PUNCH.getCode().equals(candidate.getScopeUsage())
                    && !HrAttScopeUsageEnum.NO_PUNCH.getCode().equals(current.getScopeUsage());
        }
        return candidateGroupId != null && currentGroupId != null && candidateGroupId < currentGroupId;
    }

    /**
     * 组装一条回落产生的人员明细。
     *
     * @param declare  胜出声明
     * @param target   目标员工
     * @param orgId    组织ID
     * @param tenantId 租户ID
     * @param now      明细创建时间
     * @return 人员明细
     */
    private HrAttGroupScopeItem buildFallbackItem(HrAttGroupScope declare, HrAttActiveUserVo target,
                                                  Long orgId, Long tenantId, Date now) {
        HrAttGroupScopeItem item = new HrAttGroupScopeItem();
        item.setId(IdWorker.getId());
        item.setGroupScopeId(declare.getId());
        item.setGroupId(declare.getGroupId());
        item.setGroupVersionId(declare.getGroupVersionId());
        item.setScopeUsage(declare.getScopeUsage());
        item.setObjectType(declare.getObjectType());
        item.setUserId(target.getUserId());
        item.setEmployeeId(target.getEmployeeId());
        item.setDeptId(target.getDeptId());
        item.setCreateTime(now);
        item.setOrgId(orgId);
        item.setTenantId(tenantId);
        return item;
    }

    /**
     * 按人员ID集合批量加载员工及其主部门，避免逐人查询。
     *
     * @param orgId   组织ID
     * @param userIds 人员ID列表
     * @return 人员ID → 员工
     */
    private Map<Long, HrAttActiveUserVo> loadEmployees(Long orgId, Collection<Long> userIds) {
        Set<Long> wanted = new HashSet<>(userIds);
        Map<Long, HrAttActiveUserVo> employees = new HashMap<>();
        for (HrAttActiveUserVo employee : scopeService.listAllEmployees(orgId)) {
            if (employee.getUserId() != null && wanted.contains(employee.getUserId())) {
                employees.put(employee.getUserId(), employee);
            }
        }
        return employees;
    }
}
