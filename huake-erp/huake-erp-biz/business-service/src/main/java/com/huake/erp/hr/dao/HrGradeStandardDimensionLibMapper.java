package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.HrGradeStandardDimensionLib;
import com.huake.erp.hr.vo.req.HrGradeStandardDimensionLibReqVo;
import com.huake.erp.hr.vo.resp.HrGradeStandardDimensionLibRespVo;
import com.huake.erp.model.base.vo.DownListVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 关键维度库 Mapper
 *
 * @author lwk
 * @since 2026-06-15
 */
@Mapper
public interface HrGradeStandardDimensionLibMapper extends BaseMapper<HrGradeStandardDimensionLib> {

    Page<HrGradeStandardDimensionLibRespVo> getPage(Page<HrGradeStandardDimensionLibRespVo> page, @Param("reqVo") HrGradeStandardDimensionLibReqVo reqVo);

    Page<DownListVo> funnelCreateBy(Page<DownListVo> page, @Param("reqVo") HrGradeStandardDimensionLibReqVo reqVo);

    List<HrGradeStandardDimensionLibRespVo> getList(@Param("reqVo") HrGradeStandardDimensionLibReqVo reqVo);

    /**
     * 根据职级ID查询关联的关键维度库列表
     *
     * @param levelId 职级ID
     * @return 关键维度库列表
     */
    List<HrGradeStandardDimensionLib> selectByLevelId(@Param("levelId") Long levelId);

    void insertBatch(@Param("batch") List<HrGradeStandardDimensionLib> batch);
}
