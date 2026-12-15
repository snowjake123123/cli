package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.attendance.HrAttShiftSegment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 行政考勤班次时段 Mapper。
 *
 * @author lwk
 * @since 2026-09-07
 */
@Mapper
public interface HrAttShiftSegmentMapper extends BaseMapper<HrAttShiftSegment> {

    /**
     * 按班次ID集合查询时段。
     *
     * @param shiftIds 班次ID集合
     * @param orgId    组织ID
     * @return 时段列表
     */
    List<HrAttShiftSegment> listByShiftIds(@Param("shiftIds") List<Long> shiftIds,
                                           @Param("orgId") Long orgId);

    /**
     * 按不可变班次版本批量读取明细，不选择最新版本。
     *
     * @param versionIds 班次版本ID集合
     * @param orgId      可信组织ID
     * @return 明细列表
     */
    List<HrAttShiftSegment> listByVersionIds(@Param("versionIds") List<Long> versionIds, @Param("orgId") Long orgId);
}
