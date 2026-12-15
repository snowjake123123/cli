package com.huake.erp.fms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.fms.service.FmsOutputInvoiceService;
import com.huake.erp.fms.vo.req.FmsOutputRelatedSaleOrderFunnelQueryVo;
import com.huake.erp.fms.vo.req.FmsInvoiceStubSelectQueryVo;
import com.huake.erp.fms.vo.req.FmsOutputInvoiceEditConfirmReqVo;
import com.huake.erp.fms.vo.req.FmsOutputInvoiceQueryVo;
import com.huake.erp.fms.vo.req.FmsOutputRelatedSaleCardQueryVo;
import com.huake.erp.fms.vo.req.FmsOutputRelatedSaleOrderQueryVo;
import com.huake.erp.fms.vo.resp.FmsInvoiceStubSelectRespVo;
import com.huake.erp.fms.vo.resp.FmsOutputInvoiceEditDetailResp;
import com.huake.erp.fms.vo.resp.FmsOutputInvoicePageVo;
import com.huake.erp.fms.vo.resp.FmsOutputInvoiceRelCardEditVo;
import com.huake.erp.fms.vo.resp.FmsOutputInvoiceStubEditVo;
import com.huake.erp.fms.vo.resp.FmsOutputInvoiceViewDetailResp;
import com.huake.erp.fms.vo.resp.FmsOutputRelatedDocsEditVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.user.entity.SysUser;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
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
 * 销项发票(FmsOutputInvoice)表控制层
 *
 * @author jiangzc
 * @since 2023-06-15
 */
@RestController
@Api(tags = "销项发票管理")
@RequestMapping(ApiUrlConstant.FMS + "output/invoice")
public class FmsOutputInvoiceController {

    @Resource
    private FmsOutputInvoiceService fmsOutputInvoiceService;

    /**
     * 查询待开票销项发票分页列表
     *
     * @param queryReq 筛选条件
     * @return 查询结果
     */
    @PostMapping("/page")
    @ApiOperation(value = "查询销项发票分页列表")
    public BaseResult<Page<FmsOutputInvoicePageVo>> getInvoicePage(@RequestBody @Validated
                                                                   FmsOutputInvoiceQueryVo queryReq) {
        return fmsOutputInvoiceService.getInvoicePage(queryReq);
    }

    /**
     * 制单人列表
     *
     * @return 制单人列表
     */
    @ApiOperation("制单人漏斗列表")
    @PostMapping("/funnel/creators")
    public BaseResult<Page<SysUser>> creatorsFunnel(@RequestBody FmsOutputInvoiceQueryVo queryReq) {
        return fmsOutputInvoiceService.creatorsFunnel(queryReq);
    }

    /**
     * @return 制单人列表
     */
    @ApiOperation("客户漏斗列表")
    @PostMapping("/funnel/customers")
    public BaseResult<Page<DownListVo>> customersFunnel(@RequestBody FmsOutputInvoiceQueryVo queryReq) {
        return fmsOutputInvoiceService.customersFunnel(queryReq);
    }

    /**
     * @return 制单人列表
     */
    @ApiOperation("订单币别")
    @PostMapping("/funnel/currencies")
    public BaseResult<Page<String>> currenciesFunnel(@RequestBody FmsOutputInvoiceQueryVo queryReq) {
        return fmsOutputInvoiceService.currenciesFunnel(queryReq);
    }


    /**
     * 制单人列表
     *
     * @return 制单人列表
     */
    @ApiOperation("开票人漏斗列表")
    @PostMapping("/funnel/invoiceBys")
    public BaseResult<Page<DownListVo>> sourceInvoiceBy(@RequestBody FmsOutputInvoiceQueryVo queryReq) {
        return fmsOutputInvoiceService.sourceInvoiceBy(queryReq);
    }

    /**
     * 加急
     *
     * @param invoiceIdList 销项发票ids
     * @return 销项发票详情对象
     */
    @ApiOperation("加急")
    @PostMapping("urgent")
    public BaseResult<Boolean> urgent(@RequestBody @NotEmpty(message = "请选择单据") List<Long> invoiceIdList) {
        return fmsOutputInvoiceService.urgent(invoiceIdList);
    }

    /**
     * 取消加急
     *
     * @param invoiceId 销项发票ids
     * @return 销项发票详情对象
     */
    @ApiOperation("取消加急")
    @PostMapping("urgent/cancel/{invoiceId}")
    public BaseResult<Boolean> cancelUrgent(@PathVariable("invoiceId") Long invoiceId) {
        return fmsOutputInvoiceService.cancelUrgent(invoiceId);
    }


    /**
     * 销项发票详情
     *
     * @param invoiceId 销项发票id
     * @return 销项发票详情对象
     */
    @ApiOperation("获取销项发票查看详情")
    @GetMapping("detail/view/{id}")
    public BaseResult<FmsOutputInvoiceViewDetailResp> viewDetail(@PathVariable("id") Long invoiceId) {
        return fmsOutputInvoiceService.viewDetail(invoiceId);
    }

    /**
     * 销项发票详情
     *
     * @param invoiceIdList 销项发票id
     * @return 销项发票详情对象
     */
    @ApiOperation("获取销项发票编辑详情前置校验")
    @PostMapping("detail/edit/check")
    public BaseResult<Boolean> editDetailCheck(@RequestBody List<Long> invoiceIdList) {
        return fmsOutputInvoiceService.editDetailBeforeCheck(invoiceIdList);
    }

    /**
     * 销项发票详情
     * 该接口用于获取销项发票的编辑详情信息
     *
     * @param invoiceIdList 销项发票id列表，用于查询对应的发票详情
     * @return 销项发票详情对象
     */
    @ApiOperation("获取销项发票编辑详情")
    @PostMapping("detail/edit")
    public BaseResult<FmsOutputInvoiceEditDetailResp> editDetail(@RequestBody List<Long> invoiceIdList) {
        return fmsOutputInvoiceService.editDetail(invoiceIdList);  // 调用服务层的editDetail方法，传入invoiceIdList参数并返回结果
    }

    /**
     * 获取币别下拉列表（实时，用于相关单据弹窗漏斗）
     */
    @PostMapping("detail/edit/funnel/currency")
    @ApiOperation(value = "获取订单币别下拉选项", notes = "弹窗筛选币别下拉数据源，租户隔离，去重")
    public BaseResult<Page<DownListVo>> getOrderCurrencyDownList(@RequestBody FmsOutputRelatedSaleOrderFunnelQueryVo queryVo) {
        return fmsOutputInvoiceService.getOrderCurrencyDownList(queryVo);
    }

    @ApiOperation("获取销项发票相关单据列表")
    @PostMapping("detail/edit/relSaleOrders")
    public BaseResult<List<FmsOutputRelatedDocsEditVo>> queryRelSaleOrderList(@RequestBody FmsOutputRelatedSaleOrderQueryVo queryVo) {
        return fmsOutputInvoiceService.queryRelSaleOrderList(queryVo);
    }


    @ApiOperation("获取销项发票相关单据列表对应卡片信息")
    @PostMapping("detail/edit/relSale/card")
    public BaseResult<FmsOutputInvoiceRelCardEditVo> queryRelSaleCardList(@RequestBody FmsOutputRelatedSaleCardQueryVo queryVo) {
        return fmsOutputInvoiceService.queryRelSaleCardList(queryVo);
    }

    @ApiOperation("刷新销项发票发票存根列表")
    @PostMapping("detail/edit/invoiceStubs/refresh")
    public BaseResult<List<FmsOutputInvoiceStubEditVo>> queryRelInvoiceReceiptList(@RequestBody List<Long> saleOrderIds) {
        return fmsOutputInvoiceService.queryRelInvoiceReceiptList(saleOrderIds);
    }

    @ApiOperation("发票存根-选择发票")
    @PostMapping("detail/invoiceStubs/select")
    public BaseResult<Page<FmsInvoiceStubSelectRespVo>> allInvoiceStubList(@RequestBody FmsInvoiceStubSelectQueryVo queryVo) {
        return fmsOutputInvoiceService.allInvoiceStubList(queryVo);
    }

    @ApiOperation("发票存根-根据发票号码回填发票存根")
    @GetMapping("detail/invoiceStubs/backfill")
    public BaseResult<FmsInvoiceStubSelectRespVo> getInvoiceStubByInvoiceNo(@NotBlank(message = "发票号码不能为空")
                                                                            @RequestParam("invoiceNum") String invoiceNum) {
        return fmsOutputInvoiceService.getInvoiceStubByInvoiceNo(invoiceNum);
    }

    @ApiOperation("发票存根选择发票-开票人漏斗")
    @PostMapping("detail/invoiceStubs/select/funnel/drawerName")
    public BaseResult<Page<String>> allInvoiceStubDrawerFunnelList(@RequestBody @Valid FmsInvoiceStubSelectQueryVo queryVo) {
        return fmsOutputInvoiceService.allInvoiceStubDrawerFunnelList(queryVo);
    }

    @ApiOperation("发票存根选择发票-销售方名称漏斗")
    @PostMapping("detail/invoiceStubs/select/funnel/sellerName")
    public BaseResult<Page<String>> allInvoiceStubSellerFunnelList(@RequestBody @Valid FmsInvoiceStubSelectQueryVo queryVo) {
        return fmsOutputInvoiceService.allInvoiceStubSellerFunnelList(queryVo);
    }

    @ApiOperation("发票存根选择发票-购买方名称漏斗")
    @PostMapping("detail/invoiceStubs/select/funnel/buyerName")
    public BaseResult<Page<String>> allInvoiceStubBuyerFunnelList(@RequestBody @Valid FmsInvoiceStubSelectQueryVo queryVo) {
        return fmsOutputInvoiceService.allInvoiceStubBuyerFunnelList(queryVo);
    }

    /**
     * 销项发票详情
     *
     * @param queryVo
     * @return 销项发票详情对象
     */
    @ApiOperation("销项发票确认开票")
    @PostMapping("edit/confirm")
    public BaseResult<Boolean> editInvoiceConfirm(@RequestBody @Valid FmsOutputInvoiceEditConfirmReqVo queryVo) {
        return fmsOutputInvoiceService.editInvoiceConfirm(queryVo);
    }

}

