package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsProduct;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 报关合同产品信息表(WmsDeclarationContractProduct)表数据库访问层
 *
 * @author jiangzc
 * @since 2023-05-26
 */
@Mapper
public interface WmsDeclarationDocumentsProductMapper extends BaseMapper<WmsDeclarationDocumentsProduct> {


    @InterceptorIgnore(tenantLine = "true")
    List<WmsDeclarationDocumentsProduct> getAllProducts();

    @InterceptorIgnore(tenantLine = "true")
    int updateProductSnapshot(@Param("products") List<WmsDeclarationDocumentsProduct> products);

    List<WmsDeclarationDocumentsProduct> getProductsByDocumentIds(@Param("documentIds") List<Long> documentIds,
                                                                  @Param("productMergedStatus") Boolean productMergedStatus);

    List<WmsDeclarationDocumentsProduct> getDocumentProductsWithSaleOrderId(@Param("exportSaleId") Long exportSaleId);
}
