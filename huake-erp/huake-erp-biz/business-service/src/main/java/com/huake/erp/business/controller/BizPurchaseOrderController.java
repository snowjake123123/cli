package com.huake.erp.business.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.service.BizPurchaseOrderCheckService;
import com.huake.erp.business.service.BizPurchaseOrderImportService;
import com.huake.erp.business.service.BizPurchaseOrderMergeService;
import com.huake.erp.business.service.BizPurchaseOrderService;
import com.huake.erp.business.service.BizPurchaseQueryService;
import com.huake.erp.business.service.PurchaseOrderFunnelService;
import com.huake.erp.business.service.trace.BizPurchaseOrderTraceService;
import com.huake.erp.business.vo.req.BizPurchaseOrderCoordinatorReqVo;
import com.huake.erp.business.vo.req.BizPurchaseOrderFinanceVo;
import com.huake.erp.business.vo.req.BizPurchaseOrderReqVo;
import com.huake.erp.business.vo.req.BizPurchaseOrderVo;
import com.huake.erp.business.vo.req.BizPurchaseSupplierPaymentVo;
import com.huake.erp.business.vo.req.purchase.BizPurchaseOrderDetailReqVo;
import com.huake.erp.business.vo.resp.BizFactoryInvoiceOrderDetailVo;
import com.huake.erp.business.vo.resp.BizPurchaseOrderListVo;
import com.huake.erp.business.vo.resp.BizPurchaseOrderRespVo;
import com.huake.erp.business.vo.resp.trace.BizPurchaseInvoiceVo;
import com.huake.erp.business.vo.resp.trace.BizPurchasePaymentRespVo;
import com.huake.erp.fms.entity.FmsPaymentApplyBillExt;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.SubmitGroup;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.apache.commons.lang3.StringUtils;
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
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * 采购订单信息接口
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-13
 */
@Api(tags = "采购订单信息接口")
@RestController
@RequestMapping(ApiUrlConstant.BIZ + "purchase")
public class BizPurchaseOrderController {

    @Resource
    private BizPurchaseOrderService purchaseOrderService;
    @Resource
    private BizPurchaseQueryService purchaseQueryService;
    @Resource
    private BizPurchaseOrderImportService purchaseOrderImportService;
    @Resource
    private BizPurchaseOrderTraceService purchaseOrderTraceService;
    @Resource
    private PurchaseOrderFunnelService purchaseOrderFunnelService;
    @Resource
    private BizPurchaseOrderCheckService bizPurchaseOrderCheckService;
    @Resource
    private BizPurchaseOrderMergeService purchaseOrderMergeService;

    /**
     * 校验采购订单是否可生成工厂发货单
     *
     * @param purchaseId 采购订单id
     * @return 结果
     */
    @ApiOperation("校验采购订单是否可生成工厂发货单")
    @GetMapping("checkFactoryInvoice")
    public BaseResult<Boolean> checkFactoryInvoice(@RequestParam Long purchaseId) {
        return purchaseOrderService.checkFactoryInvoice(purchaseId);
    }

    /**
     * 生成工厂发货单
     *
     * @param purchaseId 采购订单id
     * @return 结果
     */
    @ApiOperation("生成工厂发货单临时数据")
    @GetMapping("generateFactoryInvoice")
    public BaseResult<BizFactoryInvoiceOrderDetailVo> generateFactoryInvoice(@RequestParam Long purchaseId) {
        return purchaseOrderService.generateFactoryInvoice(purchaseId);
    }

    /**
     * 采购订单导入
     *
     * @param file 文件
     * @return 导入结果
     */
    @ApiOperation("采购订单导入")
    @PostMapping("import")
    public BaseResult<Object> importFile(@RequestParam("file") MultipartFile file) {
        return purchaseOrderImportService.excelImport(file);
    }

    /**
     * 采购订单数据导出
     */
    @ApiOperation("采购订单数据导出")
    @PostMapping("export")
    public void export(@RequestBody BizPurchaseOrderReqVo orderSelVo, HttpServletResponse response) {
        purchaseOrderImportService.export(orderSelVo, response);
    }

    /**
     * 新增采购订单信息
     *
     * @param purchaseOrderVo 采购订单信息接收实体类
     * @return 是否成功
     */
    @ApiOperation("新增采购订单信息")
    @PostMapping("/insert")
    @SysLog(value = "新增采购订单信息", logType = LogEnumType.INSERT)
    public BaseResult<Long> insert(@RequestBody @Validated BizPurchaseOrderVo purchaseOrderVo) {
        return purchaseOrderService.save(purchaseOrderVo);
    }

    /**
     * 删除采购订单信息
     *
     * @param ids 采购订单id集合
     * @return 是否成功
     */
    @ApiOperation("删除采购订单信息")
    @PostMapping("/delete")
    @SysLog(value = "删除采购订单信息", logType = LogEnumType.DEL)
    public BaseResult<String> delete(@RequestBody List<Long> ids) {
        return purchaseOrderService.remove(ids);
    }

    /**
     * 修改采购订单信息
     *
     * @param id              采购订单id
     * @param purchaseOrderVo 采购订单信息接收实体类
     * @return 是否成功
     */
    @ApiOperation("修改采购订单信息")
    @PostMapping("/edit/{id}")
    @SysLog(value = "修改采购订单信息", logType = LogEnumType.UPDATE)
    public BaseResult<Long> update(@PathVariable("id") Long id,
                                   @RequestBody @Validated BizPurchaseOrderVo purchaseOrderVo) {
        return purchaseOrderService.edit(id, purchaseOrderVo);
    }

    /**
     * 采购订单列表
     *
     * @param orderReqVo 查询条件对象
     * @return 采购订单列表
     */
    @ApiOperation("列表")
    @PostMapping("/list")
    public BaseResult<Page<BizPurchaseOrderListVo>> getList(@RequestBody BizPurchaseOrderReqVo orderReqVo) {
        return purchaseQueryService.getList(orderReqVo);
    }

    /**
     * 发起审批
     *
     * @param purchaseOrderVo 采购订单提交实体类
     * @return 提交审核的单据数量
     */
    @ApiOperation("发起审批")
    @PostMapping("/approve/{id}")
    @SysLog(value = "发起审批", logType = LogEnumType.UPDATE)
    public BaseResult<Object> approve(@PathVariable("id") Long id,
                                      @RequestBody @Validated({SubmitGroup.class}) BizPurchaseOrderVo purchaseOrderVo) {
        return purchaseOrderService.approve(id, purchaseOrderVo);
    }

    /**
     * 提交采购订单
     *
     * @param purchaseOrderVo 采购订单提交实体类
     * @return 提交审核的单据数量
     */
    @ApiOperation("提交采购订单")
    @PostMapping("/submit/{id}")
    @SysLog(value = "提交采购订单", logType = LogEnumType.UPDATE)
    public BaseResult<Long> submit(@PathVariable("id") Long id,
                                   @RequestBody @Validated({SubmitGroup.class}) BizPurchaseOrderVo purchaseOrderVo) {
        return purchaseOrderService.submit(id, purchaseOrderVo);
    }

    /**
     * 取消审核
     *
     * @param id 采购订单id
     * @return 是否成功
     */
    @ApiOperation("取消审核")
    @PostMapping("/cancel/{id}")
    @SysLog(value = "取消审核", logType = LogEnumType.UPDATE)
    public BaseResult<Object> cancelApproval(@PathVariable("id") Long id) {
        return purchaseOrderService.cancelApproval(id);
    }

    /**
     * 查询采购订单详细信息
     *
     * @param id 采购订单id
     * @return 采购订单详细信息
     */
    @ApiOperation("查询采购订单详细信息")
    @PostMapping("/get/{id}")
    public BaseResult<BizPurchaseOrderRespVo> findById(@PathVariable("id") Long id) {
        return purchaseQueryService.findById(id);
    }

    /**
     * 查询采购订单详细信息（支持版本选择）
     *
     * @param reqVo 查询请求参数（id + 可选 version）
     * @return 采购订单详细信息
     */
    @ApiOperation("查询采购订单详细信息")
    @PostMapping("/get")
    public BaseResult<BizPurchaseOrderRespVo> findById(@Validated @RequestBody BizPurchaseOrderDetailReqVo reqVo) {
        return purchaseQueryService.findByIdWithVersion(reqVo.getId(), reqVo.getVersion());
    }


    /**
     * 获取所有制单人信息
     *
     * @return 制单人信息
     */
    @ApiOperation("获取所有制单人信息")
    @PostMapping("/creators")
    public BaseResult<List<SysUser>> getPreparedBy(@RequestBody BizPurchaseOrderReqVo orderReqVo) {
        return purchaseOrderFunnelService.getPreparedBy(orderReqVo);
    }

    @ApiOperation("获取所有采购部门漏斗数据")
    @PostMapping("/depts")
    public BaseResult<List<SysDept>> getDepts(@RequestBody BizPurchaseOrderReqVo orderReqVo) {
        return purchaseOrderFunnelService.getDepts(orderReqVo);
    }

    @ApiOperation("获取所有创建人信息")
    @PostMapping("/founder")
    public BaseResult<List<SysUser>> getFounder(@RequestBody BizPurchaseOrderReqVo orderReqVo) {
        return purchaseOrderFunnelService.getFounder(orderReqVo);
    }

    @ApiOperation("获取所有协作人信息")
    @PostMapping("/cooperation")
    public BaseResult<List<SysUser>> getCooperation(@RequestBody BizPurchaseOrderReqVo orderReqVo) {
        return purchaseOrderFunnelService.getCooperation(orderReqVo);
    }

    @ApiOperation("跟单人列表")
    @PostMapping("/follower")
    public BaseResult<Page<SysUser>> follower(@RequestBody BizPurchaseOrderReqVo reqVo) {
        return purchaseOrderFunnelService.follower(reqVo);
    }

    @ApiOperation("获取所有供货商分管人信息")
    @PostMapping("/supplier/charge/user")
    public BaseResult<List<SysUser>> getSupplierChargeUser(@RequestBody BizPurchaseOrderReqVo orderReqVo) {
        return purchaseOrderFunnelService.getSupplierChargeUser(orderReqVo);
    }

    /**
     * 生成付款申请单接口
     *
     * @param ids 采购订单id集合
     * @return 是否成功
     */
    @ApiOperation("生成付款申请单接口")
    @PostMapping("/generate/payment_apply/{mergeFlag}")
    @SysLog(value = "生成付款申请单接口", logType = LogEnumType.INSERT)
    public BaseResult<FmsPaymentApplyBillExt> generatePaymentApplyBill(@PathVariable("mergeFlag") Boolean mergeFlag,
                                                                       @RequestBody List<Long> ids) {
        return purchaseOrderService.generatePaymentApplyBill(mergeFlag, ids);
    }

    /**
     * 合并采购预览
     *
     * @param ids 采购订单id集合
     * @return 是否成功
     */
    @ApiOperation("合并采购预览")
    @PostMapping("/merge")
    public BaseResult<BizPurchaseOrderRespVo> merge(@RequestBody List<Long> ids) {
        return purchaseOrderMergeService.merge(ids);
    }

    /**
     * 合并校验
     *
     * @param ids 采购订单id集合
     * @return 是否成功
     */
    @ApiOperation("合并采购校验")
    @PostMapping("/verify_merge")
    public BaseResult<Object> mergeVerify(@RequestBody List<Long> ids) {
        return bizPurchaseOrderCheckService.verifyMerge(ids);
    }

    /**
     * 取消合并校验
     *
     * @param id 合并采购母单id
     * @return 校验结果，校验通过返回 success，否则返回对应错误信息
     */
    @ApiOperation("取消合并采购订单校验")
    @PostMapping("/verify_unmerge/{id}")
    public BaseResult<Object> unmergeVerify(@PathVariable("id") Long id) {
        return purchaseOrderMergeService.checkUnmerge(id);
    }

    /**
     * 取消合并采购订单
     *
     * @param id 合并采购母单id
     * @return 是否成功
     */
    @ApiOperation("取消合并采购订单")
    @PostMapping("/unmerge/{id}")
    @SysLog(value = "取消合并采购订单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> unmerge(@PathVariable("id") Long id) {
        return purchaseOrderMergeService.unmerge(id);
    }

    /**
     * 获取IP地址
     *
     * @return ip地址
     */
    @ApiOperation("获取IP地址")
    @GetMapping("/get/ip")
    public BaseResult<String> getIpAddr(HttpServletRequest httpRequest) {
        String ipAddr = purchaseOrderService.getIpAddr(httpRequest);
        return StringUtils.isBlank(ipAddr) ? BaseResult.ofSuccess() : BaseResult.ofSuccess(ipAddr);
    }

    /**
     * 通过供货商获取付款方式
     *
     * @return 采购订单供货商付款Vo
     */
    @ApiOperation("通过供货商获取付款方式")
    @GetMapping("/getSupplierPayment")
    public BaseResult<BizPurchaseOrderFinanceVo> getSupplierPayment(BizPurchaseSupplierPaymentVo supplierPaymentVo) {
        return purchaseOrderService.getSupplierPayment(supplierPaymentVo);
    }

    /**
     * 获取采购订单的订单追踪中的付款信息
     *
     * @param purchaseId 采购订单id
     * @return {@link BaseResult }<{@link BizPurchasePaymentRespVo }>
     */
    @ApiOperation("获取采购订单的订单追踪中的付款信息")
    @GetMapping("/getPurchasePaymentTrace/{purchaseId}")
    public BaseResult<BizPurchasePaymentRespVo> getPurchasePaymentTrace(@PathVariable("purchaseId") Long purchaseId) {
        return purchaseOrderTraceService.getPurchasePaymentTrace(purchaseId);
    }

    @ApiOperation("获取采购订单的订单追踪中的发票信息")
    @GetMapping("/getPurchaseInvoiceTrace/{purchaseId}")
    public BaseResult<BizPurchaseInvoiceVo> getPurchaseInvoiceTrace(@PathVariable("purchaseId") Long purchaseId) {
        return purchaseOrderTraceService.getPurchaseInvoiceTrace(purchaseId);
    }

    @ApiOperation("采购订单协调人调整")
    @PostMapping("/update/coordinator")
    @SysLog(value = "采购订单协调人调整", logType = LogEnumType.UPDATE)
    public BaseResult<Object> updateBatchCoordinator(@RequestBody BizPurchaseOrderCoordinatorReqVo reqVo) {
        return purchaseOrderService.updateBatchCoordinator(reqVo);
    }

    @PostMapping("/uploadFile")
    @ApiOperation(value = "采购订单-上传附件")
    @SysLog(value = "采购订单-上传附件上传附件", logType = LogEnumType.INSERT)
    public BaseResult<List<BizFileResp>> uploadFile(@RequestBody List<BizFileReq> fileReq) {
        return purchaseOrderService.uploadFile(fileReq);
    }

    @PostMapping("/deleteFile")
    @ApiOperation(value = "采购订单-上传附件删除附件")
    @SysLog(value = "采购订单-上传附件删除附件", logType = LogEnumType.DEL)
    public BaseResult<String> deleteFile(@RequestBody List<BizFileReq> fileReq) {
        return purchaseOrderService.deleteFile(fileReq);
    }

    @ApiOperation("标记重点")
    @PostMapping("/mark/keyPoint/{id}")
    @SysLog(value = "标记重点", logType = LogEnumType.UPDATE)
    public BaseResult<Object> markKeyPoint(@PathVariable("id") Long id) {
        return purchaseOrderService.markKeyPoint(id);
    }

    @ApiOperation("取消标记重点")
    @PostMapping("/unmark/keyPoint/{id}")
    @SysLog(value = "取消标记重点", logType = LogEnumType.UPDATE)
    public BaseResult<Object> unmarkKeyPoint(@PathVariable("id") Long id) {
        return purchaseOrderService.unmarkKeyPoint(id);
    }

}
