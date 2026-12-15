package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.attendance.HrAttOutVisit;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 外出拜访行 Mapper。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Mapper
public interface HrAttOutVisitMapper extends BaseMapper<HrAttOutVisit> {

    /**
     * 批量写入外出拜访行。
     */
    int insertBatch(@Param("items") List<HrAttOutVisit> items);
}
