package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.HrGradeStandardItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 通用标准入围标准项 Mapper
 *
 * @author lwk
 * @since 2026-06-15
 */
@Mapper
public interface HrGradeStandardItemMapper extends BaseMapper<HrGradeStandardItem> {

    /**
     * 根据标准ID查询入围标准项列表
     *
     * @param standardId 标准ID
     * @return 入围标准项列表
     */
    List<HrGradeStandardItem> selectByStandardId(@Param("standardId") Long standardId);
}
