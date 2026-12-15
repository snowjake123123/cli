package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.attendance.HrAttLeaveHandover;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 请假交接人 Mapper。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Mapper
public interface HrAttLeaveHandoverMapper extends BaseMapper<HrAttLeaveHandover> {

    /**
     * 批量写入请假工作交接人。
     */
    int insertBatch(@Param("items") List<HrAttLeaveHandover> items);
}
