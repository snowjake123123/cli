package com.huake.erp.fms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.fms.entity.FmsInputInvoiceCardDetail;
import com.huake.erp.fms.service.FmsInputInvoiceService;
import com.huake.erp.fms.vo.req.FmsGenerateInvoiceNotificationReqVo;
import com.huake.erp.fms.vo.req.FmsInputInvoiceEditConfirmReqVo;
import com.huake.erp.fms.vo.req.FmsInputInvoiceQueryVo;
import com.huake.erp.fms.vo.req.FmsInputInvoiceRelOrderProductAndCostReqVo;
import com.huake.erp.fms.vo.req.FmsInputInvoiceUpsertVo;
import com.huake.erp.fms.vo.req.FmsInputRelOrderPageVo;
import com.huake.erp.fms.vo.req.FmsInputRelatedDocsQueryVo;
import com.huake.erp.fms.vo.req.FmsInputRelatedOrderFunnelQueryVo;
import com.huake.erp.fms.vo.req.FmsInputRelatedSaleCardQueryVo;
import com.huake.erp.fms.vo.req.FmsInvoiceStubInputSelectQueryVo;
import com.huake.erp.fms.vo.resp.FmsInputInvoiceEditDetailResp;
import com.huake.erp.fms.vo.resp.FmsInputInvoicePageVo;
import com.huake.erp.fms.vo.resp.FmsInputInvoiceRelCardEditVo;
import com.huake.erp.fms.vo.resp.FmsInputInvoiceRelOrderProductAndCostRespVo;
import com.huake.erp.fms.vo.resp.FmsInputInvoiceStubEditVo;
import com.huake.erp.fms.vo.resp.FmsInputInvoiceViewDetailResp;
import com.huake.erp.fms.vo.resp.FmsInputRelOrderPageRespVo;
import com.huake.erp.fms.vo.resp.FmsInputRelatedDocsEditVo;
import com.huake.erp.fms.vo.resp.FmsInvoiceStubSelectRespVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.DownListTypeVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.user.entity.SysUser;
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
import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import java.util.List;


/**
 * 进项发票(FmsInputInvoice)表控制层
 *
 * @author jiangzc
 * @since 2023-06-19
 */
@RestController
@Api(tags = "进项发票管理")
@RequestMapping(ApiUrlConstant.FMS + "input/invoice")
public class FmsInputInvoiceController {

    @Resource
    private FmsInputInvoiceService fmsInputInvoiceService;


    @ApiOperation("新增进项发票")
    @PostMapping("/add")
    public BaseResult<List<Long>> add(@RequestBody @Validated FmsInputInvoiceUpsertVo insertVo) {
        return fmsInputInvoiceService.add(insertVo);
    }

    /**
     * 修改进项发票
     * 仅覆盖基础信息（开票信息/业务伙伴/备注）与内容块（关联单据卡片、产品、费用、开票卡片、开票明细），
     * base.inputInvoiceId/version 必传；入参与新增同构（FmsInputInvoiceUpsertVo）
     *
     * @param upsertVo 修改入参
     * @return 修改的进项发票id
     */
    @ApiOperation("修改进项发票")
    @PostMapping("/edit")
    public BaseResult<List<Long>> edit(@RequestBody @Validated(UpdateGroup.class) FmsInputInvoiceUpsertVo upsertVo) {
        return fmsInputInvoiceService.edit(upsertVo);
    }

    /**
     * 删除进项发票（支持批量）
     * 基础信息逻辑删除，内容块（关联单据卡片、产品、费用、开票卡片、开票明细）物理删除；
     * 已确认收票核销的单据不可删除
     *
     * @param invoiceIdList 进项发票id集合
     * @return 是否成功
     */
    @ApiOperation("删除进项发票")
    @PostMapping("/delete")
    public BaseResult<Boolean> delete(@RequestBody List<Long> invoiceIdList) {
        return fmsInputInvoiceService.delete(invoiceIdList);
    }


    @ApiOperation("新增进项发票 供货商下拉列表")
    @PostMapping("/supplier/list")
    public BaseResult<Page<DownListVo>> supplierList(@RequestBody PageVO pageVo) {
        return fmsInputInvoiceService.supplierList(pageVo);
    }

    @ApiOperation("新增进项发票 承运商下拉列表")
    @PostMapping("/carrier/list")
    public BaseResult<Page<DownListVo>> carrierList(@RequestBody PageVO pageVo) {
        return fmsInputInvoiceService.carrierList(pageVo);
    }

    @ApiOperation("获取可关联来源单据下拉列表")
    @PostMapping("/relSourceBill/list")
    public BaseResult<Page<FmsInputRelOrderPageRespVo>> relateSourceBillList(@RequestBody FmsInputRelOrderPageVo pageVo) {
        return fmsInputInvoiceService.relateSourceBillList(pageVo);
    }

    @ApiOperation("获取可关联来源单据下拉列表- 制单人动态漏斗")
    @PostMapping("/relSourceBill/funnel/creators")
    public BaseResult<Page<SysUser>> relateSourceBillFunnelCreators(@RequestBody FmsInputRelOrderPageVo pageVo) {
        return fmsInputInvoiceService.relateSourceBillFunnelCreators(pageVo);
    }

    @ApiOperation("获取关联来源单据产品及费用信息")
    @PostMapping("/relSourceBill/detail")
    public BaseResult<FmsInputInvoiceRelOrderProductAndCostRespVo> getRelateSourceProductAndCostInfo(@RequestBody FmsInputInvoiceRelOrderProductAndCostReqVo reqVo) {
        return fmsInputInvoiceService.getRelateSourceProductAndCostInfo(reqVo);
    }

    /**
     * 查询进项发票分页列表
     * 一行 = 一张进项发票（1:1 关联源单），收票状态由 invoiceStatus 区分（1 未收票 2 部分收票 3 已收票），
     * 原"待收票/已收票"两个列表合并为此接口
     *
     * @param queryReq 筛选条件
     * @return 查询结果
     */
    @PostMapping("/page")
    @ApiOperation(value = "查询进项发票分页列表")
    public BaseResult<Page<FmsInputInvoicePageVo>> getInvoicePage(@RequestBody FmsInputInvoiceQueryVo queryReq) {
        return fmsInputInvoiceService.getInvoicePage(queryReq);
    }

    /**
     * 制单人列表
     *
     * @return 制单人列表
     */
    @ApiOperation("列表制单人漏斗")
    @PostMapping("/funnel/creators")
    public BaseResult<Page<SysUser>> creatorsFunnel(@RequestBody FmsInputInvoiceQueryVo queryReq) {
        return fmsInputInvoiceService.creatorsFunnel(queryReq);
    }

    /**
     * @return 制单人列表
     */
    @ApiOperation("列表订单币别漏斗")
    @PostMapping("/funnel/currencies")
    public BaseResult<Page<String>> currenciesFunnel(@RequestBody FmsInputInvoiceQueryVo queryReq) {
        return fmsInputInvoiceService.currenciesFunnel(queryReq);
    }

    /**
     * @return 收票人
     */
    @ApiOperation("列表收票人漏斗")
    @PostMapping("/funnel/receiver")
    public BaseResult<Page<SysUser>> receiverFunnel(@RequestBody FmsInputInvoiceQueryVo queryReq) {
        return fmsInputInvoiceService.receiverFunnel(queryReq);
    }

    /**
     * @return 收票人
     */
    @ApiOperation("列表 源单类型漏斗")
    @PostMapping("/funnel/sourceType")
    public BaseResult<Page<DownListTypeVo>> sourceTypeFunnel(@RequestBody FmsInputInvoiceQueryVo queryReq) {
        return fmsInputInvoiceService.sourceTypeFunnel(queryReq);
    }


    /**
     * 业务伙伴漏斗
     *
     * @return 业务伙伴漏斗
     */
    @ApiOperation("列表业务伙伴漏斗")
    @GetMapping("/businessPartners")
    public BaseResult<List<String>> businessPartners() {
        return fmsInputInvoiceService.businessPartners();
    }


    /**
     * AAA 进项发票详情(查看)
     *
     * @param invoiceId 进项发票id
     * @return 进项发票详情对象
     */
    @ApiOperation("获取进项发票查看详情")
    @GetMapping("detail/view/{id}")
    public BaseResult<FmsInputInvoiceViewDetailResp> viewDetail(@PathVariable("id") Long invoiceId) {
        return fmsInputInvoiceService.viewDetail(invoiceId);
    }

    @ApiOperation("获取销项发票编辑详情前置校验")
    @PostMapping("detail/edit/check")
    public BaseResult<Boolean> invoiceDetailCheck(@RequestBody List<Long> invoiceIdList) {
        return fmsInputInvoiceService.invoiceDetailCheck(invoiceIdList);
    }


    /**
     * AAA 进项发票编辑详情(收票详情)
     *
     * @param invoiceIdList 进项发票id列表
     * @return 进项发票编辑详情对象
     */
    @ApiOperation("获取进项发票编辑详情")
    @PostMapping("detail/edit")
    public BaseResult<FmsInputInvoiceEditDetailResp> invoiceDetail(@RequestBody List<Long> invoiceIdList) {
        return fmsInputInvoiceService.invoiceDetail(invoiceIdList);
    }

    /**
     * AAA 进项发票确认核销
     * 整体流程（对应销项 editInvoiceConfirm）：
     * 1.回填主表收票信息（version 乐观锁自动校验）
     * 2.更新源单卡片、重建产品/费用（仅源单变更卡片）与开票明细（所有卡片）
     * 3.回填源单收票状态（采购订单已实现，其余源单 TODO）
     * 4.新增的发票存根（invoice_type=1）+ 核销明细 + 发票原件文件关系
     * 5.修改的发票存根：删除核销生成负向冲销流水并对冲原记录、新增核销明细
     * 6.刷新存根核销金额/未核销金额/核销状态
     * 注意：页面上的"红冲"操作走独立的红冲流程，不在本接口处理
     *
     * @param queryVo 确认核销入参
     * @return 是否成功
     */
    @ApiOperation("进项发票确认核销")
    @PostMapping("edit/confirm")
    public BaseResult<Boolean> invoiceConfirm(@RequestBody @Valid FmsInputInvoiceEditConfirmReqVo queryVo) {
        return fmsInputInvoiceService.invoiceConfirm(queryVo);
    }


    /**
     * AAA 获取进项发票相关单据列表对应卡片信息
     * 收票编辑页"添加单据"时，按选中的进项发票回显其源单卡片（开票内容）
     * 校验：业务伙伴一致 + 开票信息必填字段一致
     *
     * @param queryVo 查询入参（选中的进项发票id、业务伙伴id及开票信息）
     * @return 该进项发票的卡片信息
     */
    @ApiOperation("获取进项发票相关单据列表对应卡片信息")
    @PostMapping("detail/edit/relSource/card")
    public BaseResult<FmsInputInvoiceRelCardEditVo> queryRelCardList(@RequestBody FmsInputRelatedSaleCardQueryVo queryVo) {
        return fmsInputInvoiceService.queryRelCardList(queryVo);
    }

    /**
     * AAA 刷新进项发票发票存根列表
     * 根据来源单据id列表查询对应进项发票已核销关联的发票存根（含核销明细、发票原件附件）
     *
     * @param relOrderIds 来源单据id列表
     * @return 发票存根列表
     */
    @ApiOperation("刷新进项发票发票存根列表")
    @PostMapping("detail/edit/invoiceStubs/refresh")
    public BaseResult<List<FmsInputInvoiceStubEditVo>> queryRelInvoiceReceiptList(@RequestBody List<Long> relOrderIds) {
        return fmsInputInvoiceService.queryRelInvoiceReceiptList(relOrderIds);
    }

    /**
     * AAA 发票存根-选择发票
     * 查询可选择发票存根：发票流向为进项（invoice_type=1）且未核销金额>0
     *
     * @param queryVo 筛选条件（关键字/开票人/销售方/购买方/排序）
     * @return 可选发票存根分页
     */
    @ApiOperation("发票存根-选择发票")
    @PostMapping("detail/invoiceStubs/select")
    public BaseResult<Page<FmsInvoiceStubSelectRespVo>> allInvoiceStubList(@RequestBody FmsInvoiceStubInputSelectQueryVo queryVo) {
        return fmsInputInvoiceService.allInvoiceStubList(queryVo);
    }

    /**
     * AAA 发票存根-根据发票号码回填发票存根
     * 查询发票流向为进项（invoice_type=1）的发票存根，返回第一条并填充发票原件附件
     *
     * @param invoiceNum 发票号码
     * @return 发票存根信息
     */
    @ApiOperation("发票存根-根据发票号码回填发票存根")
    @GetMapping("detail/invoiceStubs/backfill")
    public BaseResult<FmsInvoiceStubSelectRespVo> getInvoiceStubByInvoiceNo(@NotBlank(message = "发票号码不能为空")
                                                                            @RequestParam("invoiceNum") String invoiceNum) {
        return fmsInputInvoiceService.getInvoiceStubByInvoiceNo(invoiceNum);
    }

    /**
     * AAA 发票存根选择发票-开票人漏斗
     * 查询发票流向为进项（invoice_type=1）且未核销金额>0的存根的去重开票人
     *
     * @param queryVo 筛选条件
     * @return 去重开票人列表
     */
    @ApiOperation("发票存根选择发票-开票人漏斗")
    @PostMapping("detail/invoiceStubs/select/funnel/drawerName")
    public BaseResult<Page<String>> allInvoiceStubDrawerFunnelList(@RequestBody @Valid FmsInvoiceStubInputSelectQueryVo queryVo) {
        return fmsInputInvoiceService.allInvoiceStubDrawerFunnelList(queryVo);
    }

    /**
     * AAA 发票存根选择发票-销售方名称漏斗
     * 查询发票流向为进项（invoice_type=1）且未核销金额>0的存根的去重销售方名称
     *
     * @param queryVo 筛选条件
     * @return 去重销售方名称列表
     */
    @ApiOperation("发票存根选择发票-销售方名称漏斗")
    @PostMapping("detail/invoiceStubs/select/funnel/sellerName")
    public BaseResult<Page<String>> allInvoiceStubSellerFunnelList(@RequestBody @Valid FmsInvoiceStubInputSelectQueryVo queryVo) {
        return fmsInputInvoiceService.allInvoiceStubSellerFunnelList(queryVo);
    }

    /**
     * AAA 发票存根选择发票-购买方名称漏斗
     * 查询发票流向为进项（invoice_type=1）且未核销金额>0的存根的去重购买方名称
     *
     * @param queryVo 筛选条件
     * @return 去重购买方名称列表
     */
    @ApiOperation("发票存根选择发票-购买方名称漏斗")
    @PostMapping("detail/invoiceStubs/select/funnel/buyerName")
    public BaseResult<Page<String>> allInvoiceStubBuyerFunnelList(@RequestBody @Valid FmsInvoiceStubInputSelectQueryVo queryVo) {
        return fmsInputInvoiceService.allInvoiceStubBuyerFunnelList(queryVo);
    }


    /**
     * 获取进项发票相关单据列表
     *
     * @param queryVo 查询入参（当前选中的单据类型、业务伙伴id、业务伙伴类型、已选中的单据id列表）
     * @return 相关单据列表
     */
    @ApiOperation("获取进项发票相关单据列表")
    @PostMapping("detail/edit/relDocs")
    public BaseResult<List<FmsInputRelatedDocsEditVo>> queryRelDocsList(@RequestBody FmsInputRelatedDocsQueryVo queryVo) {
        return fmsInputInvoiceService.queryRelDocsList(queryVo);
    }

    @PostMapping("detail/edit/funnel/currency")
    @ApiOperation(value = "获取进项发票相关单据列表 订单币别漏斗")
    public BaseResult<Page<DownListVo>> getOrderCurrencyDownList(@RequestBody FmsInputRelatedOrderFunnelQueryVo queryVo) {
        return fmsInputInvoiceService.getOrderCurrencyDownList(queryVo);
    }


    /**
     * 进项发票生成开票通知单前置校验
     * 校验失败抛业务异常返回错误码+提示语：供货商/开票信息不一致为阻断提示；
     * 报关状态不一致返回 70796，前端识别后弹二次确认框，确认后调用生成接口传 ignoreDeclareCustomsInconsistent=true
     *
     * @param invoiceIdList 进项发票id列表
     * @return 校验通过返回成功
     */
    @ApiOperation("进项发票生成开票通知单前置校验")
    @PostMapping("/generate/invoiceNotification/check")
    public BaseResult<Object> generateInvoiceNotificationCheck(@RequestBody List<Long> invoiceIdList) {
        fmsInputInvoiceService.generateInvoiceNotificationCheck(invoiceIdList);
        return BaseResult.ofSuccess();
    }

    @ApiOperation("进项发票生成开票通知单")
    @PostMapping("/generate/invoiceNotification")
    public BaseResult<Long> generateInvoiceNotification(@RequestBody @Validated FmsGenerateInvoiceNotificationReqVo reqVo) {
        return fmsInputInvoiceService.generateInvoiceNotification(reqVo);
    }

    @ApiOperation("往来对账-开票内容")
    @PostMapping("/content/{relOrderId}")
    public BaseResult<List<FmsInputInvoiceCardDetail>> reconciliationContent(@PathVariable Long relOrderId) {
        return fmsInputInvoiceService.reconciliationContent(relOrderId);
    }


}

