package com.huake.erp.product.controller;

import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryRecordReqVo;
import com.huake.erp.business.vo.resp.inq.InqSaleInquiryRecordVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.model.KeyValuePair;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.product.entity.PdInfoSku;
import com.huake.erp.product.entity.PdInfoSpu;
import com.huake.erp.product.enums.ProductTypeEnum;
import com.huake.erp.product.service.PdCompletionRateService;
import com.huake.erp.product.service.PdInfoImportService;
import com.huake.erp.product.service.PdInfoJiuFireImportService;
import com.huake.erp.product.service.PdInfoPrintService;
import com.huake.erp.product.service.PdInfoSkuService;
import com.huake.erp.product.service.PdInfoSpuService;
import com.huake.erp.product.vo.req.PdExportReqVo;
import com.huake.erp.product.vo.req.PdLabelPrintSettingReqVo;
import com.huake.erp.product.vo.req.PdSaleAndForbid;
import com.huake.erp.product.vo.req.PdSkuUpsertVo;
import com.huake.erp.product.vo.req.PdSpuArchiveVo;
import com.huake.erp.product.vo.req.ProductAfterSalesRecordReqVo;
import com.huake.erp.product.vo.req.ProductEditDataVo;
import com.huake.erp.product.vo.req.ProductExternalOrderReqVo;
import com.huake.erp.product.vo.req.ProductInquiryRecordReqVo;
import com.huake.erp.product.vo.req.ProductModifyFieldParam;
import com.huake.erp.product.vo.req.ProductModifyFieldVo;
import com.huake.erp.product.vo.req.ProductPageSelVo;
import com.huake.erp.product.vo.req.ProductPurchaseRecordReqVo;
import com.huake.erp.product.vo.req.ProductQuotationRecordReqVo;
import com.huake.erp.product.vo.req.ProductSalesRecordReqVo;
import com.huake.erp.product.vo.req.ProductUpsertVo;
import com.huake.erp.product.vo.resp.PdHsInfoVo;
import com.huake.erp.product.vo.resp.PdLabelPrintFieldRespVo;
import com.huake.erp.product.vo.resp.PdLabelPrintTemplateRespVo;
import com.huake.erp.product.vo.resp.PdSpuTreeVo;
import com.huake.erp.product.vo.resp.ProductAfterSalesRecordRespVo;
import com.huake.erp.product.vo.resp.ProductExternalOrderRespVo;
import com.huake.erp.product.vo.resp.ProductInfoCopyRespVo;
import com.huake.erp.product.vo.resp.ProductInfoOtherRespVo;
import com.huake.erp.product.vo.resp.ProductInfoRespVo;
import com.huake.erp.product.vo.resp.ProductInquiryRecordRespVo;
import com.huake.erp.product.vo.resp.ProductPackageVo;
import com.huake.erp.product.vo.resp.ProductPageRespVo;
import com.huake.erp.product.vo.resp.ProductPurchaseRecordRespVo;
import com.huake.erp.product.vo.resp.ProductQuotationRecordRespVo;
import com.huake.erp.product.vo.resp.ProductSalesRecordRespVo;
import com.huake.erp.product.vo.resp.ProductSkuListResp;
import com.huake.erp.product.vo.resp.ProductSpuListResp;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

/**
 * 产品基本信息表 服务类
 *
 * @author heyangyang
 * @since 2023-02-06
 */
@RestController
@Api(tags = "产品管理")
@RequestMapping(ApiUrlConstant.PRODUCT + "base")
public class PdInfoSpuController {

    @Resource
    private PdInfoSpuService pdInfoSpuService;
    @Resource
    private PdInfoSkuService pdInfoSkuService;

    @Resource
    private PdInfoImportService pdInfoImportService;
    @Resource
    private PdInfoPrintService pdInfoPrintService;
    @Resource
    private PdInfoJiuFireImportService jiuFireImportService;
    @Resource
    private PdCompletionRateService completionRateService;


    /**
     * @return 是否允许依据海关商品信息自动填写关联字段
     */
    @ApiOperation("是否允许依据海关商品信息自动填写关联字段")
    @GetMapping("/getIsAllowRelatedCustomsParams")
    @SysLog(value = "是否允许依据海关商品信息自动填写关联字段", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> getIsAllowRelatedCustomsParams() {
        return pdInfoSpuService.getIsAllowRelatedCustomsParams();
    }

    /**
     * 产品分页
     *
     * @param productPage 入参
     * @return 返回产品分页数据
     */
    @ApiOperation("产品spu分页数据--分类权限控制")
    @PostMapping("findPds/spu/page")
    public BaseResult<Page<ProductSpuListResp>> findPdSpuPage(@RequestBody ProductPageSelVo productPage) {
        return BaseResult.ofSuccess(pdInfoSpuService.findPdSpuPage(productPage));
    }

    /**
     * 产品分页
     *
     * @param productPage 入参
     * @return 返回产品分页数据
     */
    @ApiOperation("产品sku分页数据--分类权限控制")
    @PostMapping("findPds/sku/page")
    public BaseResult<Page<ProductSkuListResp>> findPdSkuPage(@RequestBody ProductPageSelVo productPage) {
        return BaseResult.ofSuccess(pdInfoSpuService.findPdSkuPage(productPage));
    }

    /**
     * 产品分页
     *
     * @return 返回产品分页数据
     */
    @ApiOperation("产品分页数据")
    @PostMapping("/page")
    public BaseResult<Page<ProductPageRespVo>> pageProduct(@RequestBody ProductPageSelVo productPage) {
        return pdInfoSpuService.pageProduct(productPage);
    }

    @ApiOperation("产品分页数据")
    @PostMapping("/page/category/funnel")
    public BaseResult<List<DownListVo>> pageCategoryFunnel(@RequestParam("categoryId") Long categoryId) {
        return pdInfoSpuService.pageCategoryFunnel(categoryId);
    }

    /**
     * 订单获取产品信息
     *
     * @param externalOrderReqVo 查询条件
     * @return 产品及缩略图信息z`
     */
    @ApiOperation("订单获取产品信息")
    @PostMapping("external/order/list")
    public BaseResult<List<ProductExternalOrderRespVo>> externalOrderList(
            @RequestBody ProductExternalOrderReqVo externalOrderReqVo) {
        return pdInfoSpuService.getExternalOrderList(externalOrderReqVo);
    }

    /**
     * 产品新增
     *
     * @param product 新增的产品信息
     * @return 新增成功/失败的返回信息
     */
    @ApiOperation("产品新增")
    @PostMapping("/insert")
    @SysLog(value = "产品新增", logType = LogEnumType.INSERT)
    public BaseResult<Object> insert(@Validated @RequestBody ProductUpsertVo product) {
        return pdInfoSpuService.insert(product);
    }

    /**
     * 根据id获取产品数据
     *
     * @param id 产品id
     * @return 产品信息
     */
    @ApiOperation("根据id获取产品信息")
    @GetMapping("/detail/{id}")
    public BaseResult<ProductInfoRespVo> getProductById(@PathVariable("id") Long id) {
        return pdInfoSpuService.getProductById(id);
    }

    /**
     * 根据id获取产品其他数据
     *
     * @param id 产品id
     * @return 产品信息
     */
    @ApiOperation("根据id获取产品其他数据")
    @GetMapping("/detail/other/{id}")
    public BaseResult<ProductInfoOtherRespVo> getProductOtherById(@PathVariable("id") Long id) {
        return pdInfoSpuService.getProductOtherById(id);
    }

    /**
     * 根据id获取产品其他数据
     *
     * @param id 产品id
     * @return 产品信息
     */
    @ApiOperation("根据id获取产品包装信息")
    @GetMapping("/packages/{id}")
    public BaseResult<List<ProductPackageVo>> getProductPackageById(@PathVariable("id") Long id) {
        return pdInfoSpuService.getProductPackageById(id);
    }

    /**
     * 根据id获取产品复制需要的信息
     *
     * @param id 产品id
     * @return 产品信息
     */
    @ApiOperation("根据id获取产品复制需要的信息")
    @GetMapping("copy/{id}")
    public BaseResult<ProductInfoCopyRespVo> getCopyProductById(@PathVariable("id") Long id) {
        return pdInfoSpuService.getCopyProductById(id);
    }

    /**
     * 更新产品新
     *
     * @param product 产品所需信息
     * @return 更新返回数据
     */
    @ApiOperation("修改产品信息")
    @PostMapping("/update")
    @SysLog(value = "修改产品信息", logType = LogEnumType.UPDATE)
    public BaseResult<Object> edit(@Validated({UpdateGroup.class}) @RequestBody ProductUpsertVo product) {
        ProductEditDataVo productEditDataVo = product.getProductEditDataVo();
        productEditDataVo.setPdTypePair(KeyValuePair.of(product.getBase().getPdType(), productEditDataVo.getPdType()));
        return pdInfoSpuService.edit(product, productEditDataVo);
    }

    /**
     * 产品新增供应商
     *
     * @param skuUpsertVo 产品供应商信息
     * @return 更新返回数据
     */
    @ApiOperation("产品新增供应商")
    @PostMapping("/save/sku")
    @SysLog(value = "产品新增供应商", logType = LogEnumType.INSERT)
    public BaseResult<PdInfoSku> saveSku(@Validated @RequestBody PdSkuUpsertVo skuUpsertVo) {
        return pdInfoSpuService.saveSku(skuUpsertVo);
    }

    /**
     * 产品新增供应商
     *
     * @param skuUpsertVo 产品供应商信息
     * @return 更新返回数据
     */
    @ApiOperation("产品更新供应商")
    @PostMapping("/edit/sku")
    @SysLog(value = "产品更新供应商", logType = LogEnumType.UPDATE)
    public BaseResult<PdInfoSku> editSku(@Validated @RequestBody PdSkuUpsertVo skuUpsertVo) {
        return pdInfoSpuService.editSku(skuUpsertVo);
    }

    @ApiOperation("产品删除供应商")
    @PostMapping("/del/sku")
    @SysLog(value = "产品删除供应商", logType = LogEnumType.DEL)
    public BaseResult<PdInfoSku> delSku(@RequestBody List<Long> skuPdIds) {
        return pdInfoSpuService.delSku(skuPdIds);
    }

    /**
     * 查询产品是否建档
     *
     * @param spuArchiveVos 产品供应商信息
     * @return 更新返回数据
     */
    @ApiOperation("查询产品是否建档")
    @PostMapping("/spu/archive")
    public BaseResult<List<PdSpuArchiveVo>> getSpuArchive(@Validated @RequestBody List<PdSpuArchiveVo> spuArchiveVos) {
        return BaseResult.ofSuccess(pdInfoSpuService.getSpuArchive(spuArchiveVos));
    }

    /**
     * 产品上架
     */
    @ApiOperation("产品上架")
    @PostMapping("/saleable")
    @SysLog(value = "产品上架", logType = LogEnumType.UPDATE)
    public BaseResult<Object> saleable(@RequestBody PdSaleAndForbid saleAndForbid) {
        ProductEditDataVo editDataVo = saleAndForbid.getEditDataVo();
        editDataVo.setPdTypePair(KeyValuePair.of(ProductTypeEnum.ON_SALE.getType(), editDataVo.getPdType()));
        return pdInfoSpuService.saleable(saleAndForbid.getIds(), editDataVo);
    }

    /**
     * 产品下架
     */
    @ApiOperation("产品下架")
    @PostMapping("/forbidSale")
    @SysLog(value = "产品下架", logType = LogEnumType.UPDATE)
    public BaseResult<Object> forbidSale(@RequestBody PdSaleAndForbid saleAndForbid) {
        ProductEditDataVo editDataVo = saleAndForbid.getEditDataVo();
        editDataVo.setPdTypePair(KeyValuePair.of(ProductTypeEnum.OFF_SHELF.getType(), editDataVo.getPdType()));
        return pdInfoSpuService.forbidSale(saleAndForbid.getIds(), editDataVo);
    }

    /**
     * 批量修改
     *
     * @param modifyFieldVo 修改对象
     */
    @ApiOperation("批量修改")
    @PostMapping("/modifyParam")
    @SysLog(value = "批量修改", logType = LogEnumType.UPDATE)
    public BaseResult<Object> modifyParam(@Validated @RequestBody ProductModifyFieldVo modifyFieldVo) {
        return pdInfoSpuService.modifyParam(modifyFieldVo.getProductIds(), modifyFieldVo);
    }

    /**
     * batch批量修改
     *
     * @param param 修改对象
     */
    @ApiOperation("批量修改")
    @PostMapping("/batchModifyParam")
    @SysLog(value = "批量修改", logType = LogEnumType.UPDATE)
    @CacheEvict(cacheNames = "product:productPage", allEntries = true)
    public BaseResult<Object> batchModifyParam(@Validated @RequestBody ProductModifyFieldParam param) {
        if (ObjectUtil.equals(param.getProductModifyFieldType(), NumberConstants.ONE)) {
            pdInfoSpuService.batchModifyParam(param);
        } else {
            pdInfoSpuService.asyncBatchModifyParam(param);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 删除产品至回收站
     */
    @ApiOperation("删除产品至回收站")
    @PostMapping("/delete")
    @SysLog(value = "删除产品至回收站", logType = LogEnumType.DEL)
    public BaseResult<Object> moveToRecycleBin(@RequestBody PdSaleAndForbid saleAndForbid) {
        ProductEditDataVo editDataVo = saleAndForbid.getEditDataVo();
        editDataVo.setPdTypePair(KeyValuePair.of(ProductTypeEnum.RECYCLE_BIN.getType(), editDataVo.getPdType()));
        return pdInfoSpuService.moveToRecycleBin(saleAndForbid.getIds(), editDataVo);
    }

    @ApiOperation("删除产品至回收站--校验")
    @PostMapping("/delete/check")
    @SysLog(value = "删除产品至回收站--校验", logType = LogEnumType.QUERY)
    public BaseResult<Object> deleteCheck(@RequestBody PdSaleAndForbid saleAndForbid) {
        return pdInfoSpuService.deleteCheck(saleAndForbid.getIds());
    }

    /**
     * 从回收站还原
     */
    @ApiOperation("从回收站还原产品")
    @PostMapping("/reduction")
    @SysLog(value = "从回收站还原产品", logType = LogEnumType.UPDATE)
    public BaseResult<Object> removeFromRecycleBin(@RequestBody PdSaleAndForbid saleAndForbid) {
        ProductEditDataVo editDataVo = saleAndForbid.getEditDataVo();
        editDataVo.setPdTypePair(KeyValuePair.of(ProductTypeEnum.OFF_SHELF.getType(), editDataVo.getPdType()));
        return pdInfoSpuService.removeFromRecycleBin(saleAndForbid.getIds(), editDataVo);
    }

    /**
     * 清空回收站
     */
    @ApiOperation("清空产品回收站")
    @PostMapping("/empty")
    @SysLog(value = "清空产品回收站", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> emptyRecycleBin() {
        return pdInfoSpuService.emptyRecycleBin();
    }

    /**
     * 产品档案详情报价记录
     */
    @ApiOperation("产品档案详情报价记录")
    @PostMapping("/quotation_record")
    public BaseResult<Page<ProductQuotationRecordRespVo>> quotationRecord(
            @RequestBody ProductQuotationRecordReqVo recordReqVo) {
        return pdInfoSpuService.quotationRecord(recordReqVo);
    }

    /**
     * 产品档案详情销售记录
     */
    @ApiOperation("产品档案详情销售记录")
    @PostMapping("/sales_record")
    public BaseResult<Page<ProductSalesRecordRespVo>> salesRecord(@RequestBody ProductSalesRecordReqVo recordReqVo) {
        return pdInfoSpuService.salesRecord(recordReqVo);
    }

    /**
     * 产品档案详情采购记录
     */
    @ApiOperation("产品档案详情采购记录")
    @PostMapping("/purchase_record")
    public BaseResult<Page<ProductPurchaseRecordRespVo>> purchaseRecord(@RequestBody
                                                                        ProductPurchaseRecordReqVo recordReqVo) {
        return pdInfoSpuService.purchaseRecord(recordReqVo);
    }

    /**
     * 产品档案详情售后记录
     */
    @ApiOperation("产品档案详情售后记录")
    @PostMapping("/after_sale_record")
    public BaseResult<Page<ProductAfterSalesRecordRespVo>> afterSaleRecord(@RequestBody
                                                                           ProductAfterSalesRecordReqVo recordReqVo) {
        return pdInfoSpuService.afterSaleRecord(recordReqVo);
    }

    /**
     * 产品档案导入
     *
     * @param file 文件
     * @return 导入结果
     */
    @ApiOperation("产品档案导入")
    @PostMapping("import")
    public BaseResult<Object> importFile(@RequestParam("file") MultipartFile file, HttpServletResponse response) {
        return pdInfoSpuService.excelImport(file, response);
    }

    /**
     * 睿贝产品档案导入
     *
     * @param file 文件
     * @return 导入结果
     */
    @ApiOperation("睿贝产品档案导入校验")
    @PostMapping("import/rebee/check")
    public BaseResult<Object> rebeeImportCheck(@RequestParam("file") MultipartFile file, HttpServletResponse response) {
        return pdInfoImportService.rebeeImportCheck(file, response);
    }

    /**
     * 睿贝产品档案导入
     *
     * @param file 文件
     * @return 导入结果
     */
    @ApiOperation("睿贝产品档案导入")
    @PostMapping("import/rebee")
    public BaseResult<Object> rebeeImport(@RequestParam("file") MultipartFile file, HttpServletResponse response) {
        return pdInfoImportService.rebeeExcelImport(file, response);
    }

    /**
     * 久火产品档案导入
     *
     * @param file 文件
     * @return 导入结果
     */
    @ApiOperation("久火产品档案导入")
    @PostMapping("import/base/product")
    public BaseResult<Object> baseProductImport(@RequestParam("file") MultipartFile file) throws IOException {
        return jiuFireImportService.baseProductExcelImport(file);
    }

    /**
     * 产品档案导出
     *
     * @param ids 需要导出的产品ids
     * @return 导入结果
     */
    @ApiOperation("产品档案导出")
    @PostMapping("expired_export")
    public BaseResult<Object> excelExpiredExport(@RequestParam("file") MultipartFile file, HttpServletResponse response, @RequestParam List<Long> ids) {
        return pdInfoSpuService.excelExpiredExport(file, response, ids);
    }

    /**
     * 产品档案导出
     *
     * @param exportReqVo 查询条件
     * @return 导入结果
     */
    @ApiOperation("产品档案导出")
    @PostMapping("export")
    public BaseResult<Object> excelExport(@RequestBody PdExportReqVo exportReqVo, HttpServletResponse response) {
        return pdInfoSpuService.excelExport(exportReqVo, response);
    }

    /**
     * 详情权限校验
     *
     * @param id 产品档案id
     * @return 是否成功
     */
    @ApiOperation("详情权限校验")
    @PostMapping("/auth/check/detail/{id}")
    public BaseResult<Object> detailPermissionCheck(@PathVariable("id") Long id) {
        return pdInfoSpuService.detailPermissionCheck(id);
    }

    @ApiOperation("自动设置完善率")
    @PostMapping("/auto/set/perfection/rate")
    public BaseResult<Object> completionRate() {
        completionRateService.productArchiveCompletionRate();
        return BaseResult.ofSuccess();
    }

    @ApiOperation("查询产品spu树")
    @GetMapping("/getSpuTreeByPdId/{pdId}")
    public BaseResult<PdSpuTreeVo> getSpuTreeByPdId(@PathVariable("pdId") Long pdId) {
        return BaseResult.ofSuccess(pdInfoSpuService.getSpuTreeByPdId(pdId));
    }

    @ApiOperation("查询产品海关编码信息")
    @GetMapping("/getPdHsInfo/{pdId}")
    public BaseResult<PdHsInfoVo> getPdHsInfo(@PathVariable("pdId") Long pdId) {
        return BaseResult.ofSuccess(pdInfoSpuService.getPdHsInfo(pdId));
    }

    @ApiOperation("处理相关供货商skucode")
    @GetMapping("/initSkuCode")
    public BaseResult<Object> initSkuCode() {
        return pdInfoSkuService.initSkuCode();
    }

    /**
     * 产品档案详情询价记录
     */
    @ApiOperation("产品档案详情询价记录")
    @PostMapping("/inquiry_record")
    public BaseResult<Page<ProductInquiryRecordRespVo>> inquiryRecord(@RequestBody
                                                                      ProductInquiryRecordReqVo recordReqVo) {
        return pdInfoSpuService.inquiryRecord(recordReqVo);
    }

    /**
     * 产品档案详情--销售询价记录(新)
     *
     * @param productId   产品id
     * @param recordReqVo 查询条件
     * @return
     */
    @ApiOperation("产品档案详情--销售询价记录(新)")
    @PostMapping("/sale_inquiry_record/{productId}")
    public BaseResult<Page<InqSaleInquiryRecordVo>> saleInquiryRecord(@PathVariable("productId") Long productId, @RequestBody InqSaleInquiryRecordReqVo recordReqVo) {
        return pdInfoSpuService.getSaleInquiryRecord(productId, recordReqVo);
    }

    @ApiOperation("根据产品id集合获取产品列表")
    @PostMapping("/info/batch/query")
    public BaseResult<List<PdInfoSpu>> getPdInfoSpuList(@RequestBody List<Long> pdIds) {
        return pdInfoSpuService.getPdInfoSpuList(pdIds);
    }

    /**
     * 标签打印 - 获取打印字段选项
     */
    @ApiOperation("标签打印 - 获取打印字段选项")
    @GetMapping("/label/print/fields")
    public BaseResult<List<PdLabelPrintFieldRespVo>> getLabelPrintFields() {
        return pdInfoPrintService.getLabelPrintFields();
    }

    /**
     * 标签打印 - 获取打印模板
     */
    @ApiOperation("标签打印 - 获取打印模板数据")
    @PostMapping("/label/print/templates")
    public BaseResult<Page<PdLabelPrintTemplateRespVo>> getLabelPrintTemplates(@Validated @RequestBody PdLabelPrintSettingReqVo reqVo) {
        return pdInfoPrintService.getLabelPrintTemplates(reqVo);
    }

    /**
     * 标签打印 - 下载PDF
     */
    @ApiOperation("标签打印 - 下载PDF")
    @PostMapping("/label/print/download/pdf")
    public void downloadLabelPdf(@Validated @RequestBody PdLabelPrintSettingReqVo reqVo, HttpServletResponse response) {
        pdInfoPrintService.downloadLabelPdf(reqVo, response);
    }
}
