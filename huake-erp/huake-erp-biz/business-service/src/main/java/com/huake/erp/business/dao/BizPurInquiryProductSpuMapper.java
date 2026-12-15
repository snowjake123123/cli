package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.purchase.BizPurInquiryProductSku;
import com.huake.erp.business.entity.purchase.BizPurInquiryProductSpu;
import com.huake.erp.business.entity.sale.VerifySameProduct;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 询价单相关产品持久层
 *
 * @author xiaokang
 * @since 2025-02-17
 */
@Mapper
public interface BizPurInquiryProductSpuMapper extends BaseMapper<BizPurInquiryProductSpu> {

    /**
     * 根据询价单id删除相关产品信息
     *
     * @param ids 询价单id
     */
    void deleteProductSpuByIds(@Param("ids") List<Long> ids);

    void deleteProductSkuByInquiryId(@Param("id") Long id);

    void saveSkuBatch(@Param("skus") List<BizPurInquiryProductSku> skus);

    List<BizPurInquiryProductSku> selectPdList(@Param("spuIds") List<Long> spuIds, @Param("inquiryId") Long inquiryId);

    /**
     * 根据销售询价单ID和产品信息获取在采购询价单中的相似产品信息
     *
     * @param saleInquiryId 销售询价单ID
     * @param sameProducts  相似产品信息
     * @return 产品信息
     */
    List<BizPurInquiryProductSpu> queryAllBySameProductAndSaleInquiryId(@Param("saleInquiryId") Long saleInquiryId,
                                                                        @Param("sameProducts") List<VerifySameProduct> sameProducts);

    List<BizPurInquiryProductSpu> queryAllBySamePdIdsAndSaleInquiryId(@Param("id") Long id, @Param("samePdIds") List<Long> samePdIds);

    List<BizPurInquiryProductSpu> queryAllBySaleInquiryId(@Param("id") Long id);

    List<BizPurInquiryProductSpu> queryAllBySaleInquiryPdIdsAndSaleInquiryId(@Param("saleInquiryProductIds") List<Long> saleInquiryProductIds,
                                                                             @Param("id") Long id);

    List<BizPurInquiryProductSpu> listByPurInquiryProductSpuIds(@Param("purInquiryProductIds") List<Long> purInquiryProductIds);

    void deleteProductSkuBySkuIds(@Param("skuIds") List<Long> skuIds);

    void updateSkuBatch(@Param("updateSkus") List<BizPurInquiryProductSku> updateSkus);

    List<BizPurInquiryProductSku> listSkuBySpuIds(@Param("spuIds") List<Long> purInquiryProductSpuIds);

    void deleteInquiryProductSkuBatch(@Param("deleteSkuIds") List<Long> deleteSkuIds);

    List<BizPurInquiryProductSku> selectInquiryProductSkuInfo(@Param("ids") List<Long> deletePurInquiryProductSkuIds);

}
