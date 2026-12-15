package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.HrGradeApplicationStandardSnapshot;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 职级申请标准快照 Mapper
 *
 * @author lwk
 * @since 2026-07-02
 */
@Mapper
public interface HrGradeApplicationStandardSnapshotMapper extends BaseMapper<HrGradeApplicationStandardSnapshot> {

    void insertBatch(@Param("batch") List<HrGradeApplicationStandardSnapshot> batch);
}
