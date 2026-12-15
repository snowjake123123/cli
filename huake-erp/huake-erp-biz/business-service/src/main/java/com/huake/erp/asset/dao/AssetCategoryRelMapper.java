package com.huake.erp.asset.dao;

import com.huake.erp.asset.entity.AssetCategoryRel;
import com.huake.erp.base.mapper.JhBaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 资产档案-分类关联 Mapper 接口
 *
 * @author heyangyang
 * @since 2026-10-12
 */
@Mapper
public interface AssetCategoryRelMapper extends JhBaseMapper<AssetCategoryRel> {

    /**
     * 按分类统计引用条数（group by 取数走手写 XML，列名固定不拼接）
     *
     * @param categoryIds 分类id集合，调用方保证非空
     * @param hostType    宿主类型，为空表示不限（见 AssetCategoryHostTypeEnum）
     * @param orgId       组织id，显式传入登录人组织
     * @return 每行两列：category_id、ref_count
     */
    List<Map<String, Object>> countGroupByCategory(@Param("categoryIds") Collection<Long> categoryIds,
                                                   @Param("hostType") Integer hostType,
                                                   @Param("orgId") Long orgId);

}
