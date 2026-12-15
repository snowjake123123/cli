package com.huake.erp.asset.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.asset.service.AssetEntryOrderService;
import com.huake.erp.asset.vo.req.AssetEntryListSubmitVo;
import com.huake.erp.asset.vo.req.AssetEntryOrderPageVo;
import com.huake.erp.asset.vo.req.AssetEntryOrderReqVo;
import com.huake.erp.asset.vo.req.AssetPurchaseOrderPageVo;
import com.huake.erp.asset.vo.resp.AssetEntryOrderDetailResp;
import com.huake.erp.asset.vo.resp.AssetEntryOrderListResp;
import com.huake.erp.asset.vo.resp.AssetPurchaseSelectResp;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.SubmitGroup;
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
 * 资产入库单 控制层
 *
 * @author heyangyang
 * @since 2026-10-12
 */
@RestController
@Api(tags = "资产入库单")
@RequestMapping(ApiUrlConstant.ASSET + "entry")
public class AssetEntryOrderController {

    @Resource
    private AssetEntryOrderService assetEntryOrderService;

    /**
     * 入库单分页
     *
     * @param pageVo 入参
     * @return 分页数据
     */
    @ApiOperation("资产入库单分页")
    @PostMapping("page")
    public BaseResult<Page<AssetEntryOrderListResp>> getEntryOrderPage(@RequestBody AssetEntryOrderPageVo pageVo) {
        return assetEntryOrderService.getEntryOrderPage(pageVo);
    }

    /**
     * 动态漏斗-制单人
     *
     * @param pageVo 入参
     * @return 候选制单人
     */
    @ApiOperation("动态漏斗-制单人")
    @PostMapping("funnel/prepared")
    public BaseResult<Page<SysUser>> funnelPrepared(@RequestBody AssetEntryOrderPageVo pageVo) {
        return assetEntryOrderService.funnelPrepared(pageVo);
    }

    /**
     * 动态漏斗-制单部门
     *
     * @param pageVo 入参
     * @return 候选制单部门
     */
    @ApiOperation("动态漏斗-制单部门")
    @PostMapping("funnel/prepared/dept")
    public BaseResult<Page<SysDept>> funnelPreparedDept(@RequestBody AssetEntryOrderPageVo pageVo) {
        return assetEntryOrderService.funnelPreparedDept(pageVo);
    }

    /**
     * 动态漏斗-验收人
     *
     * @param pageVo 入参
     * @return 候选验收人
     */
    @ApiOperation("动态漏斗-验收人")
    @PostMapping("funnel/accept/user")
    public BaseResult<Page<SysUser>> funnelAcceptUser(@RequestBody AssetEntryOrderPageVo pageVo) {
        return assetEntryOrderService.funnelAcceptUser(pageVo);
    }

    /**
     * 动态漏斗-验收部门
     *
     * @param pageVo 入参
     * @return 候选验收部门
     */
    @ApiOperation("动态漏斗-验收部门")
    @PostMapping("funnel/accept/dept")
    public BaseResult<Page<SysDept>> funnelAcceptDept(@RequestBody AssetEntryOrderPageVo pageVo) {
        return assetEntryOrderService.funnelAcceptDept(pageVo);
    }

    /**
     * 入库单详情
     *
     * @param entryId 主键
     * @return 详情
     */
    @ApiOperation("资产入库单详情")
    @GetMapping("{entryId}")
    public BaseResult<AssetEntryOrderDetailResp> getEntryOrderDetail(@PathVariable("entryId") Long entryId) {
        return assetEntryOrderService.getEntryOrderDetail(entryId);
    }

    /**
     * 暂存入库单
     *
     * @param reqVo 入参
     * @return 详情
     */
    @ApiOperation("暂存资产入库单")
    @PostMapping("add")
    @SysLog(value = "暂存资产入库单", logType = LogEnumType.INSERT)
    public BaseResult<AssetEntryOrderDetailResp> addEntryOrder(@RequestBody AssetEntryOrderReqVo reqVo) {
        return assetEntryOrderService.addEntryOrder(reqVo);
    }

    /**
     * 修改入库单
     *
     * @param reqVo 入参
     * @return 修改条数
     */
    @ApiOperation("修改资产入库单")
    @PostMapping("edit")
    @SysLog(value = "修改资产入库单", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> editEntryOrder(@RequestBody AssetEntryOrderReqVo reqVo) {
        return assetEntryOrderService.editEntryOrder(reqVo);
    }

    /**
     * 提交入库单（发起审批，审核通过逐件建档）
     *
     * @param reqVo 入参
     * @return 提交结果
     */
    @ApiOperation("提交资产入库单")
    @PostMapping("submit")
    @SysLog(value = "提交资产入库单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> submitEntryOrder(@RequestBody @Validated({Default.class, SubmitGroup.class}) AssetEntryOrderReqVo reqVo) {
        return assetEntryOrderService.submitEntryOrder(reqVo);
    }

    /**
     * 列表提交入库单（只传主键与审批流模型id，必填与数据完整性按库里的行判，件级 SN 在本链路补齐到入库数量）
     *
     * @param submitVo 入参
     * @return 提交结果
     */
    @ApiOperation("列表提交资产入库单")
    @PostMapping("listSubmit")
    @SysLog(value = "提交资产入库单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> listSubmitEntryOrder(@RequestBody AssetEntryListSubmitVo submitVo) {
        return assetEntryOrderService.listSubmitEntryOrder(submitVo);
    }

    /**
     * 取消提交（仅审批中）
     *
     * @param entryId 主键
     * @return 取消结果
     */
    @ApiOperation("取消提交资产入库单")
    @PostMapping("cancel")
    @SysLog(value = "取消提交资产入库单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> cancel(@RequestBody Long entryId) {
        return assetEntryOrderService.cancel(entryId);
    }

    /**
     * 删除入库单（物理删除，仅未提交、审核驳回）
     *
     * @param entryIdList 主键集合
     * @return 删除条数
     */
    @ApiOperation("删除资产入库单")
    @PostMapping("delete")
    @SysLog(value = "删除资产入库单", logType = LogEnumType.DEL)
    public BaseResult<Integer> deleteEntryOrder(@RequestBody List<Long> entryIdList) {
        return assetEntryOrderService.deleteEntryOrder(entryIdList);
    }

    /**
     * 采购单放大镜：只列审核通过且未全部入库的采购单头表，明细由前端二次调 GET asset/purchase/{id}
     *
     * @param pageVo 入参
     * @return 分页数据
     */
    @ApiOperation("资产入库单-采购单放大镜")
    @PostMapping("selectPurchaseOrder")
    public BaseResult<Page<AssetPurchaseSelectResp>> selectPurchaseOrder(@RequestBody AssetPurchaseOrderPageVo pageVo) {
        return assetEntryOrderService.selectPurchaseOrder(pageVo);
    }
}
