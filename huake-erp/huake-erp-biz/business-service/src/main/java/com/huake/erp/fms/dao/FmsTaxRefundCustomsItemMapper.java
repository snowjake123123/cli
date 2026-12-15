package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.fms.customs.entity.FmsTaxRefundCustomsItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

/**
 * 电子报关单商品明细数据访问层。
 */
@Mapper
public interface FmsTaxRefundCustomsItemMapper extends BaseMapper<FmsTaxRefundCustomsItem> {
    List<FmsTaxRefundCustomsItem> selectByDeclarationId(@Param("orgId") Long orgId, @Param("declarationId") Long declarationId);

    /**
     * 按报关单ID批量查询商品明细。
     * <p>一次批量查出后在内存按报关单分组，避免按报关单循环查询产生 N+1。</p>
     *
     * @param orgId          组织ID
     * @param declarationIds 报关单主表ID集合
     * @return 商品明细集合
     */
    List<FmsTaxRefundCustomsItem> selectByDeclarationIds(@Param("orgId") Long orgId,
                                                         @Param("declarationIds") List<Long> declarationIds);

    /**
     * 人工配单确认后回写商品行退税率快照。
     */
    int updateTaxRebateRate(@Param("id") Long id, @Param("orgId") Long orgId,
                            @Param("taxRebateRate") BigDecimal taxRebateRate);

    int logicalDeleteByDeclarationIds(@Param("orgId") Long orgId, @Param("ids") List<Long> declarationIds);

    int physicalDeleteByDeclarationIds(@Param("orgId") Long orgId,
                                        @Param("tenantId") Long tenantId,
                                        @Param("ids") List<Long> declarationIds);
}
