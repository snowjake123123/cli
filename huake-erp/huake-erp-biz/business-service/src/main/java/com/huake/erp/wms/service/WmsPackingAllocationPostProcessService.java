package com.huake.erp.wms.service;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.business.service.currency.BaseCurrencyFreezeService;
import com.huake.erp.wms.api.dto.AllocationReallocateRespDto;
import com.huake.erp.wms.api.dto.OperationResultReqDto;
import com.huake.erp.wms.api.dto.OperationResultRespDto;
import com.huake.erp.wms.api.feign.RemoteWmsQueryService;
import com.huake.erp.wms.dao.WmsPackingAllocationPostProcessMapper;
import com.huake.erp.wms.entity.WmsPackingAllocationPostProcess;
import com.huake.erp.wms.service.inv.WmsInventoryOwnershipCostTransferService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * 拣配包装分配成功后的 ERP 幂等后处理服务。
 *
 * @author kimi0614
 * @since 2026-08-13
 */
@Slf4j
@Service
public class WmsPackingAllocationPostProcessService extends
        ServiceImpl<WmsPackingAllocationPostProcessMapper, WmsPackingAllocationPostProcess> {

    private static final int STATUS_PENDING = 0;
    private static final int RETRY_BATCH_SIZE = 100;

    @Resource
    private WmsPackingAllocationPostProcessExecutor executor;
    @Resource
    private RemoteWmsQueryService remoteWmsQueryService;
    @Resource
    private WmsInventoryOwnershipCostTransferService ownershipCostTransferService;
    @Resource
    private BaseCurrencyFreezeService baseCurrencyFreezeService;

    /**
     * 在调用 WMS 前登记本地后处理记录。
     *
     * @param operationId WMS 幂等操作 ID
     * @param packingId 拣配包装单 ID
     * @param packingProductId 受影响产品行 ID
     * @return 后处理记录
     */
    public WmsPackingAllocationPostProcess prepare(String operationId, Long packingId, Long packingProductId) {
        WmsPackingAllocationPostProcess existing = getByOperationId(operationId);
        if (existing != null) {
            return requireSameBusiness(existing, packingId, packingProductId);
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        WmsPackingAllocationPostProcess task = new WmsPackingAllocationPostProcess();
        task.setId(IdWorker.getId());
        task.setOperationId(operationId);
        task.setPackingId(packingId);
        task.setPackingProductId(packingProductId);
        task.setStatus(STATUS_PENDING);
        task.setRetryCount(0);
        task.setCreateTime(System.currentTimeMillis());
        task.setUpdateTime(System.currentTimeMillis());
        task.setCreateBy(user.getUserId());
        task.setUpdateBy(user.getUserId());
        task.setOrgId(user.getOrgId());
        task.setTenantId(user.getTenantId());
        try {
            save(task);
        } catch (DuplicateKeyException exception) {
            log.info("拣配包装分配后处理记录已存在，operationId={}", operationId);
            return requireSameBusiness(getByOperationId(operationId), packingId, packingProductId);
        }
        return task;
    }

    /**
     * 根据已返回的 WMS 换配结果执行或跳过本地副作用。
     *
     * @param task 后处理记录
     * @param result WMS 换配结果
     */
    public void processResult(WmsPackingAllocationPostProcess task, AllocationReallocateRespDto result) {
        if (task == null || result == null) {
            return;
        }
        try {
            applyResult(task, result);
        } catch (RuntimeException exception) {
            markFailed(task, exception);
            throw exception;
        }
    }

    /**
     * 查询 WMS 幂等操作结果并恢复指定任务。
     */
    public void process(WmsPackingAllocationPostProcess task) {
        if (task == null) {
            return;
        }
        try {
            OperationResultRespDto operationResult = operationResult(task);
            if (Boolean.TRUE.equals(operationResult.getInventoryMovementEffectiveFlag())) {
                // 有效流水路径同样重放专采转公共的成本转移；失败时 markFailed 由重试 job 再次收敛（TX-057）。
                settleOwnershipTransfers(task, operationResult.getActionResult());
                executor.execute(task.getId());
                return;
            }
            if (Integer.valueOf(2).equals(operationResult.getOperationStatus())) {
                AllocationReallocateRespDto result = JSON.parseObject(
                        JSON.toJSONString(operationResult.getActionResult()), AllocationReallocateRespDto.class);
                applyResult(task, result);
                return;
            }
            if (Integer.valueOf(3).equals(operationResult.getOperationStatus())) {
                completeWithoutSideEffects(task);
                return;
            }
            throw new ServiceException(WmsErrorCode.WMS_RESPONSE_LINE_STATUS_INVALID,
                    task.getOperationId(), operationResult.getOperationStatus());
        } catch (RuntimeException exception) {
            markFailed(task, exception);
            throw exception;
        }
    }

    /**
     * 尝试立即核对 WMS 结果，不覆盖原远程调用异常。
     *
     * @param task 后处理记录
     */
    public void reconcileQuietly(WmsPackingAllocationPostProcess task) {
        try {
            process(task);
        } catch (RuntimeException exception) {
            log.info("拣配包装分配结果暂未确认，operationId={}", task.getOperationId());
        }
    }

    /**
     * 换配被 WMS 业务规则明确拒绝后本地闭环后处理记录。
     *
     * <p>拒绝响应到达即代表 WMS 未执行任何库存写与副作用，无需再远程查询操作结果对账，
     * 仅将本地后处理记录标记完成，避免失败路径多一次对账远程调用（约几百毫秒）。</p>
     *
     * @param task 后处理记录
     */
    public void completeRejectedQuietly(WmsPackingAllocationPostProcess task) {
        try {
            completeWithoutSideEffects(task);
        } catch (RuntimeException exception) {
            log.info("拣配包装分配拒绝后本地闭环失败，operationId={}", task.getOperationId());
        }
    }

    /**
     * 跨租户重试待处理或失败记录，并逐条恢复原操作用户上下文。
     *
     * @return 成功完成或已幂等完成的记录数
     */
    public int retryFailed() {
        List<WmsPackingAllocationPostProcess> tasks = baseMapper.selectRetryableIgnoreTenant(RETRY_BATCH_SIZE);
        int successCount = 0;
        for (WmsPackingAllocationPostProcess task : tasks) {
            // GGXM-2285：跳过本位币切换冻结组织的任务（process 写订单/成本/结转表，与切换
            // 重算并发交叉；处理幂等，冻结解除后下轮重试自然收敛）
            if (baseCurrencyFreezeService.isFrozen(task.getOrgId())) {
                log.warn("组织本位币切换执行中，拣配包装分配后处理重试延后，orgId = {}, operationId = {}",
                        task.getOrgId(), task.getOperationId());
                continue;
            }
            SecurityUserInfo previous = HuakeSecurityContextHolder.getContext();
            try {
                HuakeSecurityContextHolder.setContext(SecurityUserInfo.build(
                        task.getTenantId(), task.getOrgId(), task.getCreateBy()));
                process(task);
                successCount++;
            } catch (RuntimeException exception) {
                log.error("重试拣配包装分配后处理失败，operationId={}", task.getOperationId(), exception);
            } finally {
                if (previous == null) {
                    HuakeSecurityContextHolder.clearContext();
                } else {
                    HuakeSecurityContextHolder.setContext(previous);
                }
            }
        }
        return successCount;
    }

    private WmsPackingAllocationPostProcess getByOperationId(String operationId) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        return baseMapper.selectByOperationId(operationId, user.getOrgId());
    }

    private WmsPackingAllocationPostProcess requireSameBusiness(WmsPackingAllocationPostProcess task,
                                                                 Long packingId,
                                                                 Long packingProductId) {
        if (task == null || !packingId.equals(task.getPackingId())
                || !packingProductId.equals(task.getPackingProductId())) {
            throw new ServiceException(WmsErrorCode.WMS_LINE_IDENTITY_BROKEN, packingId, packingProductId);
        }
        return task;
    }

    private void applyResult(WmsPackingAllocationPostProcess task, AllocationReallocateRespDto result) {
        // 换配专采转公共后同步转移专项维度成本；settle 按 operationId 幂等，主链路中断由重试 job 重放收敛。
        ownershipCostTransferService.settle(task.getOperationId(), result.getOwnershipChanges());
        if (Boolean.TRUE.equals(result.getInventoryChangedFlag())) {
            executor.execute(task.getId());
        } else {
            completeWithoutSideEffects(task);
        }
    }

    /**
     * 从 WMS 操作结果报文重放专采转公共的成本转移，settle 按 operationId 幂等。
     *
     * @param task 后处理记录
     * @param actionResult WMS 幂等操作结果报文，可为空
     */
    private void settleOwnershipTransfers(WmsPackingAllocationPostProcess task, Object actionResult) {
        if (actionResult == null) {
            return;
        }
        AllocationReallocateRespDto result = JSON.parseObject(
                JSON.toJSONString(actionResult), AllocationReallocateRespDto.class);
        ownershipCostTransferService.settle(task.getOperationId(), result.getOwnershipChanges());
    }

    private OperationResultRespDto operationResult(WmsPackingAllocationPostProcess task) {
        OperationResultReqDto request = new OperationResultReqDto();
        request.setOrgId(task.getOrgId());
        request.setOperationId(task.getOperationId());
        BaseResult<OperationResultRespDto> response = remoteWmsQueryService.getOperationResult(request);
        if (response == null || !response.isSuccess() || response.getData() == null) {
            log.warn("WMS操作结果查询响应为空或失败，operationId={}", task.getOperationId());
            throw new ServiceException(WmsErrorCode.WMS_REMOTE_EMPTY_RESPONSE);
        }
        return response.getData();
    }

    private void completeWithoutSideEffects(WmsPackingAllocationPostProcess task) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        baseMapper.markCompleted(task.getId(), user.getUserId(), System.currentTimeMillis());
    }

    private void markFailed(WmsPackingAllocationPostProcess task, RuntimeException exception) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        int updated = baseMapper.markFailed(task.getId(), truncate(exception.getMessage()), user.getUserId(),
                System.currentTimeMillis());
        if (updated == 0) {
            log.info("拣配包装分配后处理已由其他请求完成，operationId={}", task.getOperationId());
        }
    }

    private String truncate(String message) {
        if (message == null || message.length() <= 1000) {
            return message;
        }
        return message.substring(0, 1000);
    }
}
