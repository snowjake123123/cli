package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.attendance.HrAttGroupWifi;
import com.huake.erp.hr.vo.resp.attendance.HrAttGroupWifiRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 行政考勤组Wi-Fi引用 Mapper。
 *
 * @author lwk
 * @since 2026-09-04
 */
@Mapper
public interface HrAttGroupWifiMapper extends BaseMapper<HrAttGroupWifi> {

    /**
     * 单条SQL查询Wi-Fi引用列表（LEFT JOIN Wi-Fi主表获取详情）。
     *
     * @param groupId 考勤组ID
     * @param orgId   组织ID
     * @return Wi-Fi引用响应列表
     */
    List<HrAttGroupWifiRespVo> selectWifiRespVo(@Param("groupId") Long groupId,
                                                 @Param("orgId") Long orgId);
}
