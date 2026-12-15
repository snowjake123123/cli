package com.huake.erp.pm.dao;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.pm.entity.PmOutsourcingOutboundMaterial;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

/**
 * 委外拣配单-产品信息 Mapper 接口
 *
 * @author heyangyang
 * @since 2025-08-26
 */
@Mapper
public interface PmOutsourcingOutboundMaterialMapper extends JhBaseMapper<PmOutsourcingOutboundMaterial> {

    /**
     * 根据委外拣配单ID查询委外拣配单-产品信息
     *
     * @param outboundId 委外拣配单ID
     * @return 委外拣配单-产品信息
     */
    List<PmOutsourcingOutboundMaterial> selectByOutboundId(@Param("outboundId") Long outboundId);

    /**
     * 统计委外发料单下游已完成出库单指定 SKU 的确认出库数量合计。
     *
     * @param issueId 委外发料单id（出库单经其拣配单回溯发料单）
     * @param skuPdId SKU 产品id
     * @return 已完成出库单物料行 send_num 合计（无完成出库时为 0）
     */
    BigDecimal sumCompletedSendNum(@Param("issueId") Long issueId, @Param("skuPdId") Long skuPdId);

    /**
     * 批量更新成本结转结果，只修改成本相关列。
     *
     * @param updates 成本更新行
     * @return 实际更新行数
     */
    int updateCostBatch(@Param("updates") List<PmOutsourcingOutboundMaterial> updates);
}
