package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.HrGradeStandardItemLib;
import com.huake.erp.hr.vo.req.HrGradeStandardItemLibReqVo;
import com.huake.erp.hr.vo.resp.HrGradeStandardItemLibRespVo;
import com.huake.erp.model.base.vo.DownListVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 入围标准库 Mapper
 *
 * @author lwk
 * @since 2026-06-15
 */
@Mapper
public interface HrGradeStandardItemLibMapper extends BaseMapper<HrGradeStandardItemLib> {

    Page<HrGradeStandardItemLibRespVo> getPage(Page<HrGradeStandardItemLibRespVo> page, @Param("reqVo") HrGradeStandardItemLibReqVo reqVo);

    Page<DownListVo> funnelCreateBy(Page<DownListVo> page, @Param("reqVo") HrGradeStandardItemLibReqVo reqVo);

    List<HrGradeStandardItemLibRespVo> getList(@Param("reqVo") HrGradeStandardItemLibReqVo reqVo);

    /**
     * 根据职级ID查询关联的入围标准库列表
     *
     * @param levelId 职级ID
     * @return 入围标准库列表
     */
    List<HrGradeStandardItemLib> selectByLevelId(@Param("levelId") Long levelId);

    void insertBatch(@Param("batch") List<HrGradeStandardItemLib> batch);
}
