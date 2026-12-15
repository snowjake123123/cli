package com.huake.erp.pm.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.pm.entity.PmOutsourcingPackingMaterial;
import com.huake.erp.pm.vo.resp.PmOutsourcingPackingMaterialDetailRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

/**
 * @author jiangzc
 * @since 2025-08-21
 */
@Mapper
public interface PmOutsourcingPackingMaterialMapper extends BaseMapper<PmOutsourcingPackingMaterial> {

    List<PmOutsourcingPackingMaterialDetailRespVo> getPackingMaterialsDetailList(@Param("orderIds") List<Long> orderIds);

    /**
     * 统计委外发料单下游已完成拣配单指定 SKU 的确认拣配数量合计。
     *
     * @param issueId 委外发料单id
     * @param skuPdId SKU 产品id
     * @return 已完成拣配单物料行 send_num 合计（无完成拣配时为 0）
     */
    BigDecimal sumCompletedSendNum(@Param("issueId") Long issueId, @Param("skuPdId") Long skuPdId);

    /**
     * 统计委外订单物料行下游已完成拣配单指定 SKU 的确认拣配数量合计。
     *
     * @param orderMaterialId 委外订单物料行id
     * @param skuPdId SKU 产品id
     * @return 已完成拣配单物料行 send_num 合计（无完成拣配时为 0）
     */
    BigDecimal sumCompletedSendNumByOrderMaterial(@Param("orderMaterialId") Long orderMaterialId,
                                                  @Param("skuPdId") Long skuPdId);
}
