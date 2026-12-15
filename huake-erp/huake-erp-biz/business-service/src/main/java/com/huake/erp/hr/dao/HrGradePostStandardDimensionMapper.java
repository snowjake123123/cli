package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.HrGradePostStandardDimension;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 岗位标准关键维度 Mapper
 *
 * @author lwk
 * @since 2026-06-15
 */
@Mapper
public interface HrGradePostStandardDimensionMapper extends BaseMapper<HrGradePostStandardDimension> {

    /**
     * 根据岗位标准ID查询关键维度列表
     *
     * @param standardId 岗位标准ID
     * @return 关键维度列表
     */
    List<HrGradePostStandardDimension> selectByStandardId(@Param("standardId") Long standardId);
}
