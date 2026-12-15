package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.attendance.HrAttGroupWorkday;
import com.huake.erp.hr.vo.resp.attendance.HrAttGroupWorkdayRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/**
 * 行政考勤组工作周 Mapper。
 *
 * @author lwk
 * @since 2026-09-04
 */
@Mapper
public interface HrAttGroupWorkdayMapper extends BaseMapper<HrAttGroupWorkday> {

    /**
     * 单条SQL查询工作周列表（LEFT JOIN班次主表获取timeSummary）。
     *
     * @param groupId 考勤组ID
     * @param orgId   组织ID
     * @return 工作周响应列表
     */
    List<HrAttGroupWorkdayRespVo> selectWorkdayRespVo(@Param("groupId") Long groupId,
                                                      @Param("orgId") Long orgId);

    /**
     * 按考勤组ID集合批量查询工作周（LEFT JOIN 班次一次带出名称与时间段）。
     *
     * @param groupIds 考勤组行ID集合
     * @param orgId    组织ID
     * @return 工作周响应列表，按考勤组、星期升序
     */
    List<HrAttGroupWorkdayRespVo> selectWorkdayRespVoByGroupIds(@Param("groupIds") Collection<Long> groupIds,
                                                                @Param("orgId") Long orgId);
}
