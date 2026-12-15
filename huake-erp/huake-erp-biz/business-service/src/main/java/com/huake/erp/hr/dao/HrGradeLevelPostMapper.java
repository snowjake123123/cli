package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.HrGradeLevelPost;
import com.huake.erp.hr.vo.resp.HrGradeLevelDetailRespVo;
import com.huake.erp.hr.vo.resp.HrGradeLevelPostRespVo;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 职级-岗位关联 Mapper
 *
 * @author lwk
 * @since 2026-05-29
 */
@Mapper
public interface HrGradeLevelPostMapper extends BaseMapper<HrGradeLevelPost> {

    List<HrGradeLevelPostRespVo> selectPostsByLevelId(@Param("ids") List<Long> ids);

    List<HrGradeLevelPostRespVo> selectPostsAndStandardByLevelId(@Param("ids") List<Long> ids);

    /**
     * 根据岗位ID查询关联的职级信息列表
     *
     * @param postId 岗位ID
     * @return 职级信息列表
     */
    List<HrGradeLevelDetailRespVo> selectLevelsByPostId(@Param("postId") Long postId);

    /**
     * 查询标准库关联的职级列表
     *
     * @return 职级信息列表
     */
    List<HrGradeLevelDetailRespVo> getLibRelationLevels();
}
