package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.HrGradeLevelMapping;
import com.huake.erp.hr.vo.resp.HrGradeLevelMappingRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 职级等级映射 Mapper
 *
 * @author lwk
 * @since 2026-07-03
 */
@Mapper
public interface HrGradeLevelMappingMapper extends BaseMapper<HrGradeLevelMapping> {

    /**
     * 查询全部等级映射（关联查询通道名称）
     *
     * @param orgId 组织ID
     * @return 等级映射列表（含通道名称）
     */
    List<HrGradeLevelMappingRespVo> listAllWithChannelName(@Param("orgId") Long orgId);

    /**
     * 根据多个职级ID查询等级映射
     *
     * @param orgId    组织ID
     * @param levelIds 职级ID列表
     * @return 等级映射列表
     */
    List<HrGradeLevelMappingRespVo> listByLevelIds(@Param("orgId") Long orgId, @Param("levelIds") List<Long> levelIds);

    /**
     * 批量插入等级映射（忽略租户拦截）
     *
     * @param batch 待插入列表
     */
    @InterceptorIgnore(tenantLine = "true")
    void insertBatch(@Param("batch") List<HrGradeLevelMapping> batch);
}
