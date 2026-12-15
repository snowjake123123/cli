package com.huake.erp.asset.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.asset.service.AssetPurchaseOrderService;
import com.huake.erp.asset.vo.req.AssetPurchaseListSubmitVo;
import com.huake.erp.asset.vo.req.AssetPurchaseOrderPageVo;
import com.huake.erp.asset.vo.req.AssetPurchaseOrderReqVo;
import com.huake.erp.asset.vo.resp.AssetPurchaseOrderDetailResp;
import com.huake.erp.asset.vo.resp.AssetPurchaseOrderListResp;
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
 * 资产采购单 控制层
 *
 * @author heyangyang
 * @since 2026-10-12
 */
@RestController
@Api(tags = "资产采购单")
@RequestMapping(ApiUrlConstant.ASSET + "purchase")
public class AssetPurchaseOrderController {

    @Resource
    private AssetPurchaseOrderService assetPurchaseOrderService;

    /**
     * 采购单分页
     *
     * @param pageVo 入参
     * @return 分页数据
     */
    @ApiOperation("资产采购单分页")
    @PostMapping("page")
    public BaseResult<Page<AssetPurchaseOrderListResp>> getOrderPage(@RequestBody AssetPurchaseOrderPageVo pageVo) {
        return assetPurchaseOrderService.getOrderPage(pageVo);
    }

    /**
     * 动态漏斗-制单人
     *
     * @param pageVo 入参
     * @return 候选制单人
     */
    @ApiOperation("动态漏斗-制单人")
    @PostMapping("funnel/prepared")
    public BaseResult<Page<SysUser>> funnelPrepared(@RequestBody AssetPurchaseOrderPageVo pageVo) {
        return assetPurchaseOrderService.funnelPrepared(pageVo);
    }

    /**
     * 动态漏斗-制单部门
     *
     * @param pageVo 入参
     * @return 候选制单部门
     */
    @ApiOperation("动态漏斗-制单部门")
    @PostMapping("funnel/prepared/dept")
    public BaseResult<Page<SysDept>> funnelPreparedDept(@RequestBody AssetPurchaseOrderPageVo pageVo) {
        return assetPurchaseOrderService.funnelPreparedDept(pageVo);
    }

    /**
     * 动态漏斗-需求人
     *
     * @param pageVo 入参
     * @return 候选需求人
     */
    @ApiOperation("动态漏斗-需求人")
    @PostMapping("funnel/require/user")
    public BaseResult<Page<SysUser>> funnelRequireUser(@RequestBody AssetPurchaseOrderPageVo pageVo) {
        return assetPurchaseOrderService.funnelRequireUser(pageVo);
    }

    /**
     * 动态漏斗-需求人部门
     *
     * @param pageVo 入参
     * @return 候选需求人部门
     */
    @ApiOperation("动态漏斗-需求人部门")
    @PostMapping("funnel/require/dept")
    public BaseResult<Page<SysDept>> funnelRequireDept(@RequestBody AssetPurchaseOrderPageVo pageVo) {
        return assetPurchaseOrderService.funnelRequireDept(pageVo);
    }

    /**
     * 动态漏斗-供应商（按名称去重，「空」=未填写）
     *
     * @param pageVo 入参
     * @return 候选供应商名称
     */
    @ApiOperation("动态漏斗-供应商")
    @PostMapping("funnel/supplier")
    public BaseResult<Page<String>> funnelSupplier(@RequestBody AssetPurchaseOrderPageVo pageVo) {
        return assetPurchaseOrderService.funnelSupplier(pageVo);
    }

    /**
     * 动态漏斗-资产分类（明细任一分类命中）
     *
     * @param pageVo 入参
     * @return 候选分类
     */
    @ApiOperation("动态漏斗-资产分类")
    @PostMapping("funnel/category")
    public BaseResult<Page<DownListVo>> funnelCategory(@RequestBody AssetPurchaseOrderPageVo pageVo) {
        return assetPurchaseOrderService.funnelCategory(pageVo);
    }

    /**
     * 采购单详情
     *
     * @param purchaseOrderId 主键
     * @return 详情
     */
    @ApiOperation("资产采购单详情")
    @GetMapping("{purchaseOrderId}")
    public BaseResult<AssetPurchaseOrderDetailResp> getOrderDetail(@PathVariable("purchaseOrderId") Long purchaseOrderId) {
        return assetPurchaseOrderService.getOrderDetail(purchaseOrderId);
    }

    /**
     * 暂存采购单
     *
     * @param reqVo 入参
     * @return 详情
     */
    @ApiOperation("暂存资产采购单")
    @PostMapping("add")
    @SysLog(value = "暂存资产采购单", logType = LogEnumType.INSERT)
    public BaseResult<AssetPurchaseOrderDetailResp> addOrder(@RequestBody AssetPurchaseOrderReqVo reqVo) {
        return assetPurchaseOrderService.addOrder(reqVo);
    }

    /**
     * 修改采购单
     *
     * @param reqVo 入参
     * @return 修改条数
     */
    @ApiOperation("修改资产采购单")
    @PostMapping("edit")
    @SysLog(value = "修改资产采购单", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> editOrder(@RequestBody AssetPurchaseOrderReqVo reqVo) {
        return assetPurchaseOrderService.editOrder(reqVo);
    }

    /**
     * 提交采购单（发起审批）
     *
     * @param reqVo 入参
     * @return 提交结果
     */
    @ApiOperation("提交资产采购单")
    @PostMapping("submit")
    @SysLog(value = "提交资产采购单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> submitOrder(@RequestBody @Validated({Default.class, SubmitGroup.class}) AssetPurchaseOrderReqVo reqVo) {
        return assetPurchaseOrderService.submitOrder(reqVo);
    }

    /**
     * 列表提交采购单（只传主键与审批流模型id，必填与数据完整性按库里的行判）
     *
     * @param submitVo 入参
     * @return 提交结果
     */
    @ApiOperation("列表提交资产采购单")
    @PostMapping("listSubmit")
    @SysLog(value = "提交资产采购单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> listSubmitOrder(@RequestBody AssetPurchaseListSubmitVo submitVo) {
        return assetPurchaseOrderService.listSubmitOrder(submitVo);
    }

    /**
     * 取消提交（仅审批中）
     *
     * @param purchaseOrderId 主键
     * @return 取消结果
     */
    @ApiOperation("取消提交资产采购单")
    @PostMapping("cancel")
    @SysLog(value = "取消提交资产采购单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> cancel(@RequestBody Long purchaseOrderId) {
        return assetPurchaseOrderService.cancel(purchaseOrderId);
    }

    /**
     * 删除采购单（物理删除，仅未提交、审核驳回）
     *
     * @param purchaseOrderIdList 主键集合
     * @return 删除条数
     */
    @ApiOperation("删除资产采购单")
    @PostMapping("delete")
    @SysLog(value = "删除资产采购单", logType = LogEnumType.DEL)
    public BaseResult<Integer> deleteOrder(@RequestBody List<Long> purchaseOrderIdList) {
        return assetPurchaseOrderService.deleteOrder(purchaseOrderIdList);
    }
}
