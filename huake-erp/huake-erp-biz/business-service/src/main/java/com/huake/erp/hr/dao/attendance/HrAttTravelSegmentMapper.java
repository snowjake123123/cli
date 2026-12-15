package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.attendance.HrAttTravelSegment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 出差行程 Mapper。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Mapper
public interface HrAttTravelSegmentMapper extends BaseMapper<HrAttTravelSegment> {

    /**
     * 批量写入出差行程。
     */
    int insertBatch(@Param("items") List<HrAttTravelSegment> items);
}
