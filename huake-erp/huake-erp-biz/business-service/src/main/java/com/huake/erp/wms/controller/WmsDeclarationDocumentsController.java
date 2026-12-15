package com.huake.erp.wms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsProduct;
import com.huake.erp.wms.service.WmsDeclarationDocumentsService;
import com.huake.erp.wms.vo.req.WmsDeclarationContractBaseQueryReq;
import com.huake.erp.wms.vo.req.WmsDeclarationContractPageQueryReq;
import com.huake.erp.wms.vo.req.WmsDeclarationDocumentCreateParamQueryVo;
import com.huake.erp.wms.vo.req.WmsDeclarationDocumentCreateVo;
import com.huake.erp.wms.vo.req.WmsDeclarationDocumentMergeInsertVo;
import com.huake.erp.wms.vo.req.WmsDeclarationDocumentPdSettingInfo;
import com.huake.erp.wms.vo.req.WmsDeclarationDocumentPdSettingQueryVo;
import com.huake.erp.wms.vo.req.WmsDeclarationDocumentProductMergeReqVo;
import com.huake.erp.wms.vo.req.WmsDeclarationDocumentUpdateVo;
import com.huake.erp.wms.vo.resp.WmsDeclarationDocumentsCreateParamRespVo;
import com.huake.erp.wms.vo.resp.WmsDeclarationDocumentsCreateProduct;
import com.huake.erp.wms.vo.resp.WmsDeclarationDocumentsCreateSourceOrdersRespVo;
import com.huake.erp.wms.vo.resp.WmsDeclarationDocumentsMergeProduct;
import com.huake.erp.wms.vo.resp.WmsPackingMarkVo;
import com.huake.erp.wms.vo.resp.declaration.WmsDeclarationDocumentsDetailResp;
import com.huake.erp.wms.vo.resp.declaration.WmsDeclarationDocumentsPageVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;

/**
 * @author jiangzc
 * @since 2024-12-19
 */

@RestController
@Api(tags = "报关单据")
@RequestMapping(ApiUrlConstant.WMS + "declaration/documents")
public class WmsDeclarationDocumentsController {

    @Resource
    private WmsDeclarationDocumentsService declarationDocumentsService;


    /**
     * 查询报关合同分页列表
     *
     * @param queryReq 筛选条件
     * @return 查询结果
     */
    @PostMapping("list")
    @ApiOperation(value = "查询报关合同分页列表")
    public BaseResult<Page<WmsDeclarationDocumentsPageVo>> getContractList(
            @RequestBody WmsDeclarationContractPageQueryReq queryReq) {
        return declarationDocumentsService.getDocumentsPage(queryReq);
    }

    /**
     * 根据报关单证id获取产品信息
     *
     * @param documentId 报关单证id
     * @return 产品信息列表
     */
    @ApiOperation("根据报关合同id获取产品信息")
    @PostMapping("/products/{id}")
    public BaseResult<List<WmsDeclarationDocumentsProduct>> findProducts(@PathVariable("id") Long documentId) {
        return declarationDocumentsService.getProducts(documentId);
    }

    @ApiOperation("制单人列表")
    @PostMapping("/prepared")
    public BaseResult<Page<SysUser>> prepared(@RequestBody WmsDeclarationContractBaseQueryReq reqVo) {
        return declarationDocumentsService.prepared(reqVo);
    }

    /**
     * 报关单证详情
     *
     * @param documentId 报关单证id
     * @return 报关单证详情对象
     */
    @ApiOperation("获取报关合同详情")
    @GetMapping("detail/{id}")
    public BaseResult<WmsDeclarationDocumentsDetailResp> detail(@PathVariable("id") Long documentId) {
        return declarationDocumentsService.detail(documentId);
    }

    /**
     * 唛头信息列表
     *
     * @param documentId 报关单证id
     * @return 源制单人列表
     */
    @ApiOperation("唛头信息列表")
    @GetMapping("/marks/{id}")
    public BaseResult<List<WmsPackingMarkVo>> marks(@PathVariable("id") Long documentId) {
        return declarationDocumentsService.marks(documentId);
    }

    /**
     * 修改申报要素
     *
     * @param updateVo 申报要素修改入参
     * @return 是否成功
     */
    @ApiOperation("修改报关单证")
    @PostMapping("update")
    @SysLog(value = "修改报关单证", logType = LogEnumType.UPDATE)
    public BaseResult<Object> update(@RequestBody WmsDeclarationDocumentUpdateVo updateVo) {
        return declarationDocumentsService.updateDocuments(updateVo, Boolean.FALSE);
    }

    /**
     * 修改申报要素
     *
     * @param updateVo 申报要素修改入参
     * @return 是否成功
     */
    @ApiOperation("提交报关单证")
    @PostMapping("submit")
    @SysLog(value = "提交报关单证", logType = LogEnumType.UPDATE)
    public BaseResult<Object> submit(@RequestBody WmsDeclarationDocumentUpdateVo updateVo) {
        return declarationDocumentsService.submitDocuments(updateVo);
    }


    @PostMapping("merge/check")
    @ApiOperation(value = "报关单证合并")
    public BaseResult<Object> checkBeforeMerge(@RequestBody List<Long> documentIds) {
        return declarationDocumentsService.checkBeforeMerge(documentIds);
    }

    @PostMapping("merge")
    @ApiOperation(value = "报关单证合并")
    public BaseResult<WmsDeclarationDocumentsDetailResp> merge(@RequestBody List<Long> documentIds) {
        return declarationDocumentsService.merge(documentIds);
    }

    @PostMapping("merge/insert")
    @ApiOperation(value = "报关单证合并后新增")
    public BaseResult<WmsDeclarationDocumentsDetailResp> mergeInsertOrSubmit(
            @RequestBody WmsDeclarationDocumentMergeInsertVo insertVo) {
        return declarationDocumentsService.mergeInsertOrSubmit(insertVo);
    }

    @PostMapping("pd/merge")
    @ApiOperation(value = "产品合并后产品列表")
    public BaseResult<List<WmsDeclarationDocumentsMergeProduct>> productMerge(
            @RequestBody WmsDeclarationDocumentProductMergeReqVo reqVo) {
        return declarationDocumentsService.productMerge(reqVo);
    }


    @PostMapping("create/source/orders")
    @ApiOperation(value = "选取源单下拉列表")
    public BaseResult<Page<WmsDeclarationDocumentsCreateSourceOrdersRespVo>> ordersBySourceOrderType(
            @RequestBody WmsDeclarationDocumentCreateParamQueryVo reqVo) {
        return declarationDocumentsService.ordersBySourceOrderType(reqVo);
    }

    @PostMapping("create/source/products")
    @ApiOperation(value = "选单对应产品列表")
    public BaseResult<Page<WmsDeclarationDocumentsCreateProduct>> orderProductsBySourceOrder(
            @RequestBody @Valid WmsDeclarationDocumentCreateParamQueryVo reqVo) {
        return declarationDocumentsService.orderProductsBySourceOrder(reqVo);
    }

    @PostMapping("create/source/others")
    @ApiOperation(value = "选取源单回填数据")
    public BaseResult<WmsDeclarationDocumentsCreateParamRespVo> orderOtherInfoBySourceOrder(
            @RequestBody @Valid WmsDeclarationDocumentCreateParamQueryVo reqVo) {
        return declarationDocumentsService.orderOtherInfoBySourceOrder(reqVo);
    }

    @PostMapping("create/source/product/settings")
    @ApiOperation(value = "选取产品获得单证要素")
    public BaseResult<List<WmsDeclarationDocumentPdSettingInfo>> productSettingByPdIds(
            @RequestBody WmsDeclarationDocumentPdSettingQueryVo queryVo) {
        return declarationDocumentsService.productSettingByPdIds(queryVo);
    }

    @PostMapping("insert")
    @ApiOperation(value = "报关单证新增")
    @SysLog(value = "报关单证新增", logType = LogEnumType.INSERT)
    public BaseResult<Boolean> create(
            @RequestBody WmsDeclarationDocumentCreateVo insertVo) {
        return declarationDocumentsService.newInsert(insertVo);
    }

    @ApiOperation("批量删除操作")
    @PostMapping("/delete")
    @SysLog(value = "批量删除操作", logType = LogEnumType.DEL)
    public BaseResult<Integer> delete(@RequestBody List<Long> idList) {
        return declarationDocumentsService.delete(idList);
    }

    @ApiOperation("跟单人列表")
    @PostMapping("/follower")
    public BaseResult<Page<SysUser>> follower(@RequestBody WmsDeclarationContractPageQueryReq queryReq) {
        return declarationDocumentsService.follower(queryReq);
    }

    @PostMapping("revoke/{id}")
    @ApiOperation(value = "报关单证撤回")
    @SysLog(value = "报关单证撤回", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> revoke(@PathVariable("id") Long documentId) {
        return declarationDocumentsService.revoke(documentId);
    }

}
