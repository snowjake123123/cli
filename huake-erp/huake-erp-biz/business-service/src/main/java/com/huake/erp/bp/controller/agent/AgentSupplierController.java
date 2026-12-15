package com.huake.erp.bp.controller.agent;

import com.huake.erp.bp.service.agent.AgentSupplierService;
import com.huake.erp.bp.vo.agent.AgentSupplierCreateReqVo;
import com.huake.erp.bp.vo.agent.AgentSupplierDetailRespVo;
import com.huake.erp.bp.vo.agent.AgentSupplierListRespVo;
import com.huake.erp.common.config.agent.AgentAudit;
import com.huake.erp.common.config.agent.AgentPermission;
import com.huake.erp.common.config.agent.AgentRiskMeter;
import com.huake.erp.common.config.agent.AgentWriteExecutor;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.agent.AgentIdReqVo;
import com.huake.erp.model.base.vo.agent.AgentPageReqVo;
import com.huake.erp.model.base.vo.agent.AgentPageRespVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * AI Agent 供货商接口（仅 API 令牌访问，网关 /api/agent/bp/supplier/**）
 *
 * @author kian
 * @since 2026-10-20
 */
@RestController
@RequestMapping("agent/bp/supplier")
@Api(tags = "AI Agent-供货商")
public class AgentSupplierController {

    @Resource
    private AgentSupplierService supplierService;

    @Resource
    private AgentWriteExecutor writeExecutor;

    /**
     * 供货商列表
     *
     * @param reqVo 条件
     * @return 分页
     */
    @PostMapping("page")
    @ApiOperation("供货商列表")
    @AgentAudit(action = "supplier.page", targetType = "SUPPLIER")
    @AgentRiskMeter(value = AgentRiskMeter.Metric.LIST, archiveType = "supplier", listIdField = "supplierId")
    @AgentPermission(anyOf = {"bp:supplier:list"})
    public BaseResult<AgentPageRespVo<AgentSupplierListRespVo>> page(@RequestBody AgentPageReqVo reqVo) {
        return supplierService.page(reqVo);
    }

    /**
     * 供货商详情
     *
     * @param reqVo 供货商 ID
     * @return 详情
     */
    @PostMapping("detail")
    @ApiOperation("供货商详情")
    @AgentAudit(action = "supplier.detail", targetType = "SUPPLIER")
    @AgentRiskMeter(value = AgentRiskMeter.Metric.DETAIL, archiveType = "supplier", idField = "id")
    @AgentPermission(anyOf = {"bp:supplier:list:seeFiles"}, menu = {"bp:supplier:list"})
    public BaseResult<AgentSupplierDetailRespVo> detail(@Validated @RequestBody AgentIdReqVo reqVo) {
        return supplierService.detail(reqVo.getId());
    }

    /**
     * 新建供货商（预览—确认）
     *
     * @param reqVo 入参
     * @return 预览或结果
     */
    @PostMapping("create")
    @ApiOperation("新建供货商")
    @AgentAudit(action = "supplier.create", targetType = "SUPPLIER")
    @AgentPermission(anyOf = {"bp:supplier:list:add"}, menu = {"bp:supplier:list"})
    public BaseResult<?> create(@Validated @RequestBody AgentSupplierCreateReqVo reqVo) {
        return writeExecutor.execute("supplier.create", reqVo,
                () -> supplierService.previewCreate(reqVo), () -> supplierService.create(reqVo));
    }
}
