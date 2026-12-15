package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.base.vo.DownListTypeVo;
import com.huake.erp.wms.entity.WmsOutboundDeliveryProduct;
import com.huake.erp.wms.vo.resp.WmsOutboundDeliverySkuSendNumRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * 出库单产品信息 Mapper 接口
 *
 * @author heyangyang
 * @since 2025-04-07
 */
@Mapper
public interface WmsOutboundDeliveryProductMapper extends BaseMapper<WmsOutboundDeliveryProduct> {

    List<WmsOutboundDeliveryProduct> listByBillIds(@Param("billIds") List<Long> billIds);

    WmsOutboundDeliveryProduct selectByProductId(@Param("productId") Long productId);

    List<DownListTypeVo> getSaleOrderIdsByOutboundDate(@Param("startTime") Date startTime,
                                                       @Param("endTime") Date endTime,
                                                       @Param("orgId") Long orgId);

    List<WmsOutboundDeliverySkuSendNumRespVo> getOutBoundSkuProductSendNum(@Param("outBoundSheetIds") List<Long> outBoundSheetIds,
                                                                           @Param("skuPdIds") List<Long> skuPdIds);
}
