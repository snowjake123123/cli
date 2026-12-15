package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.attendance.HrAttAdjustRecord;
import com.huake.erp.hr.vo.resp.attendance.HrAttAdjustRecordRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 考勤调整审计 Mapper。
 *
 * @author lwk
 * @since 2026-08-11
 */
@Mapper
public interface HrAttAdjustRecordMapper extends BaseMapper<HrAttAdjustRecord> {
    List<HrAttAdjustRecordRespVo> selectByTargetId(@Param("targetId") Long targetId,
                                                    @Param("orgId") Long orgId);
}
