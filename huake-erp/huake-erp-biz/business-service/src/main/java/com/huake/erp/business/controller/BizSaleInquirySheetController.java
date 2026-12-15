package com.huake.erp.business.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizInquiryResult;
import com.huake.erp.business.entity.BizSaleInquiryProduct;
import com.huake.erp.business.entity.purchase.BizPurInquirySheet;
import com.huake.erp.business.service.BizSaleInquirySheetService;
import com.huake.erp.business.vo.req.BizSaleInquiryCoordinatorReqVo;
import com.huake.erp.business.vo.req.BizSaleInquirySheetReqVo;
import com.huake.erp.business.vo.req.BizSaleInquirySheetVO;
import com.huake.erp.business.vo.req.sale.BizSaleInquiryAgainReqVO;
import com.huake.erp.business.vo.resp.BizGenerateSaleQuotationVo;
import com.huake.erp.business.vo.resp.BizInquiryResultRespVO;
import com.huake.erp.business.vo.resp.BizSaleInquirySheetAuthorityRespVo;
import com.huake.erp.business.vo.resp.BizSaleInquirySheetPageVO;
import com.huake.erp.business.vo.resp.BizSaleInquirySheetRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.PageVO;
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

import javax.annotation.Resource;
import java.util.List;

/**
 * 销售询价单控制层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-23
 */
@Api(tags = "销售询价单控制层")
@RestController
@RequestMapping(ApiUrlConstant.BIZ + "inquiry")
public class BizSaleInquirySheetController {

    @Resource
    private BizSaleInquirySheetService saleInquirySheetService;


    /**
     * 新增销售询价单
     *
     * @param inquirySheetVo 销售询价单信息
     * @return 是否成功
     */
    @ApiOperation("新增销售询价单")
    @PostMapping("/insert")
    @SysLog(value = "新增销售询价单", logType = LogEnumType.INSERT)
    public BaseResult<Long> insert(@Validated @RequestBody BizSaleInquirySheetVO inquirySheetVo) {
        return saleInquirySheetService.save(inquirySheetVo);
    }

    /**
     * 删除销售询价单
     *
     * @param ids 销售询价单id集合
     * @return 是否成功
     */
    @ApiOperation("删除销售询价单")
    @PostMapping("/delete")
    @SysLog(value = "删除销售询价单", logType = LogEnumType.DEL)
    public BaseResult<String> delete(@RequestBody List<Long> ids) {
        return saleInquirySheetService.delete(ids);
    }

    /**
     * 删除前置校验
     *
     * @param ids 销售询价单id集合
     * @return 是否成功
     */
    @ApiOperation("销售询价单-删除前置校验")
    @PostMapping("check/delete")
    public BaseResult<String> checkDelete(@RequestBody List<Long> ids) {
        return saleInquirySheetService.checkDelete(ids);
    }

    /**
     * 修改销售询价单
     *
     * @param id             销售询价单id
     * @param inquirySheetVo 修改参数实体类
     * @return 是否成功
     */
    @ApiOperation("修改销售询价单")
    @PostMapping("/edit/{id}")
    @SysLog(value = "修改销售询价单", logType = LogEnumType.UPDATE)
    public BaseResult<Long> update(@PathVariable("id") Long id, @RequestBody BizSaleInquirySheetVO inquirySheetVo) {
        return saleInquirySheetService.edit(id, inquirySheetVo);
    }

    /**
     * 列表
     *
     * @param sheetReqVo 查询参数包装类
     * @return 销售询价单列表
     */
    @ApiOperation("列表")
    @PostMapping("/list")
    public BaseResult<Page<BizSaleInquirySheetPageVO>> findList(@RequestBody BizSaleInquirySheetReqVo sheetReqVo) {
        return saleInquirySheetService.findList(sheetReqVo);
    }


    /**
     * 询价人列表
     *
     * @return 询价人列表
     */
    @ApiOperation("销售询价单-询价人")
    @PostMapping("/enquirers")
    public BaseResult<List<DownListVo>> enquirers(@RequestBody BizSaleInquirySheetReqVo sheetReqVo) {
        return saleInquirySheetService.enquirers(sheetReqVo);
    }

    /**
     * 根据id获取询价单详情
     *
     * @param id 询价单id
     * @return 销售询价单详情信息
     */
    @ApiOperation("根据id获取询价单详情")
    @GetMapping("/get/{id}")
    public BaseResult<BizSaleInquirySheetRespVo> getById(@PathVariable("id") Long id) {
        return saleInquirySheetService.findById(id);
    }

    /**
     * 权限校验接口
     *
     * @return 权限校验接口
     */
    @ApiOperation("权限校验接口")
    @GetMapping("/authority/{id}")
    public BaseResult<BizSaleInquirySheetAuthorityRespVo> currentPersonEditAuthority(@PathVariable("id") Long id) {
        return saleInquirySheetService.currentPersonEditAuthority(id);
    }

    /**
     * 协作人漏斗
     *
     * @return 协作人列表
     */
    @ApiOperation("协作人漏斗")
    @PostMapping("/funnel/cooperation")
    public BaseResult<List<DownListVo>> funnelCooperation(@RequestBody BizSaleInquirySheetReqVo sheetReqVo) {
        return BaseResult.ofSuccess(saleInquirySheetService.funnelCooperation(sheetReqVo));
    }

    /**
     * 创建人漏斗
     *
     * @return 创建人列表
     */
    @ApiOperation("创建人漏斗")
    @PostMapping("/funnel/creator")
    public BaseResult<List<DownListVo>> funnelCreator(@RequestBody BizSaleInquirySheetReqVo sheetReqVo) {
        return BaseResult.ofSuccess(saleInquirySheetService.funnelCreator(sheetReqVo));
    }

    /**
     * 客户分管人漏斗
     *
     * @return 客户分管人列表
     */
    @ApiOperation("客户分管人漏斗")
    @PostMapping("/funnel/customerManager")
    public BaseResult<List<DownListVo>> funnelCustomerManager(@RequestBody BizSaleInquirySheetReqVo sheetReqVo) {
        return BaseResult.ofSuccess(saleInquirySheetService.funnelCustomerManager(sheetReqVo));
    }

    @ApiOperation("销售询价单协调人调整")
    @PostMapping("/update/coordinator")
    @SysLog(value = "销售询价单协调人调整", logType = LogEnumType.UPDATE)
    public BaseResult<Object> updateBatchCoordinator(@RequestBody BizSaleInquiryCoordinatorReqVo reqVo) {
        return saleInquirySheetService.updateBatchCoordinator(reqVo);
    }

    @ApiOperation("撤回")
    @PostMapping("/revocation/{id}")
    @SysLog(value = "撤回", logType = LogEnumType.UPDATE)
    public BaseResult<Object> revocation(@PathVariable("id") Long id) {
        return saleInquirySheetService.revocation(id);
    }

    @ApiOperation("询价")
    @PostMapping("/enquiry")
    @SysLog(value = "询价", logType = LogEnumType.UPDATE)
    public BaseResult<Object> enquiry(@Validated @RequestBody BizSaleInquiryAgainReqVO reqVO) {
        return saleInquirySheetService.enquiry(reqVO);
    }

    @ApiOperation("生成报价单产品选择")
    @PostMapping("/generate/product/option/{id}")
    public BaseResult<List<BizInquiryResultRespVO>> generateQuotationProductOption(@PathVariable("id") Long id) {
        return saleInquirySheetService.generateQuotationProductOption(id);
    }

    /**
     * 生成销售报价单（组装数据）
     *
     * @return 是否成功
     */
    @ApiOperation("生成销售报价单（组装数据）")
    @PostMapping("/gen/sale/quotation")
    public BaseResult<BizGenerateSaleQuotationVo> generationSaleQuotation(@RequestBody List<BizSaleInquiryProduct> inquiryProducts) {
        return saleInquirySheetService.generationSaleQuotation(inquiryProducts);
    }

    @ApiOperation("产品档案查看销售询价单询价结果")
    @PostMapping("/view/result/{id}")
    public BaseResult<List<BizSaleInquiryProduct>> viewProductArchiveInquiryResult(@PathVariable("id") Long id,
                                                                                   @RequestParam("pdId") Long pdId) {
        return saleInquirySheetService.viewProductArchiveInquiryResult(id, pdId);
    }

    /**
     * 销售询价单-查看关联单据按钮
     *
     * @param id 销售询价单ID
     * @return 关联单据列表
     */
    @ApiOperation("销售询价单-查看关联单据按钮")
    @PostMapping("/view/related/{id}")
    public BaseResult<List<BizPurInquirySheet>> viewRelatedOrder(@PathVariable("id") Long id) {
        return saleInquirySheetService.viewRelatedOrder(id);
    }

    /**
     * 列表-查看产品信息按钮
     *
     * @param id 销售询价单ID
     * @return 询价单产品列表
     */
    @ApiOperation("列表-查看产品信息按钮")
    @PostMapping("/view/product/{id}")
    public BaseResult<Page<BizSaleInquiryProduct>> viewInquiryProductInfo(@PathVariable("id") Long id,
                                                                          @RequestBody PageVO pageVO) {
        return saleInquirySheetService.viewInquiryProductInfo(id, pageVO);
    }

    /**
     * 详情-查看历史报价按钮
     *
     * @param id 销售询价单询价产品主键ID
     * @return 询价单产品列表
     */
    @ApiOperation("详情-查看历史报价按钮")
    @PostMapping("/view/history/quotation/{id}/{resultId}")
    public BaseResult<Page<BizInquiryResult>> viewHistoryQuotation(@PathVariable("id") Long id,
                                                                   @PathVariable("resultId") Long resultId,
                                                                   @RequestParam("supplierId") Long supplierId,
                                                                   @RequestBody PageVO pageVO) {
        return saleInquirySheetService.viewHistoryQuotation(id, resultId, supplierId, pageVO);
    }

}
