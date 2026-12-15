package com.huake.erp.wms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.SubmitGroup;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.wms.entity.WmsInvoiceProduct;
import com.huake.erp.wms.service.WmsInvoiceQueryService;
import com.huake.erp.wms.service.WmsInvoiceService;
import com.huake.erp.wms.vo.req.WmsInvoiceSaveReq;
import com.huake.erp.wms.vo.req.WmsInvoiceTodoListReq;
import com.huake.erp.wms.vo.req.WmsInvoiceViewSaveReq;
import com.huake.erp.wms.vo.resp.inv.WmsInvoiceDetailResp;
import com.huake.erp.wms.vo.resp.inv.WmsInvoiceTodoListResp;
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
import javax.validation.Valid;
import java.util.List;


/**
 * 出运计划单 控制层
 *
 * @author wangkai
 * @since 2023-04-26
 */
@RestController
@Api(tags = "出运计划单")
@RequestMapping(ApiUrlConstant.WMS + "invoice")
public class WmsInvoiceController {

    @Resource
    private WmsInvoiceService wmsInvoiceService;
    @Resource
    private WmsInvoiceQueryService wmsInvoiceQueryService;

    /**
     * 保存
     *
     * @param saveReq 保存参数
     * @return 结果
     */
    @PostMapping("save")
    @ApiOperation(value = "保存")
    @SysLog(value = "保存", logType = LogEnumType.UPDATE)
    public BaseResult<Object> save(@RequestBody @Validated WmsInvoiceSaveReq saveReq) {
        return this.wmsInvoiceService.save(saveReq);
    }

    /**
     * 提交
     *
     * @param saveReq 提交参数
     * @return 结果
     */
    @PostMapping("submit")
    @ApiOperation(value = "提交")
    @SysLog(value = "提交", logType = LogEnumType.UPDATE)
    public BaseResult<Object> submit(@RequestBody @Validated({SubmitGroup.class}) WmsInvoiceSaveReq saveReq) {
        return this.wmsInvoiceService.submit(saveReq);
    }

    @PostMapping("view/submit")
    @ApiOperation("查看页面提交")
    @SysLog(value = "查看页面提交", logType = LogEnumType.UPDATE)
    public BaseResult<Object> viewSubmit(@RequestBody WmsInvoiceViewSaveReq viewSaveReq) {
        return this.wmsInvoiceService.viewSubmit(viewSaveReq);
    }


    /**
     * 取消提交
     *
     * @param invoiceId 出运计划单ID
     * @return 结果
     */
    @PostMapping("cancel/{invoiceId}")
    @ApiOperation(value = "取消提交")
    @SysLog(value = "取消提交", logType = LogEnumType.UPDATE)
    public BaseResult<Object> cancelSubmit(@PathVariable("invoiceId") Long invoiceId) {
        return this.wmsInvoiceService.cancelSubmit(invoiceId);
    }

    /**
     * 列表查询
     *
     * @param req 查询参数
     * @return 结果
     */
    @PostMapping("list")
    @ApiOperation(value = "分页列表查询")
    public BaseResult<Page<WmsInvoiceTodoListResp>> queryPage(@RequestBody @Valid WmsInvoiceTodoListReq req) {
        return this.wmsInvoiceQueryService.queryPage(req);
    }

    /**
     * 产品信息查询
     *
     * @param invoiceId 出运计划单ID
     * @param pageVO    分页参数
     * @return 结果
     */
    @PostMapping("products/{invoiceId}")
    @ApiOperation(value = "产品信息查询")
    public BaseResult<Page<WmsInvoiceProduct>> queryProducts(@PathVariable("invoiceId") Long invoiceId,
                                                             @RequestBody PageVO pageVO) {
        return this.wmsInvoiceService.queryProducts(invoiceId, pageVO);
    }

    /**
     * 产品信息查询
     *
     * @param invoiceId 出运计划单ID
     * @return 结果
     */
    @GetMapping("products/all/{invoiceId}")
    @ApiOperation(value = "出运计划单所有产品信息")
    public BaseResult<List<WmsInvoiceProduct>> queryProductsAll(@PathVariable("invoiceId") Long invoiceId) {
        return this.wmsInvoiceService.queryProductsAll(invoiceId);
    }

    /**
     * 详情查询
     *
     * @param invoiceId 出运计划单ID
     * @return 结果
     */
    @PostMapping("detail/{invoiceId}")
    @ApiOperation(value = "详情查询")
    public BaseResult<WmsInvoiceDetailResp> queryDetail(@PathVariable("invoiceId") Long invoiceId) {
        return this.wmsInvoiceService.queryDetail(invoiceId);
    }

    /**
     * 运输方案获取
     *
     * @param invoiceId 出运计划单ID
     * @return 结果
     */
    @PostMapping("trans/plan/{invoiceId}")
    @ApiOperation(value = "运输方案获取")
    public BaseResult<BizOrderTransPlanCard> transPlan(@PathVariable("invoiceId") Long invoiceId) {
        return BaseResult.ofSuccess(wmsInvoiceQueryService.getTransPlanByInvoiceId(invoiceId));
    }

    /**
     * 合并
     *
     * @param idList 出运计划单ID集合
     * @return 结果
     */
    @PostMapping("merge")
    @ApiOperation(value = "合并发货")
    @SysLog(value = "合并发货", logType = LogEnumType.UPDATE)
    public BaseResult<WmsInvoiceDetailResp> merge(@RequestBody List<Long> idList) {
        return BaseResult.ofSuccess(wmsInvoiceService.merge(idList));
    }

    /**
     * 合并
     *
     * @param idList 出运计划单ID集合
     * @return 结果
     */
    @PostMapping("merge/product")
    @ApiOperation(value = "合并发货获取产品信息")
    @SysLog(value = "合并发货", logType = LogEnumType.UPDATE)
    public BaseResult<List<WmsInvoiceProduct>> mergeProduct(@RequestBody List<Long> idList) {
        return BaseResult.ofSuccess(wmsInvoiceService.mergeProduct(idList));
    }

    /**
     * 校验是否可以合并发货
     *
     * @param idList 出运计划单ID集合
     * @return 结果
     */
    @PostMapping("merge/check")
    @ApiOperation(value = "判断是否可以合并发货")
    public BaseResult<Boolean> mergeCheck(@RequestBody List<Long> idList) {
        wmsInvoiceService.mergeCheck(idList);
        return BaseResult.ofSuccess(true);
    }

    @PostMapping("exists/split/order/{invoiceId}")
    @ApiOperation("判断本出运计划单是否存在拆分出来的订单")
    public BaseResult<Boolean> existsSplitOrder(@PathVariable("invoiceId") Long invoiceId) {
        return wmsInvoiceQueryService.existsSplitOrder(invoiceId);
    }

    @ApiOperation("跟单人列表")
    @PostMapping("/follower")
    public BaseResult<Page<SysUser>> follower(@RequestBody WmsInvoiceTodoListReq req) {
        return wmsInvoiceQueryService.follower(req);
    }

    @ApiOperation("制单人列表")
    @PostMapping("/creator")
    public BaseResult<Page<SysUser>> creator(@RequestBody WmsInvoiceTodoListReq req) {
        return wmsInvoiceQueryService.creator(req);
    }

}
