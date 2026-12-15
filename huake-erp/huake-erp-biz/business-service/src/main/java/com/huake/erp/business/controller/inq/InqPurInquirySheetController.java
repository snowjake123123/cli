package com.huake.erp.business.controller.inq;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.inq.InqPurInquiryProductQuotation;
import com.huake.erp.business.entity.inq.InqPurInquiryProductSpuRecommend;
import com.huake.erp.business.entity.inq.InqPurInquirySheet;
import com.huake.erp.business.service.inq.InqInquiryMessageCountService;
import com.huake.erp.business.service.inq.InqPurInquiryImportExportService;
import com.huake.erp.business.service.inq.InqPurInquiryPartialService;
import com.huake.erp.business.service.inq.InqPurInquiryPersonalService;
import com.huake.erp.business.service.inq.InqPurInquiryProductSpuService;
import com.huake.erp.business.service.inq.InqPurInquiryQueryService;
import com.huake.erp.business.service.inq.InqPurInquiryQuotationLadderService;
import com.huake.erp.business.service.inq.InqPurInquiryQuotationPackageService;
import com.huake.erp.business.service.inq.InqPurInquirySheetService;
import com.huake.erp.business.service.inq.InqQuotationHistoryService;
import com.huake.erp.business.vo.req.BizProductHistoricalPriceReqVo;
import com.huake.erp.business.vo.req.inq.EditPartialVo;
import com.huake.erp.business.vo.req.inq.InqProductQuickCreateReqVo;
import com.huake.erp.business.vo.req.inq.InqPurInquiryExportReq;
import com.huake.erp.business.vo.req.inq.InqPurInquiryLadderPriceSaveReqVo;
import com.huake.erp.business.vo.req.inq.InqPurInquiryPackageSaveReqVo;
import com.huake.erp.business.vo.req.inq.InqPurInquiryPersonReqVo;
import com.huake.erp.business.vo.req.inq.InqPurInquiryPreparedByReqVo;
import com.huake.erp.business.vo.req.inq.InqPurInquiryProductQueryVo;
import com.huake.erp.business.vo.req.inq.InqPurInquiryQuotaReqVo;
import com.huake.erp.business.vo.req.inq.InqPurInquiryQuotationAddReqVo;
import com.huake.erp.business.vo.req.inq.InqPurInquirySheetQueryVo;
import com.huake.erp.business.vo.req.inq.InqPurInquirySupplierReqVo;
import com.huake.erp.business.vo.resp.inq.InqProductQuickCreateRespVo;
import com.huake.erp.business.vo.resp.inq.InqPurInquiryDetailRespVo;
import com.huake.erp.business.vo.resp.inq.InqPurInquiryProductDetailRespVo;
import com.huake.erp.business.vo.resp.inq.InqPurInquirySheetPageRespVo;
import com.huake.erp.business.vo.resp.inq.InqQuotationHistoryRespVo;
import com.huake.erp.business.vo.resp.inq.InquiryProductHistoricalPriceVo;
import com.huake.erp.business.vo.resp.inq.SupplierPickVo;
import com.huake.erp.common.ImportProcess;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.model.TypeCountPair;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.product.entity.PdPackage;
import com.huake.erp.product.entity.PdPriceSku;
import com.huake.erp.user.vo.resp.SysUserListVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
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
 * 采购询价单控制器
 *
 * @author kimi
 * @since 2026-01-07
 */
@RestController
@RequestMapping(ApiUrlConstant.BIZ + "inq/pur")
@Api(tags = "采购询价单管理")
public class InqPurInquirySheetController {
    @Resource
    private InqPurInquirySheetService inqPurInquirySheetService;
    @Resource
    private InqPurInquiryPersonalService inqPurInquiryPersonalService;
    @Resource
    private InqPurInquiryQueryService inqPurInquiryQueryService;
    @Resource
    private InqPurInquiryProductSpuService inqPurInquiryProductSpuService;
    @Resource
    private InqPurInquiryQuotationLadderService inqPurInquiryQuotationLadderService;
    @Resource
    private InqPurInquiryQuotationPackageService inqPurInquiryQuotationPackageService;
    @Resource
    private InqQuotationHistoryService inqQuotationHistoryService;
    @Resource
    private InqPurInquiryPartialService inqPurInquiryPartialService;
    @Resource
    private InqInquiryMessageCountService inqInquiryMessageCountService;
    @Resource
    private InqPurInquiryImportExportService inqPurInquiryImportExportService;

    /**
     * 异步导入报价，任务内重新校验单据和权限。
     *
     * @param inquiryId 采购单主键
     * @param file      导入文件
     * @return 导入进度
     * @throws IOException 文件读取失败
     */
    @PostMapping("quotation/import/{inquiryId}")
    @ApiOperation(value = "采购询价单-导入")
    public BaseResult<ImportProcess> importQuotationList(@PathVariable("inquiryId") Long inquiryId,
                                                         @RequestParam("file") MultipartFile file) throws IOException {
        return inqPurInquiryImportExportService.importQuotationList(inquiryId, file);
    }

    @PostMapping("quotation/export")
    @ApiOperation(value = "采购询价单-导出")
    public BaseResult<Object> exportPdQuotationList(@RequestBody InqPurInquiryExportReq req, HttpServletResponse response) throws IOException {
        return inqPurInquiryImportExportService.exportPdQuotationList(req, response);
    }

    /**
     * 触发式保存推荐产品单字段。
     *
     * @param partialVo 单字段保存参数
     * @return 保存结果
     */
    @PostMapping("edit/recommend")
    @SysLog(logType = LogEnumType.UPDATE, value = "采购询价单-触发式单字段保存-推荐产品")
    @ApiOperation("采购询价单-触发式单字段保存-推荐产品")
    public BaseResult<Object> editRecommendProductField(@Validated @RequestBody EditPartialVo partialVo) {
        return inqPurInquiryPartialService.editRecommendProductField(partialVo);
    }

    @ApiOperation("采购询价单-触发式单字段保存-询价产品")
    @PostMapping("edit/product")
    @SysLog(logType = LogEnumType.UPDATE, value = "采购询价单-触发式单字段保存-询价产品")
    public BaseResult<Object> editInquiryProductField(@Validated @RequestBody EditPartialVo partialVo) {
        return inqPurInquiryPartialService.editInquiryProductField(partialVo);
    }

    @ApiOperation("采购询价单-触发式单字段保存-报价信息")
    @PostMapping("edit/quotation")
    @SysLog(logType = LogEnumType.UPDATE, value = "采购询价单-触发式单字段保存-报价信息")
    public BaseResult<Object> editQuotationField(@Validated @RequestBody EditPartialVo partialVo) {
        return inqPurInquiryPartialService.editQuotationField(partialVo);
    }

    @GetMapping("/edit/quotation/recommendCheck/{quotationId}")
    @SysLog(logType = LogEnumType.QUERY, value = "采购询价单-推荐报价校验")
    @ApiOperation("采购询价单-推荐报价校验")
    public BaseResult<Object> recommendQuotationCheck(
            @PathVariable("quotationId") Long quotationId) {
        return inqPurInquiryPartialService.recommendQuotationCheck(quotationId);
    }

    @GetMapping("/edit/quotation/recommend/{quotationId}")
    @SysLog(logType = LogEnumType.UPDATE, value = "采购询价单-推荐报价")
    @ApiOperation("采购询价单-推荐报价")
    public BaseResult<Object> recommendQuotation(
            @PathVariable("quotationId") Long quotationId) {
        return inqPurInquiryPartialService.recommendQuotation(quotationId);
    }

    @PostMapping("/quotation")
    @ApiOperation("采购询价单-报价")
    @SysLog(logType = LogEnumType.UPDATE, value = "采购询价单-报价")
    public BaseResult<Object> quotation(@RequestBody InqPurInquiryQuotaReqVo reqVo) {
        return inqPurInquirySheetService.quotation(reqVo);
    }

    @GetMapping("/quotationPds/{id}/{isSelf}")
    @ApiOperation("采购询价单-报价产品弹窗")
    @SysLog(logType = LogEnumType.QUERY, value = "采购询价单-报价产品弹窗")
    public BaseResult<List<InqPurInquiryProductDetailRespVo>> quotationPds(@PathVariable("id") Long id,
                                                                           @PathVariable("isSelf") Boolean isSelf) {
        return inqPurInquirySheetService.quotationPds(id, isSelf);
    }

    @PostMapping("/edit/participants")
    @SysLog(logType = LogEnumType.UPDATE, value = "采购询价单-修改参与人")
    @ApiOperation("采购询价单-修改参与人")
    public BaseResult<Object> editParticipants(@RequestBody InqPurInquiryPersonReqVo reqVo) {
        return inqPurInquirySheetService.editParticipants(reqVo);
    }

    @PostMapping("/edit/preparedBy")
    @SysLog(logType = LogEnumType.UPDATE, value = "采购询价单-修改制单人")
    @ApiOperation("采购询价单-修改制单人")
    public BaseResult<Object> editPreparedBy(@Validated @RequestBody InqPurInquiryPreparedByReqVo reqVo) {
        inqPurInquiryPersonalService.editPreparedBy(reqVo);
        return BaseResult.ofSuccess();
    }

    @GetMapping("/product/recommend/{inquiryId}/{inquiryProductId}")
    @SysLog(logType = LogEnumType.INSERT, value = "采购询价单-推荐产品")
    @ApiOperation("采购询价单-推荐产品")
    public BaseResult<InqPurInquiryProductSpuRecommend> recommendProducts(@PathVariable("inquiryId") Long inquiryId,
                                                                          @PathVariable("inquiryProductId")
                                                                          Long inquiryProductId) {
        return inqPurInquirySheetService.recommendProducts(inquiryId, inquiryProductId);
    }

    @GetMapping("/product/recommend/delete/{id}")
    @SysLog(logType = LogEnumType.DEL, value = "采购询价单-删除推荐产品")
    @ApiOperation("采购询价单-删除推荐产品")
    public BaseResult<Object> deleteRecommendProducts(@PathVariable("id") Long id) {
        return inqPurInquirySheetService.deleteRecommendProducts(id);
    }

    @GetMapping("/product/recommend/quotation/delete/{quotationId}")
    @SysLog(logType = LogEnumType.DEL, value = "采购询价单-删除推荐产品的报价信息")
    @ApiOperation("采购询价单-删除推荐产品的报价信息")
    public BaseResult<Object> deleteRecommendQuotation(@PathVariable("quotationId") Long quotationId) {
        return inqPurInquirySheetService.deleteQuotation(quotationId);
    }

    @GetMapping("/product/quotation/delete/{quotationId}")
    @SysLog(logType = LogEnumType.DEL, value = "采购询价单-删除询价产品的报价信息")
    @ApiOperation("采购询价单-删除询价产品的报价信息")
    public BaseResult<Object> deleteQuotation(@PathVariable("quotationId") Long quotationId) {
        return inqPurInquirySheetService.deleteQuotation(quotationId);
    }

    @GetMapping("/product/quotation/add/{inquiryId}/{pdInfoId}")
    @SysLog(logType = LogEnumType.INSERT, value = "采购询价单-新增询价产品报价信息")
    @ApiOperation("采购询价单-新增询价产品报价信息")
    public BaseResult<InqPurInquiryProductQuotation> addQuotation(@PathVariable("inquiryId") Long inquiryId,
                                                                  @PathVariable("pdInfoId")
                                                                  Long pdInfoId) {
        return inqPurInquirySheetService.addQuotation(inquiryId, pdInfoId, 0);
    }

    @PostMapping("/product/quotation/add")
    @SysLog(logType = LogEnumType.INSERT, value = "采购询价单-新增报价行并保存报价信息")
    @ApiOperation("采购询价单-新增报价行并保存报价信息")
    public BaseResult<InqPurInquiryProductQuotation> addQuotationWithData(
            @Validated @RequestBody InqPurInquiryQuotationAddReqVo reqVo) {
        return inqPurInquirySheetService.addQuotationWithData(reqVo);
    }

    @GetMapping("/product/recommend/quotation/add/{inquiryId}/{pdInfoId}")
    @SysLog(logType = LogEnumType.INSERT, value = "采购询价单-新增推荐产品报价信息")
    @ApiOperation("采购询价单-新增推荐产品报价信息")
    public BaseResult<InqPurInquiryProductQuotation> addRecommendQuotation(@PathVariable("inquiryId") Long inquiryId,
                                                                           @PathVariable("pdInfoId")
                                                                           Long pdInfoId) {
        return inqPurInquirySheetService.addQuotation(inquiryId, pdInfoId, 1);
    }

    @PostMapping("/page")
    @ApiOperation("采购询价单-列表分页查询")
    public BaseResult<Page<InqPurInquirySheetPageRespVo>> pageQuery(@RequestBody InqPurInquirySheetQueryVo queryVO) {
        return BaseResult.ofSuccess(inqPurInquiryQueryService.pageQuery(queryVO));
    }

    @PostMapping("/funnelResponsible")
    @ApiOperation("采购询价单列表-负责人漏斗")
    public BaseResult<Page<SysUserListVo>> funnelResponsible(@RequestBody InqPurInquirySheetQueryVo queryVO) {
        return BaseResult.ofSuccess(inqPurInquiryQueryService.funnelResponsible(queryVO));
    }

    @PostMapping("/funnelPreparedBy")
    @ApiOperation("采购询价单列表-制单人漏斗")
    public BaseResult<Page<SysUserListVo>> funnelPreparedBy(@RequestBody InqPurInquirySheetQueryVo queryVO) {
        return BaseResult.ofSuccess(inqPurInquiryQueryService.funnelPreparedBy(queryVO));
    }

    @PostMapping("/funnelParticipants")
    @ApiOperation("采购询价单列表-参与人漏斗")
    public BaseResult<Page<SysUserListVo>> funnelParticipants(@RequestBody InqPurInquirySheetQueryVo queryVO) {
        return BaseResult.ofSuccess(inqPurInquiryQueryService.funnelParticipants(queryVO));
    }

    @PostMapping("/funnelSaleInquirers")
    @ApiOperation("采购询价单列表-销售询价人漏斗")
    public BaseResult<Page<SysUserListVo>> funnelSaleInquirers(@RequestBody InqPurInquirySheetQueryVo queryVO) {
        return BaseResult.ofSuccess(inqPurInquiryQueryService.funnelSaleInquirers(queryVO));
    }

    @GetMapping("/unReadMessage/clear/{id}")
    @ApiOperation("采购询价单-未读消息清空")
    public BaseResult<InqPurInquirySheet> unreadMessageClear(@PathVariable("id") Long id) {
        return inqInquiryMessageCountService.unreadMessageClear(id);
    }

    /**
     * 按实际可见权限读取采购询价详情。
     *
     * @param id 采购询价单主键
     * @return 精简详情及当前版本
     */
    @GetMapping("/detail/{id}")
    @ApiOperation("采购询价单-详情查询")
    public BaseResult<InqPurInquiryDetailRespVo> detail(@PathVariable("id") Long id) {
        return inqPurInquiryQueryService.detail(id);
    }

    @ApiOperation("基础信息详情获取校验")
    @GetMapping("detail/bool/{purInquiryId}")
    public BaseResult<Boolean> getInqSaleInquiryDetailBool(@PathVariable("purInquiryId") Long purInquiryId) {
        return inqPurInquiryQueryService.getPurInquiryDetailBool(purInquiryId);
    }

    @GetMapping("/quotation/count/{id}")
    @ApiOperation("采购询价单-三点数量:1阶梯价、2包装、3附件")
    public BaseResult<List<TypeCountPair>> quotationCount(@PathVariable("id") Long id) {
        return inqPurInquiryQueryService.quotationCount(id);
    }

    @PostMapping("/group/{id}")
    @ApiOperation("采购询价单-询价产品数量分组")
    public BaseResult<List<TypeCountPair>> inquiryProductsSum(@PathVariable Long id) {
        return inqPurInquiryProductSpuService.inquiryProductsSum(id);
    }

    @PostMapping("/products")
    @ApiOperation("采购询价单-询价产品查询")
    public BaseResult<Page<InqPurInquiryProductDetailRespVo>> inquiryProducts(@RequestBody InqPurInquiryProductQueryVo reqVo) {
        return BaseResult.ofSuccess(inqPurInquiryProductSpuService.purInquiryProductPage(reqVo));
    }

    @GetMapping("/ladder/{skuPdId}")
    @ApiOperation("(9月份询价新)采购询价单-查询报价信息关联sku的产品档案阶梯价(pd_price_sku)")
    public BaseResult<List<PdPriceSku>> ladder(@PathVariable("skuPdId") Long skuPdId) {
        return inqPurInquiryQuotationLadderService.getLadderPrice(skuPdId);
    }

    @PostMapping("/ladder/save")
    @ApiOperation("(9月份询价新)采购询价单保存阶梯价")
    public BaseResult<Object> saveLadderPrice(@Validated @RequestBody InqPurInquiryLadderPriceSaveReqVo reqVo) {
        return inqPurInquiryQuotationLadderService.saveOrUpdateLadderPrice(reqVo);
    }

    @GetMapping("/package/{skuPdId}")
    @ApiOperation("(9月份询价新)采购询价单-查询报价信息关联sku的产品档案包装信息(pd_package)")
    public BaseResult<List<PdPackage>> packages(@PathVariable("skuPdId") Long skuPdId) {
        return inqPurInquiryQuotationPackageService.getPackage(skuPdId);
    }

    @PostMapping("/package/save")
    @ApiOperation("(9月份询价新)采购询价单保存包装信息")
    public BaseResult<Object> savePackage(@Validated @RequestBody InqPurInquiryPackageSaveReqVo reqVo) {
        return inqPurInquiryQuotationPackageService.saveOrUpdatePackage(reqVo);
    }

    @PostMapping("/package/print/data/{quotationId}/{packageId}")
    @ApiOperation("(9月份询价新)设置报价行默认打印包装(报价行printPackageId=产品档案包装id)")
    public BaseResult<Object> setPackagePrintData(@PathVariable("quotationId") Long quotationId,
                                                  @PathVariable("packageId") Long packageId) {
        return inqPurInquiryQuotationPackageService.setPackagePrintData(quotationId, packageId);
    }

    @PostMapping("/products/assign/pdList")
    @ApiOperation("采购询价单-分配产品列表")
    public BaseResult<Page<InqPurInquiryProductDetailRespVo>> assignPdList(@RequestBody InqPurInquiryPersonReqVo reqVo) {
        return inqPurInquiryProductSpuService.assignPdList(reqVo);
    }

    @PostMapping("/products/assign/filterPd")
    @ApiOperation("采购询价单-分配产品过滤提示")
    public BaseResult<Object> filterPd(@RequestBody InqPurInquiryPersonReqVo reqVo) {
        return inqPurInquiryProductSpuService.filterPd(reqVo);
    }

    @PostMapping("/products/assign")
    @ApiOperation("采购询价单-分配")
    @SysLog(logType = LogEnumType.UPDATE, value = "采购询价单-分配")
    public BaseResult<Object> assign(@RequestBody List<InqPurInquiryPersonReqVo> reqVos) {
        return inqPurInquiryProductSpuService.assign(reqVos);
    }

    @ApiOperation("产品历史价查询")
    @PostMapping("spu/historical")
    public BaseResult<InquiryProductHistoricalPriceVo> queryHistoricalPrice(@RequestBody BizProductHistoricalPriceReqVo reqVo) {
        return inqPurInquirySheetService.queryHistoricalPrice(reqVo);
    }

    @ApiOperation("产品历史价-制单人漏斗")
    @PostMapping("spu/historical/funnel/user")
    public BaseResult<Page<SysUserListVo>> funnelHistoricalPrepared(@RequestBody BizProductHistoricalPriceReqVo reqVo) {
        return inqPurInquirySheetService.funnelHistoricalPrepared(reqVo);
    }

    @GetMapping("/history/{quotationId}")
    @ApiOperation("采购询价单历史报价查询（包含最新一条，支持数据隔离）")
    public BaseResult<List<InqQuotationHistoryRespVo>> history(@PathVariable("quotationId") Long quotationId) {
        return inqQuotationHistoryService.queryPurHistoryList(quotationId);
    }

    @PostMapping("/products/supplier")
    @ApiOperation("采购询价单-供货商查询（selType=0且无关键词时查关联及相关供货商，其余查全部可见供货商）")
    public BaseResult<Page<SupplierPickVo>> supplier(@RequestBody InqPurInquirySupplierReqVo reqVo) {
        return inqPurInquiryProductSpuService.supplier(reqVo);
    }

    @ApiOperation("采购询价单-快捷建档")
    @PostMapping("/product/quick-create")
    @SysLog(value = "采购询价单快捷建档", logType = LogEnumType.INSERT)
    public BaseResult<InqProductQuickCreateRespVo> quickCreateProduct(
            @Validated @RequestBody InqProductQuickCreateReqVo reqVo) {
        return inqPurInquirySheetService.quickCreateProduct(reqVo);
    }

    @ApiOperation("采购询价单-引用已建档产品")
    @PostMapping("/product/reference")
    @SysLog(value = "采购询价单引用产品", logType = LogEnumType.UPDATE)
    public BaseResult<Void> referenceProduct(
            @RequestParam Long inquiryProductId,
            @RequestParam Long pdId,
            @RequestParam(required = false) Boolean isRecommend) {
        return inqPurInquirySheetService.referenceProduct(inquiryProductId, pdId, isRecommend);
    }

    /**
     * 上传采购询价单产品SKU附件
     *
     * @param spuPdType 产品卡类型枚举值
     * @param fileReq 附件信息
     * @return 操作结果
     */
    @ApiOperation("采购询价单-上传产品图片")
    @PostMapping("/product/uploadImg/{spuPdType}")
    @SysLog(value = "采购询价单-上传产品图片", logType = LogEnumType.INSERT)
    public BaseResult<Object> uploadSpuImg(@PathVariable("spuPdType") Integer spuPdType,
                                           @RequestBody List<BizFileReq> fileReq) {
        return inqPurInquirySheetService.uploadSpuImg(spuPdType, fileReq);
    }

    /**
     * 分页查询采购询价单产品SKU附件
     *
     * @param quotationId 产品quotationId
     * @param pageNum     页码
     * @param pageSize    每页大小
     * @return 附件分页信息
     */
    @ApiOperation("分页查询采购询价单产品SKU附件")
    @PostMapping("/sku/attachment/page/{quotationId}")
    public BaseResult<Page<BizFileResp>> pageSkuAttachment(@PathVariable("quotationId") Long quotationId,
                                                           @RequestParam("pageNum") Integer pageNum,
                                                           @RequestParam("pageSize") Integer pageSize) {
        return inqPurInquirySheetService.pageSkuAttachment(quotationId, pageNum, pageSize);
    }

    /**
     * 上传采购询价单产品SKU附件
     *
     * @param fileReq 附件信息
     * @return 操作结果
     */
    @ApiOperation("上传采购询价单产品SKU附件")
    @PostMapping("/sku/attachment/upload")
    @SysLog(value = "上传采购询价单产品SKU附件", logType = LogEnumType.INSERT)
    public BaseResult<Object> uploadSkuAttachment(@RequestBody List<BizFileReq> fileReq) {
        return inqPurInquirySheetService.uploadSkuAttachment(fileReq);
    }

    /**
     * 删除采购询价单产品SKU附件。
     *
     * @param fileReq 附件信息
     * @return 操作结果
     */
    @ApiOperation("删除采购询价单产品SKU附件")
    @PostMapping("/sku/attachment/delete")
    @SysLog(value = "删除采购询价单产品SKU附件", logType = LogEnumType.DEL)
    public BaseResult<Object> deleteSkuAttachment(@RequestBody List<BizFileReq> fileReq) {
        return inqPurInquirySheetService.deleteSkuAttachment(fileReq);
    }

}
