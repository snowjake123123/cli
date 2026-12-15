package com.huake.erp.product.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.product.entity.PdImgAlbum;
import com.huake.erp.product.vo.req.PdImgAlbumRelationPdSearchVo;
import com.huake.erp.product.vo.req.PdImgAlbumSearchVo;
import com.huake.erp.product.vo.resp.PdImgAlbumRelationPdRespVo;
import com.huake.erp.product.vo.resp.PdImgAlbumVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 产品图集表(PdImgAlbum)表数据库访问层
 *
 * @author sunxk
 * @since 2023-10-31
 */
@Mapper
public interface PdImgAlbumMapper extends BaseMapper<PdImgAlbum> {

    /**
     * 通过ID查询单条数据
     *
     * @param albumId 主键
     * @return 实例对象
     */
    PdImgAlbumVo queryById(Long albumId);

    /**
     * 查询分页数据
     *
     * @param searchVo 查询条件
     * @param page     分页对象
     * @return 对象列表
     */
    Page<PdImgAlbumVo> getList(Page<PdImgAlbum> page, @Param("condition") PdImgAlbumSearchVo searchVo);

    /**
     * 查询分页数据
     *
     * @param pdImgAlbum 查询条件
     * @return 对象列表
     */
    List<PdImgAlbumVo> getList(PdImgAlbum pdImgAlbum);

    /**
     * 获取关联档案的图集信息
     *
     * @return 图集信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<PdImgAlbum> listArchives();

    @InterceptorIgnore(tenantLine = "true")
    Page<PdImgAlbumRelationPdRespVo> relationPdsByAlbumId(@Param("condition") PdImgAlbumRelationPdSearchVo searchVo,
                                                          Page<PdImgAlbumRelationPdRespVo> page);
}

