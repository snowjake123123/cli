package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.attendance.HrAttGroupScope;
import com.huake.erp.hr.vo.resp.attendance.HrAttActiveUserVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttGroupScopeVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;
import java.time.LocalDate;

/**
 * 行政考勤组人员范围明细 Mapper。
 *
 * @author lwk
 * @since 2026-09-04
 */
@Mapper
public interface HrAttGroupScopeMapper extends BaseMapper<HrAttGroupScope> {

    /**
     * 查询组织在职员工及其主部门，动态支持部门、档案、组织用户过滤，都不传时查询组织内全部。
     *
     * @param deptIds     主部门ID集合，为空表示不按部门过滤
     * @param employeeIds 员工档案ID集合，为空表示不按档案过滤
     * @param userIds 组织用户ID集合，null不限制，空集合不返回人员
     * @param orgId       组织ID
     * @return 员工及主部门列表
     */
    List<HrAttActiveUserVo> listEmployees(@Param("deptIds") Collection<Long> deptIds,
                                          @Param("employeeIds") Collection<Long> employeeIds,
                                          @Param("userIds") Collection<Long> userIds,
                                          @Param("orgId") Long orgId);

    /**
     * 批量查询业务日具备考勤资格的员工，离职日仍包含在内。
     *
     * @param orgId 组织ID
     * @param userIds 组织用户ID集合，不能为空
     * @param businessDate 目标业务日期
     * @return 符合账号及主部门条件的员工
     */
    List<HrAttActiveUserVo> selectAttendanceEmployees(@Param("orgId") Long orgId,
                                                      @Param("userIds") Collection<Long> userIds,
                                                      @Param("businessDate") LocalDate businessDate);

    /**
     * 批量补取退出考勤资格人员的基础资料，不受任职、账号或部门启停状态限制。
     *
     * @param orgId 可信组织ID
     * @param userIds 待补资料的组织用户ID，不能为空
     * @return 员工档案及主部门资料，仅用于人员摘要，不授予考勤资格
     */
    List<HrAttActiveUserVo> selectEmployeeIdentities(@Param("orgId") Long orgId,
                                                    @Param("userIds") Collection<Long> userIds);

    /**
     * 按考勤组ID集合批量查询范围声明行（联查带出对象名称）。
     *
     * @param groupIds 考勤组行ID集合
     * @param orgId    组织ID
     * @return 含对象名称的声明行列表
     */
    List<HrAttGroupScopeVo> selectVoByGroupIds(@Param("groupIds") Collection<Long> groupIds,
                                               @Param("orgId") Long orgId);

    /**
     * 查询组织内除指定组外的全部当前生效考勤组声明行，供人员回落判定使用。
     *
     * @param orgId          组织ID
     * @param excludeGroupId 需排除的考勤组ID，为空表示不排除
     * @return 声明行列表
     */
    List<HrAttGroupScope> selectFallbackDeclares(@Param("orgId") Long orgId,
                                                  @Param("excludeGroupId") Long excludeGroupId);
}
