package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.wms.entity.WmsOutboundDeliveryProductSku;
import com.huake.erp.wms.vo.resp.WmsOutboundProductMoveVo;
import org.apache.ibatis.annotations.MapKey;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 出库单产品sku信息 Mapper 接口
 *
 * @author heyangyang
 * @since 2025-04-10
 */
@Mapper
public interface WmsOutboundDeliveryProductSkuMapper extends BaseMapper<WmsOutboundDeliveryProductSku> {
    List<WmsOutboundProductMoveVo> getProductSkusByOrderId(@Param("orderIds") List<Long> orderIds,
                                                           @Param("orderTypes") List<Integer> orderTypes,
                                                           @Param("pdIds") List<Long> pdIds,
                                                           @Param("skuPdIds") List<Long> skuPdIds,
                                                           @Param("excludeProductSkuIds") List<Long> excludeProductSkuIds);

    List<WmsOutboundDeliveryProductSku> getHistorySkuByPdSkuId(@Param("skuPdCodes") List<String> skuPdCodes,
                                                               @Param("excludeIds") List<Long> excludeIds);

    /**
     * 通过【拣配包装订单ID集】查询产品的出库总成本
     *
     * @param saleOrderIds
     * @return
     */
    @MapKey("pd_id")
    List<Map<String, Object>> sumPdTotalCostByPackingIdList(@Param("saleOrderIds") List<Long> saleOrderIds);

    List<WmsOutboundDeliveryProductSku> selectSkuByProductIds(@Param("productIdList") List<Long> productIdList);

    WmsOutboundDeliveryProductSku selectByProductSkuId(Long id);
}
