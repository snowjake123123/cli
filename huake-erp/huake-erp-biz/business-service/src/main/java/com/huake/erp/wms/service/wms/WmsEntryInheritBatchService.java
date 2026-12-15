package com.huake.erp.wms.service.wms;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.wms.api.dto.InboundBillInfoDto;
import com.huake.erp.wms.api.dto.InboundReceiptTraceBatchQueryReqDto;
import com.huake.erp.wms.api.dto.InboundReceiptTraceRespDto;
import com.huake.erp.wms.enums.WmsEntrySplitReasonEnum;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import com.huake.erp.wms.vo.resp.WmsEntryReceiptBatchRespVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * 质检拆分入库（次品/赠品）的拆分单身份判定与父入库实收批次查询服务。
 *
 * <p>2026-09-28 起拆分单收货不再继承父入库实收批次（TX-097 契约下线）：
 * 仓位行批次引用校验与后端恢复逻辑已删除，拆分单与普通入库一致由 WMS 新建系统批次；
 * 父实收批次查询仅保留供拆单时按 FIFO 预填外部批次/效期维度。</p>
 *
 * @author 杨海生
 * @since 2026-08-18
 */
@Slf4j
@Service
public class WmsEntryInheritBatchService {

    @Resource
    private WmsInvRemoteQueryService invRemoteQueryService;

    /**
     * 判断入库单是否为质检拆分生成的次品/赠品单。
     * 仅用于拆分单身份判定（如拆分草稿未选仓库时的仓位管理兜底），不再参与批次继承
     *
     * @param sourceEntryId 父入库单 id
     * @param splitReason   拆单原因
     * @return 是否质检拆分单
     */
    public boolean isQualitySplitEntry(Long sourceEntryId, String splitReason) {
        return JHLongUtil.isNotNullOrZero(sourceEntryId)
                && (WmsEntrySplitReasonEnum.QUALITY_DEFECTIVE.name().equals(splitReason)
                || WmsEntrySplitReasonEnum.QUALITY_GIFT.name().equals(splitReason));
    }

    /**
     * 查询父入库单的实际实收批次列表，供拆单生成次品/赠品行时按 FIFO 预填外部批次/效期维度
     *
     * @param orgId              组织 id
     * @param parentBillType     父入库单类型（WMS 入库单据类型）
     * @param parentEntryId      父入库单 id
     * @param parentEntryCode    父入库单编号
     * @param parentCreatorId    父入库单制单人
     * @param parentProductLineIds 父入库单产品行 id 集合，空则查父单全部实收
     * @return 父实收批次列表
     */
    public List<WmsEntryReceiptBatchRespVo> queryParentReceiptBatches(Long orgId, Integer parentBillType,
                                                                      Long parentEntryId, String parentEntryCode,
                                                                      Long parentCreatorId,
                                                                      List<Long> parentProductLineIds) {
        log.info("Query parent entry receipt batches, parentEntryId={}, parentEntryCode={}",
                parentEntryId, parentEntryCode);
        InboundReceiptTraceBatchQueryReqDto request = new InboundReceiptTraceBatchQueryReqDto();
        request.setOrgId(orgId);
        InboundBillInfoDto bill = new InboundBillInfoDto();
        bill.setInboundBillType(parentBillType);
        bill.setInboundBillId(parentEntryId);
        bill.setInboundBillCode(parentEntryCode);
        bill.setInboundBillCreatorId(parentCreatorId);
        request.setInboundBill(bill);
        if (CollUtil.isNotEmpty(parentProductLineIds)) {
            request.setInboundBillProductIds(parentProductLineIds);
        }
        List<InboundReceiptTraceRespDto> traces = invRemoteQueryService.inboundReceiptTraceBatchQuery(request);
        return traces.stream().map(this::toRespVo).toList();
    }

    /**
     * WMS 实收追溯明细转前端返回
     *
     * @param trace WMS 实收追溯明细
     * @return 父实收批次信息
     */
    private WmsEntryReceiptBatchRespVo toRespVo(InboundReceiptTraceRespDto trace) {
        WmsEntryReceiptBatchRespVo respVo = new WmsEntryReceiptBatchRespVo();
        // 库存变动明细 ID 即批次稳定键，录入仓位时原样写入 sourceReceiptBatchKey
        respVo.setReceiptBatchKey(trace.getInventoryMovementDetailId() == null
                ? null : String.valueOf(trace.getInventoryMovementDetailId()));
        respVo.setParentProductLineId(trace.getInboundBillLineId());
        respVo.setPdId(trace.getPdId());
        respVo.setSkuPdId(trace.getSkuPdId());
        respVo.setWarehouseId(trace.getWarehouseId());
        respVo.setPositionId(trace.getPositionId());
        respVo.setSystemBatchNo(trace.getSystemBatchNo());
        respVo.setExternalBatchNo(trace.getExternalBatchNo());
        respVo.setProductionDate(trace.getProductionDate());
        respVo.setExpiryDate(trace.getExpiryDate());
        respVo.setReceiptQty(trace.getReceiptQty());
        respVo.setReversedQty(trace.getReversedQty());
        respVo.setReversibleQty(trace.getReversibleQty());
        respVo.setGuardedQty(trace.getGuardedQty());
        respVo.setBlockingReasons(trace.getBlockingReasons());
        return respVo;
    }

}
