package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.wms.entity.WmsPackingProductSkuInfo;
import com.huake.erp.wms.vo.resp.WmsPackingOrderAndProductSkuVo;
import org.apache.ibatis.annotations.MapKey;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * @author jiangzc
 * @since 2024-09-10
 */

@Mapper
public interface WmsPackingProductSkuMapper extends BaseMapper<WmsPackingProductSkuInfo> {

    /**
     * 通过【拣配包装订单ID集】查询产品的出库总成本
     *
     * @param saleOrderIds
     * @return
     */
    @MapKey("pd_id")
    List<Map<String, Object>> sumPdTotalCostByPackingIdList(@Param("saleOrderIds") List<Long> saleOrderIds);


    @InterceptorIgnore(tenantLine = "true")
    List<WmsPackingOrderAndProductSkuVo> getAllProductSkus();

    @InterceptorIgnore(tenantLine = "true")
    int updateProductSkuSnapshot(@Param("products") List<WmsPackingProductSkuInfo> skuPdList);

    List<WmsPackingProductSkuInfo> getSukInfosByPackingProductIds(@Param("packingProductIds") List<Long> packingProductIds);

}
