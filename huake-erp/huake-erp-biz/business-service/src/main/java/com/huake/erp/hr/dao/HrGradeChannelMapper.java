package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.HrGradeChannel;
import com.huake.erp.hr.vo.req.HrGradeChannelReqVo;
import com.huake.erp.hr.vo.resp.HrGradeChannelRespVo;
import com.huake.erp.model.base.vo.DownListVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 职级通道 Mapper
 *
 * @author lwk
 * @since 2026-05-29
 */
@Mapper
public interface HrGradeChannelMapper extends BaseMapper<HrGradeChannel> {

    Page<HrGradeChannelRespVo> getPage(Page<HrGradeChannelRespVo> page, @Param("reqVo") HrGradeChannelReqVo reqVo);

    Page<DownListVo> funnelCreateBy(Page<DownListVo> page, @Param("reqVo") HrGradeChannelReqVo reqVo);

    List<HrGradeChannelRespVo> getList(@Param("reqVo") HrGradeChannelReqVo reqVo);

    HrGradeChannelRespVo getDetail(@Param("id") Long id, @Param("orgId") Long orgId);

    Integer judgmentLevel(@Param("parentId") Long parentId);

    List<Long> selectSubset(@Param("id") Long id, @Param("orgId") Long orgId);

    @InterceptorIgnore(tenantLine = "true")
    void insertBatch(@Param("batch") List<HrGradeChannel> batch);

    Long countEnabledDescendants(@Param("id") Long id, @Param("orgId") Long orgId);
}