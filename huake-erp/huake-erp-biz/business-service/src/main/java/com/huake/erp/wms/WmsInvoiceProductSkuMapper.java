package com.huake.erp.wms;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.wms.entity.WmsInvoiceProductSku;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 物流发货单-产品关联表 Mapper 接口
 *
 * @author heyangyang
 * @since 2026-04-21
 */
@Mapper
public interface WmsInvoiceProductSkuMapper extends BaseMapper<WmsInvoiceProductSku> {

    /**
     * 批量保存物流发货单-产品关联表
     *
     * @param productSkuList
     */
    void updateSaveData(@Param("productSkuList") List<WmsInvoiceProductSku> productSkuList);

    /**
     * 查询历史物流发货单-产品关联表
     *
     * @param sourceOrderType 源单类型
     * @param sourceOrderId   源单id
     * @param saleId          销售单id
     * @return 历史物流发货单-产品关联表
     */
    List<WmsInvoiceProductSku> listHistorySkuInfo(@Param("sourceOrderType") Integer sourceOrderType,
                                                  @Param("sourceOrderId") Long sourceOrderId,
                                                  @Param("saleId") Long saleId);

    /**
     * 根据供货计划单删除供货计划单产品sku信息
     *
     * @param invoiceIds 供货计划单id集合
     */
    void deleteByInvoiceIdList(@Param("invoiceIds") List<Long> invoiceIds);
}
