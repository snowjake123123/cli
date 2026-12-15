package com.huake.erp.asset.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.asset.service.AssetReceiveOrderService;
import com.huake.erp.asset.service.AssetReturnOrderService;
import com.huake.erp.asset.vo.req.AssetInfoPageVo;
import com.huake.erp.asset.vo.req.AssetReceiveOrderPageVo;
import com.huake.erp.asset.vo.req.AssetReturnListSubmitVo;
import com.huake.erp.asset.vo.req.AssetReturnOrderPageVo;
import com.huake.erp.asset.vo.req.AssetReturnOrderReqVo;
import com.huake.erp.asset.vo.resp.AssetInfoListResp;
import com.huake.erp.asset.vo.resp.AssetReceiveSelectResp;
import com.huake.erp.asset.vo.resp.AssetReturnOrderDetailResp;
import com.huake.erp.asset.vo.resp.AssetReturnOrderListResp;
import com.huake.erp.asset.vo.resp.AssetReturnableDetailResp;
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
 * 资产归还单 控制层
 * <p>
 * 两个「关联领用单」放大镜（候选领用单、该单未归还明细）取的是领用侧的数据，
 * 实现放在 {@link AssetReceiveOrderService}，本层只按归还单的入口转发，避免同一套取数写两遍
 *
 * @author heyangyang
 * @since 2026-10-25
 */
@RestController
@Api(tags = "资产归还单")
@RequestMapping(ApiUrlConstant.ASSET + "return")
public class AssetReturnOrderController {

    @Resource
    private AssetReturnOrderService assetReturnOrderService;
    @Resource
    private AssetReceiveOrderService assetReceiveOrderService;

    /**
     * 归还单分页
     *
     * @param pageVo 入参
     * @return 分页数据
     */
    @ApiOperation("资产归还单分页")
    @PostMapping("page")
    public BaseResult<Page<AssetReturnOrderListResp>> getOrderPage(@RequestBody AssetReturnOrderPageVo pageVo) {
        return assetReturnOrderService.getOrderPage(pageVo);
    }

    /**
     * 动态漏斗-制单人
     *
     * @param pageVo 入参
     * @return 候选制单人
     */
    @ApiOperation("动态漏斗-制单人")
    @PostMapping("funnel/prepared")
    public BaseResult<Page<SysUser>> funnelPrepared(@RequestBody AssetReturnOrderPageVo pageVo) {
        return assetReturnOrderService.funnelPrepared(pageVo);
    }

    /**
     * 动态漏斗-制单部门
     *
     * @param pageVo 入参
     * @return 候选制单部门
     */
    @ApiOperation("动态漏斗-制单部门")
    @PostMapping("funnel/prepared/dept")
    public BaseResult<Page<SysDept>> funnelPreparedDept(@RequestBody AssetReturnOrderPageVo pageVo) {
        return assetReturnOrderService.funnelPreparedDept(pageVo);
    }

    /**
     * 动态漏斗-归还人
     *
     * @param pageVo 入参
     * @return 候选归还人
     */
    @ApiOperation("动态漏斗-归还人")
    @PostMapping("funnel/return/user")
    public BaseResult<Page<SysUser>> funnelReturnUser(@RequestBody AssetReturnOrderPageVo pageVo) {
        return assetReturnOrderService.funnelReturnUser(pageVo);
    }

    /**
     * 动态漏斗-归还部门
     *
     * @param pageVo 入参
     * @return 候选归还部门
     */
    @ApiOperation("动态漏斗-归还部门")
    @PostMapping("funnel/return/dept")
    public BaseResult<Page<SysDept>> funnelReturnDept(@RequestBody AssetReturnOrderPageVo pageVo) {
        return assetReturnOrderService.funnelReturnDept(pageVo);
    }

    /**
     * 动态漏斗-接收人
     *
     * @param pageVo 入参
     * @return 候选接收人
     */
    @ApiOperation("动态漏斗-接收人")
    @PostMapping("funnel/receiver")
    public BaseResult<Page<SysUser>> funnelReceiver(@RequestBody AssetReturnOrderPageVo pageVo) {
        return assetReturnOrderService.funnelReceiver(pageVo);
    }

    /**
     * 动态漏斗-资产分类（明细任一分类命中）
     *
     * @param pageVo 入参
     * @return 候选分类
     */
    @ApiOperation("动态漏斗-资产分类")
    @PostMapping("funnel/category")
    public BaseResult<Page<DownListVo>> funnelCategory(@RequestBody AssetReturnOrderPageVo pageVo) {
        return assetReturnOrderService.funnelCategory(pageVo);
    }

    /**
     * 资产放大镜（未关联领用单时用，状态由服务端强制为在用）
     *
     * @param pageVo 入参
     * @return 可选资产分页
     */
    @ApiOperation("资产归还单-资产放大镜")
    @PostMapping("selectAsset")
    public BaseResult<Page<AssetInfoListResp>> selectAsset(@RequestBody AssetInfoPageVo pageVo) {
        return assetReturnOrderService.selectAssetPage(pageVo);
    }

    /**
     * 档案勾选资产发起归还的预填（不落库，走不关联领用单口径，有资产不是在用整单拒绝）
     *
     * @param assetIds 资产id集合
     * @return 归还单草稿
     */
    @ApiOperation("资产归还单-发起预填")
    @PostMapping("prefill")
    public BaseResult<AssetReturnOrderDetailResp> prefill(@RequestBody List<Long> assetIds) {
        return assetReturnOrderService.prefillOrder(assetIds);
    }

    /**
     * 关联领用单放大镜（审核通过且未归还完，状态由服务端强制）
     *
     * @param pageVo 入参
     * @return 候选领用单分页
     */
    @ApiOperation("资产归还单-关联领用单放大镜")
    @PostMapping("selectReceive")
    public BaseResult<Page<AssetReceiveSelectResp>> selectReceive(@RequestBody AssetReceiveOrderPageVo pageVo) {
        return assetReceiveOrderService.findReturnableOrderPage(pageVo);
    }

    /**
     * 关联领用单下的未归还资产放大镜（reqVo.selectReceiveOrderId 指定领用单）
     *
     * @param pageVo 入参
     * @return 未归还明细分页
     */
    @ApiOperation("资产归还单-关联领用单未归还资产放大镜")
    @PostMapping("selectReceiveAsset")
    public BaseResult<Page<AssetReturnableDetailResp>> selectReceiveAsset(@RequestBody AssetReturnOrderPageVo pageVo) {
        return assetReceiveOrderService.findReturnableDetailPage(pageVo);
    }

    /**
     * 归还单详情
     *
     * @param returnOrderId 主键
     * @return 详情
     */
    @ApiOperation("资产归还单详情")
    @GetMapping("{returnOrderId}")
    public BaseResult<AssetReturnOrderDetailResp> getOrderDetail(@PathVariable("returnOrderId") Long returnOrderId) {
        return assetReturnOrderService.getOrderDetail(returnOrderId);
    }

    /**
     * 暂存归还单（不校验业务数据）
     *
     * @param reqVo 入参
     * @return 详情
     */
    @ApiOperation("暂存资产归还单")
    @PostMapping("add")
    @SysLog(value = "暂存资产归还单", logType = LogEnumType.INSERT)
    public BaseResult<AssetReturnOrderDetailResp> addOrder(@RequestBody AssetReturnOrderReqVo reqVo) {
        return assetReturnOrderService.addOrder(reqVo);
    }

    /**
     * 修改归还单
     *
     * @param reqVo 入参
     * @return 修改条数
     */
    @ApiOperation("修改资产归还单")
    @PostMapping("edit")
    @SysLog(value = "修改资产归还单", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> editOrder(@RequestBody AssetReturnOrderReqVo reqVo) {
        return assetReturnOrderService.editOrder(reqVo);
    }

    /**
     * 提交归还单（发起审批，全部校验在这一条路径上做）
     *
     * @param reqVo 入参
     * @return 提交结果
     */
    @ApiOperation("提交资产归还单")
    @PostMapping("submit")
    @SysLog(value = "提交资产归还单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> submitOrder(@RequestBody @Validated({Default.class, SubmitGroup.class}) AssetReturnOrderReqVo reqVo) {
        return assetReturnOrderService.submitOrder(reqVo);
    }

    /**
     * 列表提交归还单（只传主键与审批流模型id，必填与数据完整性按库里的行判）
     *
     * @param submitVo 入参
     * @return 提交结果
     */
    @ApiOperation("列表提交资产归还单")
    @PostMapping("listSubmit")
    @SysLog(value = "提交资产归还单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> listSubmitOrder(@RequestBody AssetReturnListSubmitVo submitVo) {
        return assetReturnOrderService.listSubmitOrder(submitVo);
    }

    /**
     * 取消提交（仅审批中）
     *
     * @param returnOrderId 主键
     * @return 取消结果
     */
    @ApiOperation("取消提交资产归还单")
    @PostMapping("cancel")
    @SysLog(value = "取消提交资产归还单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> cancel(@RequestBody Long returnOrderId) {
        return assetReturnOrderService.cancel(returnOrderId);
    }

    /**
     * 删除归还单前置校验（勾选里存在无权访问的数据或状态不可删时返回对应错误码，前端据此弹窗提示）
     *
     * @param returnOrderIdList 主键集合
     * @return 校验结果
     */
    @ApiOperation("删除资产归还单前置校验")
    @PostMapping("delete/check")
    public BaseResult<Object> checkDelete(@RequestBody List<Long> returnOrderIdList) {
        return assetReturnOrderService.checkDelete(returnOrderIdList);
    }

    /**
     * 删除归还单（物理删除，仅未提交、审核驳回）
     *
     * @param returnOrderIdList 主键集合
     * @return 删除条数
     */
    @ApiOperation("删除资产归还单")
    @PostMapping("delete")
    @SysLog(value = "删除资产归还单", logType = LogEnumType.DEL)
    public BaseResult<Integer> deleteOrder(@RequestBody List<Long> returnOrderIdList) {
        return assetReturnOrderService.deleteOrder(returnOrderIdList);
    }
}
