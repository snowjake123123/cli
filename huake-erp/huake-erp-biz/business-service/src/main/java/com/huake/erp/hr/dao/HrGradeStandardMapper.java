package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.HrGradeStandard;
import com.huake.erp.hr.vo.req.HrGradeStandardReqVo;
import com.huake.erp.hr.vo.resp.HrGradeLevelRespVo;
import com.huake.erp.hr.vo.resp.HrGradeStandardRespVo;
import com.huake.erp.model.base.vo.DownListVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 通用职级标准 Mapper
 *
 * @author lwk
 * @since 2026-06-15
 */
@Mapper
public interface HrGradeStandardMapper extends BaseMapper<HrGradeStandard> {

    Page<HrGradeStandardRespVo> getPage(Page<HrGradeStandardRespVo> page, @Param("reqVo") HrGradeStandardReqVo reqVo);

    Page<DownListVo> funnelCreateBy(Page<DownListVo> page, @Param("reqVo") HrGradeStandardReqVo reqVo);

    Page<DownListVo> funnelUpdateBy(Page<DownListVo> page, @Param("reqVo") HrGradeStandardReqVo reqVo);

    Page<DownListVo> funnelVersionCode(Page<DownListVo> page, @Param("reqVo") HrGradeStandardReqVo reqVo);

    HrGradeStandardRespVo getDetail(@Param("id") Long id, @Param("orgId") Long orgId);

    HrGradeStandard selectEnableByLevelId(@Param("levelId") Long levelId);

    List<HrGradeLevelRespVo> getLevelsByPostId(@Param("postId") Long postId, @Param("visiblePostIds") List<Long> visiblePostIds);

    boolean isPanoramaPermission(@Param("reqVo") HrGradeStandardReqVo reqVo);
}
