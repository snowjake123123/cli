package com.huake.erp.co.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.co.entity.CoHoliday;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * 节日日期
 *
 * @author xiaokang
 * @since 2024-07-04
 */
@Mapper
public interface CoHolidayMapper extends JhBaseMapper<CoHoliday> {

    @InterceptorIgnore(tenantLine = "true")
    int saveAll(@Param("coHolidays") List<CoHoliday> coHolidays);

    /**
     * 批量更新标准日期的名称、类型和放假日期性质，允许补班性质清空。
     *
     * @param coHolidays 已存在且确有变化的标准日期
     * @return 更新行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int updateAll(@Param("coHolidays") List<CoHoliday> coHolidays);

    @InterceptorIgnore(tenantLine = "true")
    List<CoHoliday> getHolidaysByYear(@Param("year") String yearDate);

    /**
     * 一次读取多个年份的公共节假日标准行。
     *
     * @param years 非空且已去重的年份文本
     * @return 标准日期行
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CoHoliday> getHolidaysByYears(@Param("years") List<String> years);

    @InterceptorIgnore(tenantLine = "true")
    Long getHolidayCount(@Param("startDate") Date startDate, @Param("endDate") Date endDate,
                         @Param("type") Integer type,
                         @Param("week") Boolean week);

    @InterceptorIgnore(tenantLine = "true")
    List<CoHoliday> getHolidaysByDate(@Param("startDate") Date startDate, @Param("endDate") Date endDate,
                                      @Param("type") Integer type,
                                      @Param("week") Boolean week);
}

