package com.huake.erp.asset.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.asset.entity.AssetStandardItem;
import com.huake.erp.asset.vo.req.AssetStandardItemPageVo;
import com.huake.erp.asset.vo.resp.AssetStandardItemResp;
import com.huake.erp.base.mapper.JhBaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 资产标准规格物品 Mapper 接口
 *
 * @author heyangyang
 * @since 2026-10-12
 */
@Mapper
public interface AssetStandardItemMapper extends JhBaseMapper<AssetStandardItem> {

    /**
     * 标准规格物品分页（分类过滤走 asset_category_rel 的 exists，名称由 Service 批量装配）
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 分页数据
     */
    Page<AssetStandardItemResp> findStandardItemPage(@Param("page") Page<AssetStandardItemResp> page,
                                                     @Param("reqVo") AssetStandardItemPageVo reqVo);
}
