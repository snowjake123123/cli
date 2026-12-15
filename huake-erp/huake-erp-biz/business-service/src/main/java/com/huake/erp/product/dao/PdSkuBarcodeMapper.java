package com.huake.erp.product.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.product.entity.PdSkuBarcode;
import com.huake.erp.product.vo.req.PdBarcodePageReqVo;
import com.huake.erp.product.vo.resp.PdBarcodePageRespVo;
import com.huake.erp.product.vo.resp.PdBarcodeSummaryRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 产品 SKU 条码数据访问层。
 *
 * @author 杨海生
 * @since 2026-08-13
 */
@Mapper
public interface PdSkuBarcodeMapper extends BaseMapper<PdSkuBarcode> {
    Page<PdBarcodePageRespVo> selectPageVo(Page<PdBarcodePageRespVo> page,
                                            @Param("req") PdBarcodePageReqVo req,
                                            @Param("orgId") Long orgId);

    PdBarcodeSummaryRespVo selectSummary(@Param("skuPdId") Long skuPdId,
                                         @Param("orgId") Long orgId);

    /** 批量统计 SKU 条码总数：只返回有条码的 SKU，无条码 SKU 不返回行，由调用方补 0。 */
    List<PdBarcodeSummaryRespVo> selectBarcodeCounts(@Param("skuPdIds") List<Long> skuPdIds,
                                                      @Param("orgId") Long orgId);

    PdSkuBarcode selectByBarcode(@Param("barcode") String barcode, @Param("orgId") Long orgId);

    PdSkuBarcode selectPrimary(@Param("skuPdId") Long skuPdId, @Param("orgId") Long orgId);

    int clearPrimary(@Param("skuPdId") Long skuPdId, @Param("orgId") Long orgId);

    int countByPackageIds(@Param("packageIds") List<Long> packageIds, @Param("orgId") Long orgId);

    /** 批量查询已被条码引用的包装规格。 */
    List<Long> selectReferencedPackageIds(@Param("packageIds") List<Long> packageIds, @Param("orgId") Long orgId);
}
