package com.huake.erp.wms.service;

import cn.hutool.crypto.digest.DigestUtil;
import com.alibaba.fastjson2.JSON;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.SagaErrorCode;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.saga.SagaStepHandler;
import com.huake.erp.saga.dao.SagaStepMapper;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import com.huake.erp.wms.api.dto.SalesRevokeSupersedeReqDto;
import com.huake.erp.wms.api.feign.RemoteWmsOperateService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Objects;

/**
 * 新作废Saga的封旧门禁，远程回执丢失时只按持久化关系重试，不进入库存步骤。
 *
 * @author kimi0614
 * @since 2026-10-18
 */
@Slf4j
@Service
public class InvoiceRevokeSupersedeSagaHandler implements SagaStepHandler {

    /**
     * 封旧步骤路由。
     */
    public static final String HANDLER_KEY = "INVOICE_REVOKE_SUPERSEDE";

    @Resource
    private RemoteWmsOperateService remoteOperateService;

    @Resource
    private SagaStepMapper stepMapper;

    /**
     * 返回封旧处理路由。
     *
     * @return 路由键
     */
    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    /**
     * 只执行已固化的封旧关系；未知远程结果由本步骤幂等收敛。
     *
     * @param saga 新实例
     * @param step 已冻结的新旧请求关系
     */
    @Override
    public void execute(SagaInstance saga, SagaStep step) {
        SalesRevokeSupersedeReqDto request = JSON.parseObject(step.getHandlerPayload(), SalesRevokeSupersedeReqDto.class);
        // 1. 封旧前核对实际落库的新库存步骤，避免计划摘要与真正执行的冻结报文脱节。
        validateReplacement(saga, step, request);
        log.info("开始作废重建封旧门禁，sagaId={}，oldOperationId={}", saga.getId(), request.getOriginalOperationId());
        // 2. 按已持久化的 WMS 原摘要执行封旧；未知结果只重试同一替代关系。
        BaseResult<Boolean> result = remoteOperateService.supersedeSalesRevoke(request);
        if (result == null) {
            throw new ServiceException(WmsErrorCode.WMS_REMOTE_EMPTY_RESPONSE);
        }
        if (!result.isSuccess()) {
            throw new ServiceException(result.errorCode(), result.getArgs());
        }
        if (!Boolean.TRUE.equals(result.getData())) {
            throw new ServiceException(WmsErrorCode.WMS_REMOTE_EMPTY_RESPONSE);
        }
        log.info("作废重建封旧门禁完成，sagaId={}，oldOperationId={}，newOperationId={}",
                saga.getId(), request.getOriginalOperationId(), request.getReplacementOperationId());
    }

    /**
     * 新摘要只校验 ERP 持久报文字节，不与 WMS 的类型化请求摘要混用。
     */
    private void validateReplacement(SagaInstance saga, SagaStep step, SalesRevokeSupersedeReqDto request) {
        SagaStep replacement = stepMapper.selectByStepNo(saga.getId(), step.getStepNo() + 1, step.getStepPhase());
        if (request == null || replacement == null || !Objects.equals(request.getOrgId(), saga.getOrgId())
                || !Objects.equals(replacement.getSagaInstanceId(), saga.getId())
                || !Objects.equals(replacement.getOrgId(), saga.getOrgId())
                || !Objects.equals(replacement.getTenantId(), saga.getTenantId())
                || !Objects.equals(replacement.getDependsOnStepId(), step.getId())
                || !Objects.equals(replacement.getStepType(), 1) || !Objects.equals(replacement.getActionType(), 40)
                || !Objects.equals(replacement.getOperationId(), request.getReplacementOperationId())
                || replacement.getRequestPayload() == null
                || !Objects.equals(replacement.getRequestDigest(), request.getReplacementRequestDigest())
                || !Objects.equals(DigestUtil.sha256Hex(replacement.getRequestPayload()), request.getReplacementRequestDigest())) {
            throw new ServiceException(SagaErrorCode.ACTIVE_CONFLICT);
        }
    }
}
