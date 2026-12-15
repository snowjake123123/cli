package com.huake.erp.product.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.product.entity.PdImgAlbumRelation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 产品和图集关联表(PdImgAlbumRelation)表数据库访问层
 *
 * @author sunxk
 * @since 2023-11-02
 */
@Mapper
public interface PdImgAlbumRelationMapper extends BaseMapper<PdImgAlbumRelation> {


    /**
     * 批量获取产品主图
     *
     * @param pdIds 产品id
     * @return #{@link SysFile}
     */
    List<PdImgAlbumRelation> selectPdMainImgPathByPdIds(@Param("pdIds") List<Long> pdIds);


    /**
     * 删除产品关联图集信息
     *
     * @param pdId 产品id
     * @return int
     */
    int deletePdImgRelation(@Param("pdId") Long pdId);

    /**
     * 根据图集id获取产品id
     *
     * @param albumId 图集id
     * @return #{@link SysFile}
     */
    List<Long> getPdIdsByAlbumId(@Param("albumId") Long albumId);


    /**
     * 根据图集id获取产品id
     *
     * @param albumIds 图集id
     * @return 图集关联的档案信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<PdImgAlbumRelation> getPdIdsByAlbumIds(@Param("albumIds") List<Long> albumIds);

    /**
     * 根据产品id集合获取关联对应的图集登信息
     *
     * @param pdIdList 产品id
     * @return 图集关联的档案信息
     */

    List<PdImgAlbumRelation> getByPdIds(@Param("pdIdList") List<Long> pdIdList);

    /**
     * 通过产品ID查询产品和图集关联
     *
     * @param pdIds 产品ID
     * @return #{@link PdImgAlbumRelation}
     */
    List<PdImgAlbumRelation> getPdImgAlbumRelationByPdId(@Param("pdIds") List<Long> pdIds);

    @InterceptorIgnore(tenantLine = "true")
    long countByPdId(@Param("pdId") Long pdId);

    List<PdImgAlbumRelation> getPdSkuImgAlbumRelationByPdId(@Param("pdId") Long pdId);

    int deletePdSkuImgRelations(@Param("skePdIds") List<Long> skePdIds);
}
