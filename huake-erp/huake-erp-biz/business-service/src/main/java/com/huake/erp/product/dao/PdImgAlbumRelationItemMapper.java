package com.huake.erp.product.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.product.entity.PdImgAlbumRelationItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 产品图片信息表 Mapper 接口
 *
 * @author heyangyang
 * @since 2024-03-29
 */
@Mapper
public interface PdImgAlbumRelationItemMapper extends JhBaseMapper<PdImgAlbumRelationItem> {

    /**
     * 查询档案图片是否有数据
     *
     * @return 数量
     */
    @InterceptorIgnore(tenantLine = "true")
    Integer countData();

    /**
     * 根据关联ID查询图片信息
     *
     * @param relationIds 档案对应的图片信息
     * @return 图片信息
     */
    List<PdImgAlbumRelationItem> getImgItemsByRelationIds(@Param("relationIds") List<Long> relationIds);
}
