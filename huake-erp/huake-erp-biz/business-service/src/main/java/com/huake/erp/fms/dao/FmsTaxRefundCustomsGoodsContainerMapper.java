package com.huake.erp.fms.dao;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.fms.customsgoods.entity.FmsTaxRefundCustomsGoodsContainer;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;

/**
 * 货物报关单集装箱明细数据访问层。
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Mapper
public interface FmsTaxRefundCustomsGoodsContainerMapper extends JhBaseMapper<FmsTaxRefundCustomsGoodsContainer> {

    /**
     * 按表头 ID 集合物理删除集装箱明细（删除导入记录时明细随票物理清除，
     * 绕过 @TableLogic 逻辑删——业务口径：票、商品行、集装箱直接物理删除，导入批次保留逻辑删）。
     * 租户隔离由多租户拦截器对 DELETE 语句自动追加 tenant_id 条件。
     */
    @Delete("<script>DELETE FROM fms_tax_refund_customs_goods_container WHERE declaration_id IN "
            + "<foreach collection='declarationIds' item='id' open='(' separator=',' close=')'>#{id}</foreach>"
            + "</script>")
    int physicalDeleteByDeclarationIds(@Param("declarationIds") Collection<Long> declarationIds);
}
