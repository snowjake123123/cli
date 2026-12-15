package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.system.entity.SysCalendarHoliday;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;
import java.util.Set;

/**
 * 日历节日表数据库访问层
 *
 * @author 杨海生
 * @since 2026-05-06
 */
@Mapper
public interface SysCalendarHolidayMapper extends BaseMapper<SysCalendarHoliday> {

    /**
     * 查询日历区间节日
     *
     * @param startDate 开始日期
     * @param endDate   结束日期
     * @return 节日列表
     */
    List<SysCalendarHoliday> queryCalendarHolidays(@Param("startDate") Date startDate,
                                                   @Param("endDate") Date endDate);

    /**
     * 批量新增或更新节日
     *
     * @param holidays 节日列表
     * @return 影响行数
     */
    int batchUpsert(@Param("holidays") List<SysCalendarHoliday> holidays);

    /**
     * 禁用同步范围内已经失效的节日
     *
     * @param sourceType   来源类型
     * @param holidayYears 年份集合
     * @param sourceKeys   本次同步来源key集合
     * @param updateTime   更新时间
     * @return 影响行数
     */
    int disableMissingSourceKeys(@Param("sourceType") Integer sourceType,
                                 @Param("holidayYears") Set<Integer> holidayYears,
                                 @Param("sourceKeys") Set<String> sourceKeys,
                                 @Param("updateTime") Date updateTime);
}
