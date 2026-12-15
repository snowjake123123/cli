package com.huake.erp.wms.controller;

import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.wms.service.MasterDataSagaRecoveryService;
import com.huake.erp.wms.service.SagaAdminRetryRespAssembler;
import com.huake.erp.wms.vo.req.MasterDataSagaRecoveryReq;
import com.huake.erp.wms.vo.resp.SagaAdminRetryResp;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import javax.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 原主数据Saga受控恢复入口，沿用Token认证，不新增接口白名单。
 *
 * @author kimi0614
 * @since 2026-10-21
 */
@RestController
@RequiredArgsConstructor
@Api(tags = "主数据Saga恢复")
@RequestMapping(ApiUrlConstant.WMS + "saga/master-data-recovery")
public class WmsMasterDataRecoveryController {

    private final MasterDataSagaRecoveryService recoveryService;
    private final SagaAdminRetryRespAssembler assembler;

    /**
     * 核验并收敛旧SKU同步。
     *
     * @param request 原Saga实例
     * @return 原Saga推进结果
     */
    @PostMapping("sku")
    @ApiOperation("核验并收敛旧SKU同步")
    public BaseResult<SagaAdminRetryResp> recoverSku(@Valid @RequestBody MasterDataSagaRecoveryReq request) {
        return BaseResult.ofSuccess(assembler.toResp(recoveryService.recoverSku(request.getSagaId())));
    }

    /**
     * 校正原成功仓位删除标志。
     *
     * @param request 原已完成删除Saga
     * @return 校正结果
     */
    @PostMapping("position-deletion")
    @ApiOperation("校正原成功仓位删除标志")
    public BaseResult<Boolean> repairDeletion(@Valid @RequestBody MasterDataSagaRecoveryReq request) {
        return BaseResult.ofSuccess(recoveryService.repairPositionDeletion(request.getSagaId()));
    }

    /**
     * 受控重试原仓位新增。
     *
     * @param request 原仓位新增Saga
     * @return 原Saga推进结果
     */
    @PostMapping("position")
    @ApiOperation("受控重试原仓位新增")
    public BaseResult<SagaAdminRetryResp> recoverPosition(@Valid @RequestBody MasterDataSagaRecoveryReq request) {
        return BaseResult.ofSuccess(assembler.toResp(recoveryService.recoverPosition(request.getSagaId())));
    }
}
