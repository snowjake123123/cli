package com.huake.erp.risk.dao;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.risk.model.entity.RiskUnlockLog;
import com.huake.erp.risk.model.vo.resp.RiskUnlockLogRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * 风控-解锁记录表(RiskUnlockLog)数据库访问层
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Mapper
public interface RiskUnlockLogMapper extends JhBaseMapper<RiskUnlockLog> {

    /**
     * 按事件ID批量查询解锁记录
     *
     * @param eventIds 事件ID集合
     * @return 解锁记录
     */
    List<RiskUnlockLogRespVo> selectByEventIds(@Param("eventIds") List<Long> eventIds);

    /**
     * 统计时间段内的解锁次数
     *
     * @param startTime 开始时间
     * @param endTime   结束时间
     * @return 解锁次数
     */
    int countByTime(@Param("startTime") Date startTime, @Param("endTime") Date endTime,
                    @Param("orgId") Long orgId);

}
