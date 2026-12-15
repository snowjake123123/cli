package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.HrGradeLevel;
import com.huake.erp.hr.entity.HrGradeLibLevel;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 标准库与职级关联表 Mapper
 *
 * @author lwk
 * @since 2026-06-15
 */
@Mapper
public interface HrGradeLibLevelMapper extends BaseMapper<HrGradeLibLevel> {

    /**
     * 根据标准库ID和类型查询关联的职级ID列表
     *
     * @param libId 标准库ID
     * @param type  类型：1-入围标准，2-关键维度
     * @return 职级ID列表
     */
    List<Long> selectLevelIdsByLibId(@Param("libId") Long libId, @Param("type") Integer type);

    /**
     * 批量插入关联记录
     *
     * @param list 关联记录列表
     */
    void insertBatch(@Param("list") List<HrGradeLibLevel> list);

    /**
     * 根据标准库ID列表和类型查询关联的职级信息
     *
     * @param libIds 标准库ID列表
     * @param type   类型：1-入围标准，2-关键维度
     * @return 职级实体列表
     */
    List<HrGradeLevel> selectLevelListByLibIds(@Param("libIds") List<Long> libIds, @Param("type") Integer type);
}
