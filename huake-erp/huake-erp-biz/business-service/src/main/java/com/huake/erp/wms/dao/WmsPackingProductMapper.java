package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.wms.entity.WmsPackingProduct;
import com.huake.erp.wms.vo.resp.WmsPackingOrderAndProductVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 拣配包装单和产品的关联表(WmsPackingProduct)表数据库访问层
 *
 * @author jiangzc
 * @since 2023-04-26
 */
@Mapper
public interface WmsPackingProductMapper extends BaseMapper<WmsPackingProduct> {

    @InterceptorIgnore(tenantLine = "true")
    List<WmsPackingOrderAndProductVo> getAllProducts();

    @InterceptorIgnore(tenantLine = "true")
    int updateProductSnapshot(@Param("products") List<WmsPackingProduct> updatePdList);

    List<WmsPackingProduct> selectPackingProductsByPackingId(@Param("packingId") Long packingId);

    List<WmsPackingProduct> selectPackingProductsByPackingIds(@Param("packingIds") List<Long> packingIds);

    WmsPackingProduct selectPackingProductsByProductId(@Param("productId") Long productId);

    List<WmsPackingProduct> getPackingProductWithSaleOrderId(@Param("saleId") Long saleId,
                                                             @Param("saleType") Integer saleType);
}
