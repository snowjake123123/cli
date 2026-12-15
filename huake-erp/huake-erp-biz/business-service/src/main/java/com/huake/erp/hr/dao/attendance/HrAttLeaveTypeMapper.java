package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.attendance.HrAttLeaveType;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.hr.vo.req.attendance.HrAttLeaveTypePageReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttLeaveTypePageRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

/**
 * 行政考勤假期类型 Mapper。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Mapper
public interface HrAttLeaveTypeMapper extends BaseMapper<HrAttLeaveType> {

    /**
     * 删除锁定假期主档，创建业务引用时共享同一行锁。
     * SQL 显式限定租户和组织，跳过租户 SQL 改写以保留 PolarDB 主库路由 Hint。
     */
    @InterceptorIgnore(tenantLine = "true")
    List<HrAttLeaveType> lockReferences(@Param("tenantId") Long tenantId, @Param("orgId") Long orgId,
                                       @Param("ids") List<Long> ids, @Param("exclusive") boolean exclusive);

    Long selectHistoricalReference(@Param("tenantId") Long tenantId, @Param("orgId") Long orgId,
                                   @Param("ids") List<Long> ids);

    /** JSON_TABLE 的派生行无租户列，来源表在 SQL 中明确限定租户和组织。 */
    @InterceptorIgnore(tenantLine = "true")
    Long selectOvertimeSnapshotReference(@Param("tenantId") Long tenantId, @Param("orgId") Long orgId,
                                         @Param("ids") List<Long> ids);

    Long selectOvertimeRuleReference(@Param("tenantId") Long tenantId, @Param("orgId") Long orgId,
                                     @Param("ids") List<Long> ids);

    /**
     * 分页查询假期类型列表。
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 分页结果
     */
    Page<HrAttLeaveTypePageRespVo> selectLeavePage(Page<HrAttLeaveTypePageRespVo> page,
                                                   @Param("reqVo") HrAttLeaveTypePageReqVo reqVo);

    /**
     * 按组织+名称统计，用于名称唯一性校验。
     *
     * @param orgId      组织ID
     * @param leaveName  假期名称
     * @param excludeId  排除的主键ID（修改时使用，可为null）
     * @return 命中数量
     */
    int countByName(@Param("orgId") Long orgId,
                    @Param("leaveName") String leaveName,
                    @Param("excludeId") Long excludeId);

    /**
     * 统计同组织同模板类型的启用中记录数（特殊类型唯一性校验，PRD 3.4.14）。
     *
     * @param orgId        组织ID
     * @param templateType 假期模板类型
     * @param excludeId    排除的主键ID（修改时使用，可为null）
     * @return 启用中记录数
     */
    int countEnabledSameTemplate(@Param("orgId") Long orgId,
                                 @Param("templateType") Integer templateType,
                                 @Param("excludeId") Long excludeId);

    /**
     * 批量查询部门名称（适用人员条件回显）。
     *
     * @param orgId    组织ID
     * @param condValues 部门ID列表
     * @return id=部门ID，value=部门名称
     */
    List<DownListVo> selectDeptNames(@Param("orgId") Long orgId,
                                     @Param("condValues") List<Long> condValues);

    /**
     * 批量查询人员姓名（适用人员条件回显）。
     *
     * @param condValues 用户ID列表
     * @return id=用户ID，value=姓名
     */
    List<DownListVo> selectUserNames(@Param("condValues") List<Long> condValues);

    /**
     * 批量查询角色名称（适用人员条件回显）。
     *
     * @param condValues 角色ID列表
     * @return id=角色ID，value=角色名称
     */
    List<DownListVo> selectRoleNames(@Param("condValues") List<Long> condValues);

    /**
     * 按模板类型查询假期下拉列表。
     *
     * @param orgId        组织ID
     * @param templateType 假期模板类型：1普通假 2年假 3产假 4产检假 5调休假
     * @return 下拉列表（id=假期ID，value=假期名称）
     */
    List<DownListVo> selectDownListByTemplateType(@Param("orgId") Long orgId,
                                                  @Param("templateType") Integer templateType);
}
