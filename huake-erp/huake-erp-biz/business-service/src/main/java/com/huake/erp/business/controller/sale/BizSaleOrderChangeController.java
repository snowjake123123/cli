package com.huake.erp.business.controller.sale;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.sale.BizSaleOrderChange;
import com.huake.erp.business.service.sale.BizSaleOrderChangeService;
import com.huake.erp.business.vo.req.sale.BizDomesticOrderChangeEditVo;
import com.huake.erp.business.vo.req.sale.BizExportOrderChangeEditVo;
import com.huake.erp.business.vo.req.sale.BizSaleChangeVersionInfoReqVo;
import com.huake.erp.business.vo.req.sale.BizSaleOrderChangeReqVo;
import com.huake.erp.business.vo.req.sale.BizSaleOrderVersionCompareReqVo;
import com.huake.erp.business.vo.resp.BizSaleOrderChangeListVo;
import com.huake.erp.business.vo.resp.sale.BizDomesticOrderChangeRespVo;
import com.huake.erp.business.vo.resp.sale.BizDomesticOrderVersionCompareRespVo;
import com.huake.erp.business.vo.resp.sale.BizDomesticProductVersionCompareRespVo;
import com.huake.erp.business.vo.resp.sale.BizExportOrderChangeRespVo;
import com.huake.erp.business.vo.resp.sale.BizExportOrderVersionCompareRespVo;
import com.huake.erp.business.vo.resp.sale.BizExportProductVersionCompareRespVo;
import com.huake.erp.business.vo.resp.sale.BizSaleChangeVersionInfoVo;
import com.huake.erp.business.vo.resp.sale.BizSaleOrderBaseChangeVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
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
 * 销售变更单 Controller
 *
 * @author xiaokang
 * @since 2026-03-10
 */
@Api(tags = "销售变更单(含内销、出口)")
@RestController
@RequestMapping(BIZ + "sale/order/change")
public class BizSaleOrderChangeController {

    @Resource
    private BizSaleOrderChangeService saleOrderChangeService;

    /**
     * 列表查询
     */
    @ApiOperation("变更单列表")
    @PostMapping("list")
    public BaseResult<Page<BizSaleOrderChangeListVo>> getList(@RequestBody BizSaleOrderChangeReqVo reqVo) {
        return BaseResult.ofSuccess(saleOrderChangeService.getList(reqVo));
    }

    /**
     * 变更人漏斗
     */
    @ApiOperation("获取变更人漏斗数据")
    @PostMapping("changePerson")
    public BaseResult<Page<SysUser>> getChangePersonList(@RequestBody BizSaleOrderChangeReqVo reqVo) {
        return BaseResult.ofSuccess(saleOrderChangeService.getChangePersonList(reqVo));
    }

    /**
     * 制单人漏斗
     */
    @ApiOperation("获取源制单人漏斗数据")
    @PostMapping("sourcePreparedBy")
    public BaseResult<Page<SysUser>> getSourcePreparedByList(@RequestBody BizSaleOrderChangeReqVo reqVo) {
        return BaseResult.ofSuccess(saleOrderChangeService.getSourcePreparedByList(reqVo));
    }

    /**
     * 出口订单变更前置黑名单校验
     *
     * @param saleOrderId 销售订单Id
     * @return 是否可以发起
     */
    @ApiOperation("出口订单变更前置黑名单校验")
    @PostMapping("beforeExportBlackListValidation/{saleOrderId}")
    public BaseResult<Object> beforeExportBlackListValidation(@PathVariable Long saleOrderId) {
        return saleOrderChangeService.beforeExportBlackListValidation(saleOrderId);
    }

    /**
     * 保存出口订单变更单
     *
     * @param editVo 保存入参对象
     * @return 是否成功
     */
    @ApiOperation("保存出口订单变更单")
    @PostMapping("export/add")
    @SysLog(value = "保存出口订单变更单", logType = LogEnumType.INSERT)
    public BaseResult<BizSaleOrderChange> addExport(@Validated @RequestBody BizExportOrderChangeEditVo editVo) {
        return saleOrderChangeService.addExport(editVo, true);
    }

    /**
     * 提交出口订单变更单
     *
     * @param editVo 提交入参对象
     * @return 是否成功
     */
    @ApiOperation("提交出口订单变更单")
    @PostMapping("export/submit")
    @SysLog(value = "提交出口订单变更单", logType = LogEnumType.UPDATE)
    public BaseResult<BizSaleOrderChange> submitExport(@Validated @RequestBody BizExportOrderChangeEditVo editVo) {
        return saleOrderChangeService.submitExport(editVo);
    }

    /**
     * 内销订单变更前置黑名单校验
     *
     * @param saleOrderId 销售订单Id
     * @return 是否可以发起
     */
    @ApiOperation("内销订单变更前置黑名单校验")
    @PostMapping("beforeDomesticBlackListValidation/{saleOrderId}")
    public BaseResult<Object> beforeDomesticBlackListValidation(@PathVariable Long saleOrderId) {
        return saleOrderChangeService.beforeDomesticBlackListValidation(saleOrderId);
    }

    /**
     * 保存内销订单变更单
     *
     * @param editVo 保存入参对象
     * @return 是否成功
     */
    @ApiOperation("保存内销订单变更单")
    @PostMapping("domestic/add")
    @SysLog(value = "保存内销订单变更单", logType = LogEnumType.INSERT)
    public BaseResult<BizSaleOrderChange> addDomestic(@Validated @RequestBody BizDomesticOrderChangeEditVo editVo) {
        return saleOrderChangeService.addDomestic(editVo, true);
    }

    /**
     * 提交内销订单变更单
     *
     * @param editVo 提交入参对象
     * @return 是否成功
     */
    @ApiOperation("提交内销订单变更单")
    @PostMapping("domestic/submit")
    @SysLog(value = "提交内销订单变更单", logType = LogEnumType.UPDATE)
    public BaseResult<BizSaleOrderChange> submitDomestic(@Validated @RequestBody BizDomesticOrderChangeEditVo editVo) {
        return saleOrderChangeService.submitDomestic(editVo);
    }

    /**
     * 取消提交出口订单变更单
     *
     * @param id 变更单ID
     * @return 是否成功
     */
    @ApiOperation("取消提交出口订单变更单")
    @PostMapping("export/cancelSubmit/{id}")
    @SysLog(value = "取消提交出口订单变更单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> cancelSubmitExport(@PathVariable Long id) {
        return saleOrderChangeService.cancelSubmit(id);
    }

    /**
     * 取消提交内销订单变更单
     *
     * @param id 变更单ID
     * @return 是否成功
     */
    @ApiOperation("取消提交内销订单变更单")
    @PostMapping("domestic/cancelSubmit/{id}")
    @SysLog(value = "取消提交内销订单变更单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> cancelSubmitDomestic(@PathVariable Long id) {
        return saleOrderChangeService.cancelSubmit(id);
    }

    /**
     * 撤回出口订单变更单
     *
     * @param saleOrderId 销售单ID
     * @return 是否成功
     */
    @ApiOperation("撤回出口订单变更单")
    @PostMapping("export/revokeSubmit/{saleOrderId}")
    @SysLog(value = "撤回出口订单变更单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> revokeSubmitExport(@PathVariable Long saleOrderId) {
        return saleOrderChangeService.revokeSubmit(saleOrderId);
    }

    /**
     * 撤回内销订单变更单
     *
     * @param saleOrderId 销售单ID
     * @return 是否成功
     */
    @ApiOperation("撤回内销订单变更单")
    @PostMapping("domestic/revokeSubmit/{saleOrderId}")
    @SysLog(value = "撤回内销订单变更单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> revokeSubmitDomestic(@PathVariable Long saleOrderId) {
        return saleOrderChangeService.revokeSubmit(saleOrderId);
    }

    /**
     * 删除销售变更单
     *
     * @param idList 变更单ID列表
     * @return 是否成功
     */
    @ApiOperation("删除销售变更单")
    @PostMapping("delete")
    @SysLog(value = "删除销售变更单", logType = LogEnumType.DEL)
    public BaseResult<BizSaleOrderChange> delete(@RequestBody List<Long> idList) {
        return saleOrderChangeService.delete(idList);
    }

    /**
     * 出口订单变更单-根据id获取详细信息
     *
     * @param id 变更单id
     * @return 变更单详情
     */
    @ApiOperation("出口订单变更单-根据id获取详细信息")
    @GetMapping("export/detail/{id}")
    public BaseResult<BizExportOrderChangeRespVo> findByIdExport(@PathVariable("id") Long id) {
        return saleOrderChangeService.findByIdExport(id, false);
    }

    /**
     * 是否有权限查看销售变更
     *
     * @param id 变更单id
     * @return 是否有权限
     */
    @ApiOperation("是否有权限查看销售变更")
    @GetMapping("hasPermission/{id}")
    public BaseResult<BizSaleOrderBaseChangeVo> hasPermission(@PathVariable("id") Long id) {
        return BaseResult.ofSuccess(saleOrderChangeService.hasPermission(id));
    }

    /**
     * 内销订单变更单-根据id获取详细信息
     *
     * @param id 变更单id
     * @return 变更单详情
     */
    @ApiOperation("内销订单变更单-根据id获取详细信息")
    @GetMapping("domestic/detail/{id}")
    public BaseResult<BizDomesticOrderChangeRespVo> findByIdDomestic(@PathVariable("id") Long id) {
        return saleOrderChangeService.findByIdDomestic(id, false);
    }

    // ==================== 版本对比 ====================

    /**
     * 出口订单变更单版本对比详情
     */
    @ApiOperation("出口订单变更单版本对比详情")
    @PostMapping("export/version/compare")
    public BaseResult<BizExportOrderVersionCompareRespVo> getVersionCompareDetailExport(
            @Validated @RequestBody BizSaleOrderVersionCompareReqVo reqVo) {
        return saleOrderChangeService.getVersionCompareDetailExport(reqVo);
    }

    /**
     * 内销订单变更单版本对比详情
     */
    @ApiOperation("内销订单变更单版本对比详情")
    @PostMapping("domestic/version/compare")
    public BaseResult<BizDomesticOrderVersionCompareRespVo> getVersionCompareDetailDomestic(
            @Validated @RequestBody BizSaleOrderVersionCompareReqVo reqVo) {
        return saleOrderChangeService.getVersionCompareDetailDomestic(reqVo);
    }

    /**
     * 出口订单变更单版本对比产品列表
     */
    @ApiOperation("出口订单变更单版本对比产品列表")
    @PostMapping("export/version/compare/products")
    public BaseResult<BizExportProductVersionCompareRespVo> getVersionCompareProductsExport(
            @Validated @RequestBody BizSaleOrderVersionCompareReqVo reqVo) {
        return saleOrderChangeService.getVersionCompareProductsExport(reqVo);
    }

    /**
     * 内销订单变更单版本对比产品列表
     */
    @ApiOperation("内销订单变更单版本对比产品列表")
    @PostMapping("domestic/version/compare/products")
    public BaseResult<BizDomesticProductVersionCompareRespVo> getVersionCompareProductsDomestic(
            @Validated @RequestBody BizSaleOrderVersionCompareReqVo reqVo) {
        return saleOrderChangeService.getVersionCompareProductsDomestic(reqVo);
    }

    /**
     * 销售变更单版本对比查询信息（出口/内销通用）
     */
    @ApiOperation("销售变更单版本对比查询信息")
    @PostMapping("version/compare/info")
    public BaseResult<BizSaleChangeVersionInfoVo> getVersionInfo(
            @Validated @RequestBody BizSaleChangeVersionInfoReqVo reqVo) {
        return saleOrderChangeService.getVersionInfo(reqVo);
    }

    /**
     * 查询出口订单版本列表
     */
    @ApiOperation("查询出口订单版本列表")
    @GetMapping("export/versions/{orderId}")
    public BaseResult<List<Integer>> getExportVersionList(@PathVariable Long orderId) {
        return saleOrderChangeService.getVersionListByOrderId(orderId,
                BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
    }

    /**
     * 查询内销订单版本列表
     */
    @ApiOperation("查询内销订单版本列表")
    @GetMapping("domestic/versions/{orderId}")
    public BaseResult<List<Integer>> getDomesticVersionList(@PathVariable Long orderId) {
        return saleOrderChangeService.getVersionListByOrderId(orderId,
                BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
    }
}

