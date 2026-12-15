package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.attendance.HrAttOvertimeScope;
import com.huake.erp.hr.vo.resp.attendance.HrAttOvertimeScopeVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/**
 * 行政考勤加班规则适用范围 Mapper。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Mapper
public interface HrAttOvertimeScopeMapper extends BaseMapper<HrAttOvertimeScope> {

    /**
     * 按加班规则ID集合批量查询范围声明行，联查 sys_dept / sys_user 实时带出对象名称。
     *
     * @param ruleIds 加班规则ID集合
     * @param orgId   组织ID
     * @return 含对象名称的声明行列表
     */
    List<HrAttOvertimeScopeVo> selectVoByRuleIds(@Param("ruleIds") Collection<Long> ruleIds,
                                                 @Param("orgId") Long orgId);

    /**
     * 校验部门是否存在于当前组织（跨组织或不存在时返回的数量小于入参数量）。
     *
     * @param orgId   组织ID
     * @param deptIds 部门ID集合
     * @return 命中的部门数量
     */
    int countDeptInOrg(@Param("orgId") Long orgId, @Param("deptIds") Collection<Long> deptIds);

    /**
     * 校验员工档案是否存在于当前组织（跨组织或不存在时返回的数量小于入参数量）。
     *
     * @param orgId       组织ID
     * @param employeeIds 员工档案ID集合
     * @return 命中的员工档案数量
     */
    int countEmployeeInOrg(@Param("orgId") Long orgId, @Param("employeeIds") Collection<Long> employeeIds);

    /**
     * 按待保存范围实时联查对象名称（部门→{@code sys_dept.dept_name}，人员→{@code sys_user.real_name}）。
     *
     * @param orgId  组织ID
     * @param scopes 待查询的范围行（objectType + objectId 必填，调用方保证非空）
     * @return 含对象名称的范围行列表（ruleId 为空）
     */
    List<HrAttOvertimeScopeVo> selectVoByObjects(@Param("orgId") Long orgId,
                                                 @Param("scopes") List<HrAttOvertimeScopeVo> scopes);

    /**
     * 批量新增适用范围行（替代 MP 逐条 save；主键由调用方显式生成，租户列显式写入）。
     *
     * <p>{@code hr_att_overtime_scope} 不在租户忽略名单内，租户拦截器会对本语句生效；
     * 此处显式携带 {@code tenant_id} 列与值，保证多租户隔离不被绕过。
     * 自定义 XML 插入不走 MP 的主键填充链路，故 id 必须由调用方先赋值。</p>
     *
     * @param scopeList 适用范围行列表（调用方保证非空且已生成主键）
     * @return 影响行数
     */
    int insertBatch(@Param("scopeList") List<HrAttOvertimeScope> scopeList);
}