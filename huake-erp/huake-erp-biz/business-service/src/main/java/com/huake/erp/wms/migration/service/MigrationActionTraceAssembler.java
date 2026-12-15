package com.huake.erp.wms.migration.service;

import com.huake.erp.wms.api.dto.migration.MigrationActionBillDto;
import com.huake.erp.wms.api.dto.migration.MigrationActionTraceDto;
import com.huake.erp.wms.migration.model.MigrationActionDescriptor;
import com.huake.erp.wms.migration.model.MigrationActionTraceSourceRecord;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 历史库存动作三层单据轨迹组装器。
 *
 * @author kimi0614
 * @since 2026-09-17
 */
@Service
public class MigrationActionTraceAssembler {

    /**
     * 校验来源候选并按动作身份稳定组装轨迹。
     *
     * @param stageCode 来源阶段
     * @param sourceId  来源记录主键
     * @param records   动作单据候选
     * @return 按动作类型和动作键排序的轨迹
     */
    public List<MigrationActionTraceDto> assemble(String stageCode, Long sourceId,
                                                  List<MigrationActionTraceSourceRecord> records) {
        if (records == null || records.isEmpty()) {
            throw blocked(stageCode, sourceId, "ACTION_BILL_MISSING", null);
        }
        Set<String> identities = new HashSet<>();
        List<MigrationActionTraceDto> traces = records.stream().map(record -> {
            validateRecord(stageCode, sourceId, record);
            String identity = record.getActionType() + "|" + record.getActionKey();
            if (!identities.add(identity)) {
                throw blocked(stageCode, sourceId, "ACTION_BILL_AMBIGUOUS", record.getActionKey());
            }
            return toTrace(record);
        }).sorted(Comparator.comparing(MigrationActionTraceDto::getActionType)
                .thenComparing(MigrationActionTraceDto::getActionKey)).toList();
        String sceneCode = records.get(0).getSceneCode();
        if (records.stream().anyMatch(record -> !sceneCode.equals(record.getSceneCode()))) {
            throw blocked(stageCode, sourceId, "ACTION_SCENE_AMBIGUOUS", null);
        }
        return traces;
    }

    /**
     * 将单据候选展开为来源实际产生的动作，并执行唯一性和完整性校验。
     *
     * @param stageCode  来源阶段
     * @param sourceId   来源记录主键
     * @param candidates 三层单据候选
     * @param actions    来源实际动作
     * @return 稳定排序的动作轨迹
     */
    public List<MigrationActionTraceDto> assembleActions(String stageCode, Long sourceId,
                                                         List<MigrationActionTraceSourceRecord> candidates,
                                                         List<MigrationActionDescriptor> actions) {
        if (actions == null || actions.isEmpty()) {
            throw blocked(stageCode, sourceId, "ACTION_IDENTITY_MISSING", null);
        }
        List<MigrationActionTraceSourceRecord> records = candidates == null ? List.of()
                : candidates.stream().flatMap(candidate -> actions.stream()
                .map(action -> withAction(candidate, action))).toList();
        return assemble(stageCode, sourceId, records);
    }

    private MigrationActionTraceSourceRecord withAction(MigrationActionTraceSourceRecord source,
                                                        MigrationActionDescriptor action) {
        MigrationActionTraceSourceRecord target = new MigrationActionTraceSourceRecord();
        target.setSourceId(source.getSourceId());
        target.setSceneCode(source.getSceneCode());
        target.setActionType(action.actionType());
        target.setActionKey(action.actionKey());
        target.setOriginBillType(source.getOriginBillType());
        target.setOriginBillId(source.getOriginBillId());
        target.setOriginBillCode(source.getOriginBillCode());
        target.setOriginBillCreatorId(source.getOriginBillCreatorId());
        target.setOriginLineId(source.getOriginLineId());
        target.setBusinessBillType(source.getBusinessBillType());
        target.setBusinessBillId(source.getBusinessBillId());
        target.setBusinessBillCode(source.getBusinessBillCode());
        target.setBusinessBillCreatorId(source.getBusinessBillCreatorId());
        target.setBusinessLineId(source.getBusinessLineId());
        target.setExecutionBillType(source.getExecutionBillType());
        target.setExecutionBillId(source.getExecutionBillId());
        target.setExecutionBillCode(source.getExecutionBillCode());
        target.setExecutionBillCreatorId(source.getExecutionBillCreatorId());
        target.setExecutionLineId(source.getExecutionLineId());
        target.setSupplyPlanBillId(source.getSupplyPlanBillId());
        target.setSupplyPlanBillCode(source.getSupplyPlanBillCode());
        target.setSupplyPlanBillCreatorId(source.getSupplyPlanBillCreatorId());
        target.setSupplyPlanLineId(source.getSupplyPlanLineId());
        target.setRelatedOrderBillType(source.getRelatedOrderBillType());
        target.setRelatedOrderBillId(source.getRelatedOrderBillId());
        target.setRelatedOrderBillCode(source.getRelatedOrderBillCode());
        target.setRelatedOrderBillCreatorId(source.getRelatedOrderBillCreatorId());
        target.setRelatedOrderLineId(source.getRelatedOrderLineId());
        return target;
    }

    private MigrationActionTraceDto toTrace(MigrationActionTraceSourceRecord record) {
        MigrationActionTraceDto trace = new MigrationActionTraceDto();
        trace.setActionType(record.getActionType());
        trace.setActionKey(record.getActionKey());
        trace.setOriginSourceBill(bill(record.getOriginBillType(), record.getOriginBillId(),
                record.getOriginBillCode(), record.getOriginBillCreatorId()));
        trace.setBusinessBill(bill(record.getBusinessBillType(), record.getBusinessBillId(),
                record.getBusinessBillCode(), record.getBusinessBillCreatorId()));
        trace.setBusinessLineId(record.getBusinessLineId());
        trace.setExecutionBill(bill(record.getExecutionBillType(), record.getExecutionBillId(),
                record.getExecutionBillCode(), record.getExecutionBillCreatorId()));
        trace.setExecutionLineId(record.getExecutionLineId());
        return trace;
    }

    private MigrationActionBillDto bill(Integer type, Long id, String code, Long creatorId) {
        MigrationActionBillDto bill = new MigrationActionBillDto();
        bill.setOrderType(type);
        bill.setOrderId(id);
        bill.setOrderCode(code);
        bill.setCreatorId(creatorId);
        return bill;
    }

    private void validateRecord(String stageCode, Long sourceId, MigrationActionTraceSourceRecord record) {
        if (record == null || record.getSourceId() == null || !record.getSourceId().equals(sourceId)
                || blank(record.getSceneCode()) || record.getActionType() == null || blank(record.getActionKey())
                || invalidOriginBill(record.getOriginBillType(), record.getOriginBillId(), record.getOriginBillCode(),
                record.getOriginBillCreatorId())
                || invalidBill(record.getBusinessBillType(), record.getBusinessBillId(), record.getBusinessBillCode(),
                record.getBusinessBillCreatorId())
                || invalidBill(record.getExecutionBillType(), record.getExecutionBillId(), record.getExecutionBillCode(),
                record.getExecutionBillCreatorId())
                || invalidId(record.getBusinessLineId()) || invalidId(record.getExecutionLineId())) {
            // 期初导入数据无源单（用户定稿口径）：三层统一为 type=0/id=-999/编号「期初导入」，
            // 不落入常规单据正数校验；编号缺失仍阻断。
            if (record != null && isOpeningImportTrace(record)) {
                if (blank(record.getOriginBillCode()) || blank(record.getBusinessBillCode())
                        || blank(record.getExecutionBillCode())) {
                    throw blocked(stageCode, sourceId, "ACTION_BILL_MISSING", record.getActionKey());
                }
                return;
            }
            throw blocked(stageCode, sourceId, "ACTION_BILL_MISSING",
                    record == null ? null : record.getActionKey());
        }
    }

    /**
     * origin 层单据校验（用户定稿口径）：赠品/次品类型采购入库单无上游采购单时，
     * origin 层 type=0、编号空、制单人空为合法虚拟上游单据；其余仍按常规正数校验。
     */
    private boolean invalidOriginBill(Integer type, Long id, String code, Long creatorId) {
        if (type == null) {
            return true;
        }
        if (type == 0) {
            return false;
        }
        return invalidId(id) || blank(code) || invalidCreator(creatorId);
    }

    /**
     * 是否期初导入动作轨迹：三层单据全部为 type=0/id=-999 的期初导入虚拟单据（用户定稿口径）。
     */
    private boolean isOpeningImportTrace(MigrationActionTraceSourceRecord record) {
        return isOpeningImportBill(record.getOriginBillType(), record.getOriginBillId())
                && isOpeningImportBill(record.getBusinessBillType(), record.getBusinessBillId())
                && isOpeningImportBill(record.getExecutionBillType(), record.getExecutionBillId());
    }

    private boolean isOpeningImportBill(Integer type, Long id) {
        return Integer.valueOf(0).equals(type) && Long.valueOf(-999).equals(id);
    }

    private boolean invalidBill(Integer type, Long id, String code, Long creatorId) {
        return type == null || invalidId(id) || blank(code) || invalidCreator(creatorId);
    }

    /**
     * 制单人校验：-1 为系统制单（历史单据重出等场景），仅空与 0 视为缺失。
     *
     * @param creatorId 单据制单人 ID
     * @return 是否无效
     */
    private boolean invalidCreator(Long creatorId) {
        return creatorId == null || creatorId == 0;
    }

    private boolean invalidId(Long value) {
        return value == null || value <= 0;
    }

    private boolean blank(String value) {
        return value == null || value.isBlank();
    }

    private IllegalStateException blocked(String stageCode, Long sourceId, String code, String actionKey) {
        return new IllegalStateException(code + ":stage=" + stageCode + ":sourceId=" + sourceId
                + (actionKey == null ? "" : ":actionKey=" + actionKey));
    }
}
