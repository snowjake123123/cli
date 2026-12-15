package com.huake.erp.hr.service.attendance;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.hr.dao.attendance.HrAttOvertimeScopeMapper;
import com.huake.erp.hr.entity.attendance.HrAttOvertimeScope;
import com.huake.erp.hr.vo.resp.attendance.HrAttOvertimeScopeVo;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;

/**
 * 行政考勤加班规则适用范围服务。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Service
public class HrAttOvertimeScopeService extends ServiceImpl<HrAttOvertimeScopeMapper, HrAttOvertimeScope> {

    /**
     * 按ruleId查询。
     *
     * @param ruleId ruleIdID
     * @param orgId 组织ID
     * @return 列表
     */
    public List<HrAttOvertimeScope> listByRuleId(Long ruleId, Long orgId) {
        return list(new LambdaQueryWrapper<HrAttOvertimeScope>()
                .eq(HrAttOvertimeScope::getRuleId, ruleId)
                .eq(HrAttOvertimeScope::getOrgId, orgId));
    }

    /**
     * 按ruleId删除（整体重写前调用）。
     *
     * @param ruleId ruleIdID
     * @param orgId 组织ID
     */
    public void removeByRuleId(Long ruleId, Long orgId) {
        remove(new LambdaQueryWrapper<HrAttOvertimeScope>()
                .eq(HrAttOvertimeScope::getRuleId, ruleId)
                .eq(HrAttOvertimeScope::getOrgId, orgId));
    }

    /**
     * 按规则ID集合批量查询（列表页聚合回填用）。
     *
     * @param ruleIds 规则ID列表
     * @param orgId   组织ID
     * @return 列表
     */
    public List<HrAttOvertimeScope> listByRuleIdList(List<Long> ruleIds, Long orgId) {
        if (ruleIds == null || ruleIds.isEmpty()) {
            return List.of();
        }
        return list(new LambdaQueryWrapper<HrAttOvertimeScope>()
                .in(HrAttOvertimeScope::getRuleId, ruleIds)
                .eq(HrAttOvertimeScope::getOrgId, orgId));
    }

    /**
     * 按规则ID集合批量查询范围声明行并实时带出对象名称。
     *
     * <p>{@code hr_att_overtime_scope} 已移除 {@code object_name} 快照列，名称一律由本查询
     * LEFT JOIN {@code sys_dept.dept_name} / {@code sys_user.real_name} 实时带出。</p>
     *
     * @param ruleIds 加班规则ID集合
     * @param orgId   组织ID
     * @return 含对象名称的声明行列表
     */
    public List<HrAttOvertimeScopeVo> listVoByRuleIds(Collection<Long> ruleIds, Long orgId) {
        if (ruleIds == null || ruleIds.isEmpty()) {
            return List.of();
        }
        return baseMapper.selectVoByRuleIds(ruleIds, orgId);
    }

    /**
     * 校验部门集合是否全部存在于当前组织。
     *
     * @param orgId   组织ID
     * @param deptIds 部门ID集合
     * @return true 表示全部属于当前组织
     */
    public boolean allDeptInOrg(Long orgId, Collection<Long> deptIds) {
        if (deptIds == null || deptIds.isEmpty()) {
            return true;
        }
        return baseMapper.countDeptInOrg(orgId, deptIds) == deptIds.size();
    }

    /**
     * 校验员工档案集合是否全部存在于当前组织。
     *
     * @param orgId       组织ID
     * @param employeeIds 员工档案ID集合
     * @return true 表示全部属于当前组织
     */
    public boolean allEmployeeInOrg(Long orgId, Collection<Long> employeeIds) {
        if (employeeIds == null || employeeIds.isEmpty()) {
            return true;
        }
        return baseMapper.countEmployeeInOrg(orgId, employeeIds) == employeeIds.size();
    }

    /**
     * 按待保存范围实时联查对象名称（部门→{@code sys_dept.dept_name}，人员→{@code sys_user.real_name}）。
     *
     * @param orgId  组织ID
     * @param scopes 待查询的范围行（objectType + objectId 必填）
     * @return 含对象名称的范围行列表（ruleId 为空）
     */
    public List<HrAttOvertimeScopeVo> listVoByObjects(Long orgId, List<HrAttOvertimeScopeVo> scopes) {
        if (scopes == null || scopes.isEmpty()) {
            return List.of();
        }
        return baseMapper.selectVoByObjects(orgId, scopes);
    }

    /**
     * 批量新增适用范围行（一次 INSERT 替代逐条 save，消除规则保存时的 N+1 写入）。
     *
     * <p>方法名刻意不叫 {@code saveBatch}：{@link com.baomidou.mybatisplus.extension.service.impl.ServiceImpl}
     * 已继承 MP 同名的 {@code saveBatch}，同名会与之产生覆盖/歧义，故此处独立命名。</p>
     *
     * <p>行数一般不超过单条规则的适用范围数，不做分批切分，避免为不存在的超大入参引入额外复杂度。</p>
     *
     * @param scopes 待新增的适用范围行（调用方保证已生成主键并显式携带 orgId/tenantId）
     */
    public void insertBatch(List<HrAttOvertimeScope> scopes) {
        if (scopes == null || scopes.isEmpty()) {
            return;
        }
        baseMapper.insertBatch(scopes);
    }
}