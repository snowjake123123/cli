package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.attendance.HrAttPlace;
import com.huake.erp.hr.vo.resp.attendance.HrAttPlaceNearbyRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 行政考勤地点（组织级）Mapper。
 *
 * @author lwk
 * @since 2026-09-15
 */
@Mapper
public interface HrAttPlaceMapper extends BaseMapper<HrAttPlace> {

    /**
     * 查询本组已引用的地点ID（用于 nearby 排除）。
     *
     * @param groupId 考勤组ID
     * @param orgId   组织ID
     * @return 地点ID列表
     */
    List<HrAttPlaceNearbyRespVo> selectPlaceIdsByExcludeGroupId(@Param("groupId") Long groupId, @Param("orgId") Long orgId);
}