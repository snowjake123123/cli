package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.attendance.HrAttTravelCompanion;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 出差同行人 Mapper。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Mapper
public interface HrAttTravelCompanionMapper extends BaseMapper<HrAttTravelCompanion> {

    /**
     * 批量写入出差同行人。
     */
    int insertBatch(@Param("items") List<HrAttTravelCompanion> items);
}
