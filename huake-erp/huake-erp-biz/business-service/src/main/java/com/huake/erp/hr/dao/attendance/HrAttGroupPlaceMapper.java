package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.attendance.HrAttGroupPlace;
import com.huake.erp.hr.vo.resp.attendance.HrAttGroupPlaceRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 行政考勤组地点引用 Mapper。
 *
 * @author lwk
 * @since 2026-09-04
 */
@Mapper
public interface HrAttGroupPlaceMapper extends BaseMapper<HrAttGroupPlace> {

    /**
     * 单条SQL查询地点引用列表（LEFT JOIN地点主表获取详情）。
     *
     * @param groupId 考勤组ID
     * @param orgId   组织ID
     * @return 地点引用响应列表
     */
    List<HrAttGroupPlaceRespVo> selectPlaceRespVo(@Param("groupId") Long groupId,
                                                  @Param("orgId") Long orgId);
}
