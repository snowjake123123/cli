package com.huake.erp.co.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.co.entity.CoTaskCommentUser;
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
public interface CoTaskCommentUserMapper extends BaseMapper<CoTaskCommentUser> {



    void saveAll(@Param("coTaskCommentUsers") List<CoTaskCommentUser> coTaskCommentUsers);
}
