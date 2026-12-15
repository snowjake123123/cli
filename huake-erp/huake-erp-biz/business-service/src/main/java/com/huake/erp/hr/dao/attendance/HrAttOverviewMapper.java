package com.huake.erp.hr.dao.attendance;

import com.huake.erp.hr.vo.resp.attendance.HrAttOverviewCountsVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 基础设置总览统计 Mapper（一条 SQL 多列标量，一次往返）。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Mapper
public interface HrAttOverviewMapper {

    /**
     * 统计配置指引与风险提示所需的全部标量。
     *
     * @param orgId     组织ID
     * @param thisYear  当前年份
     * @param nextYear  次年年份
     * @return 统计值集合
     */
    HrAttOverviewCountsVo selectOverviewCounts(@Param("orgId") Long orgId,
                                               @Param("thisYear") int thisYear,
                                               @Param("nextYear") int nextYear);
}
