package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.perf.PerfIndicatorInfoManagement;
import com.huake.erp.hr.vo.req.PerfIndicatorInfoReqVo;
import com.huake.erp.hr.vo.resp.PerfIndicatorInfoRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-07-22
 */
@Mapper
public interface PerfIndicatorInfoMgtMapper extends BaseMapper<PerfIndicatorInfoManagement> {

    /**
     * 分页查询权重信息
     *
     * @param reqVo 查询参数
     * @param orgId 组织id
     * @return 指标信息列表
     */
    Page<PerfIndicatorInfoRespVo> findAllByWeight(Page<PerfIndicatorInfoRespVo> page,
                                          @Param("reqVo") PerfIndicatorInfoReqVo reqVo,
                                          @Param("orgId") Long orgId);

    /**
     * 查询全部权重信息
     *
     * @param reqVo 查询参数
     * @param orgId 组织id
     * @return 指标信息列表
     */
    List<PerfIndicatorInfoRespVo> findAllByWeight(@Param("reqVo") PerfIndicatorInfoReqVo reqVo,
                                                  @Param("orgId") Long orgId);

    /**
     * 分页查询其他信息
     *
     * @param reqVo 查询参数
     * @param orgId 组织id
     * @return 指标信息列表
     */
    Page<PerfIndicatorInfoRespVo> findAllByOther(Page<PerfIndicatorInfoRespVo> page,
                                                  @Param("reqVo") PerfIndicatorInfoReqVo reqVo,
                                                  @Param("orgId") Long orgId);

    /**
     * 查询全部其他信息
     *
     * @param reqVo 查询参数
     * @param orgId 组织id
     * @return 指标信息列表
     */
    List<PerfIndicatorInfoRespVo> findAllByOther(@Param("reqVo") PerfIndicatorInfoReqVo reqVo,
                                                 @Param("orgId") Long orgId);
}
