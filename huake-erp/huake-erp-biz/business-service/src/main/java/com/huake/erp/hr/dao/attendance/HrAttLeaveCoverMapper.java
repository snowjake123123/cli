package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.attendance.HrAttLeaveCover;
import com.huake.erp.hr.vo.dto.attendance.HrAttLeaveCumulativePeriodVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Date;

/**
 * 请假覆盖时段 Mapper。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Mapper
public interface HrAttLeaveCoverMapper extends BaseMapper<HrAttLeaveCover> {

    /**
     * 批量写入请假工作时段覆盖快照。
     */
    int insertBatch(@Param("items") List<HrAttLeaveCover> items);

    /**
     * 按自然年或自然月聚合审批中、已通过且未取消的历史请假分钟数。
     */
    List<HrAttLeaveCumulativePeriodVo> selectCumulativeMinutes(@Param("orgId") Long orgId,
                                                                @Param("userId") Long userId,
                                                                @Param("leaveTypeId") Long leaveTypeId,
                                                                @Param("periodType") Integer periodType,
                                                                @Param("startDate") Date startDate,
                                                                @Param("endDate") Date endDate,
                                                                @Param("excludeApplyId") Long excludeApplyId);
}
