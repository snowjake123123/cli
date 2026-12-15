package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.wms.entity.WmsOutboundDeliveryParcel;
import com.huake.erp.wms.vo.resp.WmsMobilePackingPdParcelsResp;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.lang.constant.ConstantDesc;
import java.util.List;

/**
 * 包裹组与包裹关联表 Mapper 接口
 *
 * @author heyangyang
 * @since 2025-04-07
 */
@Mapper
public interface WmsOutboundDeliveryParcelMapper extends BaseMapper<WmsOutboundDeliveryParcel> {

    /**
     * 根据出库单id和出库单产品id查询出库单包裹组下的包裹信息
     *
     * @param billId           单据id
     * @param packingProductId 出库单产品id
     * @return 包裹组信息
     */
    List<WmsMobilePackingPdParcelsResp> getParcelsByBillProduct(@Param("billId") Long billId, @Param("packingProductId") ConstantDesc packingProductId);
}
