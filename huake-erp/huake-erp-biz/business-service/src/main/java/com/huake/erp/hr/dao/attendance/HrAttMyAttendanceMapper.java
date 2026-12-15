package com.huake.erp.hr.dao.attendance;

import com.huake.erp.hr.vo.resp.attendance.HrAttMyApplicationGroupRespVo;
import com.huake.erp.hr.vo.dto.attendance.HrAttImportedDayDurationDto;
import com.huake.erp.hr.vo.resp.attendance.HrAttMyLeaveStatRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttMyMonthSummaryRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.Date;
import java.util.List;

/**
 * 本人考勤附加统计只读查询，组织和人员均来自登录态。
 *
 * @author lwk
 * @since 2026-10-20
 */
@Mapper
public interface HrAttMyAttendanceMapper {

    /**
     * 汇总统计区间有效外勤、补卡及出差半天天数。
     *
     * @param orgId 当前组织
     * @param employeeId 登录员工
     * @param userId 登录用户
     * @param from 首日，包含
     * @param to 末日，不包含
     * @return 事实次数及出差天数
     */
    HrAttMyMonthSummaryRespVo selectExtraSummary(@Param("orgId") Long orgId, @Param("employeeId") Long employeeId,
            @Param("userId") Long userId, @Param("from") LocalDate from, @Param("to") LocalDate to);

    /**
     * 按假期类型汇总日结果，缺失时读取已通过申请及当前导入来源的单日事实。
     *
     * @param orgId 当前组织
     * @param employeeId 登录员工
     * @param userId 登录用户
     * @param from 首日，包含
     * @param to 末日，不包含
     * @return 按假期类型分组的小时数，先汇总固化分钟再换算
     */
    List<HrAttMyLeaveStatRespVo> selectLeaves(@Param("orgId") Long orgId, @Param("employeeId") Long employeeId,
            @Param("userId") Long userId, @Param("monthStart") LocalDate from, @Param("monthEnd") LocalDate to);

    /**
     * 查询已通过导入申请的单日时长，只用于日结果及每日来源均缺失时补充，不分摊跨日整单。
     */
    List<HrAttImportedDayDurationDto> selectApplicationDurationDays(@Param("orgId") Long orgId,
            @Param("employeeId") Long employeeId, @Param("userId") Long userId,
            @Param("from") LocalDate from, @Param("to") LocalDate to);

    /**
     * 查询本人指定业务日的生效申请，每张申请一条，不按类型聚合。
     *
     * @param orgId 登录组织ID
     * @param employeeId 已核验员工档案ID
     * @param userId 登录用户ID
     * @param day 业务日期
     * @param rangeStart 业务日零点，上海时区
     * @param rangeEnd 次日零点或跨夜班次结束时间，不包含
     * @return 逐单申请及整单时长展示快照，按原始开始时间、ID排序
     */
    List<HrAttMyApplicationGroupRespVo> selectDayApplications(@Param("orgId") Long orgId,
            @Param("employeeId") Long employeeId, @Param("userId") Long userId, @Param("day") LocalDate day,
            @Param("rangeStart") Date rangeStart, @Param("rangeEnd") Date rangeEnd);

}
