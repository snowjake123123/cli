package com.huake.erp.product.service.wms;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.product.dao.PdInfoSkuMapper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.wms.api.dto.InventorySkuSnapshotItemDto;
import com.huake.erp.wms.api.dto.SkuBatchSyncItemDto;
import com.huake.erp.wms.api.dto.SkuBatchSyncReqDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.wms.enums.WmsActionTypeEnum;
import com.huake.erp.wms.enums.WmsSagaRouteEnum;
import com.huake.erp.saga.enums.SagaBusinessEventTypeEnum;
import com.huake.erp.saga.enums.SagaCompensationPolicyEnum;
import com.huake.erp.saga.enums.SagaFactLevelEnum;
import com.huake.erp.saga.enums.SagaStepTypeEnum;
import com.huake.erp.wms.service.dispatch.MasterDataDispatchCompletionService;
import com.huake.erp.saga.SagaStepCommand;
import com.huake.erp.saga.SagaExecutor;
import com.huake.erp.saga.SagaRegisterCommand;
import com.huake.erp.saga.SagaTransactionSupport;
import com.huake.erp.saga.SagaCoordinatorService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 产品档案修改后的 SKU 快照可靠派发服务。
 *
 * <p>产品档案编辑、批量修改在业务事务内冻结修改字段快照并登记派发组，事务提交后
 * 异步同步；WMS 对快照缺失的 SKU 逐条忽略，未建立快照的 SKU 仍由首次库存写操作
 * 创建，故不再预查询 WMS 已有快照。重试按落库报文原样重放，WMS 明确拒绝时告警
 * 人工处置，替代原 afterCommit 吞异常无补偿的实现。</p>
 *
 * @author 杨海生
 * @since 2026-08-19
 */
@Slf4j
@Service
public class ProductSkuModifiedDispatchService {

    /**
     * 单明细最大 SKU 数，与既有快照同步批次保持一致。
     */
    private static final int BATCH_SIZE = 500;

    @Resource
    private InventorySkuSnapshotAssembler inventorySkuSnapshotAssembler;

    @Resource
    private SagaCoordinatorService sagaService;

    @Resource
    private SagaExecutor dispatchExecutor;

    @Resource
    private PdInfoSkuMapper pdInfoSkuMapper;

    /**
     * 在产品档案业务事务内登记 SKU 修改同步派发，事务提交后执行。
     *
     * <p>档案写入后冻结完整内容，版本递增、冻结报文及Saga登记与档案一起提交；
     * 任一步失败回滚，不能保留新档案却漏掉同步事件。</p>
     *
     * @param orgId 业务组织 ID
     * @param pdIds 本次修改的产品 ID 集合
     */
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public void dispatchSkuModifiedFields(Long orgId, Collection<Long> pdIds) {
        List<Long> productIds = pdIds == null ? Collections.emptyList()
                : pdIds.stream().filter(Objects::nonNull).distinct().toList();
        if (orgId == null || productIds.isEmpty()) {
            return;
        }
        log.info("开始登记SKU档案同步，orgId={}，productCount={}", orgId, productIds.size());
        try {
            // 1. 展开产品下的 SKU，无 SKU 时无同步动作
            List<Long> skuPdIds = listSkuPdIds(orgId, productIds);
            if (skuPdIds.isEmpty()) {
                return;
            }
            // 同一SKU的版本推进、报文冻结及Saga登记与档案修改一起提交或回滚。
            if (pdInfoSkuMapper.advanceWmsSyncVersions(orgId, skuPdIds) != skuPdIds.size()) {
                throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
            }
            // 2. 事件级冻结生效时间与快照报文，按 500 一条明细分片
            LocalDateTime effectiveAt = LocalDateTime.now();
            List<SagaStepCommand> details = assembleDetails(orgId, skuPdIds, effectiveAt);
            // 3. 业务事务内登记派发组，提交后异步同步
            SagaInstance saga = sagaService.register(
                    buildRegisterCommand(orgId, productIds, skuPdIds, details));
            SagaTransactionSupport.afterCommit(() -> dispatchExecutor.executeSaga(saga.getId()));
            log.info("SKU档案同步已登记，orgId={}，sagaId={}，skuCount={}", orgId, saga.getId(), skuPdIds.size());
        } catch (Exception ex) {
            log.error("产品档案修改的SKU派发登记失败，回滚档案及同步版本，orgId={}，pdIds={}", orgId, productIds, ex);
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
    }

    /**
     * 一次批量展开产品下全部SKU，报文分片在内存完成。
     */
    private List<Long> listSkuPdIds(Long orgId, List<Long> productIds) {
        return inventorySkuSnapshotAssembler.listSkuPdIds(orgId, productIds);
    }

    /**
     * 组装 SKU 分片明细：快照在准备事务内一次冻结，重试只反序列化落库报文。
     */
    private List<SagaStepCommand> assembleDetails(Long orgId, List<Long> skuPdIds,
                                                           LocalDateTime effectiveAt) {
        List<SagaStepCommand> details = new ArrayList<>();
        List<SkuBatchSyncItemDto> allItems = toSyncItems(inventorySkuSnapshotAssembler.assemble(orgId, skuPdIds));
        int shardNo = 0;
        for (int fromIndex = 0; fromIndex < skuPdIds.size(); fromIndex += BATCH_SIZE) {
            int toIndex = Math.min(fromIndex + BATCH_SIZE, skuPdIds.size());
            List<SkuBatchSyncItemDto> items = allItems.subList(fromIndex, toIndex);
            if (items.isEmpty()) {
                continue;
            }
            SkuBatchSyncReqDto data = new SkuBatchSyncReqDto();
            data.setSkuItems(items);
            WarehouseOperationReqDto<SkuBatchSyncReqDto> request = new WarehouseOperationReqDto<>();
            request.setOperationId("ERP-SKU-MODIFIED-" + IdWorker.getId());
            request.setOrgId(orgId);
            request.setEffectiveAt(effectiveAt);
            request.setData(data);

            SagaStepCommand step = new SagaStepCommand();
            step.setStepNo(shardNo + 1);
            step.setStepType(SagaStepTypeEnum.REMOTE.getValue());
            step.setTargetService(WmsSagaRouteEnum.TARGET_SERVICE.getValue());
            step.setFactLevel(SagaFactLevelEnum.REMOTE_SYNC.getValue());
            step.setExecutorKey(WmsSagaRouteEnum.SKU_MODIFIED.getValue());
            step.setQueryExecutorKey(WmsSagaRouteEnum.OPERATION_RESULT.getValue());
            step.setDependsOnStepNo(shardNo == 0 ? null : shardNo);
            step.setFailurePolicy(SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
            step.setActionType(WmsActionTypeEnum.SKU_MODIFIED.getActionType());
            step.setRequest(request);
            details.add(step);
            shardNo++;
        }
        return details;
    }

    /**
     * 快照条目转批量同步条目，字段同名复制，lineKey 以 skuPdId 定位。
     */
    private List<SkuBatchSyncItemDto> toSyncItems(List<InventorySkuSnapshotItemDto> snapshots) {
        List<SkuBatchSyncItemDto> items = new ArrayList<>(snapshots.size());
        for (InventorySkuSnapshotItemDto snapshot : snapshots) {
            SkuBatchSyncItemDto item = new SkuBatchSyncItemDto();
            BeanUtils.copyProperties(snapshot, item);
            item.setLineKey(String.valueOf(snapshot.getSkuPdId()));
            items.add(item);
        }
        return items;
    }

    /**
     * 组装登记命令：主数据事件彼此独立，门禁键按事件唯一，避免上一次同步
     * 未完成时阻塞下一次产品档案修改。
     */
    private SagaRegisterCommand buildRegisterCommand(Long orgId, List<Long> productIds,
                                                            List<Long> skuPdIds,
                                                            List<SagaStepCommand> details) {
        Map<String, Object> audit = new HashMap<>(4);
        audit.put("orgId", orgId);
        audit.put("pdIds", productIds);
        audit.put("skuPdCount", skuPdIds.size());
        String auditJson = JSON.toJSONString(audit);

        SagaRegisterCommand command = new SagaRegisterCommand();
        command.setBusinessEventType(SagaBusinessEventTypeEnum.SKU_MODIFY.getEventType());
        command.setBusinessType(BizSourceBillTypeEnum.PRODUCT_ARCHIVES.getValue());
        command.setBusinessId(productIds.get(0));
        command.setRootBusinessId(IdWorker.getId());
        command.setBusinessCode(null);
        command.setOldStateJson(auditJson);
        SagaStepCommand completionStep = new SagaStepCommand();
        completionStep.setStepNo(details.size() + 1);
        completionStep.setStepType(SagaStepTypeEnum.LOCAL.getValue());
        completionStep.setDependsOnStepNo(details.size());
        completionStep.setFailurePolicy(SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        completionStep.setHandlerKey(MasterDataDispatchCompletionService.HANDLER_KEY);
        completionStep.setHandlerPayload(auditJson);
        details.add(completionStep);
        command.setSteps(details);
        return command;
    }
}
