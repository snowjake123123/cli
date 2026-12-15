package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.attendance.HrAttTravelObject;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 出差关联对象 Mapper。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Mapper
public interface HrAttTravelObjectMapper extends BaseMapper<HrAttTravelObject> {

    /**
     * 批量写入出差关联对象。
     */
    int insertBatch(@Param("items") List<HrAttTravelObject> items);
}
