package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.wms.entity.WmsReturnOutboundDeliveryProduct;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 退货出库单产品信息表(WmsReturnOutboundDeliveryProduct)表数据库访问层
 *
 * @author lwk
 * @date 2025/10/14
 */
@Mapper
public interface WmsReturnOutboundDeliveryProductMapper extends BaseMapper<WmsReturnOutboundDeliveryProduct> {

    List<WmsReturnOutboundDeliveryProduct> listByBillIds(@Param("billIds") List<Long> billIds);

    void updateProductsRemark(@Param("products") List<WmsReturnOutboundDeliveryProduct> products);

    /**
     * 批量回写供应退货出库产品的双方法成本结果。
     *
     * @param products 成本结果
     * @return 更新行数
     */
    int updateCost(@Param("products") List<WmsReturnOutboundDeliveryProduct> products);

    WmsReturnOutboundDeliveryProduct selectPdInfoById(@Param("id") Long id);
}
