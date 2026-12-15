package com.huake.erp.wms.controller;

import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ResultCode;
import com.huake.erp.wms.service.SagaAdminRetryRespAssembler;
import com.huake.erp.saga.SagaRecoveryService;
import com.huake.erp.wms.vo.req.SagaAdminRetryReq;
import com.huake.erp.wms.vo.resp.SagaAdminRetryResp;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * Saga 管理端排障接口。
 *
 * <p>强制把退避等待中的 Saga 步骤重置为立即到期并在请求线程内同步推进，
 * 供联调与排障使用，不依赖恢复任务调度；人工修复与终态实例不会被触碰。</p>
 *
 * @author 杨海生
 * @since 2026-09-11
 */
@RestController
@Api(tags = "Saga管理")
@RequestMapping(ApiUrlConstant.WMS + "saga/admin")
public class WmsSagaAdminController {

    @Resource
    private SagaAdminRetryRespAssembler assembler;

    @Resource
    private SagaRecoveryService sagaRecoveryService;

    /**
     * 强制立即重试 Saga
     *
     * @param req 重试请求
     * @return 重置与推进结果快照
     */
    @PostMapping("retry")
    @ApiOperation(value = "强制立即重试Saga", notes = "sagaId为空时处理全部退避等待实例；force默认true跳过退避，同步执行不依赖恢复任务；指定sagaId且force时放行人工修复/结果未知步骤按原operationId重发")
    public BaseResult<SagaAdminRetryResp> retry(@RequestBody(required = false) SagaAdminRetryReq req) {
        Long sagaId = req == null ? null : req.getSagaId();
        if (sagaId != null && !JHLongUtil.isNotNullOrZero(sagaId)) {
            throw new ServiceException(ResultCode.PARAM_MISS);
        }
        boolean force = req == null || !Boolean.FALSE.equals(req.getForce());
        return BaseResult.ofSuccess(assembler.toResp(sagaRecoveryService.retryNow(sagaId, force)));
    }

}
