package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.review.PerfReviewBase;
import com.huake.erp.hr.vo.req.review.PerfReviewBaseReqVo;
import com.huake.erp.hr.vo.resp.review.PerfReviewPageVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.user.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-08-21
 */
@Mapper
public interface PerfReviewMapper extends BaseMapper<PerfReviewBase> {

    Page<PerfReviewPageVo> findList(Page<PerfReviewPageVo> page, @Param("reqVo") PerfReviewBaseReqVo reqVo);

    List<DownListVo> petitionerFunnel(@Param("reqVo") PerfReviewBaseReqVo reqVo);

    List<DownListVo> deptFunnel(@Param("reqVo") PerfReviewBaseReqVo reqVo);

    List<SysUser> reexamineFunnel(@Param("reqVo") PerfReviewBaseReqVo reqVo);

    List<String> postFunnel(@Param("reqVo") PerfReviewBaseReqVo reqVo);

    boolean isPanoramaPermission(@Param("reqVo") PerfReviewBaseReqVo reqVo);
}
