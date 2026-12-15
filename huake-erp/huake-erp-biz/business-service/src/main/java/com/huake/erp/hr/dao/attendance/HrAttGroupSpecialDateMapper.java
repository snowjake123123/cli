package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.attendance.HrAttGroupSpecialDate;
import com.huake.erp.hr.vo.resp.attendance.HrAttGroupSpecialDateRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 行政考勤组特殊日期 Mapper。
 *
 * @author lwk
 * @since 2026-09-04
 */
@Mapper
public interface HrAttGroupSpecialDateMapper extends BaseMapper<HrAttGroupSpecialDate> {

    /**
     * 单条SQL查询特殊日期列表（LEFT JOIN班次主表获取timeSummary）。
     *
     * @param groupId 考勤组ID
     * @param orgId   组织ID
     * @return 特殊日期响应列表
     */
    List<HrAttGroupSpecialDateRespVo> selectSpecialDateRespVo(@Param("groupId") Long groupId,
                                                             @Param("orgId") Long orgId);
}
