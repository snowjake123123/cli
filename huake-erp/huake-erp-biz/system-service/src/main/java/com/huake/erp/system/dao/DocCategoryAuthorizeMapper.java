package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.system.entity.DocCategoryAuthorize;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 文档分类授权关联表----部门用户一体(DocCategoryAuthorize)表数据库访问层
 *
 * @author kimi
 * @since 2023-11-20
 */
@Mapper
public interface DocCategoryAuthorizeMapper extends BaseMapper<DocCategoryAuthorize> {

    /**
     * 通过ID查询单条数据
     *
     * @return 实例对象
     */
    List<Long> selectUserAuthObjIds(@Param("userId") Long userId,
                                    @Param("orgId") Long orgId,
                                    @Param("objType") Integer objType);

    List<DocCategoryAuthorize> selectAuth(@Param("objIds") List<Long> objIds,
                                          @Param("orgId") Long orgId,
                                          @Param("objType") Integer objType);

    List<Long> selectCategoryObjIds(@Param("objIds") List<Long> objIds,
                                    @Param("userId") Long userId,
                                    @Param("orgId") Long orgId,
                                    @Param("objType") Integer objType);

    /**
     * @author yuan.y
     * @description 用户拥有的分类id
     */
    List<Long> selectCategoryIds(@Param("userId") Long userId,
                                 @Param("orgId") Long orgId,
                                 @Param("objType") Integer objType,
                                 @Param("isOrgGeneralManager") boolean isOrgGeneralManager);

}

