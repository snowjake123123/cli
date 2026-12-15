package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.wms.api.dto.migration.InventoryRepairBatchRespDto;
import com.huake.erp.wms.api.dto.migration.InventoryRepairItemRespDto;
import com.huake.erp.wms.api.util.InventoryRepairReceiptDigestUtil;
import com.huake.erp.wms.migration.entity.InventoryRepairTask;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 有界HTTP回执的身份、摘要与证据引用校验，不在正常归集路径读取证据全文。
 *
 * @author kimi0614
 * @since 2026-10-16
 */
public final class HistoricalInventoryRepairReceiptSupport {
    private HistoricalInventoryRepairReceiptSupport() {
    }

    /**
     * 旧协议继续由原页规则校验，新协议附加完整身份及引用清单约束。
     *
     * @param task 原任务快照
     * @param page 原样远程回执
     * @param step 原请求业务阶段
     */
    public static void validate(InventoryRepairTask task, InventoryRepairBatchRespDto page, int step) {
        if (page.getResponseVersion() == null) {
            return;
        }
        if (!Objects.equals(page.getResponseVersion(), 2) || !Objects.equals(page.getTaskId(), task.getId())
                || !Objects.equals(page.getTenantId(), task.getTenantId()) || !Objects.equals(page.getOrgId(), task.getOrgId())
                || !Objects.equals(page.getOperatorId(), task.getCreateBy())
                || !Objects.equals(page.getPrecheckTaskId(), task.getPrecheckTaskId())
                || !Objects.equals(page.getRepairType(), task.getRepairType()) || !Objects.equals(page.getMode(), task.getMode())
                || !Objects.equals(page.getStep(), step) || !Objects.equals(page.getCursorId(), task.getCursorId())
                || !Objects.equals(page.getObjectCount(), page.getItems().size()) || page.getUpdatedRows() == null
                || page.getUpdatedRows() < 0 || task.getMode() == 0 && page.getUpdatedRows() != 0
                || page.getCancellationDigest() != null) {
            invalid();
        }
        page.getItems().forEach(HistoricalInventoryRepairReceiptSupport::validateItem);
        if (page.getItems().stream().map(InventoryRepairItemRespDto::getEvidenceRef).distinct().count() != page.getItems().size()
                || page.getItems().stream().mapToLong(InventoryRepairItemRespDto::getUpdatedRows).sum() != page.getUpdatedRows()
                || !Objects.equals(page.getManifestDigest(), InventoryRepairReceiptDigestUtil.digest(page))
                || JSON.toJSONBytes(page).length > 256 * 1024) {
            invalid();
        }
    }

    /**
     * 新协议取消证明同时校验完整原页身份、空对象清单与清单摘要；旧协议沿用原取消规则。
     *
     * @param task 原任务及页起点
     * @param page 原样取消回执
     * @param step 原请求业务阶段
     */
    public static void validateCancellation(InventoryRepairTask task, InventoryRepairBatchRespDto page, int step) {
        if (page.getResponseVersion() == null) {
            return;
        }
        if (!Objects.equals(page.getResponseVersion(), 2) || !Objects.equals(page.getTaskId(), task.getId())
                || !Objects.equals(page.getTenantId(), task.getTenantId()) || !Objects.equals(page.getOrgId(), task.getOrgId())
                || !Objects.equals(page.getOperatorId(), task.getCreateBy())
                || !Objects.equals(page.getPrecheckTaskId(), task.getPrecheckTaskId())
                || !Objects.equals(page.getRepairType(), task.getRepairType()) || !Objects.equals(page.getMode(), task.getMode())
                || !Objects.equals(page.getStep(), step) || !Objects.equals(page.getCursorId(), task.getCursorId())
                || !Objects.equals(page.getObjectCount(), 0) || !Objects.equals(page.getUpdatedRows(), 0L)
                || !Boolean.TRUE.equals(page.getCancelled()) || !Boolean.FALSE.equals(page.getFinished())
                || !Objects.equals(page.getNextCursorId(), task.getCursorId()) || !hash(page.getCancellationDigest())
                || page.getItems() == null || !page.getItems().isEmpty()
                || !Objects.equals(page.getManifestDigest(), InventoryRepairReceiptDigestUtil.digest(page))
                || JSON.toJSONBytes(page).length > 256 * 1024) {
            invalid();
        }
    }

    private static void validateItem(InventoryRepairItemRespDto item) {
        if (item.getBeforePayload() != null || item.getAfterPayload() != null || !JHLongUtil.isNotNullOrZero(item.getEvidenceRef())
                || item.getEvidenceRef() <= 0 || !bytes(item.getBeforeBytes()) || !bytes(item.getAfterBytes())
                || !hash(item.getBeforeDigest()) || !hash(item.getAfterDigest()) || !hash(item.getEvidenceDigest())
                || item.getUpdatedRows() == null || item.getUpdatedRows() < 0 || !code(item.getReasonCode())
                || item.getIssueCodes() == null || item.getIssueCodes().size() > 128
                || item.getIssueCodes().stream().anyMatch(value -> !code(value))
                || new HashSet<>(item.getIssueCodes()).size() != item.getIssueCodes().size()
                || !item.getIssueCodes().equals(item.getIssueCodes().stream().sorted().toList())) {
            invalid();
        }
    }

    /**
     * 保存原页身份和证据索引，按需读取WMS已存的完整审计或无差异摘要审计。
     *
     * @param page 已校验的小回执
     * @param item 原对象索引
     * @param kind 0前像、1后像
     * @return 可按需分块读取的引用信封
     */
    public static String reference(InventoryRepairBatchRespDto page, InventoryRepairItemRespDto item, int kind) {
        JSONObject value = new JSONObject();
        value.put("evidenceReferenceVersion", 2);
        value.put("taskId", page.getTaskId());
        value.put("tenantId", page.getTenantId());
        value.put("orgId", page.getOrgId());
        value.put("operatorId", page.getOperatorId());
        value.put("precheckTaskId", page.getPrecheckTaskId());
        value.put("repairType", page.getRepairType());
        value.put("mode", page.getMode());
        value.put("step", page.getStep());
        value.put("cursorId", page.getCursorId());
        value.put("manifestDigest", page.getManifestDigest());
        value.put("targetId", item.getTargetId());
        value.put("evidenceRef", item.getEvidenceRef());
        value.put("payloadKind", kind);
        value.put("totalBytes", kind == 0 ? item.getBeforeBytes() : item.getAfterBytes());
        value.put("payloadDigest", kind == 0 ? item.getBeforeDigest() : item.getAfterDigest());
        value.put("evidenceDigest", item.getEvidenceDigest());
        if (kind == 1) {
            value.put("issues", item.getIssueCodes().stream().map(code -> Map.of("code", code)).toList());
        }
        return JSON.toJSONString(value);
    }

    /**
     * 按协议读取完整问题码，避免将引用回执误当成没有诊断证据。
     *
     * @param row 已校验的原对象结果
     * @return 新协议问题码，旧协议返回空集合，由调用方解析原JSON
     */
    public static List<String> issueCodes(InventoryRepairItemRespDto row) {
        return row.getEvidenceRef() == null ? List.of() : row.getIssueCodes();
    }

    private static boolean bytes(Long value) {
        return value != null && value >= 0 && value <= Integer.MAX_VALUE;
    }

    private static boolean hash(String value) {
        return value != null && value.matches("[a-f0-9]{64}");
    }

    private static boolean code(String value) {
        return value != null && !value.isBlank() && value.matches("[ -~]{1,128}");
    }

    private static void invalid() {
        throw new IllegalStateException("REPAIR_REMOTE_PAGE_INVALID");
    }
}
