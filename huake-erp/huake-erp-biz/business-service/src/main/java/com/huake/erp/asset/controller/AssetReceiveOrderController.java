package com.huake.erp.asset.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.asset.service.AssetReceiveOrderService;
import com.huake.erp.asset.vo.req.AssetInfoPageVo;
import com.huake.erp.asset.vo.req.AssetReceiveListSubmitVo;
import com.huake.erp.asset.vo.req.AssetReceiveOrderPageVo;
import com.huake.erp.asset.vo.req.AssetReceiveOrderReqVo;
import com.huake.erp.asset.vo.resp.AssetInfoListResp;
import com.huake.erp.asset.vo.resp.AssetReceiveOrderDetailResp;
import com.huake.erp.asset.vo.resp.AssetReceiveOrderListResp;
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
 * 资产领用单 控制层
 *
 * @author heyangyang
 * @since 2026-10-25
 */
@RestController
@Api(tags = "资产领用单")
@RequestMapping(ApiUrlConstant.ASSET + "receive")
public class AssetReceiveOrderController {

    @Resource
    private AssetReceiveOrderService assetReceiveOrderService;

    /**
     * 领用单分页
     *
     * @param pageVo 入参
     * @return 分页数据
     */
    @ApiOperation("资产领用单分页")
    @PostMapping("page")
    public BaseResult<Page<AssetReceiveOrderListResp>> getOrderPage(@RequestBody AssetReceiveOrderPageVo pageVo) {
        return assetReceiveOrderService.getOrderPage(pageVo);
    }

    /**
     * 动态漏斗-制单人
     *
     * @param pageVo 入参
     * @return 候选制单人
     */
    @ApiOperation("动态漏斗-制单人")
    @PostMapping("funnel/prepared")
    public BaseResult<Page<SysUser>> funnelPrepared(@RequestBody AssetReceiveOrderPageVo pageVo) {
        return assetReceiveOrderService.funnelPrepared(pageVo);
    }

    /**
     * 动态漏斗-制单部门
     *
     * @param pageVo 入参
     * @return 候选制单部门
     */
    @ApiOperation("动态漏斗-制单部门")
    @PostMapping("funnel/prepared/dept")
    public BaseResult<Page<SysDept>> funnelPreparedDept(@RequestBody AssetReceiveOrderPageVo pageVo) {
        return assetReceiveOrderService.funnelPreparedDept(pageVo);
    }

    /**
     * 动态漏斗-领用人
     *
     * @param pageVo 入参
     * @return 候选领用人
     */
    @ApiOperation("动态漏斗-领用人")
    @PostMapping("funnel/receive/user")
    public BaseResult<Page<SysUser>> funnelReceiveUser(@RequestBody AssetReceiveOrderPageVo pageVo) {
        return assetReceiveOrderService.funnelReceiveUser(pageVo);
    }

    /**
     * 动态漏斗-领用部门
     *
     * @param pageVo 入参
     * @return 候选领用部门
     */
    @ApiOperation("动态漏斗-领用部门")
    @PostMapping("funnel/receive/dept")
    public BaseResult<Page<SysDept>> funnelReceiveDept(@RequestBody AssetReceiveOrderPageVo pageVo) {
        return assetReceiveOrderService.funnelReceiveDept(pageVo);
    }

    /**
     * 动态漏斗-使用人
     *
     * @param pageVo 入参
     * @return 候选使用人
     */
    @ApiOperation("动态漏斗-使用人")
    @PostMapping("funnel/use/user")
    public BaseResult<Page<SysUser>> funnelUseUser(@RequestBody AssetReceiveOrderPageVo pageVo) {
        return assetReceiveOrderService.funnelUseUser(pageVo);
    }

    /**
     * 动态漏斗-使用部门
     *
     * @param pageVo 入参
     * @return 候选使用部门
     */
    @ApiOperation("动态漏斗-使用部门")
    @PostMapping("funnel/use/dept")
    public BaseResult<Page<SysDept>> funnelUseDept(@RequestBody AssetReceiveOrderPageVo pageVo) {
        return assetReceiveOrderService.funnelUseDept(pageVo);
    }

    /**
     * 动态漏斗-资产分类（明细任一分类命中）
     *
     * @param pageVo 入参
     * @return 候选分类
     */
    @ApiOperation("动态漏斗-资产分类")
    @PostMapping("funnel/category")
    public BaseResult<Page<DownListVo>> funnelCategory(@RequestBody AssetReceiveOrderPageVo pageVo) {
        return assetReceiveOrderService.funnelCategory(pageVo);
    }

    /**
     * 资产放大镜（状态由服务端强制为在库）
     *
     * @param pageVo 入参
     * @return 可选资产分页
     */
    @ApiOperation("资产领用单-资产放大镜")
    @PostMapping("selectAsset")
    public BaseResult<Page<AssetInfoListResp>> selectAsset(@RequestBody AssetInfoPageVo pageVo) {
        return assetReceiveOrderService.selectAssetPage(pageVo);
    }

    /**
     * 档案勾选资产发起领用的预填（不落库，有资产不在库整单拒绝）
     *
     * @param assetIds 资产id集合
     * @return 领用单草稿
     */
    @ApiOperation("资产领用单-发起预填")
    @PostMapping("prefill")
    public BaseResult<AssetReceiveOrderDetailResp> prefill(@RequestBody List<Long> assetIds) {
        return assetReceiveOrderService.prefillOrder(assetIds);
    }

    /**
     * 领用单详情
     *
     * @param receiveOrderId 主键
     * @return 详情
     */
    @ApiOperation("资产领用单详情")
    @GetMapping("{receiveOrderId}")
    public BaseResult<AssetReceiveOrderDetailResp> getOrderDetail(@PathVariable("receiveOrderId") Long receiveOrderId) {
        return assetReceiveOrderService.getOrderDetail(receiveOrderId);
    }

    /**
     * 暂存领用单
     *
     * @param reqVo 入参
     * @return 详情
     */
    @ApiOperation("暂存资产领用单")
    @PostMapping("add")
    @SysLog(value = "暂存资产领用单", logType = LogEnumType.INSERT)
    public BaseResult<AssetReceiveOrderDetailResp> addOrder(@RequestBody AssetReceiveOrderReqVo reqVo) {
        return assetReceiveOrderService.addOrder(reqVo);
    }

    /**
     * 修改领用单
     *
     * @param reqVo 入参
     * @return 修改条数
     */
    @ApiOperation("修改资产领用单")
    @PostMapping("edit")
    @SysLog(value = "修改资产领用单", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> editOrder(@RequestBody AssetReceiveOrderReqVo reqVo) {
        return assetReceiveOrderService.editOrder(reqVo);
    }

    /**
     * 提交领用单（发起审批）
     *
     * @param reqVo 入参
     * @return 提交结果
     */
    @ApiOperation("提交资产领用单")
    @PostMapping("submit")
    @SysLog(value = "提交资产领用单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> submitOrder(@RequestBody @Validated({Default.class, SubmitGroup.class}) AssetReceiveOrderReqVo reqVo) {
        return assetReceiveOrderService.submitOrder(reqVo);
    }

    /**
     * 列表提交领用单（只传主键与审批流模型id，必填与数据完整性按库里的行判）
     *
     * @param submitVo 入参
     * @return 提交结果
     */
    @ApiOperation("列表提交资产领用单")
    @PostMapping("listSubmit")
    @SysLog(value = "提交资产领用单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> listSubmitOrder(@RequestBody AssetReceiveListSubmitVo submitVo) {
        return assetReceiveOrderService.listSubmitOrder(submitVo);
    }

    /**
     * 取消提交（仅审批中）
     *
     * @param receiveOrderId 主键
     * @return 取消结果
     */
    @ApiOperation("取消提交资产领用单")
    @PostMapping("cancel")
    @SysLog(value = "取消提交资产领用单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> cancel(@RequestBody Long receiveOrderId) {
        return assetReceiveOrderService.cancel(receiveOrderId);
    }

    /**
     * 删除领用单前置校验（勾选里存在无权访问的数据或状态不可删时返回对应错误码，前端据此弹窗提示）
     *
     * @param receiveOrderIdList 主键集合
     * @return 校验结果
     */
    @ApiOperation("删除资产领用单前置校验")
    @PostMapping("delete/check")
    public BaseResult<Object> checkDelete(@RequestBody List<Long> receiveOrderIdList) {
        return assetReceiveOrderService.checkDelete(receiveOrderIdList);
    }

    /**
     * 删除领用单（物理删除，仅未提交、审核驳回）
     *
     * @param receiveOrderIdList 主键集合
     * @return 删除条数
     */
    @ApiOperation("删除资产领用单")
    @PostMapping("delete")
    @SysLog(value = "删除资产领用单", logType = LogEnumType.DEL)
    public BaseResult<Integer> deleteOrder(@RequestBody List<Long> receiveOrderIdList) {
        return assetReceiveOrderService.deleteOrder(receiveOrderIdList);
    }
}
