package com.huake.erp.business.controller.purchase;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizOrderChangeRecord;
import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import com.huake.erp.business.entity.purchase.BizPurchaseOrderChange;
import com.huake.erp.business.service.BizOrderChangeRecordService;
import com.huake.erp.business.service.purchase.BizPurchaseOrderChangeService;
import com.huake.erp.business.vo.req.BizOrderChangeReqVo;
import com.huake.erp.business.vo.req.BizPurchaseOrderVersionCompareReqVo;
import com.huake.erp.business.vo.req.inq.EditPartialVo;
import com.huake.erp.business.vo.req.purchase.BizPurchaseChangeVersionInfoReqVo;
import com.huake.erp.business.vo.req.purchase.BizPurchaseOrderChangeEditVo;
import com.huake.erp.business.vo.req.purchase.BizPurchaseOrderChangeProductReqVo;
import com.huake.erp.business.vo.req.purchase.BizPurchaseOrderChangeReqVo;
import com.huake.erp.business.vo.resp.BizPurchaseOrderChangeListVo;
import com.huake.erp.business.vo.resp.BizPurchaseOrderChangeRespVo;
import com.huake.erp.business.vo.resp.purchase.BizPurchaseChangeVersionInfoVo;
import com.huake.erp.business.vo.resp.purchase.BizPurchaseOrderVersionCompareRespVo;
import com.huake.erp.business.vo.resp.purchase.BizPurchaseProductVersionCompareRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.response.BaseResult;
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

import static com.huake.erp.model.base.constants.ApiUrlConstant.BIZ;

/**
 * 采购变更单 Controller
 *
 * @author 杨海生
 * @since 2026-2-27
 */
@Api(tags = "采购变更单")
@RestController
@RequestMapping(BIZ + "purchase/order/change")
public class BizPurchaseOrderChangeController {

    @Resource
    private BizPurchaseOrderChangeService bizPurchaseOrderChangeService;

    @Resource
    private BizOrderChangeRecordService orderChangeRecordService;

    /**
     * 列表查询
     */
    @ApiOperation("变更单列表")
    @PostMapping("list")
    public BaseResult<Page<BizPurchaseOrderChangeListVo>> getList(@RequestBody BizPurchaseOrderChangeReqVo reqVo) {
        return bizPurchaseOrderChangeService.getList(reqVo);
    }

    /**
     * 变更人漏斗
     */
    @ApiOperation("获取变更人漏斗数据")
    @PostMapping("changePerson")
    public BaseResult<Page<SysUser>> getChangePersonList(@RequestBody BizPurchaseOrderChangeReqVo reqVo) {
        return bizPurchaseOrderChangeService.getChangePersonList(reqVo);
    }

    /**
     * 采购订单变更前置黑名单校验
     *
     * @param purchaseId 采购订单Id
     * @return 是否可以发起
     */
    @ApiOperation("采购订单变更前置黑名单校验")
    @PostMapping("beforeBlackListValidation/{purchaseId}")
    public BaseResult<Object> beforeBlackListValidation(@PathVariable Long purchaseId) {
        return bizPurchaseOrderChangeService.beforeBlackListValidation(purchaseId);
    }

    /**
     * 保存采购变更单
     *
     * @param editVo 保存入参对象
     * @return 是否成功
     */
    @ApiOperation("保存采购变更单")
    @PostMapping("add")
    @SysLog(value = "保存采购变更单", logType = LogEnumType.INSERT)
    public BaseResult<BizPurchaseOrderChange> add(@Validated @RequestBody BizPurchaseOrderChangeEditVo editVo) {
        return bizPurchaseOrderChangeService.add(editVo, true);
    }

    /**
     * 提交采购变更单
     *
     * @param editVo 提交入参对象
     * @return 是否成功
     */
    @ApiOperation("提交采购变更单")
    @PostMapping("submit")
    @SysLog(value = "提交采购变更单", logType = LogEnumType.UPDATE)
    public BaseResult<BizPurchaseOrderChange> submit(@Validated @RequestBody BizPurchaseOrderChangeEditVo editVo) {
        return bizPurchaseOrderChangeService.submit(editVo);
    }

    /**
     * 取消提交采购变更单
     *
     * @param id 采购变更单ID
     * @return 是否成功
     */
    @ApiOperation("取消提交采购变更单")
    @PostMapping("cancelSubmit/{id}")
    @SysLog(value = "取消提交采购变更单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> cancelSubmit(@PathVariable Long id) {
        return bizPurchaseOrderChangeService.cancelSubmit(id);
    }

    /**
     * 撤回采购变更单
     *
     * @param purchaseId 采购单ID
     * @return 是否成功
     */
    @ApiOperation("撤回采购变更单")
    @PostMapping("revokeSubmit/{purchaseId}")
    @SysLog(value = "撤回采购变更单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> revokeSubmit(@PathVariable Long purchaseId) {
        return bizPurchaseOrderChangeService.revokeSubmit(purchaseId);
    }

    /**
     * 删除采购变更单
     *
     * @param idList 采购变更单ID
     * @return 是否成功
     */
    @ApiOperation("删除采购变更单")
    @PostMapping("delete")
    @SysLog(value = "删除采购变更单", logType = LogEnumType.DEL)
    public BaseResult<BizPurchaseOrderChange> delete(@RequestBody List<Long> idList) {
        return bizPurchaseOrderChangeService.delete(idList);
    }

    /**
     * 制单人漏斗
     */
    @ApiOperation("获取制单人漏斗数据")
    @PostMapping("sourcePreparedBy")
    public BaseResult<Page<SysUser>> getSourcePreparedByList(@RequestBody BizPurchaseOrderChangeReqVo reqVo) {
        return bizPurchaseOrderChangeService.getSourcePreparedByList(reqVo);
    }

    /**
     * 变更单版本对比详情界面
     */
    @ApiOperation("变更单版本对比详情")
    @PostMapping("version/compare")
    public BaseResult<BizPurchaseOrderVersionCompareRespVo> getVersionCompareDetail(
            @Validated @RequestBody BizPurchaseOrderVersionCompareReqVo reqVo) {
        return bizPurchaseOrderChangeService.getVersionCompareDetail(reqVo);
    }

    /**
     * 变更单版本对比产品列表，支持分页
     */
    @ApiOperation("变更单版本对比产品列表")
    @PostMapping("version/compare/products")
    public BaseResult<BizPurchaseProductVersionCompareRespVo> getVersionCompareProducts(
            @Validated @RequestBody BizPurchaseOrderVersionCompareReqVo reqVo) {
        return bizPurchaseOrderChangeService.getVersionCompareProducts(reqVo);
    }

    /**
     * 获取采购变更单版本对比查询信息
     */
    @ApiOperation("采购变更单版本对比查询信息")
    @PostMapping("version/compare/info")
    public BaseResult<BizPurchaseChangeVersionInfoVo> getVersionInfo(
            @Validated @RequestBody BizPurchaseChangeVersionInfoReqVo reqVo) {
        return bizPurchaseOrderChangeService.getVersionInfo(reqVo);
    }

    /**
     * 查询采购订单所有版本列表（用于下拉选择）
     *
     * @param orderId 采购订单Id
     * @return 版本列表，按版本号升序排列（V1、V2、V3...）
     */
    @ApiOperation("查询采购订单版本列表")
    @GetMapping("versions/{orderId}")
    public BaseResult<List<Integer>> getVersionList(@PathVariable Long orderId) {
        return bizPurchaseOrderChangeService.getVersionListByOrderId(orderId);
    }

    /**
     * 查看变更单详情
     */
    @ApiOperation("查看变更单详情")
    @GetMapping("get/{id}")
    public BaseResult<BizPurchaseOrderChangeRespVo> findById(@PathVariable("id") Long id) {
        return bizPurchaseOrderChangeService.findById(id);
    }

    /**
     * 是否有权限查看变更单详情
     *
     * @param id 变更单id
     * @return 是否有权限
     */
    @ApiOperation("是否有权限查看变更单详情")
    @GetMapping("hasPermission/{id}")
    public BaseResult<Boolean> hasPermission(@PathVariable("id") Long id) {
        return BaseResult.ofSuccess(bizPurchaseOrderChangeService.hasPermission(id));
    }

    /**
     * 变更单产品分页查询
     */
    @ApiOperation("变更单产品分页查询")
    @PostMapping("products")
    public BaseResult<Page<BizPurchaseOrderProduct>> findProductsByChangeId(
            @Validated @RequestBody BizPurchaseOrderChangeProductReqVo reqVo) {
        return bizPurchaseOrderChangeService.findProductsByChangeId(reqVo);
    }

    /**
     * 查询变更单操作记录
     */
    @ApiOperation("查询变更单操作记录")
    @PostMapping("operation/record/page")
    public BaseResult<Page<BizOrderChangeRecord>> getOperationRecord(
            @Validated @RequestBody BizOrderChangeReqVo reqVo) {
        return orderChangeRecordService.getChangeRecord(reqVo);
    }

    @PostMapping("edit")
    @SysLog(value = "变更单信息修改", logType = LogEnumType.UPDATE)
    @ApiOperation("变更单信息修改")
    public BaseResult<Void> edit(@Validated @RequestBody EditPartialVo partialVo) {
        return bizPurchaseOrderChangeService.edit(partialVo);
    }
}
