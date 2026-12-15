package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.HrGradeStandardDimension;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 通用标准关键维度 Mapper
 *
 * @author lwk
 * @since 2026-06-15
 */
@Mapper
public interface HrGradeStandardDimensionMapper extends BaseMapper<HrGradeStandardDimension> {

    /**
     * 根据标准ID查询关键维度列表
     *
     * @param standardId 标准ID
     * @return 关键维度列表
     */
    List<HrGradeStandardDimension> selectByStandardId(@Param("standardId") Long standardId);
}
