package com.huake.erp.asset.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.asset.service.AssetDisposeOrderService;
import com.huake.erp.asset.vo.req.AssetDisposeListSubmitVo;
import com.huake.erp.asset.vo.req.AssetDisposeOrderPageVo;
import com.huake.erp.asset.vo.req.AssetDisposeOrderReqVo;
import com.huake.erp.asset.vo.req.AssetInfoPageVo;
import com.huake.erp.asset.vo.resp.AssetDisposeOrderDetailResp;
import com.huake.erp.asset.vo.resp.AssetDisposeOrderListResp;
import com.huake.erp.asset.vo.resp.AssetInfoListResp;
import com.huake.erp.fms.vo.resp.FmsOtherReceiptDetailRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.SubmitGroup;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.user.entity.SysDept;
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
import javax.validation.groups.Default;
import java.util.List;

/**
 * 资产处置单 控制层
 *
 * @author heyangyang
 * @since 2026-10-25
 */
@RestController
@Api(tags = "资产处置单")
@RequestMapping(ApiUrlConstant.ASSET + "dispose")
public class AssetDisposeOrderController {

    @Resource
    private AssetDisposeOrderService assetDisposeOrderService;

    /**
     * 处置单分页
     *
     * @param pageVo 入参
     * @return 分页数据
     */
    @ApiOperation("资产处置单分页")
    @PostMapping("page")
    public BaseResult<Page<AssetDisposeOrderListResp>> getOrderPage(@RequestBody AssetDisposeOrderPageVo pageVo) {
        return assetDisposeOrderService.getOrderPage(pageVo);
    }

    /**
     * 动态漏斗-制单人
     *
     * @param pageVo 入参
     * @return 候选制单人
     */
    @ApiOperation("动态漏斗-制单人")
    @PostMapping("funnel/prepared")
    public BaseResult<Page<SysUser>> funnelPrepared(@RequestBody AssetDisposeOrderPageVo pageVo) {
        return assetDisposeOrderService.funnelPrepared(pageVo);
    }

    /**
     * 动态漏斗-制单部门
     *
     * @param pageVo 入参
     * @return 候选制单部门
     */
    @ApiOperation("动态漏斗-制单部门")
    @PostMapping("funnel/prepared/dept")
    public BaseResult<Page<SysDept>> funnelPreparedDept(@RequestBody AssetDisposeOrderPageVo pageVo) {
        return assetDisposeOrderService.funnelPreparedDept(pageVo);
    }

    /**
     * 动态漏斗-执行人
     *
     * @param pageVo 入参
     * @return 候选执行人
     */
    @ApiOperation("动态漏斗-执行人")
    @PostMapping("funnel/exec/user")
    public BaseResult<Page<SysUser>> funnelExecUser(@RequestBody AssetDisposeOrderPageVo pageVo) {
        return assetDisposeOrderService.funnelExecUser(pageVo);
    }

    /**
     * 动态漏斗-资产分类（明细任一分类命中）
     *
     * @param pageVo 入参
     * @return 候选分类
     */
    @ApiOperation("动态漏斗-资产分类")
    @PostMapping("funnel/category")
    public BaseResult<Page<DownListVo>> funnelCategory(@RequestBody AssetDisposeOrderPageVo pageVo) {
        return assetDisposeOrderService.funnelCategory(pageVo);
    }

    /**
     * 资产放大镜（状态由服务端强制为在库）
     *
     * @param pageVo 入参
     * @return 可选资产分页
     */
    @ApiOperation("资产处置单-资产放大镜")
    @PostMapping("selectAsset")
    public BaseResult<Page<AssetInfoListResp>> selectAsset(@RequestBody AssetInfoPageVo pageVo) {
        return assetDisposeOrderService.selectAssetPage(pageVo);
    }

    /**
     * 档案勾选资产发起处置的预填（不落库，有资产不在库整单拒绝）
     *
     * @param assetIds 资产id集合
     * @return 处置单草稿
     */
    @ApiOperation("资产处置单-发起预填")
    @PostMapping("prefill")
    public BaseResult<AssetDisposeOrderDetailResp> prefill(@RequestBody List<Long> assetIds) {
        return assetDisposeOrderService.prefillOrder(assetIds);
    }

    /**
     * 处置单详情（含附件回显）
     *
     * @param disposeOrderId 主键
     * @return 详情
     */
    @ApiOperation("资产处置单详情")
    @GetMapping("{disposeOrderId}")
    public BaseResult<AssetDisposeOrderDetailResp> getOrderDetail(@PathVariable("disposeOrderId") Long disposeOrderId) {
        return assetDisposeOrderService.getOrderDetail(disposeOrderId);
    }

    /**
     * 暂存处置单（不校验业务数据）
     *
     * @param reqVo 入参
     * @return 详情
     */
    @ApiOperation("暂存资产处置单")
    @PostMapping("add")
    @SysLog(value = "暂存资产处置单", logType = LogEnumType.INSERT)
    public BaseResult<AssetDisposeOrderDetailResp> addOrder(@RequestBody AssetDisposeOrderReqVo reqVo) {
        return assetDisposeOrderService.addOrder(reqVo);
    }

    /**
     * 修改处置单
     *
     * @param reqVo 入参
     * @return 修改条数
     */
    @ApiOperation("修改资产处置单")
    @PostMapping("edit")
    @SysLog(value = "修改资产处置单", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> editOrder(@RequestBody AssetDisposeOrderReqVo reqVo) {
        return assetDisposeOrderService.editOrder(reqVo);
    }

    /**
     * 提交处置单（发起审批，全部校验在这一条路径上做）
     *
     * @param reqVo 入参
     * @return 提交结果
     */
    @ApiOperation("提交资产处置单")
    @PostMapping("submit")
    @SysLog(value = "提交资产处置单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> submitOrder(@RequestBody @Validated({Default.class, SubmitGroup.class}) AssetDisposeOrderReqVo reqVo) {
        return assetDisposeOrderService.submitOrder(reqVo);
    }

    /**
     * 列表提交处置单（只传主键与审批流模型id，必填与数据完整性按库里的行判）
     *
     * @param submitVo 入参
     * @return 提交结果
     */
    @ApiOperation("列表提交资产处置单")
    @PostMapping("listSubmit")
    @SysLog(value = "提交资产处置单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> listSubmitOrder(@RequestBody AssetDisposeListSubmitVo submitVo) {
        return assetDisposeOrderService.listSubmitOrder(submitVo);
    }

    /**
     * 取消提交（仅审批中）
     *
     * @param disposeOrderId 主键
     * @return 取消结果
     */
    @ApiOperation("取消提交资产处置单")
    @PostMapping("cancel")
    @SysLog(value = "取消提交资产处置单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> cancel(@RequestBody Long disposeOrderId) {
        return assetDisposeOrderService.cancel(disposeOrderId);
    }

    /**
     * 删除处置单前置校验（勾选里存在无权访问的数据或状态不可删时返回对应错误码，前端据此弹窗提示）
     *
     * @param disposeOrderIdList 主键集合
     * @return 校验结果
     */
    @ApiOperation("删除资产处置单前置校验")
    @PostMapping("delete/check")
    public BaseResult<Object> checkDelete(@RequestBody List<Long> disposeOrderIdList) {
        return assetDisposeOrderService.checkDelete(disposeOrderIdList);
    }

    /**
     * 删除处置单（物理删除，仅未提交、审核驳回）
     *
     * @param disposeOrderIdList 主键集合
     * @return 删除条数
     */
    @ApiOperation("删除资产处置单")
    @PostMapping("delete")
    @SysLog(value = "删除资产处置单", logType = LogEnumType.DEL)
    public BaseResult<Integer> deleteOrder(@RequestBody List<Long> disposeOrderIdList) {
        return assetDisposeOrderService.deleteOrder(disposeOrderIdList);
    }

    /**
     * 生成其他收款单前置校验（点生成前先问一次：未审核通过、已被未完成收款单占用、无剩余可收金额、
     * 缺内置人民币币别时返回对应错误码，前端据此提示；判定与生成接口共用，不会口径漂移）
     *
     * @param disposeOrderIdList 处置单主键集合
     * @return 校验结果
     */
    @ApiOperation("资产处置单生成其他收款单前置校验")
    @PostMapping("generate/receipt/check")
    public BaseResult<Object> checkGenerateReceipt(@RequestBody List<Long> disposeOrderIdList) {
        return assetDisposeOrderService.checkGenerateReceipt(disposeOrderIdList);
    }

    /**
     * 生成其他收款单：不落库，返回其他收款单新增页的预填数据（多选合并成一张，结构与收款单详情一致），
     * 由前端跳新增页，人在页面上确认后走收款单自己的保存/提交；收款单审批通过后才回写已收金额
     *
     * @param disposeOrderIdList 处置单主键集合
     * @return 其他收款单新增页预填数据
     */
    @ApiOperation("资产处置单-生成其他收款单")
    @PostMapping("generate/receipt")
    public BaseResult<FmsOtherReceiptDetailRespVo> generateReceipt(@RequestBody List<Long> disposeOrderIdList) {
        return BaseResult.ofSuccess(assetDisposeOrderService.buildReceiptPageData(disposeOrderIdList));
    }
}
