package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.SysPostSeq;
import com.huake.erp.hr.vo.req.SysPostSeqReqVo;
import com.huake.erp.hr.vo.resp.SysPostSeqRespVo;
import com.huake.erp.model.base.vo.DownListVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 岗位序列 Mapper
 *
 * @author lwk
 * @since 2026-05-29
 */
@Mapper
public interface SysPostSeqMapper extends BaseMapper<SysPostSeq> {

    Page<SysPostSeqRespVo> getPage(Page<SysPostSeqRespVo> page, @Param("reqVo") SysPostSeqReqVo reqVo);

    Page<DownListVo> funnelCreateBy(Page<DownListVo> page, @Param("reqVo") SysPostSeqReqVo reqVo);

    List<SysPostSeqRespVo> getList(@Param("reqVo") SysPostSeqReqVo reqVo);

    SysPostSeqRespVo getDetail(@Param("id") Long id, @Param("orgId") Long orgId);

    Integer judgmentLevel(@Param("parentId") Long parentId);

    List<Long> selectSubset(@Param("id") Long id, @Param("orgId") Long orgId);

    @InterceptorIgnore(tenantLine = "true")
    void insertBatch(@Param("batch") List<SysPostSeq> batch);

    Long countEnabledDescendants(@Param("id") Long id, @Param("orgId") Long orgId);
}
