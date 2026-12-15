package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.HrGradePostStandard;
import com.huake.erp.hr.vo.req.HrGradePostStandardReqVo;
import com.huake.erp.hr.vo.resp.HrGradeLevelRespVo;
import com.huake.erp.hr.vo.resp.HrGradePostStandardRespVo;
import com.huake.erp.model.base.vo.DownListVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 岗位职级标准 Mapper
 *
 * @author lwk
 * @since 2026-06-15
 */
@Mapper
public interface HrGradePostStandardMapper extends BaseMapper<HrGradePostStandard> {

    Page<HrGradePostStandardRespVo> getPage(Page<HrGradePostStandardRespVo> page, @Param("reqVo") HrGradePostStandardReqVo reqVo);

    Page<DownListVo> funnelCreateBy(Page<DownListVo> page, @Param("reqVo") HrGradePostStandardReqVo reqVo);

    Page<DownListVo> funnelUpdateBy(Page<DownListVo> page, @Param("reqVo") HrGradePostStandardReqVo reqVo);

    Page<DownListVo> funnelLevelCode(Page<DownListVo> page, @Param("reqVo") HrGradePostStandardReqVo reqVo);

    Page<DownListVo> funnelVersionCode(Page<DownListVo> page, @Param("reqVo") HrGradePostStandardReqVo reqVo);

    HrGradePostStandardRespVo getDetail(@Param("id") Long id, @Param("orgId") Long orgId);

    HrGradePostStandardRespVo getDetailByPostAndLevel(@Param("postId") Long postId, @Param("levelId") Long levelId, @Param("orgId") Long orgId);

    List<HrGradeLevelRespVo> getLevelsByPostId(@Param("postId") Long postId, @Param("visiblePostIds") List<Long> visiblePostIds);

    boolean isPanoramaPermission(@Param("reqVo") HrGradePostStandardReqVo reqVo);
}
