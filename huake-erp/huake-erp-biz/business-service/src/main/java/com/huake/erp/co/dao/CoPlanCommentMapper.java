package com.huake.erp.co.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.co.entity.CoPlanComment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;


/**
 * 协同办公关联表 Mapper 接口
 *
 * @author zhangfan
 * @since 2024-03-27
 */
@Mapper
public interface CoPlanCommentMapper extends BaseMapper<CoPlanComment> {


    void saveAll(@Param("coPlanComments") List<CoPlanComment> coPlanComments);

    void deleteByPlanIds(@Param("planIds") List<Long> planIds);

    Long selectCommentCountByPlanId(@Param("planId") Long planId);
}
