package com.huake.erp.business.controller.purchase;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizSaleInquirySheet;
import com.huake.erp.business.entity.purchase.BizPurInquiryProductSpu;
import com.huake.erp.business.entity.purchase.BizPurInquirySkuLadderPrice;
import com.huake.erp.business.enums.sale.BizInquiryQuotationStatusEnum;
import com.huake.erp.business.service.purchase.BizPurInquirySheetService;
import com.huake.erp.business.vo.req.BizPurQuotationCoordinatorReqVo;
import com.huake.erp.business.vo.req.purchase.BizPurInquiryLadderPriceReqVO;
import com.huake.erp.business.vo.req.purchase.BizPurInquiryLadderPriceVO;
import com.huake.erp.business.vo.req.purchase.BizPurInquiryQuotedReqVO;
import com.huake.erp.business.vo.req.purchase.BizPurInquirySheetReqVo;
import com.huake.erp.business.vo.req.purchase.BizPurInquirySheetVo;
import com.huake.erp.business.vo.resp.BizSaleInquirySheetAuthorityRespVo;
import com.huake.erp.business.vo.resp.purchase.BizPurInquirySheetPageVo;
import com.huake.erp.business.vo.resp.purchase.BizPurInquirySheetRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.product.entity.PdInfoSpu;
import com.huake.erp.product.vo.req.ProductUpsertSimpleVo;
import com.huake.erp.user.entity.SysUser;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 采购询价单控制层
 *
 * @author xiaokang
 * @since 2025-02-17
 */
@Api(tags = "采购询价单控制层")
@RestController
@RequestMapping(ApiUrlConstant.BIZ + "inquiry/pur")
public class BizPurInquirySheetController {

    @Resource
    private BizPurInquirySheetService purInquirySheetService;


    /**
     * 新增采购询价单
     *
     * @param inquirySheetVo 采购询价单信息
     * @return 是否成功
     */
    @ApiOperation("新增采购询价单")
    @PostMapping("/insert")
    @SysLog(value = "新增采购询价单", logType = LogEnumType.INSERT)
    public BaseResult<Long> insert(@Validated @RequestBody BizPurInquirySheetVo inquirySheetVo) {
        return purInquirySheetService.save(inquirySheetVo, BizInquiryQuotationStatusEnum.NO_QUOTATION.getValue());
    }

    /**
     * 删除采购询价单
     *
     * @param ids 采购询价单id集合
     * @return 是否成功
     */
    @ApiOperation("删除采购询价单")
    @PostMapping("/delete")
    @SysLog(value = "删除采购询价单", logType = LogEnumType.DEL)
    public BaseResult<String> delete(@RequestBody List<Long> ids) {
        return purInquirySheetService.delete(ids);
    }


    /**
     * 修改采购询价单
     *
     * @param id             采购询价单id
     * @param inquirySheetVo 修改参数实体类
     * @return 是否成功
     */
    @ApiOperation("修改采购询价单")
    @PostMapping("/edit/{id}")
    @SysLog(value = "修改采购询价单", logType = LogEnumType.UPDATE)
    public BaseResult<Long> update(@PathVariable("id") Long id, @RequestBody BizPurInquirySheetVo inquirySheetVo) {
        return purInquirySheetService.edit(id, inquirySheetVo, BizInquiryQuotationStatusEnum.NO_QUOTATION.getValue());
    }

    /**
     * 列表
     *
     * @param sheetReqVo 查询参数包装类
     * @return 采购询价单列表
     */
    @ApiOperation("列表")
    @PostMapping("/list")
    public BaseResult<Page<BizPurInquirySheetPageVo>> findList(@RequestBody BizPurInquirySheetReqVo sheetReqVo) {
        return purInquirySheetService.findList(sheetReqVo);
    }

    /**
     * 采购询价单报价
     *
     * @param id 采购询价单id
     * @return 是否成功
     */
    @ApiOperation("采购询价单报价")
    @PostMapping("/quoted/{id}")
    public BaseResult<List<BizPurInquiryProductSpu>> quotedPrice(@PathVariable("id") Long id,
                                                                 @RequestBody BizPurInquiryQuotedReqVO reqVO) {
        return purInquirySheetService.quotedPrice(id, reqVO);
    }


    /**
     * 询价人列表
     *
     * @return 询价人列表
     */
    @ApiOperation("询价人列表")
    @GetMapping("/enquirers")
    public BaseResult<List<SysUser>> enquirers() {
        return purInquirySheetService.enquirers();
    }

    /**
     * 根据id获取询价单详情
     *
     * @param id 询价单id
     * @return 采购询价单详情信息
     */
    @ApiOperation("根据id获取询价单详情")
    @GetMapping("/get/{id}")
    public BaseResult<BizPurInquirySheetRespVo> getById(@PathVariable("id") Long id) {
        return purInquirySheetService.findById(id);
    }

    /**
     * 获取询价单产品列表
     *
     * @param id 询价单id
     * @return 询价单产品列表
     */
    @ApiOperation("获取询价单产品列表")
    @GetMapping("/get/pdList/{id}")
    public BaseResult<List<BizPurInquiryProductSpu>> getPdList(@PathVariable("id") Long id) {
        return BaseResult.ofSuccess(purInquirySheetService.getPdList(id));
    }

    /**
     * 权限校验接口
     *
     * @return 权限校验接口
     */
    @ApiOperation("权限校验接口")
    @GetMapping("/authority/{id}")
    public BaseResult<BizSaleInquirySheetAuthorityRespVo> currentPersonEditAuthority(@PathVariable("id") Long id) {
        return purInquirySheetService.currentPersonEditAuthority(id);
    }

    /**
     * 创建人漏斗
     *
     * @return 创建人列表
     */
    @ApiOperation("创建人漏斗")
    @PostMapping("funnel/creator")
    public BaseResult<List<DownListVo>> funnelCreator(@RequestBody BizPurInquirySheetReqVo sheetReqVo) {
        return purInquirySheetService.funnelCreator(sheetReqVo);
    }

    /**
     * 协作人漏斗
     *
     * @return 协作人列表
     */
    @ApiOperation("协作人漏斗")
    @PostMapping("/funnel/cooperation")
    public BaseResult<List<DownListVo>> funnelCooperation(@RequestBody BizPurInquirySheetReqVo sheetReqVo) {
        return BaseResult.ofSuccess(purInquirySheetService.funnelCooperation(sheetReqVo));
    }

    /**
     * 询价人漏斗
     *
     * @return 客户分管人列表
     */
    @ApiOperation("询价人漏斗")
    @PostMapping("/funnel/enquirers")
    public BaseResult<List<DownListVo>> funnelEnquirers(@RequestBody BizPurInquirySheetReqVo sheetReqVo) {
        return BaseResult.ofSuccess(purInquirySheetService.funnelEnquirers(sheetReqVo));
    }

    @ApiOperation("采购报价单协作人调整")
    @PostMapping("/update/coordinator")
    @SysLog(value = "采购报价单协作人调整", logType = LogEnumType.UPDATE)
    public BaseResult<Object> updateBatchCoordinator(@RequestBody BizPurQuotationCoordinatorReqVo reqVo) {
        return purInquirySheetService.updateBatchCoordinator(reqVo);
    }

    /**
     * 待询价产品选单列表
     *
     * @param sheetReqVo 查询参数包装类
     * @return 待询价产品选单列表
     */
    @ApiOperation("待询价产品选单列表")
    @PostMapping("/select/list")
    public BaseResult<Page<BizPurInquirySheetPageVo>> findSelectList(@RequestBody BizPurInquirySheetReqVo sheetReqVo) {
        return purInquirySheetService.findSelectList(sheetReqVo);
    }

    /**
     * 待询价产品选单列表询价人漏斗
     *
     * @param sheetReqVo 查询参数包装类
     * @return 待询价产品选单列表
     */
    @ApiOperation("待询价产品选单列表询价人漏斗")
    @PostMapping("/select/funnel/enquirers")
    public BaseResult<List<DownListVo>> selectFunnelEnquirers(@RequestBody BizPurInquirySheetReqVo sheetReqVo) {
        return purInquirySheetService.selectFunnelEnquirers(sheetReqVo);
    }

    /**
     * 待询价产品选单列表协作人漏斗
     *
     * @param sheetReqVo 查询参数包装类
     * @return 待询价产品选单列表
     */
    @ApiOperation("待询价产品选单列表协作人漏斗")
    @PostMapping("/select/funnel/cooperation")
    public BaseResult<List<DownListVo>> selectFunnelCoordinator(@RequestBody BizPurInquirySheetReqVo sheetReqVo) {
        return purInquirySheetService.selectFunnelCoordinator(sheetReqVo);
    }

    @ApiOperation("新增修改阶梯报价")
    @PostMapping("/saveOrEdit/ladder/price")
    public BaseResult<Object> saveOrEditLadderPrice(@Validated @RequestBody BizPurInquiryLadderPriceVO ladderPriceVO) {
        return purInquirySheetService.saveOrEditLadderPrice(ladderPriceVO);
    }

    @ApiOperation("查询阶梯报价")
    @PostMapping("/list/ladder/price")
    public BaseResult<List<BizPurInquirySkuLadderPrice>> listLadderPrice(@Validated @RequestBody BizPurInquiryLadderPriceReqVO reqVO) {
        return purInquirySheetService.listLadderPrice(reqVO);
    }

    /**
     * 采购询价单-查看关联单据按钮
     *
     * @param id 销售询价单ID
     * @return 关联单据列表
     */
    @ApiOperation("采购询价单-查看关联单据按钮")
    @PostMapping("/view/related/{id}")
    public BaseResult<List<BizSaleInquirySheet>> viewRelatedOrder(@PathVariable("id") Long id) {
        return purInquirySheetService.viewRelatedOrder(id);
    }

    @ApiOperation("产品建档")
    @PostMapping("/product/create/file")
    public BaseResult<PdInfoSpu> productFileCreate(@Validated @RequestBody ProductUpsertSimpleVo productVo) {
        return BaseResult.ofSuccess(purInquirySheetService.productFileCreate(productVo));
    }
}
