package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.wms.api.dto.migration.InventoryRepairBatchReqDto;
import com.huake.erp.wms.api.dto.migration.InventoryRepairEvidenceChunkReqDto;
import com.huake.erp.wms.api.util.InventoryRepairReceiptDigestUtil;
import com.huake.erp.wms.migration.client.MigrationWmsClient;
import com.huake.erp.wms.migration.dao.InventoryRepairItemMapper;
import com.huake.erp.wms.migration.dao.InventoryRepairTaskMapper;
import com.huake.erp.wms.migration.entity.InventoryRepairItem;
import com.huake.erp.wms.migration.entity.InventoryRepairTask;
import com.huake.erp.wms.vo.req.InventoryRepairEvidenceChunkReqVo;
import com.huake.erp.wms.vo.req.InventoryRepairSubmitReqVo;
import com.huake.erp.wms.vo.resp.InventoryRepairEvidenceChunkRespVo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.util.Base64;
import java.util.Objects;

/**
 * 原创建人授权后读取补修证据；引用证据从WMS按块读取，旧全文在ERP数据库按字节切块。
 *
 * @author kimi0614
 * @since 2026-10-16
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class HistoricalInventoryRepairEvidenceService {
    private final HistoricalInventoryRepairReconcilePersistService reconcilePersistService;
    private final InventoryRepairTaskMapper taskMapper;
    private final InventoryRepairItemMapper itemMapper;
    private final MigrationWmsClient wmsClient;
    private final MigrationDigestService digestService;

    /**
     * 只读获取有界证据块，不接受调用方自定义租户、组织、证据引用或原页身份。
     *
     * @param request 已持久化对象审计及字节范围
     * @return 已验证的原始字节块和全文摘要
     */
    public InventoryRepairEvidenceChunkRespVo chunk(InventoryRepairEvidenceChunkReqVo request) {
        log.debug("开始读取库存补修证据块，taskId={}，itemId={}，offset={}",
                request.getTaskId(), request.getItemId(), request.getOffsetBytes());
        // 1. 使用原根创建人、租户和登录组织授权，再绑定原子任务及对象。
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        reconcilePersistService.authorizedRoot(request.getTaskId(), simpleUser);
        InventoryRepairTask task = taskMapper.selectById(request.getTaskId());
        InventoryRepairItem item = itemMapper.selectEvidenceIndex(request.getItemId());
        if (item == null || task == null || !Objects.equals(item.getTaskId(), task.getId())
                || !Objects.equals(item.getTenantId(), task.getTenantId()) || !Objects.equals(item.getOrgId(), task.getOrgId())) {
            throw new ServiceException(CommonErrorCode.NOT_EXIST);
        }
        String payload = request.getPayloadKind() == 0 ? item.getBeforePayload() : item.getAfterPayload();
        JSONObject reference = payload == null ? null : JSON.parseObject(payload);
        boolean remote = reference != null && Objects.equals(reference.getInteger("evidenceReferenceVersion"), 2);
        // 2. 全文不进入归集路径；当前查询至多获取一个8192字节块。
        InventoryRepairEvidenceChunkRespVo result = remote ? remoteChunk(task, item, reference, request)
                : itemMapper.selectLocalEvidenceChunk(item.getId(), request.getPayloadKind(), request.getOffsetBytes(), request.getLimitBytes());
        if (!remote && result != null && result.getBase64() != null) {
            byte[] bytes = Base64.getDecoder().decode(result.getBase64());
            result.setNextOffsetBytes(request.getOffsetBytes() + bytes.length);
            result.setChunkDigest(InventoryRepairReceiptDigestUtil.sha256(bytes));
            result.setFinished(Objects.equals(result.getNextOffsetBytes(), result.getTotalBytes()));
        }
        validateChunk(request, result);
        log.debug("读取库存补修证据块，taskId={}，itemId={}，offset={}，nextOffset={}",
                task.getId(), item.getId(), request.getOffsetBytes(), result.getNextOffsetBytes());
        return result;
    }

    private InventoryRepairEvidenceChunkRespVo remoteChunk(InventoryRepairTask task, InventoryRepairItem item,
                                                           JSONObject reference, InventoryRepairEvidenceChunkReqVo request) {
        InventoryRepairBatchReqDto page = originalPage(task, item, reference, request);
        InventoryRepairEvidenceChunkReqDto remote = new InventoryRepairEvidenceChunkReqDto();
        remote.setPage(page);
        remote.setTargetId(item.getTargetId());
        remote.setEvidenceRef(reference.getLong("evidenceRef"));
        remote.setPayloadKind(request.getPayloadKind());
        remote.setOffsetBytes(request.getOffsetBytes());
        remote.setLimitBytes(request.getLimitBytes());
        remote.setExpectedDigest(reference.getString("payloadDigest"));
        SecurityUserInfo previous = HuakeSecurityContextHolder.getContext();
        try {
            SecurityUserInfo context = SecurityUserInfo.build(task.getTenantId(), task.getOrgId(), task.getCreateBy());
            SecurityUtil.setUser(context);
            HuakeSecurityContextHolder.setContext(context);
            var response = wmsClient.inventoryRepairEvidenceChunk(remote);
            var data = response != null && response.isSuccess() ? response.getData() : null;
            if (data == null || !Objects.equals(data.getEvidenceRef(), remote.getEvidenceRef())
                    || !Objects.equals(data.getTargetId(), item.getTargetId())
                    || !Objects.equals(data.getTotalBytes(), reference.getLong("totalBytes"))
                    || !Objects.equals(data.getEvidenceDigest(), remote.getExpectedDigest())) {
                throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
            }
            InventoryRepairEvidenceChunkRespVo result = new InventoryRepairEvidenceChunkRespVo();
            BeanUtils.copyProperties(data, result);
            result.setItemId(item.getId());
            return result;
        } finally {
            SecurityUtil.clearUser();
            if (previous != null) {
                SecurityUtil.setUser(previous);
                HuakeSecurityContextHolder.setContext(previous);
            }
        }
    }

    /**
     * 原范围来自任务固化请求，页起点来自已接受的索引；不能使用当前已推进游标替代原页。
     */
    private InventoryRepairBatchReqDto originalPage(InventoryRepairTask task, InventoryRepairItem item,
                                                    JSONObject reference, InventoryRepairEvidenceChunkReqVo request) {
        if (!Objects.equals(task.getRequestDigest(), digestService.digest(JSON.parse(task.getScopePayload())))
                || !Objects.equals(reference.getLong("taskId"), task.getId())
                || !Objects.equals(reference.getLong("tenantId"), task.getTenantId())
                || !Objects.equals(reference.getLong("orgId"), task.getOrgId())
                || !Objects.equals(reference.getLong("operatorId"), task.getCreateBy())
                || !Objects.equals(reference.getLong("precheckTaskId"), task.getPrecheckTaskId())
                || !Objects.equals(reference.getInteger("repairType"), task.getRepairType())
                || !Objects.equals(reference.getInteger("mode"), task.getMode())
                || !Objects.equals(reference.getInteger("step"), item.getStep())
                || !Objects.equals(reference.getLong("targetId"), item.getTargetId())
                || !Objects.equals(reference.getString("evidenceDigest"), item.getEvidenceDigest())
                || !Objects.equals(reference.getInteger("payloadKind"), request.getPayloadKind())
                || reference.getLong("cursorId") == null || reference.getLongValue("cursorId") < 0
                || reference.getLongValue("cursorId") >= item.getTargetId()
                || !JHLongUtil.isNotNullOrZero(reference.getLong("evidenceRef")) || reference.getLongValue("evidenceRef") <= 0
                || reference.getString("manifestDigest") == null || !reference.getString("manifestDigest").matches("[a-f0-9]{64}")) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        InventoryRepairSubmitReqVo scope = JSON.parseObject(task.getScopePayload(), InventoryRepairSubmitReqVo.class);
        InventoryRepairBatchReqDto page = new InventoryRepairBatchReqDto();
        page.setResponseVersion(2);
        page.setTaskId(task.getId());
        page.setTenantId(task.getTenantId());
        page.setOrgId(task.getOrgId());
        page.setOperatorId(task.getCreateBy());
        page.setPrecheckTaskId(task.getPrecheckTaskId());
        page.setRepairType(task.getRepairType());
        page.setMode(task.getMode());
        page.setStep(item.getStep());
        page.setCursorId(reference.getLong("cursorId"));
        page.setAllOrg(scope.getAllOrg());
        page.setBillIds(scope.getBillIds());
        page.setSkuPdIds(scope.getSkuPdIds());
        return page;
    }

    /**
     * 字节块精确匹配请求范围；跨UTF-8字符边界时保持原始字节，禁止逐块文本解码。
     */
    private void validateChunk(InventoryRepairEvidenceChunkReqVo request, InventoryRepairEvidenceChunkRespVo result) {
        if (result == null || !Objects.equals(result.getItemId(), request.getItemId())
                || !Objects.equals(result.getPayloadKind(), request.getPayloadKind())
                || !Objects.equals(result.getOffsetBytes(), request.getOffsetBytes()) || result.getTotalBytes() == null
                || result.getTotalBytes() < request.getOffsetBytes() || result.getTotalBytes() > Integer.MAX_VALUE
                || result.getBase64() == null || result.getBase64().length() > 10924
                || result.getEvidenceDigest() == null || !result.getEvidenceDigest().matches("[a-f0-9]{64}")
                || request.getExpectedDigest() != null && !Objects.equals(request.getExpectedDigest(), result.getEvidenceDigest())) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(result.getBase64());
        } catch (IllegalArgumentException exception) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        if (bytes.length != Math.min(request.getLimitBytes(), result.getTotalBytes() - request.getOffsetBytes())
                || !Objects.equals(result.getNextOffsetBytes(), request.getOffsetBytes() + bytes.length)
                || !Objects.equals(result.getFinished(), Objects.equals(result.getNextOffsetBytes(), result.getTotalBytes()))
                || !Objects.equals(result.getChunkDigest(), InventoryRepairReceiptDigestUtil.sha256(bytes))) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
    }
}
