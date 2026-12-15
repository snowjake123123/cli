package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.wms.entity.WmsOutboundDeliveryParcelGroupRelation;
import com.huake.erp.wms.vo.req.WmsPackingUpdateParcelGroup;
import com.huake.erp.wms.vo.resp.WmsOutboundDeliveryParcelGroupRelationParcelRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 出库单产品与包裹组关联表 Mapper 接口
 *
 * @author heyangyang
 * @since 2025-04-07
 */
@Mapper
public interface WmsOutboundDeliveryParcelGroupRelationMapper extends BaseMapper<WmsOutboundDeliveryParcelGroupRelation> {

    /**
     * 根据出库单id查询出库单产品与包裹组关联表
     *
     * @param billId 出库单id
     * @return 出运计划单包装信息
     */
    List<WmsPackingUpdateParcelGroup> findParcelGroupsByInvoiceId(@Param("billId") Long billId);

    /**
     * 根据产品id集合查询出库单产品与包裹组关联表
     *
     * @param productIdList 产品id集合
     * @return 产品对应的包裹信息
     */
    List<WmsOutboundDeliveryParcelGroupRelationParcelRespVo> getRelationByProductIds(@Param("productIdList") List<Long> productIdList);
}
