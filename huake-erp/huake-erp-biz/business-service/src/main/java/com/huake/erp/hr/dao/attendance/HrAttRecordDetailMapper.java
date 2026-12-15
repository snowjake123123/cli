package com.huake.erp.hr.dao.attendance;

import com.huake.erp.hr.entity.attendance.HrAttLeaveCover;
import com.huake.erp.hr.vo.resp.attendance.HrAttAdjustRecordRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttRecordApplicationRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttRecordDaySummaryRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttRecordEmployeeRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttRecordNodeRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.Date;
import java.util.List;

/**
 * 行政考勤详情只读查询，限定当前组织，不使用人员DataScope。
 *
 * @author lwk
 * @since 2026-10-16
 */
@Mapper
public interface HrAttRecordDetailMapper {

    /**
     * 校验当前组织员工并读取基本摘要。
     *
     * @param orgId 登录组织
     * @param employeeId 员工档案ID
     * @return 员工摘要
     */
    HrAttRecordEmployeeRespVo selectEmployee(@Param("orgId") Long orgId, @Param("employeeId") Long employeeId);

    /**
     * 员工档案已删除时以本组织历史日结果提供只读身份。
     *
     * @param orgId 登录组织
     * @param employeeId 员工档案ID
     * @return 历史员工摘要
     */
    HrAttRecordEmployeeRespVo selectHistoricalEmployee(@Param("orgId") Long orgId, @Param("employeeId") Long employeeId);

    /**
     * 查询半开日期区间内已保存的日结果摘要，不读取六个固定槽。
     *
     * @param orgId 登录组织
     * @param employeeId 员工档案ID
     * @param from 区间首日，包含
     * @param to 区间末日，不包含
     * @return 已保存日结果
     */
    List<HrAttRecordDaySummaryRespVo> selectSummaries(@Param("orgId") Long orgId, @Param("employeeId") Long employeeId,
                                                   @Param("from") LocalDate from, @Param("to") LocalDate to);

    /**
     * 查询指定日已保存结果及三段固定槽，不根据实际节点重建固定槽。
     *
     * @param orgId 登录组织
     * @param employeeId 员工档案ID
     * @param day 业务日期
     * @return 日结果，无记录时为空
     */
    HrAttRecordDaySummaryRespVo selectDaySummary(@Param("orgId") Long orgId, @Param("employeeId") Long employeeId,
                                                @Param("day") LocalDate day);

    /**
     * 查询指定业务日全部实际有效节点，按证据ID关联有效事实。
     *
     * @param orgId 登录组织
     * @param employeeId 员工档案ID
     * @param day 业务日期
     * @return 节点时间线
     */
    List<HrAttRecordNodeRespVo> selectNodes(@Param("orgId") Long orgId, @Param("employeeId") Long employeeId,
                                          @Param("day") LocalDate day);

    /**
     * 批量查询指定日生效申请及类型快照，覆盖片段用EXISTS避免重复申请。
     *
     * @param orgId 登录组织
     * @param employeeId 员工档案ID
     * @param day 业务日期
     * @param from 业务区间开始
     * @param to 业务区间结束
     * @return 申请摘要
     */
    List<HrAttRecordApplicationRespVo> selectApplications(@Param("orgId") Long orgId,
            @Param("employeeId") Long employeeId, @Param("day") LocalDate day,
            @Param("from") Date from, @Param("to") Date to);

    /**
     * 查询该员工指定日已生效请假的固化覆盖，不回算历史假期时长。
     *
     * @param orgId 登录组织
     * @param employeeId 员工档案ID
     * @param day 业务日期
     * @return 固化覆盖片段
     */
    List<HrAttLeaveCover> selectLeaveCovers(@Param("orgId") Long orgId, @Param("employeeId") Long employeeId,
                                           @Param("day") LocalDate day);

    /**
     * 一次统计该日生效出差行程的半天片段，不把整单天数重复分配给每一天。
     *
     * @param orgId 可信组织ID
     * @param employeeId 组织内员工档案ID
     * @param day 指定业务日期
     * @return 仅含申请ID和当日天数的查询行
     */
    List<HrAttRecordApplicationRespVo> selectTravelDays(@Param("orgId") Long orgId,
            @Param("employeeId") Long employeeId, @Param("day") LocalDate day);

    /**
     * 查询指定考勤业务日的日结果调整记录，不按操作日期筛选、不分页。
     *
     * @param orgId 登录组织
     * @param employeeId 员工档案ID
     * @param day 被调整业务日期
     * @return 调整审计，JSON仅供服务端提取差异
     */
    List<HrAttAdjustRecordRespVo> selectAdjustments(@Param("orgId") Long orgId, @Param("employeeId") Long employeeId,
                                                  @Param("day") LocalDate day);
}
