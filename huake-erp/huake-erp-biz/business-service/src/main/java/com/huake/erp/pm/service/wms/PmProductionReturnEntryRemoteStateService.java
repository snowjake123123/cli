package com.huake.erp.pm.service.wms;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.pm.dao.PmProductionReturnEntryMapper;
import com.huake.erp.pm.entity.PmProductionReturnEntry;
import com.huake.erp.wms.service.EntryInboundSagaService;
import javax.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 退料 WMS 幂等操作号与远程状态的回写。
 *
 * <p>所有方法加入调用方事务（REQUIRED）：操作号确定性生成，与审核、作废、完成事务原子提交；
 * 调用方事务通常已持有本单行锁，若挂起外层再以独立事务重写同一行，会等待自身锁直至
 * innodb_lock_wait_timeout 超时（TX-077），因此不得改回 REQUIRES_NEW。</p>
 *
 * @author kimi0614
 * @since 2026-08-13
 */
@Slf4j
@Service
public class PmProductionReturnEntryRemoteStateService {

    @Resource
    private PmProductionReturnEntryMapper pmProductionReturnEntryMapper;

    @Resource
    private EntryInboundSagaService entryInboundSagaService;

    /**
     * 预生成退料确认入库的 WMS 幂等操作号并回写本单。
     *
     * <p>每次审核登记独立取号（采购入库 ERP-ENTRY-CONFIRM 同款模式）：确认链路被 WMS 明确拒绝
     * 终态关闭后，撤回重审会重新登记 Saga，复用固定操作号必撞 wms_saga_step 唯一键
     * uk_ten_org_saga_operation 报 16668（TX-113）。存在活动确认 Saga 且本单已有操作号时
     * 沿用当前号——登记侧本就会幂等跳过，取号必须保持不变供其完成校验回读。</p>
     *
     * @param entryId 退料入库单 ID
     * @return 确认入库幂等操作号
     */
    @Transactional(rollbackFor = Exception.class)
    public String prepareInboundOperation(Long entryId) {
        PmProductionReturnEntry entry = required(entryId);
        String existing = entry.getWmsInboundOperationId();
        if (existing != null && !existing.isBlank() && entryInboundSagaService.isConfirmActive(
                BizSourceBillTypeEnum.PRODUCTION_RETURN_ENTRY_SHEET.getValue(), entryId)) {
            return existing;
        }
        String operationId = "ERP-RETURN-INBOUND-" + entryId + "-" + IdWorker.getId();
        update(entryId, PmProductionReturnEntry::getWmsInboundOperationId, operationId);
        return operationId;
    }

    /**
     * 预生成退料门禁保护操作的 WMS 幂等操作号并回写本单，已有操作号时原样复用。
     *
     * @param entryId 退料入库单 ID
     * @return 门禁保护幂等操作号
     */
    @Transactional(rollbackFor = Exception.class)
    public String prepareGuardOperation(Long entryId) {
        PmProductionReturnEntry entry = required(entryId);
        String operationId = valueOrDefault(entry.getWmsGuardPrepareOperationId(), "ERP-RETURN-GUARD-" + entryId);
        update(entryId, PmProductionReturnEntry::getWmsGuardPrepareOperationId, operationId);
        return operationId;
    }

    /**
     * 预生成退料冲销入库的 WMS 幂等操作号并回写本单，已有操作号时原样复用。
     *
     * @param entryId 退料入库单 ID
     * @return 冲销入库幂等操作号
     */
    @Transactional(rollbackFor = Exception.class)
    public String prepareReverseOperation(Long entryId) {
        PmProductionReturnEntry entry = required(entryId);
        String operationId = valueOrDefault(entry.getWmsReverseOperationId(), "ERP-RETURN-REVERSE-" + entryId);
        update(entryId, PmProductionReturnEntry::getWmsReverseOperationId, operationId);
        return operationId;
    }

    /**
     * 在本单上记录 WMS 远程调用失败状态，供列表展示与人工修复入口定位。
     *
     * @param entryId 退料入库单 ID
     * @param exception 远程调用异常
     */
    @Transactional(rollbackFor = Exception.class)
    public void recordFailure(Long entryId, Exception exception) {
        String message = exception == null || exception.getMessage() == null ? "WMS远程调用失败" : exception.getMessage();
        pmProductionReturnEntryMapper.update(null, new LambdaUpdateWrapper<PmProductionReturnEntry>()
                .eq(PmProductionReturnEntry::getEntryId, entryId)
                .set(PmProductionReturnEntry::getWmsRemoteStatus, 0)
                .set(PmProductionReturnEntry::getWmsRemoteErrorCode, "WMS_REMOTE_FAILED")
                .set(PmProductionReturnEntry::getWmsRemoteErrorMessage, message.length() > 500
                        ? message.substring(0, 500) : message));
    }

    /**
     * 清除本单 WMS 远程失败标记并回写远程成功状态。
     *
     * @param entryId 退料入库单 ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void clearFailureAndMarkSuccess(Long entryId) {
        pmProductionReturnEntryMapper.update(null, new LambdaUpdateWrapper<PmProductionReturnEntry>()
                .eq(PmProductionReturnEntry::getEntryId, entryId)
                .set(PmProductionReturnEntry::getWmsRemoteStatus, 1)
                .set(PmProductionReturnEntry::getWmsRemoteErrorCode, null)
                .set(PmProductionReturnEntry::getWmsRemoteErrorMessage, null));
    }

    /**
     * 清空本单门禁保护操作号，保护提交或取消后不再需要。
     *
     * @param entryId 退料入库单 ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void clearGuardOperation(Long entryId) {
        update(entryId, PmProductionReturnEntry::getWmsGuardPrepareOperationId, null);
    }

    private PmProductionReturnEntry required(Long entryId) {
        PmProductionReturnEntry entry = pmProductionReturnEntryMapper.selectById(entryId);
        if (entry == null) {
            throw new IllegalArgumentException("退料入库单不存在");
        }
        return entry;
    }

    private void update(Long entryId,
                        com.baomidou.mybatisplus.core.toolkit.support.SFunction<PmProductionReturnEntry, String> column,
                        String value) {
        pmProductionReturnEntryMapper.update(null, new LambdaUpdateWrapper<PmProductionReturnEntry>()
                .eq(PmProductionReturnEntry::getEntryId, entryId).set(column, value));
    }

    private String valueOrDefault(String value, String defaultValue) {
        return value == null || value.isBlank() ? defaultValue : value;
    }
}
