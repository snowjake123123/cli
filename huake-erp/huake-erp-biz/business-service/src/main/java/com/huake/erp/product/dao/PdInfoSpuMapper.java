package com.huake.erp.product.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.vo.req.BizAfterSalesSelectProductReq;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryRecordReqVo;
import com.huake.erp.business.vo.resp.BizAfterSaleSpuProductSelectRespVo;
import com.huake.erp.business.vo.resp.inq.InqSaleInquiryRecordVo;
import com.huake.erp.product.entity.PdInfoSpu;
import com.huake.erp.product.vo.req.PdExportReqVo;
import com.huake.erp.product.vo.req.PdExportVo;
import com.huake.erp.product.vo.req.PdReqVo;
import com.huake.erp.product.vo.req.PdSpuArchiveVo;
import com.huake.erp.product.vo.req.PdSupplierSelVo;
import com.huake.erp.product.vo.req.ProductAfterSalesRecordReqVo;
import com.huake.erp.product.vo.req.ProductExternalOrderReqVo;
import com.huake.erp.product.vo.req.ProductExternalSelVo;
import com.huake.erp.product.vo.req.ProductInquiryRecordReqVo;
import com.huake.erp.product.vo.req.ProductPageSelVo;
import com.huake.erp.product.vo.req.ProductPurchaseRecordReqVo;
import com.huake.erp.product.vo.req.ProductQuotationRecordReqVo;
import com.huake.erp.product.vo.req.ProductSalesRecordReqVo;
import com.huake.erp.product.vo.req.ProductUpsertSimpleVo;
import com.huake.erp.product.vo.resp.PdInfoSpuBrandVo;
import com.huake.erp.product.vo.resp.PdSpuTreeVo;
import com.huake.erp.product.vo.resp.ProductAfterSalesRecordRespVo;
import com.huake.erp.product.vo.resp.ProductExternalOrderRespVo;
import com.huake.erp.product.vo.resp.ProductExternalRespVo;
import com.huake.erp.product.vo.resp.ProductInquiryRecordRespVo;
import com.huake.erp.product.vo.resp.ProductPageRespVo;
import com.huake.erp.product.vo.resp.ProductPurchaseRecordRespVo;
import com.huake.erp.product.vo.resp.ProductQuotationRecordRespVo;
import com.huake.erp.product.vo.resp.ProductSalesRecordRespVo;
import com.huake.erp.product.vo.resp.ProductSkuListResp;
import com.huake.erp.product.vo.resp.ProductSpuListResp;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 产品基本信息表 Mapper 接口
 *
 * @author heyangyang
 * @since 2023-02-06
 */
@Mapper
public interface PdInfoSpuMapper extends BaseMapper<PdInfoSpu> {

    /**
     * 查询权限产品ID集
     *
     * @param productPage 搜索条件
     * @return 产品ID集
     */
    List<Long> queryPermissionPdIdList(@Param("record") ProductPageSelVo productPage);

    /**
     * 根据产品ID集获取对应的品牌信息
     *
     * @param pdIds 产品ID集
     * @return 品牌信息集
     */
    List<PdInfoSpuBrandVo> queryPdBrandByPdIds(@Param("pdIds") List<Long> pdIds);

    /**
     * 产品idList查询产品信息（分页）
     *
     * @param reqVo      入参
     * @param objectPage 分页
     * @return 产品信息
     */
    Page<ProductSkuListResp> findPds(Page<ProductSpuListResp> objectPage, @Param("req") PdReqVo reqVo);

    /**
     * 分页查询产品信息
     *
     * @param page        分页信息
     * @param productPage 搜索条件
     * @return 分页所返回的产品信息
     */
    Page<ProductPageRespVo> pageProduct(@Param("p") Page<ProductPageRespVo> page,
                                        @Param("record") ProductPageSelVo productPage);

    /**
     * 分页查询产品信息
     *
     * @param productPage 分页信息
     * @param productPage 搜索条件
     * @return 分页所返回的产品信息
     */
    List<ProductPageRespVo> pageProduct(@Param("record") ProductPageSelVo productPage);

    /**
     * 添加供货商获取产品及供货商信息
     *
     * @param page  分页信息
     * @param selVo 查询条件
     * @return 产品及供货商信息
     */
    Page<ProductExternalRespVo> selectListProduct(@Param("page") Page<ProductExternalRespVo> page,
                                                  @Param("selVo") ProductExternalSelVo selVo);

    /**
     * 订单获取产品信息
     *
     * @param externalOrderReqVo 查询条件
     * @return 返回数据
     */
    List<ProductExternalOrderRespVo> getExternalOrderList(ProductExternalOrderReqVo externalOrderReqVo);

    /**
     * 使用过产品的内销订单总计
     *
     * @param productIds 产品id列表
     * @return 总计
     */
    List<Long> productRelatedDomesticOrderIds(@Param("productIds") List<Long> productIds);

    /**
     * 使用过产品的外销订单总计
     *
     * @param productIds 产品id列表
     * @return 总计
     */
    List<Long> productRelatedExportOrderIds(@Param("productIds") List<Long> productIds);

    /**
     * 使用过产品的采购订单总计
     *
     * @param productIds 产品id列表
     * @return 总计
     */
    List<Long> productRelatedPurchaseOrderIds(@Param("productIds") List<Long> productIds);


    /**
     * 产品档案详情报价记录列表
     *
     * @param recordReqVo 产品档案报价记录分页查询实体类
     * @param page        分页信息
     * @return 产品报价记录列表
     */
    Page<ProductQuotationRecordRespVo> quotationRecord(@Param("reqVo") ProductQuotationRecordReqVo recordReqVo,
                                                       Page<ProductQuotationRecordRespVo> page);

    /**
     * 产品档案详情销售记录
     *
     * @param salesRecordReqVo 产品档案销售记录分页查询实体类
     * @param page             分页信息
     * @return 产品销售记录列表
     */
    Page<ProductSalesRecordRespVo> salesRecord(@Param("reqVo") ProductSalesRecordReqVo salesRecordReqVo,
                                               Page<ProductSalesRecordRespVo> page);

    /**
     * 产品档案详情采购记录
     *
     * @param reqVo 产品档案采购记录分页查询实体类
     * @param page  分页信息
     * @return 产品采购记录列表
     */
    Page<ProductPurchaseRecordRespVo> purchaseRecord(@Param("reqVo") ProductPurchaseRecordReqVo reqVo,
                                                     Page<ProductPurchaseRecordRespVo> page);

    /**
     * 产品分页
     *
     * @param reqVo 入参
     * @param page  分页对象
     * @return 返回产品分页数据
     */
    Page<ProductSpuListResp> findPdSpuPage(@Param("page") Page<ProductSpuListResp> page,
                                           @Param("reqVo") ProductPageSelVo reqVo);

    /**
     * 查询产品全量信息
     *
     * @param reqVo 入参
     * @return {@link List }<{@link ProductSpuListResp }>
     */
    List<ProductSpuListResp> findPdSpuPage(@Param("reqVo") ProductPageSelVo reqVo);

    Page<ProductSkuListResp> findPdSkuPage(@Param("page") Page<ProductSpuListResp> page,
                                           @Param("reqVo") ProductPageSelVo reqVo);

    /**
     * 产品分页
     *
     * @param reqVo 入参
     * @return 返回产品分页数据
     */
    List<ProductSkuListResp> findPdSkuPage(@Param("reqVo") ProductPageSelVo reqVo);

    /**
     * 查询产品中心可见的 SKU 产品 ID 集合，作为手机端库存列表库存分页的收敛范围。
     *
     * @param reqVo 查询条件（orgId 必填，keyword 可空）
     * @return 可见 SKU 产品 ID 集合
     */
    List<Long> selectVisibleSkuIds(@Param("reqVo") ProductPageSelVo reqVo);

    /**
     * 按 SKU 产品 ID 批量查询手机端库存列表展示行（编码、名称、型号）。
     *
     * @param orgId 组织 ID
     * @param skuPdIds SKU 产品 ID 集合
     * @return 库存列表展示行
     */
    List<ProductSkuListResp> selectInvListRowsBySkuIds(@Param("orgId") Long orgId,
                                                       @Param("skuPdIds") List<Long> skuPdIds);

    /**
     * 产品档案详情售后记录
     *
     * @param reqVo 产品档案售后记录分页查询实体类
     * @param page  分页信息
     * @return 产品售后记录列表
     */
    Page<ProductAfterSalesRecordRespVo> afterSaleRecord(@Param("reqVo") ProductAfterSalesRecordReqVo reqVo,
                                                        Page<ProductPurchaseRecordRespVo> page);

    /**
     * 查询导出数据
     *
     * @param ids
     * @return
     */
    List<PdExportVo> selectExportInfos(@Param("ids") List<Long> ids);

    /**
     * 根据筛选条件查询导出数据
     *
     * @param exportReqVo
     * @return
     */
    List<PdExportVo> selectExportInfosWithConditions(@Param("record") PdExportReqVo exportReqVo);

    /**
     * 根据条件查询产品信息
     *
     * @param selVo 查询条件
     * @return 符合条件的产品信息
     */
    List<PdInfoSpu> selectProductByPdSupplierSelVo(@Param("req") PdSupplierSelVo selVo);

    /**
     * 根据id查询重复的产品信息
     *
     * @param ids   产品id列表
     * @param orgId 组织id
     * @return
     */
    List<PdInfoSpu> selectRepeatProductByIds(@Param("pdIds") List<Long> ids, @Param("orgId") Long orgId);

    /**
     * 使用过产品的赠品订单总计
     *
     * @param productIds 产品id列表
     * @return 总计
     */
    List<Long> productRelatedGiftOrderIds(@Param("productIds") List<Long> productIds);

    /**
     * 根据产品编码批量查询产品
     *
     * @param pdCodeList 产品编码列表
     * @param orgId
     * @return 产品信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<PdInfoSpu> selectByPdCodeList(@Param("pdCodeList") List<String> pdCodeList,
                                       @Param("orgId") Long orgId);

    /**
     * 物理删除产品信息
     *
     * @param pdIds 待删除的产品id列表
     */
    void physicalDeletePdInfos(@Param("pdIds") List<Long> pdIds);


    /**
     * 物理删除产品详细信息表
     *
     * @param pdIds 待删除产品id列表
     */
    void physicalDeletePdDetails(@Param("pdIds") List<Long> pdIds);

    void physicalDeletePdCategoryRelations(@Param("pdIds") List<Long> pdIds);

    void physicalDeletePdPrice(@Param("pdIds") List<Long> pdIds);

    void physicalDeletePdSupplierRelations(@Param("pdIds") List<Long> pdIds);

    void physicalDeletePdPackage(@Param("pdIds") List<Long> pdIds);

    void physicalDeletePdOtherInfos(@Param("pdIds") List<Long> pdIds);

    /**
     * 从给定产品id中筛出未删除且没有任何 SKU 的产品id
     *
     * @param pdIds 候选产品id列表
     * @return 没有 SKU 的产品id列表
     */
    List<Long> selectPdIdsWithoutSku(@Param("pdIds") List<Long> pdIds);

    /**
     * 根据产品id获取有权限的
     *
     * @param id              产品id
     * @param orgId           组织id
     * @param authCategoryIds 有权限的分类id集合
     * @return 产品信息
     */
    int detailPermissionCheck(@Param("id") Long id,
                              @Param("orgId") Long orgId,
                              @Param("authCategoryIds") List<Long> authCategoryIds);


    @InterceptorIgnore(tenantLine = "true")
    void updatePerfectionRateByPdId(@Param("pdId") Long pdId, @Param("rate") String rate, @Param("orgId") Long orgId);

    @InterceptorIgnore(tenantLine = "true")
    List<PdInfoSpu> queryAll();


    /**
     * 查询产品spu树
     *
     * @param pdId 产品spu-id
     * @return #{@link PdSpuTreeVo}
     */
    PdSpuTreeVo getSpuTreeByPdId(@Param("pdId") Long pdId);

    @InterceptorIgnore(tenantLine = "true")
    void updateSkuNums(@Param("updateSpus") List<PdInfoSpu> updateSpus);


    /**
     * 产品档案详情询价记录
     *
     * @param reqVo 产品档案采购记录分页查询实体类
     * @param page  分页信息
     * @return 产品询价记录列表
     */
    Page<ProductInquiryRecordRespVo> inquiryRecord(@Param("reqVo") ProductInquiryRecordReqVo reqVo,
                                                   Page<ProductInquiryRecordRespVo> page);


    /**
     * 判断产品是否建档
     *
     * @param spuArchiveVos 产品属性特征
     * @return
     */
    List<PdSpuArchiveVo> getSpuArchive(@Param("spuArchiveVos") List<PdSpuArchiveVo> spuArchiveVos);

    List<PdInfoSpu> verifyProductUnique(@Param("productVo") ProductUpsertSimpleVo productVo);

    List<Long> productRelatedSaleInquiryOrderIds(@Param("productIds") List<Long> productIds);

    List<Long> productRelatedPurInquiryOrderIds(@Param("productIds") List<Long> productIds);

    List<Long> productRelatedNewInquiryOrderIds(@Param("productIds") List<Long> productIds);

    List<Long> productRelatedExternalOrderIds(@Param("productIds") List<Long> productIds);

    List<Long> productRelatedProductionOrderIds(@Param("productIds") List<Long> productIds);

    List<Long> productRelatedPurchaseInboundOrderIds(@Param("productIds") List<Long> productIds);

    List<Long> productRelatedOtherInboundOrderIds(@Param("productIds") List<Long> productIds);

    /**
     * 产品档案详情--销售询价记录(新)
     *
     * @param reqVo 查询条件
     * @param page  分页信息
     * @return 销售询价记录列表
     */
    Page<InqSaleInquiryRecordVo> getSaleInquiryRecord(@Param("reqVo") InqSaleInquiryRecordReqVo reqVo, Page<InqSaleInquiryRecordVo> page);

    Page<BizAfterSaleSpuProductSelectRespVo> getOrgProductPageForSelect(@Param("needFilterPdIds") List<Long> needFilterPdIds,
                                                                        @Param("req") BizAfterSalesSelectProductReq req,
                                                                        Page<BizAfterSaleSpuProductSelectRespVo> page);

    /**
     * 权限校验
     *
     * @param productPage 查询条件
     * @return 是否有查看数据权限
     */
    boolean isPanoramaPermission(@Param("record") ProductPageSelVo productPage);
}
