package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.vo.req.attendance.HrAttStatQueryReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttStatAbnormalPageRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttStatDeptOptionRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttStatDeptPageRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttStatEmployeeOptionRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttStatEmployeePageRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttStatEmployeeResultRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttStatOverviewRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttStatPunchNodeRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttStatTrendRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * PC 考勤统计查询 Mapper，所有统计以人员日当前结果为基础。
 * 递归 CTE 没有 tenant_id，统一关闭租户改写并在 SQL 中按当前登录组织 org_id 隔离。
 *
 * @author sunxk
 * @since 2026-10-12
 */
@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface HrAttStatMapper {

    HrAttStatOverviewRespVo selectOverview(@Param("reqVo") HrAttStatQueryReqVo reqVo);

    List<HrAttStatDeptPageRespVo> selectDeptPage(@Param("reqVo") HrAttStatQueryReqVo reqVo);

    Long countDeptPage(@Param("reqVo") HrAttStatQueryReqVo reqVo);

    /**
     * 按顶层部门分页，返回当页顶层部门的完整子树。
     */
    List<HrAttStatDeptPageRespVo> selectDeptTreePage(@Param("reqVo") HrAttStatQueryReqVo reqVo);

    /**
     * 统计部门树顶层节点数，供嵌套列表分页。
     */
    Long countDeptRootPage(@Param("reqVo") HrAttStatQueryReqVo reqVo);

    Page<HrAttStatEmployeePageRespVo> selectEmployeePage(Page<HrAttStatEmployeePageRespVo> page,
                                                         @Param("reqVo") HrAttStatQueryReqVo reqVo);

    /** 仅统计明细行数，避免导出预检触发整行投影及补查。 */
    Long countEmployeeRows(@Param("reqVo") HrAttStatQueryReqVo reqVo);

    /** 当前页/导出批次内的四类有效申请次数，rows必须来自已鉴权日结果。 */
    List<HrAttStatEmployeePageRespVo> selectApplicationCounts(@Param("orgId") Long orgId,
                                                              @Param("rows") List<HrAttStatEmployeePageRespVo> rows);

    /**
     * 统计完整明细筛选结果中的去重员工数和异常员工数。
     */
    HrAttStatEmployeeResultRespVo selectEmployeeSummary(@Param("reqVo") HrAttStatQueryReqVo reqVo);

    /**
     * 统计当前部门关联内、登录人有员工档案权限的员工数。
     */
    Long countDepartmentVisibleEmployees(@Param("reqVo") HrAttStatQueryReqVo reqVo);

    Page<HrAttStatAbnormalPageRespVo> selectAbnormalPage(Page<HrAttStatAbnormalPageRespVo> page,
                                                         @Param("reqVo") HrAttStatQueryReqVo reqVo);

    List<HrAttStatTrendRespVo> selectTrend(@Param("reqVo") HrAttStatQueryReqVo reqVo);

    List<HrAttStatDeptOptionRespVo> selectDeptOptions(@Param("reqVo") HrAttStatQueryReqVo reqVo);

    List<HrAttStatEmployeeOptionRespVo> selectEmployeeOptions(@Param("reqVo") HrAttStatQueryReqVo reqVo);

    Integer selectMaxSegmentCount(@Param("reqVo") HrAttStatQueryReqVo reqVo);

    /**
     * 从完整筛选结果中选取固定段最多的人员日，供动态列展示班次应打卡时段。
     */
    HrAttStatEmployeePageRespVo selectLongestSegmentSchedule(@Param("reqVo") HrAttStatQueryReqVo reqVo,
                                                             @Param("segmentCount") int segmentCount);

    List<Long> selectActiveDescendantDeptIds(@Param("deptId") Long deptId, @Param("orgId") Long orgId);

    /**
     * 按人员与业务日批量取打卡节点；人员与日期均来自已过数据范围的当前页明细，无需再注入数据范围。
     */
    List<HrAttStatPunchNodeRespVo> selectPunchNodes(@Param("orgId") Long orgId,
                                                    @Param("userIds") List<Long> userIds,
                                                    @Param("dates") List<Date> dates);
}
