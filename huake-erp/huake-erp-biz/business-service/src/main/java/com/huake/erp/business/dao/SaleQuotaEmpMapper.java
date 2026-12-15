package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.SaleQuotaEmp;
import com.huake.erp.business.vo.req.SaleQuotaEmpPageReqVo;
import com.huake.erp.business.vo.resp.SaleQuotaEmpPageRespVo;
import com.huake.erp.business.vo.resp.SaleQuotaEmpStatisticsRespVo;
import com.huake.erp.business.vo.resp.SaleQuotaInternalVo;
import com.huake.erp.model.base.vo.DeptIdName;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.model.base.vo.UserIdName;
import com.huake.erp.report.vo.req.quota.SaleQuotaStatisticsReqVo;
import com.huake.erp.user.annotation.AccessControl;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

@Mapper
public interface SaleQuotaEmpMapper extends BaseMapper<SaleQuotaEmp> {

    List<SaleQuotaEmp> queryQuota(@Param("orgId") Long orgId,
                                  @Param("year") Integer year);

    // 分页查询
    @AccessControl
    List<SaleQuotaEmpPageRespVo> getList(@Param("reqVo") SaleQuotaEmpPageReqVo reqVo);

    @DataScope(tableAlias = "e", tableColumn = "user_id")
    Page<SaleQuotaEmpPageRespVo> pageEmp(Page<SaleQuotaEmpPageRespVo> pageVo, @Param("reqVo") SaleQuotaEmpPageReqVo reqVo);

    // 根据 userId, year, month 查询
    List<SaleQuotaEmpPageRespVo> selectByUserIdAndYearMonth(@Param("userId") Long userId,
                                                            @Param("deptId") Long deptId,
                                                            @Param("year") Integer year,
                                                            @Param("month") Integer month,
                                                            @Param("orgId") Long orgId);

    List<SaleQuotaEmpPageRespVo> selectByUserIdAndYearType(@Param("year") Integer year,
                                                           @Param("type") Integer type,
                                                           @Param("userId") Long userId,
                                                           @Param("deptId") Long deptId,
                                                           @Param("orgId") Long orgId);

    // 根据 id 查询单个对象（返回 PageRespVo）
    SaleQuotaEmpPageRespVo selectByIdResp(@Param("id") Long id);

    void batchSave(@Param("saleQuotaEmps") List<SaleQuotaEmp> saleQuotaEmps);

    void batchUpdateEmpByParam(@Param("saleQuotaEmps") List<SaleQuotaEmp> saleQuotaEmps);

    void batchUpdateQuotaByPrimaryKey(@Param("saleQuotaEmps") List<SaleQuotaEmp> saleQuotaEmps);

    /** 批量更新离职/调岗迁移产生的员工目标字段。 */
    @InterceptorIgnore(tenantLine = "true")
    void batchUpdateMigration(@Param("saleQuotaEmps") List<SaleQuotaEmp> saleQuotaEmps);

    /** 查询迁移处理需要的员工年度和月度目标。 */
    @InterceptorIgnore(tenantLine = "true")
    List<SaleQuotaEmp> selectMigrationRows(@Param("orgId") Long orgId,
                                           @Param("userIds") Set<Long> userIds,
                                           @Param("year") Integer year);

    /** 查询部门年度员工目标，用于重算部门派生字段。 */
    @InterceptorIgnore(tenantLine = "true")
    List<SaleQuotaEmp> selectMigrationYearlyRows(@Param("orgId") Long orgId,
                                                 @Param("deptId") Long deptId,
                                                 @Param("year") Integer year);

    List<SaleQuotaInternalVo.YearMonthQuota> queryEmpQuotaYears(@Param("orgId") Long orgId,
                                                                @Param("years") List<Integer> years);


    List<SaleQuotaInternalVo.YearMonthQuota> queryEmpQuotaDepts(@Param("deptIds") List<Long> deptIds,
                                                                @Param("year") Integer year);

    @AccessControl
    Page<SaleQuotaEmpStatisticsRespVo> queryEmpStatistics(Page<SaleQuotaEmpStatisticsRespVo> saleQuotaEmpStatisticsRespVoPage,
                                                          @Param("reqVo") SaleQuotaStatisticsReqVo pageVO);

    List<UserIdName> getUserIdNameList(@Param("year") Integer year,
                                       @Param("deptId") Long deptId,
                                       @Param("orgId") Long orgId);

    List<DeptIdName> getDeptIdNameList(@Param("year") Integer year, @Param("orgId") Long orgId);

    @DataScope(tableAlias = "e", tableColumn = "user_id")
    List<SaleQuotaInternalVo.YearMonthQuota> queryDataScopeEmpQuotaDepts(@Param("year") Integer year,
                                                                         @Param("deptIds") List<Long> deptIds,
                                                                         @Param("orgId") Long orgId,
                                                                         @Param("reqVo") PermissionParamVo permissionParamVo);

    List<SaleQuotaInternalVo.UserMonthQuota> queryUserMonthEmps(@Param("year") Integer year,
                                                                @Param("deptIds") List<Long> deptIds,
                                                                @Param("userId") Long userId,
                                                                @Param("month") Integer month,
                                                                @Param("orgId") Long orgId);

    @DataScope(tableAlias = "e", tableColumn = "user_id")
    List<SaleQuotaInternalVo.UserMonthQuota> queryDataScopeUserMonthEmps(@Param("year") Integer year,
                                                                         @Param("deptIds") List<Long> deptIds,
                                                                         @Param("userId") Long userId,
                                                                         @Param("month") Integer month,
                                                                         @Param("orgId") Long orgId,
                                                                         @Param("reqVo") PermissionParamVo permissionParamVo);

    @DataScope(tableAlias = "e", tableColumn = "user_id")
    List<SaleQuotaInternalVo.UserMonthQuota> queryDataScopeUserYearEmps(@Param("year") Integer year,
                                                                        @Param("deptIds") List<Long> deptIds,
                                                                        @Param("userId") Long userId,
                                                                        @Param("orgId") Long orgId,
                                                                        @Param("reqVo") PermissionParamVo permissionParamVo);

    @DataScope(tableAlias = "e", tableColumn = "user_id")
    List<SaleQuotaInternalVo.UserMonthQuota> queryDataScopeChildUserMonthByUserId(@Param("year") Integer year,
                                                                                  @Param("type") Integer type,
                                                                                  @Param("userId") Long userId,
                                                                                  @Param("orgId") Long orgId,
                                                                                  @Param("reqVo") PermissionParamVo permissionParamVo);

    @DataScope(tableAlias = "e", tableColumn = "user_id")
    List<SaleQuotaInternalVo.UserMonthQuota> queryDataScopeChildUserMonthEmps(@Param("year") Integer year,
                                                                              @Param("type") Integer type,
                                                                              @Param("deptId") Long deptId,
                                                                              @Param("orgId") Long orgId,
                                                                              @Param("reqVo") PermissionParamVo permissionParamVo);

    @DataScope(tableAlias = "e", tableColumn = "user_id")
    List<DeptIdName> selectDataScopeDeptByYear(@Param("year") Integer year,
                                               @Param("orgId") Long orgId,
                                               @Param("reqVo") PermissionParamVo permissionParamVo);

    @DataScope(tableAlias = "e", tableColumn = "user_id")
    List<UserIdName> selectDataScopeUserByYear(@Param("year") Integer year,
                                               @Param("deptIds") Set<Long> deptIds,
                                               @Param("orgId") Long orgId,
                                               @Param("reqVo") PermissionParamVo permissionParamVo);

    @DataScope(tableAlias = "e", tableColumn = "user_id")
    List<SaleQuotaEmp> selectDataScopeChildDept(@Param("year") Integer year,
                                                @Param("type") Integer type,
                                                @Param("deptId") Long deptId,
                                                @Param("orgId") Long orgId,
                                                @Param("reqVo") PermissionParamVo permissionParamVo);

    @DataScope(tableAlias = "e", tableColumn = "user_id")
    List<SaleQuotaEmp> selectDataScopeChildDeptByUserId(@Param("year") Integer year,
                                                        @Param("type") Integer type,
                                                        @Param("userId") Long userId,
                                                        @Param("orgId") Long orgId,
                                                        @Param("reqVo") PermissionParamVo permissionParamVo);

    @DataScope(tableAlias = "e", tableColumn = "user_id")
    Long selectCountDeptLeaderByUser(@Param("year") Integer year,
                                     @Param("type") Integer type,
                                     @Param("userId") Long userId,
                                     @Param("orgId") Long orgId);

    List<SaleQuotaEmp> selectEmpMonthListByEmpYear(@Param("year") Integer year,
                                                   @Param("emps") List<SaleQuotaEmpPageRespVo> emps,
                                                   @Param("orgId") Long orgId);

    @DataScope(tableAlias = "sale_quota_emp", tableColumn = "user_id")
    List<SaleQuotaEmp> queryEmpListByDeptIdsAndYear(@Param("deptIds") List<Long> deptIds,
                                                    @Param("year") Integer year,
                                                    @Param("orgId") Long orgId,
                                                    @Param("reqVo") PermissionParamVo permissionParamVo);

    @InterceptorIgnore(tenantLine = "true")
    List<SaleQuotaEmp> lockByIds(@Param("ids") List<Long> ids);
}
