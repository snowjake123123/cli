package com.huake.erp.product.controller.agent;

import com.huake.erp.common.config.agent.AgentAudit;
import com.huake.erp.common.config.agent.AgentPermission;
import com.huake.erp.common.config.agent.AgentRiskMeter;
import com.huake.erp.common.config.agent.AgentWriteExecutor;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.agent.AgentIdReqVo;
import com.huake.erp.model.base.vo.agent.AgentPageRespVo;
import com.huake.erp.product.service.agent.AgentProductService;
import com.huake.erp.product.vo.agent.AgentProductCreateReqVo;
import com.huake.erp.product.vo.agent.AgentProductDetailRespVo;
import com.huake.erp.product.vo.agent.AgentProductListRespVo;
import com.huake.erp.product.vo.agent.AgentProductPageReqVo;
import com.huake.erp.product.vo.agent.AgentProductSupplierRespVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import javax.annotation.Resource;

/**
 * AI Agent 产品接口（仅 API 令牌访问，网关 /api/agent/product/**）
 *
 * @author kian
 * @since 2026-10-20
 */
@RestController
@RequestMapping("agent/product")
@Api(tags = "AI Agent-产品")
public class AgentProductController {

    @Resource
    private AgentProductService productService;

    @Resource
    private AgentWriteExecutor writeExecutor;

    /**
     * 产品列表
     *
     * @param reqVo 条件
     * @return 分页
     */
    @PostMapping("page")
    @ApiOperation("产品列表")
    @AgentAudit(action = "product.page", targetType = "PRODUCT")
    @AgentRiskMeter(value = AgentRiskMeter.Metric.LIST, archiveType = "product", listIdField = "pdId")
    @AgentPermission(anyOf = {"product:base:page"})
    public BaseResult<AgentPageRespVo<AgentProductListRespVo>> page(@RequestBody AgentProductPageReqVo reqVo) {
        return productService.page(reqVo);
    }

    /**
     * 产品详情
     *
     * @param reqVo 产品 ID
     * @return 详情
     */
    @PostMapping("detail")
    @ApiOperation("产品详情")
    @AgentAudit(action = "product.detail", targetType = "PRODUCT")
    @AgentRiskMeter(value = AgentRiskMeter.Metric.DETAIL, archiveType = "product", idField = "id")
    @AgentPermission(anyOf = {"product:base:seeProduct", "product:base:page"}, menu = {"product:base:page"})
    public BaseResult<AgentProductDetailRespVo> detail(@Validated @RequestBody AgentIdReqVo reqVo) {
        return productService.detail(reqVo.getId());
    }

    /**
     * 产品货源（产品 × 供货商）
     *
     * @param reqVo 产品 ID
     * @return 货源
     */
    @PostMapping("suppliers")
    @ApiOperation("产品货源")
    @AgentAudit(action = "product.suppliers", targetType = "PRODUCT")
    @AgentRiskMeter(value = AgentRiskMeter.Metric.DETAIL, archiveType = "product", idField = "id")
    @AgentPermission(anyOf = {"product:base:sku"}, menu = {"product:base:page"})
    public BaseResult<List<AgentProductSupplierRespVo>> suppliers(@Validated @RequestBody AgentIdReqVo reqVo) {
        return productService.supplierList(reqVo.getId());
    }

    /**
     * 新建产品（简化建档，预览—确认）
     *
     * @param reqVo 入参
     * @return 预览或结果
     */
    @PostMapping("create")
    @ApiOperation("新建产品")
    @AgentAudit(action = "product.create", targetType = "PRODUCT")
    @AgentPermission(anyOf = {"product:base:insert"}, menu = {"product:base:page"})
    public BaseResult<?> create(@Validated @RequestBody AgentProductCreateReqVo reqVo) {
        return writeExecutor.execute("product.create", reqVo,
                () -> productService.previewCreate(reqVo), () -> productService.create(reqVo));
    }
}
