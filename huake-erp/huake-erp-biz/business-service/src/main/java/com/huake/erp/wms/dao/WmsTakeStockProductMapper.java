package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.wms.entity.WmsInventoryCheckProduct;
import com.huake.erp.wms.vo.resp.WmsCheckProductPageRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-04
 */
@Mapper
public interface WmsTakeStockProductMapper extends BaseMapper<WmsInventoryCheckProduct> {

    /**
     * 根据计划单id查询计划盘点产品列表
     *
     * @param id   计划单id
     * @param page 分页模型
     * @return 产品列表
     */
    Page<WmsCheckProductPageRespVo> findPdsByPlanId(Page<WmsCheckProductPageRespVo> page, @Param("id") Long id);

    @InterceptorIgnore(tenantLine = "true")
    List<WmsInventoryCheckProduct> selectListByIds(@Param("ids") Set<Long> ids);

    @InterceptorIgnore(tenantLine = "true")
    int updateProduct(WmsInventoryCheckProduct productInfo);
}
