package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.wms.api.dto.migration.AlgorithmCostRepairReqDto;
import com.huake.erp.wms.migration.dao.MigrationCostValuationIntentMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * 远程派发前独立提交原意图；远程未知不得改号、重算来源或关闭整轮。
 *
 * @author kimi0614
 * @since 2026-10-17
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MigrationCostValuationIntentService {
    private final MigrationCostValuationIntentMapper mapper;
    private final MigrationDigestService digestService;

    /**
     * 取消证明在WMS先提交后本地归集，不允许根据超时或无回执取消。
     *
     * @param request 已经取得WMS永久取消证明的原命令
     */
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRES_NEW)
    public void cancel(AlgorithmCostRepairReqDto request) {
        var user = SecurityUtil.getSimpleUser();
        if (!Objects.equals(user.getTenantId(), request.getTenantId()) || !Objects.equals(user.getOrgId(), request.getOrgId())
                || !Objects.equals(request.getRequestDigest(), digestService.digestRequestCanonical(request, "requestDigest"))) {
            throw new IllegalStateException("REPAIR_COST_VALUATION_INTENT_CONFLICT");
        }
        if (mapper.cancel(request) != 1) {
            throw new IllegalStateException("REPAIR_COST_VALUATION_INTENT_CONFLICT");
        }
    }

    /**
     * 独立事务保存原请求，外层业务回滚仍保留原请求供原身份恢复。
     *
     * @param request 原稳定页命令
     */
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRES_NEW)
    public void stage(AlgorithmCostRepairReqDto request) {
        var user = SecurityUtil.getSimpleUser();
        if (!Objects.equals(user.getTenantId(), request.getTenantId()) || !Objects.equals(user.getOrgId(), request.getOrgId())
                || !Objects.equals(request.getRequestDigest(), digestService.digestRequestCanonical(request, "requestDigest"))) {
            throw new IllegalStateException("REPAIR_COST_VALUATION_INTENT_CONFLICT");
        }
        mapper.reserve(request, digestService.canonicalize(request));
        JSONObject stored = new JSONObject(mapper.intent(request));
        if (!Objects.equals(stored.getString("requestDigest"), request.getRequestDigest())
                || !Objects.equals(stored.getString("inputDigest"), request.getInputDigest())
                || !Objects.equals(stored.getInteger("status"), 0)) {
            throw new IllegalStateException("REPAIR_COST_VALUATION_INTENT_CONFLICT");
        }
        log.info("算法成本原意图已持久化 task={} cursor={} operation={}",
                request.getTaskId(), request.getCursorId(), request.getOperationId());
    }
}
