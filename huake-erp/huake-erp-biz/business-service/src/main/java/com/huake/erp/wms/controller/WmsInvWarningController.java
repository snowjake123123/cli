package com.huake.erp.wms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.wms.service.WmsInvWarningService;
import com.huake.erp.wms.vo.req.WmsInvWarningRuleProductReqVo;
import com.huake.erp.wms.vo.req.WmsInvWarningRuleProductsQueryReqVo;
import com.huake.erp.wms.vo.req.WmsInvWarningRuleQueryReqVo;
import com.huake.erp.wms.vo.req.WmsInvWarningRuleReqVo;
import com.huake.erp.wms.vo.req.WmsInvWarningRuleToggleReqVo;
import com.huake.erp.wms.vo.resp.WmsInvWarningChartResp;
import com.huake.erp.wms.vo.resp.WmsInvWarningRuleRespVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 库存预警规则控制器
 *
 * @author system
 * @since 2024-01-19
 */
@RestController
@RequestMapping(ApiUrlConstant.WMS + "inv-warning")
@Api(tags = "库存预警规则管理")
public class WmsInvWarningController {

    @Resource
    private WmsInvWarningService wmsInvWarningService;

    /**
     * 查询库存预警规则列表
     *
     * @param req 查询条件
     * @return 分页列表
     */
    @PostMapping("/list")
    @ApiOperation("查询库存预警规则列表")
    @SysLog(value = "查询库存预警规则列表", logType = LogEnumType.QUERY)
    public BaseResult<Page<WmsInvWarningRuleRespVo>> queryWarningRuleList(@RequestBody WmsInvWarningRuleQueryReqVo req) {
        return wmsInvWarningService.getWarningRuleList(req);
    }

    /**
     * 查询库存预警规则详情
     *
     * @param id 规则ID
     * @return 规则详情
     */
    @GetMapping("/detail/{id}")
    @ApiOperation("查询库存预警规则详情")
    @SysLog(value = "查询库存预警规则详情", logType = LogEnumType.QUERY)
    public BaseResult<WmsInvWarningRuleRespVo> queryWarningRuleDetail(@PathVariable Long id) {
        return wmsInvWarningService.getWarningRuleDetail(id);
    }

    /**
     * 添加库存预警规则
     *
     * @param req 规则信息
     * @return 操作结果
     */
    @PostMapping("/add")
    @ApiOperation("添加库存预警规则")
    @SysLog(value = "添加库存预警规则", logType = LogEnumType.INSERT)
    public BaseResult<Long> addWarningRule(@RequestBody WmsInvWarningRuleReqVo req) {
        return wmsInvWarningService.addWarningRule(req);
    }

    /**
     * 更新库存预警规则
     *
     * @param req 规则信息
     * @return 操作结果
     */
    @PostMapping("/update")
    @ApiOperation("更新库存预警规则")
    @SysLog(value = "更新库存预警规则", logType = LogEnumType.UPDATE)
    public BaseResult<Object> updateWarningRule(@RequestBody WmsInvWarningRuleReqVo req) {
        return wmsInvWarningService.updateWarningRule(req);
    }

    /**
     * 批量删除库存预警规则
     *
     * @param ids 规则ID列表
     * @return 操作结果
     */
    @PostMapping("/delete")
    @ApiOperation("批量删除库存预警规则")
    @SysLog(value = "批量删除库存预警规则", logType = LogEnumType.DEL)
    public BaseResult<Object> deleteWarningRule(@RequestBody List<Long> ids) {
        return wmsInvWarningService.deleteWarningRule(ids);
    }

    /**
     * 批量启用/禁用库存预警规则
     *
     * @param req 请求参数
     * @return 操作结果
     */
    @PostMapping("/toggle")
    @ApiOperation("批量启用/禁用库存预警规则")
    @SysLog(value = "批量启用/禁用库存预警规则", logType = LogEnumType.UPDATE)
    public BaseResult<Object> toggleWarningRule(@RequestBody WmsInvWarningRuleToggleReqVo req) {
        return wmsInvWarningService.batchUpdateRuleStatus(req);
    }

    /**
     * 检查库存预警
     *
     * @return 操作结果
     */
    @PostMapping("/check")
    @ApiOperation("检查库存预警")
    @SysLog(value = "检查库存预警", logType = LogEnumType.QUERY)
    public BaseResult<Object> checkInventoryWarning() {
        return wmsInvWarningService.checkInventoryWarning();
    }


    /**
     * 添加预警产品
     *
     * @param req 产品信息
     * @return 操作结果
     */
    @PostMapping("/products/add")
    @ApiOperation("添加预警产品")
    @SysLog(value = "添加预警产品", logType = LogEnumType.INSERT)
    public BaseResult<Object> addWarningProducts(@RequestBody WmsInvWarningRuleProductReqVo req) {
        return wmsInvWarningService.addWarningProducts(req);
    }

    /**
     * 删除预警产品
     *
     * @param ruleId 规则ID
     * @param pdId   产品ID
     * @return 操作结果
     */
    @PostMapping("/products/delete/{ruleId}/{pdId}")
    @ApiOperation("删除预警产品")
    @SysLog(value = "删除预警产品", logType = LogEnumType.DEL)
    public BaseResult<Object> deleteWarningProduct(@PathVariable Long ruleId, @PathVariable Long pdId) {
        return wmsInvWarningService.deleteWarningProduct(ruleId, pdId);
    }

    /**
     * 查询规则关联的产品列表（分页）
     *
     * @param req 查询条件
     * @return 产品列表
     */
    @PostMapping("/products")
    @ApiOperation("查询规则关联的产品列表（分页）")
    @SysLog(value = "查询规则关联的产品列表", logType = LogEnumType.QUERY)
    public BaseResult<Page<WmsInvWarningRuleRespVo.ProductInfo>> getProductsByRuleId(@RequestBody WmsInvWarningRuleProductsQueryReqVo req) {
        return wmsInvWarningService.getProductsByRuleId(req);
    }

    /**
     * 获取库存预警统计图数据
     *
     * @param ruleId 规则id
     */
    @PostMapping("/chart/{ruleId}")
    @ApiOperation(value = "获取库存预警统计图数据")
    @SysLog(value = "查询规则关联的产品列表", logType = LogEnumType.QUERY)
    public BaseResult<WmsInvWarningChartResp> getWarningChart(@PathVariable Long ruleId) {
        return wmsInvWarningService.getWarningChart(ruleId);
    }
}
